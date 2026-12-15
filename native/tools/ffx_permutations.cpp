#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <map>
#include <sstream>
#include <stdexcept>
#include <string>
#include <thread>
#include <vector>

#ifdef _WIN32
#define WIN32_LEAN_AND_MEAN
#define NOMINMAX
#include <windows.h>
#else
#include <sys/wait.h>
#include <unistd.h>
#endif

namespace fs = std::filesystem;

namespace {

struct Option {
    std::string name;
    std::vector<uint32_t> values;
    uint32_t bits = 1;
    uint32_t shift = 0;
};

struct Arguments {
    std::string compiler;
    std::string source;
    std::string name;
    fs::path outputDir;
    bool half = false;
    std::vector<Option> options;
    std::vector<std::string> compilerArgs;
};

struct Resource {
    std::string name;
    uint32_t set = 0;
    uint32_t binding = 0;
    uint32_t count = 1;
};

enum ResourceKind { CBV, TEXTURE_SRV, TEXTURE_UAV, BUFFER_SRV, BUFFER_UAV, SAMPLER, RT_ACCELERATION_STRUCTURE, KIND_COUNT };

const char* const KIND_SUFFIX[KIND_COUNT] = {"CBV", "TextureSRV", "TextureUAV", "BufferSRV", "BufferUAV", "Sampler", "RTAccelerationStructure"};
const char* const KIND_FIELD[KIND_COUNT] = {
    "constantBuffer", "srvTexture", "uavTexture", "srvBuffer", "uavBuffer", "sampler", "rtAccelerationStructure"};
const char* const KIND_COUNT_FIELD[KIND_COUNT] = {
    "numConstantBuffers", "numSRVTextures", "numUAVTextures", "numSRVBuffers", "numUAVBuffers", "numSamplers", "numRTAccelerationStructures"};

struct Blob {
    std::vector<uint32_t> spirv;
    std::vector<Resource> resources[KIND_COUNT];
};

[[noreturn]] void die(const std::string& message) {
    throw std::runtime_error(message);
}

Arguments parseArguments(int argc, char** argv) {
    Arguments args;
    for (int i = 1; i < argc; i++) {
        std::string arg = argv[i];
        auto next = [&]() -> std::string {
            if (i + 1 >= argc) {
                die("missing value after " + arg);
            }
            return argv[++i];
        };
        if (arg == "--compiler") {
            args.compiler = next();
        } else if (arg == "--source") {
            args.source = next();
        } else if (arg == "--name") {
            args.name = next();
        } else if (arg == "--output-dir") {
            args.outputDir = next();
        } else if (arg == "--half") {
            args.half = true;
        } else if (arg == "--option") {
            std::string spec = next();
            size_t eq = spec.find('=');
            if (eq == std::string::npos) {
                die("--option needs NAME=v1,v2: " + spec);
            }
            Option option;
            option.name = spec.substr(0, eq);
            std::stringstream values(spec.substr(eq + 1));
            std::string value;
            uint32_t maxValue = 0;
            while (std::getline(values, value, ',')) {
                option.values.push_back(static_cast<uint32_t>(std::stoul(value)));
                maxValue = std::max(maxValue, option.values.back());
            }
            while ((1u << option.bits) <= maxValue) {
                option.bits++;
            }
            args.options.push_back(option);
        } else if (arg == "--arg") {
            args.compilerArgs.push_back(next());
        } else {
            die("unknown argument " + arg);
        }
    }
    if (args.compiler.empty() || args.source.empty() || args.name.empty() || args.outputDir.empty() || args.options.empty()) {
        die("usage: ffx_permutations --compiler GLSLANG_VALIDATOR --source FILE --name NAME --output-dir DIR --option NAME=0,1... [--half] [--arg ARG]...");
    }
    uint32_t shift = 0;
    for (Option& option : args.options) {
        option.shift = shift;
        shift += option.bits;
    }
    if (shift > 16) {
        die("too many permutation bits for one indirection table");
    }
    return args;
}

#ifdef _WIN32
std::wstring widen(const std::string& text) {
    int size = MultiByteToWideChar(CP_UTF8, 0, text.c_str(), -1, nullptr, 0);
    std::wstring wide(static_cast<size_t>(size > 0 ? size - 1 : 0), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, text.c_str(), -1, wide.data(), size);
    return wide;
}

// Quotes one argument the way CommandLineToArgvW splits it back apart.
void appendQuoted(std::wstring& line, const std::wstring& arg) {
    line += L'"';
    size_t backslashes = 0;
    for (wchar_t c : arg) {
        if (c == L'\\') {
            backslashes++;
            continue;
        }
        line.append(c == L'"' ? backslashes * 2 + 1 : backslashes, L'\\');
        backslashes = 0;
        line += c;
    }
    line.append(backslashes * 2, L'\\');
    line += L'"';
}

int run(const std::vector<std::string>& command) {
    std::wstring line;
    for (const std::string& arg : command) {
        if (!line.empty()) {
            line += L' ';
        }
        appendQuoted(line, widen(arg));
    }
    STARTUPINFOW startup{};
    startup.cb = sizeof(startup);
    PROCESS_INFORMATION process{};
    if (!CreateProcessW(nullptr, line.data(), nullptr, nullptr, TRUE, 0, nullptr, nullptr, &startup, &process)) {
        return -1;
    }
    WaitForSingleObject(process.hProcess, INFINITE);
    DWORD code = 1;
    GetExitCodeProcess(process.hProcess, &code);
    CloseHandle(process.hThread);
    CloseHandle(process.hProcess);
    return static_cast<int>(code);
}
#else
int run(const std::vector<std::string>& command) {
    std::vector<char*> argv;
    for (const std::string& arg : command) {
        argv.push_back(const_cast<char*>(arg.c_str()));
    }
    argv.push_back(nullptr);
    pid_t pid = fork();
    if (pid == 0) {
        execvp(argv[0], argv.data());
        _exit(127);
    }
    if (pid < 0) {
        return -1;
    }
    int status = 0;
    if (waitpid(pid, &status, 0) < 0 || !WIFEXITED(status)) {
        return -1;
    }
    return WEXITSTATUS(status);
}
#endif

std::vector<uint32_t> readWords(const fs::path& path) {
    std::ifstream file(path, std::ios::binary | std::ios::ate);
    if (!file) {
        die("can't read " + path.u8string());
    }
    std::streamsize size = file.tellg();
    if (size <= 0 || size % 4 != 0) {
        die("not a SPIR-V module: " + path.u8string());
    }
    std::vector<uint32_t> words(static_cast<size_t>(size) / 4);
    file.seekg(0);
    file.read(reinterpret_cast<char*>(words.data()), size);
    return words;
}

namespace spv {
constexpr uint32_t MAGIC = 0x07230203;
constexpr uint32_t OP_NAME = 5;
constexpr uint32_t OP_TYPE_IMAGE = 25;
constexpr uint32_t OP_TYPE_SAMPLER = 26;
constexpr uint32_t OP_TYPE_SAMPLED_IMAGE = 27;
constexpr uint32_t OP_TYPE_ARRAY = 28;
constexpr uint32_t OP_TYPE_RUNTIME_ARRAY = 29;
constexpr uint32_t OP_TYPE_STRUCT = 30;
constexpr uint32_t OP_TYPE_POINTER = 32;
constexpr uint32_t OP_CONSTANT = 43;
constexpr uint32_t OP_VARIABLE = 59;
constexpr uint32_t OP_DECORATE = 71;
constexpr uint32_t OP_MEMBER_DECORATE = 72;
constexpr uint32_t OP_TYPE_ACCELERATION_STRUCTURE = 5341;
constexpr uint32_t DECORATION_BLOCK = 2;
constexpr uint32_t DECORATION_BUFFER_BLOCK = 3;
constexpr uint32_t DECORATION_NON_WRITABLE = 24;
constexpr uint32_t DECORATION_BINDING = 33;
constexpr uint32_t DECORATION_DESCRIPTOR_SET = 34;
constexpr uint32_t STORAGE_UNIFORM_CONSTANT = 0;
constexpr uint32_t STORAGE_UNIFORM = 2;
constexpr uint32_t STORAGE_STORAGE_BUFFER = 12;
constexpr uint32_t DIM_BUFFER = 5;
}

struct SpvId {
    uint32_t opcode = 0;
    std::vector<uint32_t> operands;
    std::string name;
    bool hasBinding = false;
    uint32_t binding = 0;
    uint32_t set = 0;
    bool block = false;
    bool bufferBlock = false;
    bool nonWritable = false;
    uint32_t memberCount = 0;
    uint32_t nonWritableMembers = 0;
};

// SPIRV-Reflect order, matching FidelityFX_SC's output.
void reflect(Blob& blob, const std::string& label) {
    const std::vector<uint32_t>& words = blob.spirv;
    if (words.size() < 5 || words[0] != spv::MAGIC) {
        die(label + ": bad SPIR-V header");
    }
    std::vector<SpvId> ids(words[3]);
    auto at = [&](uint32_t id) -> SpvId& {
        if (id >= ids.size()) {
            die(label + ": SPIR-V id out of range");
        }
        return ids[id];
    };
    std::vector<uint32_t> variables;
    for (size_t i = 5; i < words.size();) {
        uint32_t count = words[i] >> 16;
        uint32_t opcode = words[i] & 0xffff;
        if (count == 0 || i + count > words.size()) {
            die(label + ": truncated SPIR-V instruction");
        }
        const uint32_t* op = &words[i + 1];
        uint32_t operandCount = count - 1;
        switch (opcode) {
        case spv::OP_NAME:
            at(op[0]).name = reinterpret_cast<const char*>(op + 1);
            break;
        case spv::OP_DECORATE: {
            SpvId& target = at(op[0]);
            switch (op[1]) {
            case spv::DECORATION_BINDING:
                target.hasBinding = true;
                target.binding = op[2];
                break;
            case spv::DECORATION_DESCRIPTOR_SET:
                target.set = op[2];
                break;
            case spv::DECORATION_BLOCK:
                target.block = true;
                break;
            case spv::DECORATION_BUFFER_BLOCK:
                target.bufferBlock = true;
                break;
            case spv::DECORATION_NON_WRITABLE:
                target.nonWritable = true;
                break;
            default:
                break;
            }
            break;
        }
        case spv::OP_MEMBER_DECORATE:
            if (op[2] == spv::DECORATION_NON_WRITABLE) {
                at(op[0]).nonWritableMembers++;
            }
            break;
        case spv::OP_TYPE_IMAGE:
        case spv::OP_TYPE_SAMPLER:
        case spv::OP_TYPE_SAMPLED_IMAGE:
        case spv::OP_TYPE_ARRAY:
        case spv::OP_TYPE_RUNTIME_ARRAY:
        case spv::OP_TYPE_STRUCT:
        case spv::OP_TYPE_POINTER:
        case spv::OP_TYPE_ACCELERATION_STRUCTURE: {
            SpvId& type = at(op[0]);
            type.opcode = opcode;
            type.operands.assign(op + 1, op + operandCount);
            if (opcode == spv::OP_TYPE_STRUCT) {
                type.memberCount = operandCount - 1;
            }
            break;
        }
        case spv::OP_CONSTANT: {
            SpvId& constant = at(op[1]);
            constant.opcode = opcode;
            constant.operands.assign(op + 2, op + operandCount);
            break;
        }
        case spv::OP_VARIABLE: {
            SpvId& variable = at(op[1]);
            variable.opcode = opcode;
            variable.operands = {op[0], op[2]};
            variables.push_back(op[1]);
            break;
        }
        default:
            break;
        }
        i += count;
    }

    struct Found {
        ResourceKind kind;
        Resource resource;
    };
    std::vector<Found> found;
    for (uint32_t id : variables) {
        const SpvId& variable = ids[id];
        if (!variable.hasBinding) {
            continue;
        }
        uint32_t storage = variable.operands[1];
        const SpvId& pointer = at(variable.operands[0]);
        if (pointer.opcode != spv::OP_TYPE_POINTER) {
            die(label + ": descriptor " + variable.name + " isn't a pointer");
        }
        Resource resource;
        resource.name = variable.name;
        resource.set = variable.set;
        resource.binding = variable.binding;
        resource.count = 1;
        const SpvId* type = &at(pointer.operands[1]);
        while (type->opcode == spv::OP_TYPE_ARRAY || type->opcode == spv::OP_TYPE_RUNTIME_ARRAY) {
            if (type->opcode == spv::OP_TYPE_ARRAY) {
                const SpvId& length = at(type->operands[1]);
                resource.count *= length.operands.empty() ? 1 : length.operands[0];
            } else {
                resource.count = 0;
            }
            type = &at(type->operands[0]);
        }
        if (resource.name.empty()) {
            resource.name = type->name;
        }
        if (resource.name.empty()) {
            die(label + ": descriptor at binding " + std::to_string(resource.binding) + " has no name, and the SDK binds by name");
        }

        ResourceKind kind;
        if (type->opcode == spv::OP_TYPE_IMAGE) {
            uint32_t dim = type->operands[1];
            uint32_t sampled = type->operands[5];
            if (dim == spv::DIM_BUFFER || (sampled != 1 && sampled != 2)) {
                die(label + ": " + resource.name + " uses an unsupported image type");
            }
            kind = sampled == 1 ? TEXTURE_SRV : TEXTURE_UAV;
        } else if (type->opcode == spv::OP_TYPE_SAMPLER) {
            kind = SAMPLER;
        } else if (type->opcode == spv::OP_TYPE_ACCELERATION_STRUCTURE) {
            kind = RT_ACCELERATION_STRUCTURE;
        } else if (type->opcode == spv::OP_TYPE_STRUCT && storage == spv::STORAGE_UNIFORM && type->block) {
            kind = CBV;
        } else if (type->opcode == spv::OP_TYPE_STRUCT &&
            (storage == spv::STORAGE_STORAGE_BUFFER || (storage == spv::STORAGE_UNIFORM && type->bufferBlock))) {
            bool readOnly = variable.nonWritable || (type->memberCount > 0 && type->nonWritableMembers >= type->memberCount);
            kind = readOnly ? BUFFER_SRV : BUFFER_UAV;
        } else {
            die(label + ": " + resource.name + " uses an unsupported descriptor type");
        }
        if (storage != spv::STORAGE_UNIFORM_CONSTANT && storage != spv::STORAGE_UNIFORM && storage != spv::STORAGE_STORAGE_BUFFER) {
            die(label + ": " + resource.name + " has an unexpected storage class");
        }
        found.push_back({kind, resource});
    }
    std::sort(found.begin(), found.end(), [](const Found& a, const Found& b) {
        return a.resource.set != b.resource.set ? a.resource.set < b.resource.set : a.resource.binding < b.resource.binding;
    });
    for (const Found& entry : found) {
        blob.resources[entry.kind].push_back(entry.resource);
    }
}

struct Job {
    uint32_t key;
    bool half;
    fs::path output;
};

uint32_t optionValue(const Option& option, uint32_t key) {
    return (key >> option.shift) & ((1u << option.bits) - 1);
}

std::vector<uint32_t> buildKeys(const std::vector<Option>& options) {
    std::vector<uint32_t> keys = {0};
    for (const Option& option : options) {
        std::vector<uint32_t> next;
        for (uint32_t key : keys) {
            for (uint32_t value : option.values) {
                next.push_back(key | (value << option.shift));
            }
        }
        keys = std::move(next);
    }
    std::sort(keys.begin(), keys.end());
    return keys;
}

void compileAll(const Arguments& args, std::vector<Job>& jobs) {
    std::atomic<size_t> nextJob{0};
    std::atomic<bool> failed{false};
    auto worker = [&]() {
        for (size_t index = nextJob++; index < jobs.size() && !failed; index = nextJob++) {
            const Job& job = jobs[index];
            std::vector<std::string> command = {args.compiler, "--quiet", "--target-env", "vulkan1.2", "-S", "comp", "-Os"};
            command.insert(command.end(), args.compilerArgs.begin(), args.compilerArgs.end());
            command.push_back(job.half ? "-DFFX_HALF=1" : "-DFFX_HALF=0");
            for (const Option& option : args.options) {
                command.push_back("-D" + option.name + "=" + std::to_string(optionValue(option, job.key)));
            }
            command.push_back("-o");
            command.push_back(job.output.u8string());
            command.push_back(args.source);
            if (run(command) != 0) {
                std::fprintf(stderr, "ffx_permutations: glslangValidator failed for %s key %u%s\n", args.name.c_str(), job.key, job.half ? " (FP16)" : "");
                failed = true;
            }
        }
    };
    unsigned threads = std::max(1u, std::min(std::thread::hardware_concurrency(), static_cast<unsigned>(jobs.size())));
    std::vector<std::thread> pool;
    for (unsigned i = 0; i < threads; i++) {
        pool.emplace_back(worker);
    }
    for (std::thread& thread : pool) {
        thread.join();
    }
    if (failed) {
        die("shader compilation failed");
    }
}

void writeIfChanged(const fs::path& path, const std::string& content) {
    {
        std::ifstream existing(path, std::ios::binary);
        if (existing) {
            std::stringstream current;
            current << existing.rdbuf();
            if (current.str() == content) {
                return;
            }
        }
    }
    std::ofstream file(path, std::ios::binary | std::ios::trunc);
    file << content;
    if (!file) {
        die("can't write " + path.u8string());
    }
}

std::string tableHeader(const Arguments& args, const std::string& table, const std::vector<Job>& jobs, size_t first, size_t count) {
    std::ostringstream out;
    out << "// " << table << "_permutations.h, generated by ffx_permutations from " << fs::path(args.source).filename().u8string() << ".\n\n";

    out << "typedef union " << table << "_PermutationKey {\n    struct {\n";
    for (const Option& option : args.options) {
        out << "        uint32_t " << option.name << " : " << option.bits << ";\n";
    }
    out << "    };\n    uint32_t index;\n} " << table << "_PermutationKey;\n\n";

    out << "typedef struct " << table << "_PermutationInfo {\n";
    out << "    const uint32_t       blobSize;\n    const unsigned char* blobData;\n";
    for (int kind = 0; kind < KIND_COUNT; kind++) {
        out << "\n    const uint32_t  " << KIND_COUNT_FIELD[kind] << ";\n";
        out << "    const char**    " << KIND_FIELD[kind] << "Names;\n";
        out << "    const uint32_t* " << KIND_FIELD[kind] << "Bindings;\n";
        out << "    const uint32_t* " << KIND_FIELD[kind] << "Counts;\n";
        out << "    const uint32_t* " << KIND_FIELD[kind] << "Spaces;\n";
    }
    out << "} " << table << "_PermutationInfo;\n\n";

    std::vector<Blob> blobs;
    std::map<std::vector<uint32_t>, size_t> unique;
    std::vector<size_t> keyToBlob(size_t(1) << (args.options.back().shift + args.options.back().bits), 0);
    for (size_t i = first; i < first + count; i++) {
        Blob blob;
        blob.spirv = readWords(jobs[i].output);
        auto inserted = unique.emplace(blob.spirv, blobs.size() + 1);
        if (inserted.second) {
            reflect(blob, jobs[i].output.u8string());
            blobs.push_back(std::move(blob));
        }
        keyToBlob[jobs[i].key] = inserted.first->second;
    }

    for (size_t b = 0; b < blobs.size(); b++) {
        const Blob& blob = blobs[b];
        std::string prefix = "g_" + table + "_" + std::to_string(b + 1);
        for (int kind = 0; kind < KIND_COUNT; kind++) {
            const std::vector<Resource>& resources = blob.resources[kind];
            if (resources.empty()) {
                continue;
            }
            std::string base = prefix + "_" + KIND_SUFFIX[kind];
            out << "static const char* " << base << "ResourceNames[] = {";
            for (const Resource& r : resources) {
                out << " \"" << r.name << "\",";
            }
            out << " };\nstatic const uint32_t " << base << "ResourceBindings[] = {";
            for (const Resource& r : resources) {
                out << " " << r.binding << ",";
            }
            out << " };\nstatic const uint32_t " << base << "ResourceCounts[] = {";
            for (const Resource& r : resources) {
                out << " " << r.count << ",";
            }
            out << " };\nstatic const uint32_t " << base << "ResourceSets[] = {";
            for (const Resource& r : resources) {
                out << " " << r.set << ",";
            }
            out << " };\n";
        }
        size_t bytes = blob.spirv.size() * 4;
        const unsigned char* data = reinterpret_cast<const unsigned char*>(blob.spirv.data());
        out << "static const uint32_t " << prefix << "_size = " << bytes << ";\n";
        out << "static const unsigned char " << prefix << "_data[] = {";
        char hex[8];
        for (size_t i = 0; i < bytes; i++) {
            std::snprintf(hex, sizeof(hex), "0x%02x", data[i]);
            out << (i % 16 == 0 ? "\n" : "") << hex << (i + 1 < bytes ? "," : "");
        }
        out << "\n};\n\n";
    }

    // Unbuilt keys point at entry 0, an empty blob, so their pipelines fail to create.
    out << "static const uint32_t g_" << table << "_IndirectionTable[] = {\n";
    for (size_t index : keyToBlob) {
        out << "    " << index << ",\n";
    }
    out << "};\n\n";

    out << "static const " << table << "_PermutationInfo g_" << table << "_PermutationInfo[] = {\n";
    out << "    { 0, 0, ";
    for (int kind = 0; kind < KIND_COUNT; kind++) {
        out << "0, 0, 0, 0, 0, ";
    }
    out << "},\n";
    for (size_t b = 0; b < blobs.size(); b++) {
        const Blob& blob = blobs[b];
        std::string prefix = "g_" + table + "_" + std::to_string(b + 1);
        out << "    { " << prefix << "_size, " << prefix << "_data, ";
        for (int kind = 0; kind < KIND_COUNT; kind++) {
            size_t n = blob.resources[kind].size();
            if (n == 0) {
                out << "0, 0, 0, 0, 0, ";
                continue;
            }
            std::string base = prefix + "_" + KIND_SUFFIX[kind];
            out << n << ", " << base << "ResourceNames, " << base << "ResourceBindings, " << base << "ResourceCounts, " << base
                << "ResourceSets, ";
        }
        out << "},\n";
    }
    out << "};\n";
    return out.str();
}

std::string aliasHeader(const std::string& table, const std::string& target) {
    std::ostringstream out;
    out << "// " << table << "_permutations.h, generated by ffx_permutations.\n\n";
    out << "#define g_" << table << "_IndirectionTable g_" << target << "_IndirectionTable\n";
    out << "#define g_" << table << "_PermutationInfo g_" << target << "_PermutationInfo\n";
    return out.str();
}

void generate(const Arguments& args) {
    fs::path spirvDir = args.outputDir / (args.name + "_spirv");
    fs::create_directories(spirvDir);

    std::vector<uint32_t> keys = buildKeys(args.options);
    std::vector<Job> jobs;
    for (int half = 0; half <= (args.half ? 1 : 0); half++) {
        for (uint32_t key : keys) {
            jobs.push_back({key, half == 1, spirvDir / (std::to_string(key) + (half ? "_16bit" : "") + ".spv")});
        }
    }
    compileAll(args, jobs);

    const std::string& name = args.name;
    writeIfChanged(args.outputDir / (name + "_permutations.h"), tableHeader(args, name, jobs, 0, keys.size()));
    if (args.half) {
        writeIfChanged(args.outputDir / (name + "_16bit_permutations.h"), tableHeader(args, name + "_16bit", jobs, keys.size(), keys.size()));
    } else {
        // The blob accessor only reads the FP16 table for passes that have one.
        writeIfChanged(args.outputDir / (name + "_16bit_permutations.h"), aliasHeader(name + "_16bit", name));
    }
    // Vulkan reports no shader model 6.6, so the SDK never asks for wave64 permutations.
    writeIfChanged(args.outputDir / (name + "_wave64_permutations.h"), aliasHeader(name + "_wave64", name));
    writeIfChanged(args.outputDir / (name + "_wave64_16bit_permutations.h"), aliasHeader(name + "_wave64_16bit", name + "_16bit"));
}

}

int main(int argc, char** argv) {
    try {
        generate(parseArguments(argc, argv));
    } catch (const std::exception& e) {
        std::fprintf(stderr, "ffx_permutations: %s\n", e.what());
        return 1;
    }
    return 0;
}
