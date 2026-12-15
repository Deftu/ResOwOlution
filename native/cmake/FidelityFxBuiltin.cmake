include_guard(GLOBAL)

find_package(Threads REQUIRED)
find_program(RESOWOLUTION_GLSLANG glslangValidator HINTS "$ENV{VULKAN_SDK}/Bin" "$ENV{VULKAN_SDK}/bin" REQUIRED)

set(RESOWOLUTION_FFX_PATCH_DIR "${CMAKE_CURRENT_LIST_DIR}/../patches/fidelityfx")
get_filename_component(RESOWOLUTION_FFX_PATCH_DIR "${RESOWOLUTION_FFX_PATCH_DIR}" ABSOLUTE)

function(resowolution_ffx_apply_patches)
    file(GLOB patches "${RESOWOLUTION_FFX_PATCH_DIR}/*.patch")
    list(SORT patches)
    set(content "")
    foreach(patch IN LISTS patches)
        file(READ "${patch}" text)
        string(APPEND content "${text}")
    endforeach()
    string(SHA1 hash "${content}")
    set(stamp "${RESOWOLUTION_FFX_SOURCE_DIR}/../.resowolution-patched-${hash}")
    if(EXISTS "${stamp}")
        return()
    endif()
    file(GLOB old_stamps "${RESOWOLUTION_FFX_SOURCE_DIR}/../.resowolution-patched-*")
    if(old_stamps)
        file(REMOVE ${old_stamps})
    endif()
    resowolution_git("${RESOWOLUTION_FFX_SOURCE_DIR}" -c core.autocrlf=false checkout --quiet -- .)
    foreach(patch IN LISTS patches)
        get_filename_component(patch_name "${patch}" NAME)
        message(STATUS "Applying ${patch_name}")
        resowolution_git("${RESOWOLUTION_FFX_SOURCE_DIR}" -c core.autocrlf=false apply --whitespace=nowarn "${patch}")
    endforeach()
    file(TOUCH "${stamp}")
endfunction()

resowolution_ffx_apply_patches()

add_executable(resowolution_ffx_permutations tools/ffx_permutations.cpp)
target_link_libraries(resowolution_ffx_permutations PRIVATE Threads::Threads)
if(MSVC)
    target_compile_options(resowolution_ffx_permutations PRIVATE /W4 /permissive- /utf-8)
else()
    target_compile_options(resowolution_ffx_permutations PRIVATE -Wall -Wextra)
endif()

set(RESOWOLUTION_FFX_GENERATED_DIR "${CMAKE_BINARY_DIR}/ffx_permutations")
set(RESOWOLUTION_FFX_GPU_DIR "${RESOWOLUTION_FFX_SOURCE_DIR}/include/FidelityFX/gpu")

