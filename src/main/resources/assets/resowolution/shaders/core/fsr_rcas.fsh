#version 330
//
// Copyright (c) 2021 Advanced Micro Devices, Inc. All rights reserved.
// Permission is hereby granted, free of charge, to any person obtaining a copy
// of this software and associated documentation files(the "Software"), to deal
// in the Software without restriction, including without limitation the rights
// to use, copy, modify, merge, publish, distribute, sublicense, and / or sell
// copies of the Software, and to permit persons to whom the Software is
// furnished to do so, subject to the following conditions :
// The above copyright notice and this permission notice shall be included in
// all copies or substantial portions of the Software.
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
// IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
// FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.IN NO EVENT SHALL THE
// AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
// LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
// OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
// THE SOFTWARE.
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
#ifdef UPSCALE_UNIFORM_BLOCK
layout(std140) uniform UpscaleInfo {
    vec2 OutSize;
    float Sharpness;
};
#else
uniform vec2 OutSize;
uniform float Sharpness;
#endif

#define SHARPNESS Sharpness

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

#if __VERSION__ >= 330
float fsrPrxMedRcp(float a) {
    float b = uintBitsToFloat(0x7ef19fffu - floatBitsToUint(a));
    return b * (-b * a + 2.0);
}
#else
float fsrPrxMedRcp(float a) {
    return 1.0 / max(a, 1.0e-30);
}
#endif

#define FSR_RCAS_LIMIT (0.25 - (1.0 / 16.0))

#define FsrPos ivec2

FsrPos fsrInputMax;

vec3 fsrRcasLoad(FsrPos p) {
    return texelFetch(InSampler, clamp(p, FsrPos(0), fsrInputMax), 0).rgb;
}

vec3 fsrRcas(FsrPos sp) {
    float con = exp2(-(2.0 * (1.0 - SHARPNESS)));

    vec3 b = fsrRcasLoad(sp + FsrPos(0, -1));
    vec3 d = fsrRcasLoad(sp + FsrPos(-1, 0));
    vec3 e = fsrRcasLoad(sp);
    vec3 f = fsrRcasLoad(sp + FsrPos(1, 0));
    vec3 h = fsrRcasLoad(sp + FsrPos(0, 1));

    float bL = b.b * 0.5 + (b.r * 0.5 + b.g);
    float dL = d.b * 0.5 + (d.r * 0.5 + d.g);
    float eL = e.b * 0.5 + (e.r * 0.5 + e.g);
    float fL = f.b * 0.5 + (f.r * 0.5 + f.g);
    float hL = h.b * 0.5 + (h.r * 0.5 + h.g);

    float nz = 0.25 * bL + 0.25 * dL + 0.25 * fL + 0.25 * hL - eL;
    nz = clamp(abs(nz) * fsrPrxMedRcp(max(max(max(bL, max(dL, eL)), fL), hL) - min(min(min(bL, min(dL, eL)), fL), hL)), 0.0, 1.0);
    nz = -0.5 * nz + 1.0;

    vec3 mn4 = min(min(b, min(d, f)), h);
    vec3 mx4 = max(max(b, max(d, f)), h);
    vec2 peakC = vec2(1.0, -1.0 * 4.0);
    vec3 hitMin = min(mn4, e) * (1.0 / (4.0 * mx4));
    vec3 hitMax = (peakC.x - max(mx4, e)) * (1.0 / (4.0 * mn4 + peakC.y));
    vec3 lobeRGB = max(-hitMin, hitMax);
    float lobe = max(-FSR_RCAS_LIMIT, min(max(lobeRGB.r, max(lobeRGB.g, lobeRGB.b)), 0.0)) * con;
#ifdef FSR_RCAS_DENOISE
    lobe *= nz;
#endif

    float rcpL = fsrPrxMedRcp(4.0 * lobe + 1.0);
    return (lobe * b + lobe * d + lobe * h + lobe * f + e) * rcpL;
}

void main() {
    fsrInputMax = textureSize(InSampler, 0) - 1;
    FsrPos sp = FsrPos(floor(texCoord * vec2(textureSize(InSampler, 0))));
    fragColor = vec4(fsrRcas(sp), 1.0);
}
