#pragma once

#include <memory>
#include <string>

#include "provider.h"

namespace resowolution {

// Preparation passes, upscaler dispatch, copy back.
constexpr int FRAME_TIMING_COUNT = 3;

class FrameResources {
public:
    static std::unique_ptr<FrameResources> create(const ContextDesc& desc, std::string& error);

    virtual ~FrameResources() = default;

    virtual bool prepare(const EvaluateDesc& input, EvaluateDesc& providerInput, std::string& error) = 0;

    virtual void finish(const EvaluateDesc& input, const EvaluateDesc& providerInput) = 0;

    /** Smoothed, in ms. False until the first timestamps are read back. */
    virtual bool timings(float (&outMs)[FRAME_TIMING_COUNT]) const = 0;
};

}
