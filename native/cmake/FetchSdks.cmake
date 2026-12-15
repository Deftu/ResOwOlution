include_guard(GLOBAL)

find_package(Git REQUIRED)

set(RESOWOLUTION_SDK_DIR "${CMAKE_CURRENT_LIST_DIR}/../build/sdk" CACHE PATH "Where third-party SDKs are downloaded")
get_filename_component(RESOWOLUTION_SDK_DIR "${RESOWOLUTION_SDK_DIR}" ABSOLUTE)

set(RESOWOLUTION_FFX_REPO "https://github.com/GPUOpen-LibrariesAndSDKs/FidelityFX-SDK.git")
set(RESOWOLUTION_FFX_TAG "v2.4.0")
set(RESOWOLUTION_FFX_COMMIT "7539ae8b6568ad29ed78a753404351daf3b5cca7")

set(RESOWOLUTION_FFX_SOURCE_TAG "v1.1.4")
set(RESOWOLUTION_FFX_SOURCE_COMMIT "c6efa6bf7f2027b3ec94f28578bb5965eabb9e55")

set(RESOWOLUTION_XESS_URL "https://github.com/intel/xess/releases/download/v3.0.2/XeSS_SDK_3.0.2.zip")
set(RESOWOLUTION_XESS_SHA256 "88b8a373f30e33f3558a77a93e634f11b8132fc3047ea1a8edeead32b8471990")

set(RESOWOLUTION_VULKAN_HEADERS_REPO "https://github.com/KhronosGroup/Vulkan-Headers.git")
set(RESOWOLUTION_VULKAN_HEADERS_TAG "vulkan-sdk-1.4.357.0")
set(RESOWOLUTION_VULKAN_HEADERS_COMMIT "e3b1eec08173d6b825cd3ac88c885a63b621504a")

function(resowolution_git OUT_DIR)
    execute_process(
        COMMAND "${GIT_EXECUTABLE}" ${ARGN}
        WORKING_DIRECTORY "${OUT_DIR}"
        RESULT_VARIABLE result
        OUTPUT_VARIABLE output
        ERROR_VARIABLE error
        OUTPUT_STRIP_TRAILING_WHITESPACE
    )
    if(NOT result EQUAL 0)
        message(FATAL_ERROR "git ${ARGN} failed in ${OUT_DIR}:\n${error}")
    endif()
    set(RESOWOLUTION_GIT_OUTPUT "${output}" PARENT_SCOPE)
endfunction()

function(resowolution_fetch_sparse NAME REPO TAG COMMIT)
    set(dir "${RESOWOLUTION_SDK_DIR}/${NAME}")
    # The stamp includes the patterns, so a new path forces a refetch.
    string(SHA1 patterns_hash "${ARGN}")
    string(SUBSTRING "${patterns_hash}" 0 12 patterns_hash)
    set(stamp "${dir}/.resowolution-${COMMIT}-${patterns_hash}")
    if(EXISTS "${stamp}")
        return()
    endif()
    message(STATUS "Fetching ${NAME} ${TAG} (${COMMIT})")
    file(REMOVE_RECURSE "${dir}")
    file(MAKE_DIRECTORY "${dir}")
    resowolution_git("${dir}" init --quiet)
    resowolution_git("${dir}" remote add origin "${REPO}")
    resowolution_git("${dir}" sparse-checkout set --no-cone ${ARGN})
    resowolution_git("${dir}" fetch --quiet --depth 1 --filter=blob:none origin "refs/tags/${TAG}")
    resowolution_git("${dir}" rev-parse "FETCH_HEAD^{commit}")
    if(NOT RESOWOLUTION_GIT_OUTPUT STREQUAL COMMIT)
        message(FATAL_ERROR "${NAME} tag ${TAG} resolved to ${RESOWOLUTION_GIT_OUTPUT}, expected ${COMMIT}")
    endif()
    resowolution_git("${dir}" -c advice.detachedHead=false checkout --quiet "${COMMIT}")
    file(TOUCH "${stamp}")
endfunction()

function(resowolution_fetch_archive NAME URL SHA256)
    set(dir "${RESOWOLUTION_SDK_DIR}/${NAME}")
    set(stamp "${dir}/.resowolution-${SHA256}")
    if(EXISTS "${stamp}")
        return()
    endif()
    message(STATUS "Fetching ${NAME} from ${URL}")
    get_filename_component(archive_name "${URL}" NAME)
    set(archive "${RESOWOLUTION_SDK_DIR}/downloads/${archive_name}")
    file(DOWNLOAD "${URL}" "${archive}" EXPECTED_HASH "SHA256=${SHA256}" TLS_VERIFY ON STATUS status)
    list(GET status 0 code)
    if(NOT code EQUAL 0)
        message(FATAL_ERROR "Download of ${URL} failed: ${status}")
    endif()
    file(REMOVE_RECURSE "${dir}")
    file(ARCHIVE_EXTRACT INPUT "${archive}" DESTINATION "${dir}" PATTERNS ${ARGN})
    file(TOUCH "${stamp}")
