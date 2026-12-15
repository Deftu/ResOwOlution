#include "provider.h"

#include <mutex>

#include "plugin_desc.h"
#include "resowolution_provider_plugin.h"

#ifdef _WIN32
#include <windows.h>
#else
#include <dlfcn.h>
#endif

namespace resowolution {

namespace {

static_assert(RWN_PLUGIN_FLAG_HDR == RESOWOLUTION_FLAG_HDR);
static_assert(RWN_PLUGIN_FLAG_DEPTH_INVERTED == RESOWOLUTION_FLAG_DEPTH_INVERTED);
static_assert(RWN_PLUGIN_FLAG_AUTO_EXPOSURE == RESOWOLUTION_FLAG_AUTO_EXPOSURE);
static_assert(RWN_PLUGIN_RESULT_OK == RESOWOLUTION_RESULT_OK);
static_assert(RWN_PLUGIN_RESULT_INVALID_ARGUMENT == RESOWOLUTION_RESULT_INVALID_ARGUMENT);
static_assert(RWN_PLUGIN_RESULT_PROVIDER_ERROR == RESOWOLUTION_RESULT_PROVIDER_ERROR);

constexpr size_t ERROR_CAPACITY = 1024;

#ifdef _WIN32
constexpr const wchar_t* PLUGIN_FILE = L"resowolution_dlss.dll";
#else
constexpr const char* PLUGIN_FILE = "libresowolution_dlss.so";
#endif

struct Plugin {
    PFN_rwn_plugin_is_supported isSupported = nullptr;
    PFN_rwn_plugin_instance_extensions instanceExtensions = nullptr;
    PFN_rwn_plugin_device_requirements deviceRequirements = nullptr;
    PFN_rwn_plugin_create_context createContext = nullptr;
    PFN_rwn_plugin_evaluate evaluate = nullptr;
    PFN_rwn_plugin_destroy_context destroyContext = nullptr;
};

struct Environment {
    std::string runtimeDirectory;
    std::string engineVersion = std::to_string(RESOWOLUTION_NATIVE_VERSION);

    RwnPluginEnvironment view() const {
        return RwnPluginEnvironment{runtimeDirectory.c_str(), runtimeDirectory.c_str(), engineVersion.c_str()};
    }
};

std::mutex pluginMutex;
const Plugin* loadedPlugin = nullptr;

template <typename T>
bool resolve(void* library, const char* name, T& out) {
#ifdef _WIN32
    out = reinterpret_cast<T>(reinterpret_cast<void*>(GetProcAddress(static_cast<HMODULE>(library), name)));
#else
    out = reinterpret_cast<T>(dlsym(library, name));
#endif
    return out != nullptr;
}

void unload(void* library) {
#ifdef _WIN32
    FreeLibrary(static_cast<HMODULE>(library));
#else
    dlclose(library);
#endif
}

const Plugin* plugin(Environment& environment, std::string& error) {
    std::lock_guard<std::mutex> lock(pluginMutex);
    const std::filesystem::path& base = runtimeDirectory();
    std::filesystem::path directory = base.empty() ? base : base / "dlss";
    auto u8 = directory.u8string();
    environment.runtimeDirectory.assign(u8.begin(), u8.end());
    if (loadedPlugin) {
        return loadedPlugin;
    }
    if (directory.empty()) {
        error = "The DLSS add-on is not installed";
        return nullptr;
    }
    std::filesystem::path file = directory / PLUGIN_FILE;
    std::error_code exists;
    if (!std::filesystem::is_regular_file(file, exists)) {
        error = "The DLSS add-on is not installed";
        return nullptr;
    }
#ifdef _WIN32
    void* library = LoadLibraryExW(file.c_str(), nullptr, LOAD_LIBRARY_SEARCH_DLL_LOAD_DIR | LOAD_LIBRARY_SEARCH_SYSTEM32);
#else
    void* library = dlopen(file.c_str(), RTLD_NOW | RTLD_LOCAL);
#endif
    if (!library) {
        error = "The DLSS add-on is installed but could not be loaded";
        return nullptr;
    }
    PFN_rwn_plugin_abi_version abiVersion = nullptr;
    if (!resolve(library, "rwn_plugin_abi_version", abiVersion) || abiVersion() != RWN_PLUGIN_ABI_VERSION) {
        unload(library);
        error = "The installed DLSS add-on does not match this version of ResOwOlution";
        return nullptr;
    }
    static Plugin result;
    if (!resolve(library, "rwn_plugin_is_supported", result.isSupported)
        || !resolve(library, "rwn_plugin_instance_extensions", result.instanceExtensions)
        || !resolve(library, "rwn_plugin_device_requirements", result.deviceRequirements)
        || !resolve(library, "rwn_plugin_create_context", result.createContext)
        || !resolve(library, "rwn_plugin_evaluate", result.evaluate)
        || !resolve(library, "rwn_plugin_destroy_context", result.destroyContext)) {
        unload(library);
        error = "The installed DLSS add-on is incomplete";
        return nullptr;
    }
    loadedPlugin = &result;
    return loadedPlugin;
}

class DlssContext final : public ProviderContext {
public:
    DlssContext(const Plugin* plugin, RwnPluginContext* context) : plugin(plugin), context(context) {}

