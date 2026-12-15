#pragma once

#include <cstdint>
#include <memory>
#include <string>

#include "provider.h"

namespace resowolution {

bool fsrBuiltinSelected(const char* backendSetting);

const char* fsrBuiltinVariantError(int32_t variant);

/** FFX_FSR2_ENABLE_* match FFX_FSR3UPSCALER_ENABLE_* bit for bit. */
uint32_t fsrBuiltinContextFlags(int32_t flags);

std::unique_ptr<ProviderContext> fsrBuiltinCreate(const ContextDesc& desc, std::string& error);

}