endfunction()

resowolution_fetch_sparse(fidelityfx "${RESOWOLUTION_FFX_REPO}" "${RESOWOLUTION_FFX_TAG}" "${RESOWOLUTION_FFX_COMMIT}"
    "/Kits/FidelityFX/api/include/"
    "/Kits/FidelityFX/upscalers/include/"
    "/Kits/FidelityFX/signedbin/amd_fidelityfx_loader_vk.dll"
    "/Kits/FidelityFX/signedbin/amd_fidelityfx_upscaler_vk.dll"
    "/Kits/FidelityFX/docs/license.md"
)
set(RESOWOLUTION_FFX_DIR "${RESOWOLUTION_SDK_DIR}/fidelityfx/Kits/FidelityFX")
set(RESOWOLUTION_FFX_INCLUDE_DIRS "${RESOWOLUTION_FFX_DIR}/api/include" "${RESOWOLUTION_FFX_DIR}/upscalers/include")
set(RESOWOLUTION_FFX_RUNTIME_WINDOWS
    "${RESOWOLUTION_FFX_DIR}/signedbin/amd_fidelityfx_loader_vk.dll"
    "${RESOWOLUTION_FFX_DIR}/signedbin/amd_fidelityfx_upscaler_vk.dll"
)

resowolution_fetch_sparse(fidelityfx-source "${RESOWOLUTION_FFX_REPO}" "${RESOWOLUTION_FFX_SOURCE_TAG}" "${RESOWOLUTION_FFX_SOURCE_COMMIT}"
    "/sdk/LICENSE.txt"
    "/sdk/include/FidelityFX/host/"
    "/sdk/include/FidelityFX/gpu/*.h"
    "/sdk/include/FidelityFX/gpu/fsr1/"
    "/sdk/include/FidelityFX/gpu/spd/"
    "/sdk/include/FidelityFX/gpu/fsr2/"
    "/sdk/include/FidelityFX/gpu/fsr3upscaler/"
    "/sdk/src/shared/"
    "/sdk/src/components/fsr2/"
    "/sdk/src/components/fsr3upscaler/"
    "/sdk/src/backends/shared/ffx_shader_blobs.*"
    "/sdk/src/backends/shared/blob_accessors/ffx_fsr2_shaderblobs.*"
    "/sdk/src/backends/shared/blob_accessors/ffx_fsr3upscaler_shaderblobs.*"
    "/sdk/src/backends/vk/ffx_vk.cpp"
    "/sdk/src/backends/vk/shaders/fsr2/"
    "/sdk/src/backends/vk/shaders/fsr3upscaler/"
)
set(RESOWOLUTION_FFX_SOURCE_DIR "${RESOWOLUTION_SDK_DIR}/fidelityfx-source/sdk")

resowolution_fetch_archive(xess "${RESOWOLUTION_XESS_URL}" "${RESOWOLUTION_XESS_SHA256}"
    "inc/*"
    "lib/libxess.lib"
    "bin/libxess.dll"
    "LICENSE.txt"
    "third-party-programs.txt"
)
set(RESOWOLUTION_XESS_DIR "${RESOWOLUTION_SDK_DIR}/xess")
set(RESOWOLUTION_XESS_INCLUDE_DIRS "${RESOWOLUTION_XESS_DIR}/inc")
set(RESOWOLUTION_XESS_LIB_WINDOWS "${RESOWOLUTION_XESS_DIR}/lib/libxess.lib")
set(RESOWOLUTION_XESS_RUNTIME_WINDOWS "${RESOWOLUTION_XESS_DIR}/bin/libxess.dll")

if(DEFINED ENV{VULKAN_SDK} AND EXISTS "$ENV{VULKAN_SDK}/Include/vulkan/vulkan.h")
    set(RESOWOLUTION_VULKAN_INCLUDE_DIR "$ENV{VULKAN_SDK}/Include")
elseif(DEFINED ENV{VULKAN_SDK} AND EXISTS "$ENV{VULKAN_SDK}/include/vulkan/vulkan.h")
    set(RESOWOLUTION_VULKAN_INCLUDE_DIR "$ENV{VULKAN_SDK}/include")
else()
    resowolution_fetch_sparse(vulkan-headers "${RESOWOLUTION_VULKAN_HEADERS_REPO}" "${RESOWOLUTION_VULKAN_HEADERS_TAG}" "${RESOWOLUTION_VULKAN_HEADERS_COMMIT}"
        "/include/"
    )
    set(RESOWOLUTION_VULKAN_INCLUDE_DIR "${RESOWOLUTION_SDK_DIR}/vulkan-headers/include")
endif()