    ~DlssContext() override {
        plugin->destroyContext(context);
    }

    int evaluate(const EvaluateDesc& desc, std::string& error) override {
        RwnPluginEvaluateDesc pluginDesc = detail::toPluginEvaluateDesc(desc);
        char message[ERROR_CAPACITY];
        message[0] = '\0';
        int32_t result = plugin->evaluate(context, &pluginDesc, message, sizeof(message));
        if (result != RWN_PLUGIN_RESULT_OK) {
            error = message;
        }
        return result;
    }

private:
    const Plugin* plugin;
    RwnPluginContext* context;
};

std::unique_ptr<ProviderContext> dlssCreate(const ContextDesc& desc, std::string& error) {
    Environment environment;
    const Plugin* loaded = plugin(environment, error);
    if (!loaded) {
        return nullptr;
    }
    RwnPluginEnvironment view = environment.view();
    RwnPluginContextDesc pluginDesc = detail::toPluginContextDesc(desc);
    char message[ERROR_CAPACITY] = {};
    RwnPluginContext* context = loaded->createContext(&view, &pluginDesc, message, sizeof(message));
    if (!context) {
        error = message;
        return nullptr;
    }
    return std::make_unique<DlssContext>(loaded, context);
}

void copyExtensions(const RwnPluginExtensionList& list, std::vector<std::string>& out) {
    out.clear();
    for (uint32_t i = 0; i < list.count; i++) {
        out.emplace_back(list.names[i]);
    }
}

bool dlssInstanceExtensions(std::vector<std::string>& out, std::string& error) {
    Environment environment;
    const Plugin* loaded = plugin(environment, error);
    if (!loaded) {
        return false;
    }
    RwnPluginEnvironment view = environment.view();
    RwnPluginExtensionList list{};
    char message[ERROR_CAPACITY] = {};
    if (!loaded->instanceExtensions(&view, &list, message, sizeof(message))) {
        error = message;
        return false;
    }
    copyExtensions(list, out);
    return true;
}

bool dlssDeviceRequirements(const VulkanHandles& vulkan, DeviceRequirements& out, std::string& error) {
    Environment environment;
    const Plugin* loaded = plugin(environment, error);
    if (!loaded) {
        return false;
    }
    RwnPluginEnvironment view = environment.view();
    RwnPluginVulkan pluginVulkan = detail::toPluginVulkan(vulkan);
    RwnPluginDeviceRequirements requirements{};
    char message[ERROR_CAPACITY] = {};
    if (!loaded->deviceRequirements(&view, &pluginVulkan, &requirements, message, sizeof(message))) {
        error = message;
        return false;
    }
    copyExtensions(requirements.extensions, out.extensions);
    out.featureChain = requirements.featureChain;
    return true;
}

}

const Provider& dlssProvider() {
    static const Provider provider{"NVIDIA DLSS", dlssCreate, dlssInstanceExtensions, dlssDeviceRequirements};
    return provider;
}

}
