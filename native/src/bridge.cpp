#include <jni.h>

#include <cstdint>
#include <cstring>
#include <filesystem>
#include <memory>
#include <mutex>
#include <string>
#include <type_traits>
#include <unordered_map>
#include <vector>

#include "device_patch.h"
#include "frame.h"
#include "motion.h"
#include "provider.h"
#include "resowolution_native.h"

namespace resowolution {

namespace detail {

bool collectInstanceExtensions(uint32_t providerMask, std::vector<std::string>& out, std::string& error);

bool readImages(const int64_t* handles, const int32_t* info, ImageRef* out, std::string& error);

namespace {

std::string sizeText(uint32_t width, uint32_t height) {
    return std::to_string(width) + "x" + std::to_string(height);
}

bool checkRenderSized(const ImageRef* images, int slot, const char* name, std::string& error) {
    const ImageRef& image = images[slot];
    if (image.image == VK_NULL_HANDLE) {
        return true;
    }
    if (image.view == VK_NULL_HANDLE) {
        error = std::string("The ") + name + " image has no view";
        return false;
    }
    const ImageRef& depth = images[RESOWOLUTION_IMAGE_DEPTH];
    if (image.width != depth.width || image.height != depth.height) {
        error = std::string("The ") + name + " image is " + sizeText(image.width, image.height)
            + " but the depth image is " + sizeText(depth.width, depth.height);
        return false;
    }
    return true;
}

bool checkObjectMotionFormat(const ImageRef& image, std::string& error) {
    if (image.image == VK_NULL_HANDLE || objectMotionMode(image.format) != 0) {
        return true;
    }
    error = "The object motion image has format " + std::to_string(static_cast<int>(image.format))
        + " but must be RGBA16F or RGBA8";
    return false;
}

}

bool readImages(const int64_t* handles, const int32_t* info, ImageRef* out, std::string& error) {
    for (int i = 0; i < RESOWOLUTION_IMAGE_COUNT; i++) {
        ImageRef& image = out[i];
        image = ImageRef{};
        const uint64_t handle = static_cast<uint64_t>(handles[i * RESOWOLUTION_IMAGE_HANDLE_STRIDE + RESOWOLUTION_IMAGE_HANDLE_IMAGE]);
        if (handle == 0) {
            continue;
        }
        const uint64_t view = static_cast<uint64_t>(handles[i * RESOWOLUTION_IMAGE_HANDLE_STRIDE + RESOWOLUTION_IMAGE_HANDLE_VIEW]);
        const int32_t* row = info + i * RESOWOLUTION_IMAGE_INFO_STRIDE;
        image.image = reinterpret_cast<VkImage>(static_cast<uintptr_t>(handle));
        image.view = reinterpret_cast<VkImageView>(static_cast<uintptr_t>(view));
        image.format = static_cast<VkFormat>(row[RESOWOLUTION_IMAGE_INFO_FORMAT]);
        image.width = static_cast<uint32_t>(row[RESOWOLUTION_IMAGE_INFO_WIDTH]);
        image.height = static_cast<uint32_t>(row[RESOWOLUTION_IMAGE_INFO_HEIGHT]);
        image.layout = static_cast<VkImageLayout>(row[RESOWOLUTION_IMAGE_INFO_LAYOUT]);
    }

    const bool hasHand = out[RESOWOLUTION_IMAGE_HAND_DEPTH].image != VK_NULL_HANDLE;
    const bool hasNoHand = out[RESOWOLUTION_IMAGE_NO_HAND_DEPTH].image != VK_NULL_HANDLE;
    if (hasHand != hasNoHand) {
        error = "The hand mask needs both hand depth images";
        return false;
    }
    return checkRenderSized(out, RESOWOLUTION_IMAGE_OPAQUE_DEPTH, "opaque depth", error)
        && checkRenderSized(out, RESOWOLUTION_IMAGE_HAND_DEPTH, "hand depth", error)
        && checkRenderSized(out, RESOWOLUTION_IMAGE_NO_HAND_DEPTH, "no-hand depth", error)
        && checkRenderSized(out, RESOWOLUTION_IMAGE_OBJECT_MOTION, "object motion", error)
        && checkObjectMotionFormat(out[RESOWOLUTION_IMAGE_OBJECT_MOTION], error);
}

}

namespace {

thread_local std::string lastErrorMessage;

struct Context {
    std::unique_ptr<FrameResources> frame;
    std::unique_ptr<ProviderContext> provider;
};

std::mutex contextsMutex;
std::unordered_map<jlong, std::unique_ptr<Context>> contexts;
jlong nextContextId = 1;

std::mutex runtimeDirectoryMutex;
std::filesystem::path runtimeDirectoryPath;

bool validMask(uint32_t mask, std::string& error) {
    if ((mask >> RESOWOLUTION_PROVIDER_COUNT) != 0) {
        error = "Unknown upscaler provider in mask " + std::to_string(mask);
        return false;
    }
    return true;
}

void setError(std::string message) {
    lastErrorMessage = std::move(message);
}

const Provider* findProvider(jint id);

}

namespace detail {

bool collectInstanceExtensions(uint32_t providerMask, std::vector<std::string>& out, std::string& error) {
    if (!validMask(providerMask, error)) {
        return false;
    }
    for (int id = 0; id < RESOWOLUTION_PROVIDER_COUNT; id++) {
        if ((providerMask & (1u << id)) == 0) {
            continue;
        }
        const Provider* provider = findProvider(id);
        if (provider->instanceExtensions == nullptr) {
            continue;
        }
        std::vector<std::string> extensions;
        if (!provider->instanceExtensions(extensions, error)) {
            if (error.empty()) {
                error = std::string(provider->name) + " couldn't list the Vulkan instance extensions it needs";
            }
            return false;
        }
        for (const std::string& extension : extensions) {
            appendUnique(out, extension);
        }
    }
    return true;
}

}

namespace {

const Provider* findProvider(jint id) {
    switch (id) {
        case RESOWOLUTION_PROVIDER_FSR:
            return &fsrProvider();
        case RESOWOLUTION_PROVIDER_DLSS:
            return &dlssProvider();
        case RESOWOLUTION_PROVIDER_XESS:
            return &xessProvider();
        default:
            setError("Unknown upscaler provider " + std::to_string(id));
            return nullptr;
    }
}

template <typename T>
T fromHandle(jlong handle) {
    if constexpr (std::is_pointer_v<T>) {
        return reinterpret_cast<T>(static_cast<uintptr_t>(handle));
    } else {
        return static_cast<T>(static_cast<uint64_t>(handle));
    }
}

bool readVulkanHandles(VulkanHandles& out, jlong instance, jlong physicalDevice, jlong device, jlong getInstanceProcAddr, jlong getDeviceProcAddr, bool needsDevice) {
    out.instance = fromHandle<VkInstance>(instance);
    out.physicalDevice = fromHandle<VkPhysicalDevice>(physicalDevice);
    out.device = fromHandle<VkDevice>(device);
    out.getInstanceProcAddr = fromHandle<PFN_vkGetInstanceProcAddr>(getInstanceProcAddr);
    out.getDeviceProcAddr = fromHandle<PFN_vkGetDeviceProcAddr>(getDeviceProcAddr);
    if (out.instance == VK_NULL_HANDLE || out.physicalDevice == VK_NULL_HANDLE || out.getInstanceProcAddr == nullptr) {
        setError("The Vulkan instance, physical device and vkGetInstanceProcAddr are required");
        return false;
    }
    if (needsDevice && (out.device == VK_NULL_HANDLE || out.getDeviceProcAddr == nullptr)) {
        setError("The Vulkan device and vkGetDeviceProcAddr are required");
        return false;
    }
    return true;
}

}

const std::filesystem::path& runtimeDirectory() {
    return runtimeDirectoryPath;
}

}

