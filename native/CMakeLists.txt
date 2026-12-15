cmake_minimum_required(VERSION 3.24)

project(resowolution_native LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_CXX_VISIBILITY_PRESET hidden)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>")

option(RESOWOLUTION_STAGE_SDK_RUNTIMES "Copy the SDK runtime libraries next to the native library" OFF)

if(NOT CMAKE_SIZEOF_VOID_P EQUAL 8)
    message(FATAL_ERROR "resowolution_native only supports 64-bit targets")
endif()

if(WIN32)
    set(RESOWOLUTION_OS windows)
elseif(CMAKE_SYSTEM_NAME STREQUAL "Linux")
    set(RESOWOLUTION_OS linux)
else()
    message(FATAL_ERROR "Unsupported platform ${CMAKE_SYSTEM_NAME}")
endif()

if(CMAKE_SYSTEM_PROCESSOR MATCHES "^(AMD64|amd64|x86_64|x64)$" OR CMAKE_GENERATOR_PLATFORM STREQUAL "x64")
    set(RESOWOLUTION_ARCH x64)
else()
    message(FATAL_ERROR "Unsupported architecture ${CMAKE_SYSTEM_PROCESSOR}")
endif()
set(RESOWOLUTION_PLATFORM "${RESOWOLUTION_OS}-${RESOWOLUTION_ARCH}")

if(NOT DEFINED ENV{JAVA_HOME} OR NOT EXISTS "$ENV{JAVA_HOME}/include/jni.h")
    message(FATAL_ERROR "JAVA_HOME must point to a JDK that has include/jni.h")
endif()
file(TO_CMAKE_PATH "$ENV{JAVA_HOME}" RESOWOLUTION_JAVA_HOME)
if(WIN32)
    set(RESOWOLUTION_JNI_INCLUDE_DIRS "${RESOWOLUTION_JAVA_HOME}/include" "${RESOWOLUTION_JAVA_HOME}/include/win32")
else()
    set(RESOWOLUTION_JNI_INCLUDE_DIRS "${RESOWOLUTION_JAVA_HOME}/include" "${RESOWOLUTION_JAVA_HOME}/include/linux")
endif()

include(cmake/FetchSdks.cmake)
include(cmake/Shaders.cmake)
include(cmake/FidelityFxBuiltin.cmake)

resowolution_compile_shader(RESOWOLUTION_MOTION_SHADER shaders/motion_vectors.comp)
resowolution_compile_shader(RESOWOLUTION_REACTIVE_SHADER shaders/reactive_mask.comp)
add_custom_target(resowolution_shaders DEPENDS "${RESOWOLUTION_MOTION_SHADER}" "${RESOWOLUTION_REACTIVE_SHADER}")

add_library(resowolution_native SHARED
    src/bridge.cpp
    src/device_patch.cpp
    src/frame.cpp
    src/motion.cpp
    src/provider_fsr.cpp
    src/provider_fsr_builtin.cpp
    src/provider_dlss.cpp
    src/provider_xess.cpp
    src/plugin_desc.cpp
)

target_include_directories(resowolution_native PRIVATE
    include
    src
    ${RESOWOLUTION_JNI_INCLUDE_DIRS}
    ${RESOWOLUTION_VULKAN_INCLUDE_DIR}
    ${RESOWOLUTION_FFX_INCLUDE_DIRS}
    ${RESOWOLUTION_SHADER_INCLUDE_DIR}
)

target_compile_definitions(resowolution_native PRIVATE VK_NO_PROTOTYPES)
target_link_libraries(resowolution_native PRIVATE resowolution_ffx)
add_dependencies(resowolution_native resowolution_shaders)

if(WIN32)
    target_compile_definitions(resowolution_native PRIVATE
        WIN32_LEAN_AND_MEAN
        NOMINMAX
        _WINDOWS
        RESOWOLUTION_HAS_XESS=1
        XESS_SHARED_LIB
    )
    target_compile_options(resowolution_native PRIVATE /W4 /permissive- /utf-8)
    target_include_directories(resowolution_native PRIVATE ${RESOWOLUTION_XESS_INCLUDE_DIRS})
    target_link_libraries(resowolution_native PRIVATE
        "${RESOWOLUTION_XESS_LIB_WINDOWS}"
        delayimp
    )
    target_link_options(resowolution_native PRIVATE /DELAYLOAD:libxess.dll /IGNORE:4199)
    set(RESOWOLUTION_SDK_RUNTIMES
        ${RESOWOLUTION_FFX_RUNTIME_WINDOWS}
        "${RESOWOLUTION_XESS_RUNTIME_WINDOWS}"
    )
else()
    target_compile_definitions(resowolution_native PRIVATE RESOWOLUTION_HAS_XESS=0)
    target_compile_options(resowolution_native PRIVATE -Wall -Wextra)
    target_link_libraries(resowolution_native PRIVATE dl)
    # The game's JVM may run on a distro with an older libstdc++ than the build host.
    target_link_options(resowolution_native PRIVATE -static-libstdc++ -static-libgcc "LINKER:--exclude-libs,ALL")
    set(RESOWOLUTION_SDK_RUNTIMES "")
endif()

set(RESOWOLUTION_STAGE_DIR "${CMAKE_BINARY_DIR}/natives/${RESOWOLUTION_PLATFORM}")

set(RESOWOLUTION_INDEX_CONTENT "")
if(RESOWOLUTION_STAGE_SDK_RUNTIMES)
    foreach(runtime IN LISTS RESOWOLUTION_SDK_RUNTIMES)
        get_filename_component(runtime_name "${runtime}" NAME)
        string(APPEND RESOWOLUTION_INDEX_CONTENT "${runtime_name}\n")
    endforeach()
endif()
file(MAKE_DIRECTORY "${RESOWOLUTION_STAGE_DIR}")
file(WRITE "${RESOWOLUTION_STAGE_DIR}/index.txt" "${RESOWOLUTION_INDEX_CONTENT}")

add_custom_command(TARGET resowolution_native POST_BUILD
    COMMAND "${CMAKE_COMMAND}" -E make_directory "${RESOWOLUTION_STAGE_DIR}"
    COMMAND "${CMAKE_COMMAND}" -E copy_if_different "$<TARGET_FILE:resowolution_native>" "${RESOWOLUTION_STAGE_DIR}/"
    VERBATIM
)
if(RESOWOLUTION_STAGE_SDK_RUNTIMES)
    add_custom_command(TARGET resowolution_native POST_BUILD
        COMMAND "${CMAKE_COMMAND}" -E copy_if_different ${RESOWOLUTION_SDK_RUNTIMES} "${RESOWOLUTION_STAGE_DIR}/"
        VERBATIM
    )
endif()

