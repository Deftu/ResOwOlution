#pragma once

#include <cstdint>

#include <vulkan/vulkan.h>

namespace resowolution::detail {

struct MotionTransform {
    float reproject[16];
    float reprojectSky[16];
};

MotionTransform motionTransform(const float* params, uint32_t renderWidth, uint32_t renderHeight, bool reset);

constexpr int objectMotionNone = 0;
constexpr int objectMotionFloat = 1;
constexpr int objectMotionPacked = 2;
constexpr int objectMotionModeCount = 3;

int objectMotionMode(VkFormat format);

}