using namespace resowolution;

extern "C" {

JNIEXPORT jint JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_version(JNIEnv*, jclass) {
    return RESOWOLUTION_NATIVE_VERSION;
}

JNIEXPORT jstring JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_lastError(JNIEnv* env, jclass) {
    return env->NewStringUTF(lastErrorMessage.c_str());
}

JNIEXPORT jlong JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_createContext(
    JNIEnv*, jclass, jint provider, jlong instance, jlong physicalDevice, jlong device, jlong getInstanceProcAddr, jlong getDeviceProcAddr,
    jint maxRenderWidth, jint maxRenderHeight, jint displayWidth, jint displayHeight, jint flags, jint variant
) {
    const Provider* found = findProvider(provider);
    if (found == nullptr) {
        return 0;
    }
    ContextDesc desc;
    if (!readVulkanHandles(desc.vulkan, instance, physicalDevice, device, getInstanceProcAddr, getDeviceProcAddr, true)) {
        return 0;
    }
    if (maxRenderWidth <= 0 || maxRenderHeight <= 0 || displayWidth <= 0 || displayHeight <= 0) {
        setError("Render and display sizes must be positive");
        return 0;
    }
    desc.maxRenderWidth = static_cast<uint32_t>(maxRenderWidth);
    desc.maxRenderHeight = static_cast<uint32_t>(maxRenderHeight);
    desc.displayWidth = static_cast<uint32_t>(displayWidth);
    desc.displayHeight = static_cast<uint32_t>(displayHeight);
    desc.flags = flags;
    desc.variant = variant;

    std::string error;
    auto context = std::make_unique<Context>();
    context->frame = FrameResources::create(desc, error);
    if (!context->frame) {
        setError(error.empty() ? std::string("Couldn't set up the upscaler's GPU resources") : std::move(error));
        return 0;
    }
    context->provider = found->create(desc, error);
    if (!context->provider) {
        setError(error.empty() ? std::string(found->name) + " failed to create a context" : std::move(error));
        return 0;
    }

    std::lock_guard<std::mutex> lock(contextsMutex);
    jlong id = nextContextId++;
    contexts.emplace(id, std::move(context));
    return id;
}

JNIEXPORT void JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_destroyContext(JNIEnv*, jclass, jlong context) {
    std::unique_ptr<Context> removed;
    {
        std::lock_guard<std::mutex> lock(contextsMutex);
        auto it = contexts.find(context);
        if (it == contexts.end()) {
            return;
        }
        removed = std::move(it->second);
        contexts.erase(it);
    }
}

JNIEXPORT void JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_waitIdle(JNIEnv*, jclass, jlong device, jlong getDeviceProcAddr) {
    VkDevice vkDevice = fromHandle<VkDevice>(device);
    PFN_vkGetDeviceProcAddr getProc = fromHandle<PFN_vkGetDeviceProcAddr>(getDeviceProcAddr);
    if (vkDevice == VK_NULL_HANDLE || getProc == nullptr) {
        return;
    }
    auto waitIdle = reinterpret_cast<PFN_vkDeviceWaitIdle>(getProc(vkDevice, "vkDeviceWaitIdle"));
    if (waitIdle != nullptr) {
        waitIdle(vkDevice);
    }
}

JNIEXPORT jint JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_evaluate(
    JNIEnv* env, jclass, jlong context, jlong commandBuffer, jlongArray images, jintArray imageInfo, jfloatArray params, jboolean reset
) {
    if (images == nullptr || imageInfo == nullptr || params == nullptr
        || env->GetArrayLength(images) < RESOWOLUTION_IMAGE_HANDLE_COUNT
        || env->GetArrayLength(imageInfo) < RESOWOLUTION_IMAGE_INFO_COUNT
        || env->GetArrayLength(params) < RESOWOLUTION_PARAM_COUNT) {
        setError("evaluate needs " + std::to_string(RESOWOLUTION_IMAGE_HANDLE_COUNT) + " image handles, "
            + std::to_string(RESOWOLUTION_IMAGE_INFO_COUNT) + " image info values and "
            + std::to_string(RESOWOLUTION_PARAM_COUNT) + " params");
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }
    if (commandBuffer == 0) {
        setError("evaluate needs a command buffer");
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }

    static_assert(std::is_same_v<jlong, int64_t> && std::is_same_v<jint, int32_t>, "the JNI array element types must match the native image handle and info types");
    jlong handles[RESOWOLUTION_IMAGE_HANDLE_COUNT];
    jint info[RESOWOLUTION_IMAGE_INFO_COUNT];
    EvaluateDesc desc;
    env->GetLongArrayRegion(images, 0, RESOWOLUTION_IMAGE_HANDLE_COUNT, handles);
    env->GetIntArrayRegion(imageInfo, 0, RESOWOLUTION_IMAGE_INFO_COUNT, info);
    env->GetFloatArrayRegion(params, 0, RESOWOLUTION_PARAM_COUNT, desc.params);
    desc.commandBuffer = fromHandle<VkCommandBuffer>(commandBuffer);
    desc.reset = reset == JNI_TRUE;

    std::string imageError;
    if (!detail::readImages(handles, info, desc.images, imageError)) {
        setError(std::move(imageError));
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }

    std::lock_guard<std::mutex> lock(contextsMutex);
    auto it = contexts.find(context);
    if (it == contexts.end()) {
        setError("Unknown upscaler context " + std::to_string(context));
        return RESOWOLUTION_RESULT_INVALID_CONTEXT;
    }
    Context& found = *it->second;
    std::string error;
    EvaluateDesc providerDesc;
    if (!found.frame->prepare(desc, providerDesc, error)) {
        setError(std::move(error));
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }
    int result = found.provider->evaluate(providerDesc, error);
    if (result != RESOWOLUTION_RESULT_OK) {
        setError(std::move(error));
        return result;
    }
    found.frame->finish(desc, providerDesc);
    return RESOWOLUTION_RESULT_OK;
}

JNIEXPORT jboolean JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_timings(JNIEnv* env, jclass, jlong context, jfloatArray out) {
    if (out == nullptr || env->GetArrayLength(out) < FRAME_TIMING_COUNT) {
        return JNI_FALSE;
    }
    float values[FRAME_TIMING_COUNT];
    {
        std::lock_guard<std::mutex> lock(contextsMutex);
        auto it = contexts.find(context);
        if (it == contexts.end() || !it->second->frame->timings(values)) {
            return JNI_FALSE;
        }
    }
    env->SetFloatArrayRegion(out, 0, FRAME_TIMING_COUNT, values);
    return JNI_TRUE;
}

JNIEXPORT jstring JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_providerVersion(JNIEnv* env, jclass, jlong context) {
    std::string version;
    {
        std::lock_guard<std::mutex> lock(contextsMutex);
        auto it = contexts.find(context);
        if (it == contexts.end()) {
            return nullptr;
        }
        const char* name = it->second->provider->versionName();
        if (name == nullptr) {
            return nullptr;
        }
        version = name;
    }
    return env->NewStringUTF(version.c_str());
}

JNIEXPORT void JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_setRuntimeDirectory(JNIEnv* env, jclass, jstring path) {
    std::filesystem::path value;
    if (path != nullptr) {
#ifdef _WIN32
        const jchar* chars = env->GetStringChars(path, nullptr);
        value = std::wstring(reinterpret_cast<const wchar_t*>(chars), static_cast<size_t>(env->GetStringLength(path)));
        env->ReleaseStringChars(path, chars);
#else
        const char* chars = env->GetStringUTFChars(path, nullptr);
        value = std::string(chars);
        env->ReleaseStringUTFChars(path, chars);
#endif
    }
    std::lock_guard<std::mutex> lock(runtimeDirectoryMutex);
    runtimeDirectoryPath = std::move(value);
}

JNIEXPORT jobjectArray JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_requiredInstanceExtensions(JNIEnv* env, jclass, jint providerMask) {
    std::vector<std::string> extensions;
    std::string error;
    if (!detail::collectInstanceExtensions(static_cast<uint32_t>(providerMask), extensions, error)) {
        setError(std::move(error));
        return nullptr;
    }
    jclass stringClass = env->FindClass("java/lang/String");
    if (stringClass == nullptr) {
        return nullptr;
    }
    jobjectArray result = env->NewObjectArray(static_cast<jsize>(extensions.size()), stringClass, nullptr);
    if (result == nullptr) {
        return nullptr;
    }
    for (size_t i = 0; i < extensions.size(); i++) {
        jstring name = env->NewStringUTF(extensions[i].c_str());
        if (name == nullptr) {
            return nullptr;
        }
        env->SetObjectArrayElement(result, static_cast<jsize>(i), name);
        env->DeleteLocalRef(name);
    }
    return result;
}

JNIEXPORT jlong JNICALL Java_dev_deftu_resowolution_temporal_NativeBridge_patchDeviceCreateInfo(
    JNIEnv*, jclass, jint providerMask, jlong instance, jlong physicalDevice, jlong getInstanceProcAddr, jlong createInfo
) {
    if (createInfo == 0) {
        setError("patchDeviceCreateInfo needs a VkDeviceCreateInfo");
        return createInfo;
    }
    std::string error;
    const uint32_t mask = static_cast<uint32_t>(providerMask);
    if (!validMask(mask, error)) {
        setError(std::move(error));
        return createInfo;
    }
    VulkanHandles vulkan;
    if (!readVulkanHandles(vulkan, instance, physicalDevice, 0, getInstanceProcAddr, 0, false)) {
        return createInfo;
    }

    std::vector<DeviceRequirements> requirements;
    for (int id = 0; id < RESOWOLUTION_PROVIDER_COUNT; id++) {
        if ((mask & (1u << id)) == 0) {
            continue;
        }
        const Provider* provider = findProvider(id);
        if (provider->deviceRequirements == nullptr) {
            continue;
        }
        DeviceRequirements requirement;
        if (!provider->deviceRequirements(vulkan, requirement, error)) {
            setError(error.empty() ? std::string(provider->name) + " couldn't list the Vulkan device features it needs" : std::move(error));
            return createInfo;
        }
        requirements.push_back(std::move(requirement));
    }

    const VkDeviceCreateInfo* patched = detail::mergeDeviceCreateInfo(*fromHandle<const VkDeviceCreateInfo*>(createInfo), requirements, error);
    if (patched == nullptr) {
        setError(std::move(error));
        return createInfo;
    }
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(patched));
}

}
