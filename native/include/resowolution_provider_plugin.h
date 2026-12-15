// SPDX-License-Identifier: MIT
//
// Copyright (c) 2026 Deftu
//
// Permission is hereby granted, free of charge, to any person obtaining a copy
// of this software and associated documentation files (the "Software"), to deal
// in the Software without restriction, including without limitation the rights
// to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
// copies of the Software, and to permit persons to whom the Software is
// furnished to do so, subject to the following conditions:
//
// The above copyright notice and this permission notice shall be included in
// all copies or substantial portions of the Software.
//
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
// IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
// FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
// AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
// LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
// OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
// THE SOFTWARE.

#ifndef RESOWOLUTION_PROVIDER_PLUGIN_H
#define RESOWOLUTION_PROVIDER_PLUGIN_H

#include <stddef.h>
#include <stdint.h>

#include <vulkan/vulkan.h>

#define RWN_PLUGIN_ABI_VERSION 3

#define RWN_PLUGIN_FLAG_HDR 1
#define RWN_PLUGIN_FLAG_DEPTH_INVERTED 2
#define RWN_PLUGIN_FLAG_AUTO_EXPOSURE 4

#define RWN_PLUGIN_IMAGE_COLOR 0
#define RWN_PLUGIN_IMAGE_DEPTH 1
#define RWN_PLUGIN_IMAGE_OUTPUT 2
#define RWN_PLUGIN_IMAGE_MOTION 3
#define RWN_PLUGIN_IMAGE_COUNT 4

#define RWN_PLUGIN_PARAM_JITTER_X 0
#define RWN_PLUGIN_PARAM_JITTER_Y 1
#define RWN_PLUGIN_PARAM_FRAME_TIME_MS 2
#define RWN_PLUGIN_PARAM_SHARPNESS 3
#define RWN_PLUGIN_PARAM_NEAR 4
#define RWN_PLUGIN_PARAM_FAR 5
#define RWN_PLUGIN_PARAM_FOV_Y 6
#define RWN_PLUGIN_PARAM_VIEW_PROJ 7
#define RWN_PLUGIN_PARAM_PREV_VIEW_PROJ 23
#define RWN_PLUGIN_PARAM_COUNT 39

#define RWN_PLUGIN_RESULT_OK 0
#define RWN_PLUGIN_RESULT_INVALID_CONTEXT 1
#define RWN_PLUGIN_RESULT_INVALID_ARGUMENT 2
#define RWN_PLUGIN_RESULT_NOT_IMPLEMENTED 3
#define RWN_PLUGIN_RESULT_PROVIDER_ERROR 4

#if defined(_WIN32)
#if defined(RWN_PLUGIN_BUILD)
#define RWN_PLUGIN_API __declspec(dllexport)
#else
#define RWN_PLUGIN_API __declspec(dllimport)
#endif
#else
#define RWN_PLUGIN_API __attribute__((visibility("default")))
#endif

#ifdef __cplusplus
extern "C" {
#endif

typedef struct RwnPluginEnvironment {
    const char* runtimeDirectory;
    const char* dataDirectory;
    const char* engineVersion;
} RwnPluginEnvironment;

typedef struct RwnPluginVulkan {
    VkInstance instance;
    VkPhysicalDevice physicalDevice;
    VkDevice device;
    PFN_vkGetInstanceProcAddr getInstanceProcAddr;
    PFN_vkGetDeviceProcAddr getDeviceProcAddr;
} RwnPluginVulkan;

typedef struct RwnPluginExtensionList {
    uint32_t count;
    const char* const* names;
} RwnPluginExtensionList;

typedef struct RwnPluginDeviceRequirements {
    RwnPluginExtensionList extensions;
    void* featureChain;
} RwnPluginDeviceRequirements;

typedef struct RwnPluginContextDesc {
    RwnPluginVulkan vulkan;
    uint32_t maxRenderWidth;
    uint32_t maxRenderHeight;
    uint32_t displayWidth;
    uint32_t displayHeight;
    int32_t flags;
    /* 0 lets the vendor runtime choose. */
    int32_t variant;
} RwnPluginContextDesc;

typedef struct RwnPluginImage {
    VkImage image;
    VkImageView view;
    VkFormat format;
    uint32_t width;
    uint32_t height;
    VkImageLayout layout;
} RwnPluginImage;

typedef struct RwnPluginEvaluateDesc {
    VkCommandBuffer commandBuffer;
    RwnPluginImage images[RWN_PLUGIN_IMAGE_COUNT];
    RwnPluginImage reactiveMask;
    float params[RWN_PLUGIN_PARAM_COUNT];
    int32_t reset;
} RwnPluginEvaluateDesc;

typedef struct RwnPluginContext RwnPluginContext;

typedef uint32_t (*PFN_rwn_plugin_abi_version)(void);
typedef int32_t (*PFN_rwn_plugin_is_supported)(const RwnPluginEnvironment* environment, const RwnPluginVulkan* vulkan, char* error, size_t errorSize);
typedef int32_t (*PFN_rwn_plugin_instance_extensions)(const RwnPluginEnvironment* environment, RwnPluginExtensionList* out, char* error, size_t errorSize);
typedef int32_t (*PFN_rwn_plugin_device_requirements)(const RwnPluginEnvironment* environment, const RwnPluginVulkan* vulkan, RwnPluginDeviceRequirements* out, char* error, size_t errorSize);
typedef RwnPluginContext* (*PFN_rwn_plugin_create_context)(const RwnPluginEnvironment* environment, const RwnPluginContextDesc* desc, char* error, size_t errorSize);
typedef int32_t (*PFN_rwn_plugin_evaluate)(RwnPluginContext* context, const RwnPluginEvaluateDesc* desc, char* error, size_t errorSize);
typedef void (*PFN_rwn_plugin_destroy_context)(RwnPluginContext* context);

RWN_PLUGIN_API uint32_t rwn_plugin_abi_version(void);
RWN_PLUGIN_API int32_t rwn_plugin_is_supported(const RwnPluginEnvironment* environment, const RwnPluginVulkan* vulkan, char* error, size_t errorSize);
RWN_PLUGIN_API int32_t rwn_plugin_instance_extensions(const RwnPluginEnvironment* environment, RwnPluginExtensionList* out, char* error, size_t errorSize);
RWN_PLUGIN_API int32_t rwn_plugin_device_requirements(const RwnPluginEnvironment* environment, const RwnPluginVulkan* vulkan, RwnPluginDeviceRequirements* out, char* error, size_t errorSize);
RWN_PLUGIN_API RwnPluginContext* rwn_plugin_create_context(const RwnPluginEnvironment* environment, const RwnPluginContextDesc* desc, char* error, size_t errorSize);
RWN_PLUGIN_API int32_t rwn_plugin_evaluate(RwnPluginContext* context, const RwnPluginEvaluateDesc* desc, char* error, size_t errorSize);
RWN_PLUGIN_API void rwn_plugin_destroy_context(RwnPluginContext* context);

#ifdef __cplusplus
}
#endif

#endif