# FidelityFX_SC is Windows-only. glslc strips descriptor names, which the SDK binds by; glslangValidator keeps them.
function(resowolution_ffx_shaders OUT_FILES)
    cmake_parse_arguments(PARSE_ARGV 1 ARG "" "EFFECT" "PASSES;HALF_PASSES;OPTIONS;PASS_OPTIONS;DEFINES")
    set(shader_dir "${RESOWOLUTION_FFX_SOURCE_DIR}/src/backends/vk/shaders/${ARG_EFFECT}")
    file(GLOB gpu_headers
        "${RESOWOLUTION_FFX_GPU_DIR}/*.h"
        "${RESOWOLUTION_FFX_GPU_DIR}/${ARG_EFFECT}/*.h"
        "${RESOWOLUTION_FFX_GPU_DIR}/fsr1/*.h"
        "${RESOWOLUTION_FFX_GPU_DIR}/spd/*.h"
    )
    set(compiler_args
        --arg "-I${RESOWOLUTION_FFX_GPU_DIR}"
        --arg "-I${RESOWOLUTION_FFX_GPU_DIR}/${ARG_EFFECT}"
        --arg -DFFX_GPU=1
        --arg -DFFX_GLSL=1
    )
    foreach(define IN LISTS ARG_DEFINES)
        list(APPEND compiler_args --arg "-D${define}")
    endforeach()

    set(headers "")
    foreach(pass IN LISTS ARG_PASSES)
        set(name "ffx_${ARG_EFFECT}_${pass}")
        set(outputs
            "${RESOWOLUTION_FFX_GENERATED_DIR}/${name}_permutations.h"
            "${RESOWOLUTION_FFX_GENERATED_DIR}/${name}_16bit_permutations.h"
            "${RESOWOLUTION_FFX_GENERATED_DIR}/${name}_wave64_permutations.h"
            "${RESOWOLUTION_FFX_GENERATED_DIR}/${name}_wave64_16bit_permutations.h"
        )
        set(options "")
        foreach(option IN LISTS ARG_OPTIONS)
            string(REGEX REPLACE "=.*" "" option_name "${option}")
            foreach(override IN LISTS ARG_PASS_OPTIONS)
                if(override MATCHES "^${pass}:${option_name}=")
                    string(REGEX REPLACE "^${pass}:" "" option "${override}")
                endif()
            endforeach()
            list(APPEND options --option "${option}")
        endforeach()
        set(half "")
        if(pass IN_LIST ARG_HALF_PASSES)
            set(half --half)
        endif()
        # The generator skips unchanged headers, so the stamp marks that the step ran.
        set(stamp "${RESOWOLUTION_FFX_GENERATED_DIR}/${name}.stamp")
        add_custom_command(
            OUTPUT "${stamp}"
            BYPRODUCTS ${outputs}
            COMMAND "${CMAKE_COMMAND}" -E make_directory "${RESOWOLUTION_FFX_GENERATED_DIR}"
            COMMAND resowolution_ffx_permutations
                --compiler "${RESOWOLUTION_GLSLANG}"
                --source "${shader_dir}/${name}.glsl"
                --name "${name}"
                --output-dir "${RESOWOLUTION_FFX_GENERATED_DIR}"
                ${half} ${options} ${compiler_args}
            COMMAND "${CMAKE_COMMAND}" -E touch "${stamp}"
            DEPENDS resowolution_ffx_permutations "${shader_dir}/${name}.glsl" ${gpu_headers}
            COMMENT "Compiling ${name} permutations"
            VERBATIM
        )
        list(APPEND headers "${stamp}" ${outputs})
    endforeach()
    set(${OUT_FILES} ${headers} PARENT_SCOPE)
endfunction()

# Only the permutations our context flags reach. The SDK picks the LUT Lanczos variant on 32- and
# 64-wide subgroups.
resowolution_ffx_shaders(RESOWOLUTION_FSR3_PERMUTATION_FILES
    EFFECT fsr3upscaler
    PASSES
        accumulate_pass
        autogen_reactive_pass
        debug_view_pass
        luma_instability_pass
        luma_pyramid_pass
        prepare_inputs_pass
        prepare_reactivity_pass
        rcas_pass
        shading_change_pass
        shading_change_pyramid_pass
    HALF_PASSES
        accumulate_pass
        autogen_reactive_pass
        prepare_reactivity_pass
        shading_change_pass
    OPTIONS
        FFX_FSR3UPSCALER_OPTION_REPROJECT_USE_LANCZOS_TYPE=0,1
        FFX_FSR3UPSCALER_OPTION_HDR_COLOR_INPUT=0,1
        FFX_FSR3UPSCALER_OPTION_LOW_RESOLUTION_MOTION_VECTORS=1
        FFX_FSR3UPSCALER_OPTION_JITTERED_MOTION_VECTORS=0
        FFX_FSR3UPSCALER_OPTION_INVERTED_DEPTH=0,1
        FFX_FSR3UPSCALER_OPTION_APPLY_SHARPENING=0
    PASS_OPTIONS
        accumulate_pass:FFX_FSR3UPSCALER_OPTION_APPLY_SHARPENING=0,1
    DEFINES
        FFX_FSR3UPSCALER_OPTION_UPSAMPLE_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR3UPSCALER_OPTION_ACCUMULATE_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR3UPSCALER_OPTION_REPROJECT_SAMPLERS_USE_DATA_HALF=1
        FFX_FSR3UPSCALER_OPTION_POSTPROCESSLOCKSTATUS_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR3UPSCALER_OPTION_UPSAMPLE_USE_LANCZOS_TYPE=2
)

