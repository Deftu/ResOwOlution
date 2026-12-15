#pragma once

#include <cmath>
#include <cstddef>
#include <cstdio>
#include <cstring>
#include <cwchar>

#ifndef _WIN32
#include <codecvt>
#include <locale>
#include <string>

#ifndef _countof
#define _countof(array) (sizeof(array) / sizeof((array)[0]))
#endif

inline int wcscpy_s(wchar_t* destination, size_t size, const wchar_t* source) {
    std::wcsncpy(destination, source, size - 1);
    destination[size - 1] = L'\0';
    return 0;
}

template <size_t N>
inline int wcscpy_s(wchar_t (&destination)[N], const wchar_t* source) {
    return wcscpy_s(destination, N, source);
}

inline int strcpy_s(char* destination, size_t size, const char* source) {
    std::strncpy(destination, source, size - 1);
    destination[size - 1] = '\0';
    return 0;
}

#define sprintf_s snprintf
#endif

#include "ffx_resowolution.h"

// The game links no Vulkan loader, so the SDK's loader-export calls go through these pointers.
#define vkGetDeviceProcAddr resowolution_ffx_vkGetDeviceProcAddr
#define vkGetPhysicalDeviceProperties resowolution_ffx_vkGetPhysicalDeviceProperties
#define vkGetPhysicalDeviceProperties2 resowolution_ffx_vkGetPhysicalDeviceProperties2
#define vkGetPhysicalDeviceFeatures resowolution_ffx_vkGetPhysicalDeviceFeatures
#define vkGetPhysicalDeviceFeatures2 resowolution_ffx_vkGetPhysicalDeviceFeatures2
#define vkGetPhysicalDeviceMemoryProperties resowolution_ffx_vkGetPhysicalDeviceMemoryProperties
#define vkEnumerateDeviceExtensionProperties resowolution_ffx_vkEnumerateDeviceExtensionProperties
#define vkCreateBuffer resowolution_ffx_vkCreateBuffer
