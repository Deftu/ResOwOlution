include_guard(GLOBAL)

find_program(RESOWOLUTION_GLSLC glslc HINTS "$ENV{VULKAN_SDK}/Bin" "$ENV{VULKAN_SDK}/bin" REQUIRED)

set(RESOWOLUTION_SHADER_INCLUDE_DIR "${CMAKE_BINARY_DIR}/shaders")

function(resowolution_compile_shader OUT_VAR SOURCE)
    get_filename_component(name "${SOURCE}" NAME)
    set(output "${RESOWOLUTION_SHADER_INCLUDE_DIR}/${name}.inc")
    add_custom_command(
        OUTPUT "${output}"
        COMMAND "${CMAKE_COMMAND}" -E make_directory "${RESOWOLUTION_SHADER_INCLUDE_DIR}"
        COMMAND "${RESOWOLUTION_GLSLC}" --target-env=vulkan1.2 -O -mfmt=num -o "${output}" "${CMAKE_CURRENT_SOURCE_DIR}/${SOURCE}"
        DEPENDS "${CMAKE_CURRENT_SOURCE_DIR}/${SOURCE}"
        COMMENT "Compiling ${name} to SPIR-V"
        VERBATIM
    )
    set(${OUT_VAR} "${output}" PARENT_SCOPE)
endfunction()