resowolution_ffx_shaders(RESOWOLUTION_FSR2_PERMUTATION_FILES
    EFFECT fsr2
    PASSES
        accumulate_pass
        autogen_reactive_pass
        compute_luminance_pyramid_pass
        depth_clip_pass
        lock_pass
        rcas_pass
        reconstruct_previous_depth_pass
        tcr_autogen_pass
    OPTIONS
        FFX_FSR2_OPTION_REPROJECT_USE_LANCZOS_TYPE=0,1
        FFX_FSR2_OPTION_HDR_COLOR_INPUT=0,1
        FFX_FSR2_OPTION_LOW_RESOLUTION_MOTION_VECTORS=1
        FFX_FSR2_OPTION_JITTERED_MOTION_VECTORS=0
        FFX_FSR2_OPTION_INVERTED_DEPTH=0,1
        FFX_FSR2_OPTION_APPLY_SHARPENING=0
    PASS_OPTIONS
        accumulate_pass:FFX_FSR2_OPTION_APPLY_SHARPENING=0,1
    DEFINES
        FFX_FSR2_OPTION_UPSAMPLE_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR2_OPTION_ACCUMULATE_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR2_OPTION_REPROJECT_SAMPLERS_USE_DATA_HALF=1
        FFX_FSR2_OPTION_POSTPROCESSLOCKSTATUS_SAMPLERS_USE_DATA_HALF=0
        FFX_FSR2_OPTION_UPSAMPLE_USE_LANCZOS_TYPE=2
)

set(ffx_src "${RESOWOLUTION_FFX_SOURCE_DIR}/src")
add_library(resowolution_ffx STATIC
    "${ffx_src}/shared/ffx_assert.cpp"
    "${ffx_src}/shared/ffx_breadcrumbs_list.cpp"
    "${ffx_src}/shared/ffx_message.cpp"
    "${ffx_src}/shared/ffx_object_management.cpp"
    "${ffx_src}/components/fsr2/ffx_fsr2.cpp"
    "${ffx_src}/components/fsr3upscaler/ffx_fsr3upscaler.cpp"
    "${ffx_src}/backends/shared/ffx_shader_blobs.cpp"
    "${ffx_src}/backends/shared/blob_accessors/ffx_fsr2_shaderblobs.cpp"
    "${ffx_src}/backends/shared/blob_accessors/ffx_fsr3upscaler_shaderblobs.cpp"
    "${ffx_src}/backends/vk/ffx_vk.cpp"
    "${RESOWOLUTION_FFX_PATCH_DIR}/ffx_resowolution.cpp"
    ${RESOWOLUTION_FSR2_PERMUTATION_FILES}
    ${RESOWOLUTION_FSR3_PERMUTATION_FILES}
)
target_include_directories(resowolution_ffx SYSTEM
    PUBLIC
        "${RESOWOLUTION_FFX_SOURCE_DIR}/include"
        "${RESOWOLUTION_FFX_PATCH_DIR}"
        "${RESOWOLUTION_VULKAN_INCLUDE_DIR}"
    PRIVATE
        "${ffx_src}/shared"
        "${ffx_src}/components"
        "${ffx_src}/backends/shared"
        "${RESOWOLUTION_FFX_GENERATED_DIR}"
)
target_compile_definitions(resowolution_ffx
    PUBLIC VK_NO_PROTOTYPES
    PRIVATE FFX_FSR2 FFX_FSR3UPSCALER
)
if(MSVC)
    target_compile_definitions(resowolution_ffx PRIVATE _CRT_SECURE_NO_WARNINGS _SILENCE_CXX17_CODECVT_HEADER_DEPRECATION_WARNING)
    target_compile_options(resowolution_ffx PRIVATE /W0 /utf-8 "/FI${RESOWOLUTION_FFX_PATCH_DIR}/ffx_compat.h")
else()
    target_compile_options(resowolution_ffx PRIVATE -w -include "${RESOWOLUTION_FFX_PATCH_DIR}/ffx_compat.h")
endif()
