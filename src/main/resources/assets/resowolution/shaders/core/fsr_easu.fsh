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

#define OUT_WIDTH OutSize.x
#define OUT_HEIGHT OutSize.y

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

#if __VERSION__ >= 330
float fsrPrxLoRcp(float a) {
    return uintBitsToFloat(0x7ef07ebbu - floatBitsToUint(a));
}

float fsrPrxLoRsq(float a) {
    return uintBitsToFloat(0x5f347d74u - (floatBitsToUint(a) >> 1u));
}
#else
float fsrPrxLoRcp(float a) {
    return 1.0 / max(a, 1.0e-30);
}

float fsrPrxLoRsq(float a) {
    return inversesqrt(max(a, 1.0e-30));
}
#endif

ivec2 fsrInputMax;

vec3 fsrEasuLoad(ivec2 p) {
    return texelFetch(InSampler, clamp(p, ivec2(0), fsrInputMax), 0).rgb;
}

float fsrLuma(vec3 c) {
    return c.b * 0.5 + (c.r * 0.5 + c.g);
}

void fsrEasuTap(inout vec3 aC, inout float aW, vec2 off, vec2 dir, vec2 len, float lob, float clp, vec3 c) {
    vec2 v;
    v.x = (off.x * (dir.x)) + (off.y * dir.y);
    v.y = (off.x * (-dir.y)) + (off.y * dir.x);
    v *= len;
    float d2 = v.x * v.x + v.y * v.y;
    d2 = min(d2, clp);
    float wB = (2.0 / 5.0) * d2 + (-1.0);
    float wA = lob * d2 + (-1.0);
    wB *= wB;
    wA *= wA;
    wB = (25.0 / 16.0) * wB + (-(25.0 / 16.0 - 1.0));
    float w = wB * wA;
    aC += c * w;
    aW += w;
}

void fsrEasuSet(inout vec2 dir, inout float len, float w, float lA, float lB, float lC, float lD, float lE) {
    float dc = lD - lC;
    float cb = lC - lB;
    float lenX = max(abs(dc), abs(cb));
    lenX = fsrPrxLoRcp(lenX);
    float dirX = lD - lB;
    dir.x += dirX * w;
    lenX = clamp(abs(dirX) * lenX, 0.0, 1.0);
    lenX *= lenX;
    len += lenX * w;
    float ec = lE - lC;
    float ca = lC - lA;
    float lenY = max(abs(ec), abs(ca));
    lenY = fsrPrxLoRcp(lenY);
    float dirY = lE - lA;
    dir.y += dirY * w;
    lenY = clamp(abs(dirY) * lenY, 0.0, 1.0);
    lenY *= lenY;
    len += lenY * w;
}

vec3 fsrEasu(vec2 ip) {
    vec2 inputSize = vec2(textureSize(InSampler, 0));
    fsrInputMax = ivec2(inputSize) - 1;
    vec2 outputSize = vec2(OUT_WIDTH, OUT_HEIGHT);
    vec2 con0xy = inputSize * (1.0 / outputSize);
    vec2 con0zw = 0.5 * inputSize * (1.0 / outputSize) - 0.5;

    vec2 pp = ip * con0xy + con0zw;
    vec2 fp = floor(pp);
    pp -= fp;
    ivec2 f0 = ivec2(fp);

    vec3 b = fsrEasuLoad(f0 + ivec2(0, -1));
    vec3 c = fsrEasuLoad(f0 + ivec2(1, -1));
    vec3 e = fsrEasuLoad(f0 + ivec2(-1, 0));
    vec3 f = fsrEasuLoad(f0 + ivec2(0, 0));
    vec3 g = fsrEasuLoad(f0 + ivec2(1, 0));
    vec3 h = fsrEasuLoad(f0 + ivec2(2, 0));
    vec3 i = fsrEasuLoad(f0 + ivec2(-1, 1));
    vec3 j = fsrEasuLoad(f0 + ivec2(0, 1));
    vec3 k = fsrEasuLoad(f0 + ivec2(1, 1));
    vec3 l = fsrEasuLoad(f0 + ivec2(2, 1));
    vec3 n = fsrEasuLoad(f0 + ivec2(0, 2));
    vec3 o = fsrEasuLoad(f0 + ivec2(1, 2));

    float bL = fsrLuma(b);
    float cL = fsrLuma(c);
    float iL = fsrLuma(i);
    float jL = fsrLuma(j);
    float fL = fsrLuma(f);
    float eL = fsrLuma(e);
    float kL = fsrLuma(k);
    float lL = fsrLuma(l);
    float hL = fsrLuma(h);
    float gL = fsrLuma(g);
    float oL = fsrLuma(o);
    float nL = fsrLuma(n);

    vec2 dir = vec2(0.0);
    float len = 0.0;
    fsrEasuSet(dir, len, (1.0 - pp.x) * (1.0 - pp.y), bL, eL, fL, gL, jL);
    fsrEasuSet(dir, len, pp.x * (1.0 - pp.y), cL, fL, gL, hL, kL);
    fsrEasuSet(dir, len, (1.0 - pp.x) * pp.y, fL, iL, jL, kL, nL);
    fsrEasuSet(dir, len, pp.x * pp.y, gL, jL, kL, lL, oL);

    vec2 dir2 = dir * dir;
    float dirR = dir2.x + dir2.y;
    bool zro = dirR < (1.0 / 32768.0);
    dirR = fsrPrxLoRsq(dirR);
    dirR = zro ? 1.0 : dirR;
    dir.x = zro ? 1.0 : dir.x;
    dir *= vec2(dirR);
    len = len * 0.5;
    len *= len;
    float stretch = (dir.x * dir.x + dir.y * dir.y) * fsrPrxLoRcp(max(abs(dir.x), abs(dir.y)));
    vec2 len2 = vec2(1.0 + (stretch - 1.0) * len, 1.0 + (-0.5) * len);
    float lob = 0.5 + ((1.0 / 4.0 - 0.04) - 0.5) * len;
    float clp = fsrPrxLoRcp(lob);

    vec3 min4 = min(min(f, min(g, j)), k);
    vec3 max4 = max(max(f, max(g, j)), k);

    vec3 aC = vec3(0.0);
    float aW = 0.0;
    fsrEasuTap(aC, aW, vec2(0.0, -1.0) - pp, dir, len2, lob, clp, b);
    fsrEasuTap(aC, aW, vec2(1.0, -1.0) - pp, dir, len2, lob, clp, c);
    fsrEasuTap(aC, aW, vec2(-1.0, 1.0) - pp, dir, len2, lob, clp, i);
    fsrEasuTap(aC, aW, vec2(0.0, 1.0) - pp, dir, len2, lob, clp, j);
    fsrEasuTap(aC, aW, vec2(0.0, 0.0) - pp, dir, len2, lob, clp, f);
    fsrEasuTap(aC, aW, vec2(-1.0, 0.0) - pp, dir, len2, lob, clp, e);
    fsrEasuTap(aC, aW, vec2(1.0, 1.0) - pp, dir, len2, lob, clp, k);
    fsrEasuTap(aC, aW, vec2(2.0, 1.0) - pp, dir, len2, lob, clp, l);
    fsrEasuTap(aC, aW, vec2(2.0, 0.0) - pp, dir, len2, lob, clp, h);
    fsrEasuTap(aC, aW, vec2(1.0, 0.0) - pp, dir, len2, lob, clp, g);
    fsrEasuTap(aC, aW, vec2(1.0, 2.0) - pp, dir, len2, lob, clp, o);
    fsrEasuTap(aC, aW, vec2(0.0, 2.0) - pp, dir, len2, lob, clp, n);

    return min(max4, max(min4, aC * vec3(1.0 / aW)));
}

void main() {
    vec2 ip = floor(texCoord * vec2(OUT_WIDTH, OUT_HEIGHT));
    fragColor = vec4(fsrEasu(ip), 1.0);
}
