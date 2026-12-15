#version 330

// The MIT License(MIT)
//
// Copyright(c) 2022 NVIDIA CORPORATION & AFFILIATES. All rights reserved.
//
// Permission is hereby granted, free of charge, to any person obtaining a copy of
// this software and associated documentation files(the "Software"), to deal in
// the Software without restriction, including without limitation the rights to
// use, copy, modify, merge, publish, distribute, sublicense, and / or sell copies of
// the Software, and to permit persons to whom the Software is furnished to do so,
// subject to the following conditions :
//
// The above copyright notice and this permission notice shall be included in all
// copies or substantial portions of the Software.
//
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
// IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
// FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.IN NO EVENT SHALL THE AUTHORS OR
// COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
// IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
// CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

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
#define SHARPNESS Sharpness

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const float COEF_SCALE[384] = float[384](
    0.0, 0.0, 1.0000, 0.0, 0.0, 0.0,
    0.0029, -0.0127, 1.0000, 0.0132, -0.0034, 0.0,
    0.0063, -0.0249, 0.9985, 0.0269, -0.0068, 0.0,
    0.0088, -0.0361, 0.9956, 0.0415, -0.0103, 0.0005,
    0.0117, -0.0474, 0.9932, 0.0562, -0.0142, 0.0005,
    0.0142, -0.0576, 0.9897, 0.0713, -0.0181, 0.0005,
    0.0166, -0.0674, 0.9844, 0.0874, -0.0220, 0.0010,
    0.0186, -0.0762, 0.9785, 0.1040, -0.0264, 0.0015,
    0.0205, -0.0850, 0.9727, 0.1206, -0.0308, 0.0020,
    0.0225, -0.0928, 0.9648, 0.1382, -0.0352, 0.0024,
    0.0239, -0.1006, 0.9575, 0.1558, -0.0396, 0.0029,
    0.0254, -0.1074, 0.9487, 0.1738, -0.0439, 0.0034,
    0.0264, -0.1138, 0.9390, 0.1929, -0.0488, 0.0044,
    0.0278, -0.1191, 0.9282, 0.2119, -0.0537, 0.0049,
    0.0288, -0.1245, 0.9170, 0.2310, -0.0581, 0.0059,
    0.0293, -0.1294, 0.9058, 0.2510, -0.0630, 0.0063,
    0.0303, -0.1333, 0.8926, 0.2710, -0.0679, 0.0073,
    0.0308, -0.1367, 0.8789, 0.2915, -0.0728, 0.0083,
    0.0308, -0.1401, 0.8657, 0.3120, -0.0776, 0.0093,
    0.0313, -0.1426, 0.8506, 0.3330, -0.0825, 0.0103,
    0.0313, -0.1445, 0.8354, 0.3540, -0.0874, 0.0112,
    0.0313, -0.1460, 0.8193, 0.3755, -0.0923, 0.0122,
    0.0313, -0.1470, 0.8022, 0.3965, -0.0967, 0.0137,
    0.0308, -0.1479, 0.7856, 0.4185, -0.1016, 0.0146,
    0.0303, -0.1479, 0.7681, 0.4399, -0.1060, 0.0156,
    0.0298, -0.1479, 0.7505, 0.4614, -0.1104, 0.0166,
    0.0293, -0.1470, 0.7314, 0.4829, -0.1147, 0.0181,
    0.0288, -0.1460, 0.7119, 0.5049, -0.1187, 0.0190,
    0.0278, -0.1445, 0.6929, 0.5264, -0.1226, 0.0200,
    0.0273, -0.1431, 0.6724, 0.5479, -0.1260, 0.0215,
    0.0264, -0.1411, 0.6528, 0.5693, -0.1299, 0.0225,
    0.0254, -0.1387, 0.6323, 0.5903, -0.1328, 0.0234,
    0.0244, -0.1357, 0.6113, 0.6113, -0.1357, 0.0244,
    0.0234, -0.1328, 0.5903, 0.6323, -0.1387, 0.0254,
    0.0225, -0.1299, 0.5693, 0.6528, -0.1411, 0.0264,
    0.0215, -0.1260, 0.5479, 0.6724, -0.1431, 0.0273,
    0.0200, -0.1226, 0.5264, 0.6929, -0.1445, 0.0278,
    0.0190, -0.1187, 0.5049, 0.7119, -0.1460, 0.0288,
    0.0181, -0.1147, 0.4829, 0.7314, -0.1470, 0.0293,
    0.0166, -0.1104, 0.4614, 0.7505, -0.1479, 0.0298,
    0.0156, -0.1060, 0.4399, 0.7681, -0.1479, 0.0303,
    0.0146, -0.1016, 0.4185, 0.7856, -0.1479, 0.0308,
    0.0137, -0.0967, 0.3965, 0.8022, -0.1470, 0.0313,
    0.0122, -0.0923, 0.3755, 0.8193, -0.1460, 0.0313,
    0.0112, -0.0874, 0.3540, 0.8354, -0.1445, 0.0313,
    0.0103, -0.0825, 0.3330, 0.8506, -0.1426, 0.0313,
    0.0093, -0.0776, 0.3120, 0.8657, -0.1401, 0.0308,
    0.0083, -0.0728, 0.2915, 0.8789, -0.1367, 0.0308,
    0.0073, -0.0679, 0.2710, 0.8926, -0.1333, 0.0303,
    0.0063, -0.0630, 0.2510, 0.9058, -0.1294, 0.0293,
    0.0059, -0.0581, 0.2310, 0.9170, -0.1245, 0.0288,
    0.0049, -0.0537, 0.2119, 0.9282, -0.1191, 0.0278,
    0.0044, -0.0488, 0.1929, 0.9390, -0.1138, 0.0264,
    0.0034, -0.0439, 0.1738, 0.9487, -0.1074, 0.0254,
    0.0029, -0.0396, 0.1558, 0.9575, -0.1006, 0.0239,
    0.0024, -0.0352, 0.1382, 0.9648, -0.0928, 0.0225,
    0.0020, -0.0308, 0.1206, 0.9727, -0.0850, 0.0205,
    0.0015, -0.0264, 0.1040, 0.9785, -0.0762, 0.0186,
    0.0010, -0.0220, 0.0874, 0.9844, -0.0674, 0.0166,
    0.0005, -0.0181, 0.0713, 0.9897, -0.0576, 0.0142,
    0.0005, -0.0142, 0.0562, 0.9932, -0.0474, 0.0117,
    0.0005, -0.0103, 0.0415, 0.9956, -0.0361, 0.0088,
    0.0, -0.0068, 0.0269, 0.9985, -0.0249, 0.0063,
    0.0, -0.0034, 0.0132, 1.0000, -0.0127, 0.0029
);

const float COEF_USM[384] = float[384](
    0.0, -0.6001, 1.2002, -0.6001, 0.0, 0.0,
    0.0029, -0.6084, 1.1987, -0.5903, -0.0029, 0.0,
    0.0049, -0.6147, 1.1958, -0.5791, -0.0068, 0.0005,
    0.0073, -0.6196, 1.1890, -0.5659, -0.0103, 0.0,
    0.0093, -0.6235, 1.1802, -0.5513, -0.0151, 0.0,
    0.0112, -0.6265, 1.1699, -0.5352, -0.0195, 0.0005,
    0.0122, -0.6270, 1.1582, -0.5181, -0.0259, 0.0005,
    0.0142, -0.6284, 1.1455, -0.5005, -0.0317, 0.0005,
    0.0156, -0.6265, 1.1274, -0.4790, -0.0386, 0.0005,
    0.0166, -0.6235, 1.1089, -0.4570, -0.0454, 0.0010,
    0.0176, -0.6187, 1.0879, -0.4346, -0.0532, 0.0010,
    0.0181, -0.6138, 1.0659, -0.4102, -0.0615, 0.0015,
    0.0190, -0.6069, 1.0405, -0.3843, -0.0698, 0.0015,
    0.0195, -0.6006, 1.0161, -0.3574, -0.0796, 0.0020,
    0.0200, -0.5928, 0.9893, -0.3286, -0.0898, 0.0024,
    0.0200, -0.5820, 0.9580, -0.2988, -0.1001, 0.0029,
    0.0200, -0.5728, 0.9292, -0.2690, -0.1104, 0.0034,
    0.0200, -0.5620, 0.8975, -0.2368, -0.1226, 0.0039,
    0.0205, -0.5498, 0.8643, -0.2046, -0.1343, 0.0044,
    0.0200, -0.5371, 0.8301, -0.1709, -0.1465, 0.0049,
    0.0195, -0.5239, 0.7944, -0.1367, -0.1587, 0.0054,
    0.0195, -0.5107, 0.7598, -0.1021, -0.1724, 0.0059,
    0.0190, -0.4966, 0.7231, -0.0649, -0.1865, 0.0063,
    0.0186, -0.4819, 0.6846, -0.0288, -0.1997, 0.0068,
    0.0186, -0.4668, 0.6460, 0.0093, -0.2144, 0.0073,
    0.0176, -0.4507, 0.6055, 0.0479, -0.2290, 0.0083,
    0.0171, -0.4370, 0.5693, 0.0859, -0.2446, 0.0088,
    0.0161, -0.4199, 0.5283, 0.1255, -0.2598, 0.0098,
    0.0161, -0.4048, 0.4883, 0.1655, -0.2754, 0.0103,
    0.0151, -0.3887, 0.4497, 0.2041, -0.2910, 0.0107,
    0.0142, -0.3711, 0.4072, 0.2446, -0.3066, 0.0117,
    0.0137, -0.3555, 0.3672, 0.2852, -0.3228, 0.0122,
    0.0132, -0.3394, 0.3262, 0.3262, -0.3394, 0.0132,
    0.0122, -0.3228, 0.2852, 0.3672, -0.3555, 0.0137,
    0.0117, -0.3066, 0.2446, 0.4072, -0.3711, 0.0142,
    0.0107, -0.2910, 0.2041, 0.4497, -0.3887, 0.0151,
    0.0103, -0.2754, 0.1655, 0.4883, -0.4048, 0.0161,
    0.0098, -0.2598, 0.1255, 0.5283, -0.4199, 0.0161,
    0.0088, -0.2446, 0.0859, 0.5693, -0.4370, 0.0171,
    0.0083, -0.2290, 0.0479, 0.6055, -0.4507, 0.0176,
    0.0073, -0.2144, 0.0093, 0.6460, -0.4668, 0.0186,
    0.0068, -0.1997, -0.0288, 0.6846, -0.4819, 0.0186,
    0.0063, -0.1865, -0.0649, 0.7231, -0.4966, 0.0190,
    0.0059, -0.1724, -0.1021, 0.7598, -0.5107, 0.0195,
    0.0054, -0.1587, -0.1367, 0.7944, -0.5239, 0.0195,
    0.0049, -0.1465, -0.1709, 0.8301, -0.5371, 0.0200,
    0.0044, -0.1343, -0.2046, 0.8643, -0.5498, 0.0205,
    0.0039, -0.1226, -0.2368, 0.8975, -0.5620, 0.0200,
    0.0034, -0.1104, -0.2690, 0.9292, -0.5728, 0.0200,
    0.0029, -0.1001, -0.2988, 0.9580, -0.5820, 0.0200,
    0.0024, -0.0898, -0.3286, 0.9893, -0.5928, 0.0200,
    0.0020, -0.0796, -0.3574, 1.0161, -0.6006, 0.0195,
    0.0015, -0.0698, -0.3843, 1.0405, -0.6069, 0.0190,
    0.0015, -0.0615, -0.4102, 1.0659, -0.6138, 0.0181,
    0.0010, -0.0532, -0.4346, 1.0879, -0.6187, 0.0176,
    0.0010, -0.0454, -0.4570, 1.1089, -0.6235, 0.0166,
    0.0005, -0.0386, -0.4790, 1.1274, -0.6265, 0.0156,
    0.0005, -0.0317, -0.5005, 1.1455, -0.6284, 0.0142,
    0.0005, -0.0259, -0.5181, 1.1582, -0.6270, 0.0122,
    0.0005, -0.0195, -0.5352, 1.1699, -0.6265, 0.0112,
    0.0, -0.0151, -0.5513, 1.1802, -0.6235, 0.0093,
    0.0, -0.0103, -0.5659, 1.1890, -0.6196, 0.0073,
    0.0005, -0.0068, -0.5791, 1.1958, -0.6147, 0.0049,
    0.0, -0.0029, -0.5903, 1.1987, -0.6084, 0.0029
);

#define P(r, c) p[(r) * 6 + (c)]

#define SHARP_SLIDER (clamp(SHARPNESS, 0.0, 1.0) - 0.5)
#define MAX_SCALE (SHARP_SLIDER >= 0.0 ? 1.25 : 1.75)
#define MIN_SCALE (SHARP_SLIDER >= 0.0 ? 1.25 : 1.0)
#define LIMIT_SCALE (SHARP_SLIDER >= 0.0 ? 1.25 : 1.0)

const float DETECT_RATIO = 2.0 * 1127.0 / 1024.0;
const float DETECT_THRES = 64.0 / 1024.0;
const float MIN_CONTRAST_RATIO = 2.0;
const float MAX_CONTRAST_RATIO = 10.0;
const float RATIO_NORM = 1.0 / (MAX_CONTRAST_RATIO - MIN_CONTRAST_RATIO);
const float CONTRAST_BOOST = 1.0;
const float EPS = 1.0 / 255.0;
const float SHARP_START_Y = 0.45;
const float SHARP_END_Y = 0.9;
const float SHARP_SCALE_Y = 1.0 / (SHARP_END_Y - SHARP_START_Y);
#define SHARP_STRENGTH_MIN (max(0.0, 0.4 + SHARP_SLIDER * MIN_SCALE * 1.2))
#define SHARP_STRENGTH_MAX (1.6 + SHARP_SLIDER * MAX_SCALE * 1.8)
#define SHARP_STRENGTH_SCALE (SHARP_STRENGTH_MAX - SHARP_STRENGTH_MIN)
#define SHARP_LIMIT_MIN (max(0.1, 0.14 + SHARP_SLIDER * LIMIT_SCALE * 0.32))
#define SHARP_LIMIT_MAX (0.5 + SHARP_SLIDER * LIMIT_SCALE * 0.6)
#define SHARP_LIMIT_SCALE (SHARP_LIMIT_MAX - SHARP_LIMIT_MIN)

const int PHASE_COUNT = 64;

float getY(vec3 rgb) {
    return 0.2126 * rgb.r + 0.7152 * rgb.g + 0.0722 * rgb.b;
}

vec4 getEdgeMap(float p[36], int i, int j) {
    float p00 = P(1 + i, 1 + j);
    float p01 = P(1 + i, 2 + j);
    float p02 = P(1 + i, 3 + j);
    float p10 = P(2 + i, 1 + j);
    float p12 = P(2 + i, 3 + j);
    float p20 = P(3 + i, 1 + j);
    float p21 = P(3 + i, 2 + j);
    float p22 = P(3 + i, 3 + j);

    float g0 = abs(p00 + p01 + p02 - p20 - p21 - p22);
    float g45 = abs(p10 + p00 + p01 - p21 - p22 - p12);
    float g90 = abs(p00 + p10 + p20 - p02 - p12 - p22);
    float g135 = abs(p10 + p20 + p21 - p01 - p02 - p12);

    float g0to90Max = max(g0, g90);
    float g0to90Min = min(g0, g90);
    float g45to135Max = max(g45, g135);
    float g45to135Min = min(g45, g135);

    if (g0to90Max + g45to135Max == 0.0) {
        return vec4(0.0);
    }

    float e0to90 = min(g0to90Max / (g0to90Max + g45to135Max), 1.0);
    float e45to135 = 1.0 - e0to90;

    bool c0to90 = (g0to90Max > (g0to90Min * DETECT_RATIO)) && (g0to90Max > DETECT_THRES) && (g0to90Max > g45to135Min);
    bool c45to135 = (g45to135Max > (g45to135Min * DETECT_RATIO)) && (g45to135Max > DETECT_THRES) && (g45to135Max > g0to90Min);
    bool cG0to90 = g0to90Max == g0;
    bool cG45to135 = g45to135Max == g45;

    float fE0to90 = (c0to90 && c45to135) ? e0to90 : 1.0;
    float fE45to135 = (c0to90 && c45to135) ? e45to135 : 1.0;

    float weight0 = (c0to90 && cG0to90) ? fE0to90 : 0.0;
    float weight90 = (c0to90 && !cG0to90) ? fE0to90 : 0.0;
    float weight45 = (c45to135 && cG45to135) ? fE45to135 : 0.0;
    float weight135 = (c45to135 && !cG45to135) ? fE45to135 : 0.0;

    return vec4(weight0, weight90, weight45, weight135);
}

float calcLTI(float p0, float p1, float p2, float p3, float p4, float p5, int phaseIndex) {
    bool selector = phaseIndex <= PHASE_COUNT / 2;
    float sel = selector ? p0 : p3;
    float aMin = min(min(p1, p2), sel);
    float aMax = max(max(p1, p2), sel);
    sel = selector ? p2 : p5;
    float bMin = min(min(p3, p4), sel);
    float bMax = max(max(p3, p4), sel);

    float aCont = aMax - aMin;
    float bCont = bMax - bMin;

    float contRatio = max(aCont, bCont) / (min(aCont, bCont) + EPS);
    return (1.0 - clamp((contRatio - MIN_CONTRAST_RATIO) * RATIO_NORM, 0.0, 1.0)) * CONTRAST_BOOST;
}

float evalPoly6(float pxl[6], int phase) {
    int base = phase * 6;
    float y = 0.0;
    float yUsm = 0.0;
    for (int i = 0; i < 6; ++i) {
        y += COEF_SCALE[base + i] * pxl[i];
        yUsm += COEF_USM[base + i] * pxl[i];
    }

    float yScale = 1.0 - clamp((y - SHARP_START_Y) * SHARP_SCALE_Y, 0.0, 1.0);
    float ySharpness = yScale * SHARP_STRENGTH_SCALE + SHARP_STRENGTH_MIN;
    yUsm *= ySharpness;

    float ySharpnessLimit = (yScale * SHARP_LIMIT_SCALE + SHARP_LIMIT_MIN) * y;
    yUsm = min(ySharpnessLimit, max(-ySharpnessLimit, yUsm));
    yUsm *= calcLTI(pxl[0], pxl[1], pxl[2], pxl[3], pxl[4], pxl[5], phase);

    return y + yUsm;
}

float filterNormal(float p[36], int phaseX, int phaseY) {
    float hAcc = 0.0;
    for (int j = 0; j < 6; ++j) {
        float vAcc = 0.0;
        for (int i = 0; i < 6; ++i) {
            vAcc += P(i, j) * COEF_SCALE[phaseY * 6 + i];
        }
        hAcc += vAcc * COEF_SCALE[phaseX * 6 + j];
    }
    return hAcc;
}

float addDirFilters(float p[36], float phaseX, float phaseY, int phaseXInt, int phaseYInt, vec4 w) {
    float f = 0.0;
    if (w.x > 0.0) {
        float interp0Deg[6];
        for (int i = 0; i < 6; ++i) {
            interp0Deg[i] = mix(P(i, 2), P(i, 3), phaseX);
        }
        f += evalPoly6(interp0Deg, phaseYInt) * w.x;
    }
    if (w.y > 0.0) {
        float interp90Deg[6];
        for (int i = 0; i < 6; ++i) {
            interp90Deg[i] = mix(P(2, i), P(3, i), phaseY);
        }
        f += evalPoly6(interp90Deg, phaseXInt) * w.y;
    }
    if (w.z > 0.0) {
        float phaseB45 = 0.5 + 0.5 * (phaseX - phaseY);

        float temp45[7];
        temp45[1] = mix(P(2, 1), P(1, 2), phaseB45);
        temp45[3] = mix(P(3, 2), P(2, 3), phaseB45);
        temp45[5] = mix(P(4, 3), P(3, 4), phaseB45);

        phaseB45 = phaseB45 - 0.5;
        bool upper = phaseB45 >= 0.0;
        float a = upper ? P(0, 2) : P(2, 0);
        float b = upper ? P(1, 3) : P(3, 1);
        float c = upper ? P(2, 4) : P(4, 2);
        float d = upper ? P(3, 5) : P(5, 3);
        temp45[0] = mix(P(1, 1), a, abs(phaseB45));
        temp45[2] = mix(P(2, 2), b, abs(phaseB45));
        temp45[4] = mix(P(3, 3), c, abs(phaseB45));
        temp45[6] = mix(P(4, 4), d, abs(phaseB45));

        float interp45Deg[6];
        float phaseP45 = phaseX + phaseY;
        int offset = phaseP45 >= 1.0 ? 1 : 0;
        for (int i = 0; i < 6; ++i) {
            interp45Deg[i] = temp45[i + offset];
        }
        phaseP45 -= float(offset);

        f += evalPoly6(interp45Deg, int(phaseP45 * 64.0)) * w.z;
    }
    if (w.w > 0.0) {
        float phaseB135 = 0.5 * (phaseX + phaseY);

        float temp135[7];
        temp135[1] = mix(P(3, 1), P(4, 2), phaseB135);
        temp135[3] = mix(P(2, 2), P(3, 3), phaseB135);
        temp135[5] = mix(P(1, 3), P(2, 4), phaseB135);

        phaseB135 = phaseB135 - 0.5;
        bool upper = phaseB135 >= 0.0;
        float a = upper ? P(5, 2) : P(3, 0);
        float b = upper ? P(4, 3) : P(2, 1);
        float c = upper ? P(3, 4) : P(1, 2);
        float d = upper ? P(2, 5) : P(0, 3);
        temp135[0] = mix(P(4, 1), a, abs(phaseB135));
        temp135[2] = mix(P(3, 2), b, abs(phaseB135));
        temp135[4] = mix(P(2, 3), c, abs(phaseB135));
        temp135[6] = mix(P(1, 4), d, abs(phaseB135));

        float interp135Deg[6];
        float phaseP135 = 1.0 + (phaseX - phaseY);
        int offset = phaseP135 >= 1.0 ? 1 : 0;
        for (int i = 0; i < 6; ++i) {
            interp135Deg[i] = temp135[i + offset];
        }
        phaseP135 -= float(offset);

        f += evalPoly6(interp135Deg, int(phaseP135 * 64.0)) * w.w;
    }
    return f;
}

void main() {
    ivec2 srcSize = textureSize(InSampler, 0);
    vec2 outSize = vec2(OUT_WIDTH, OUT_HEIGHT);
    vec2 scale = vec2(srcSize) / outSize;
    vec2 dst = floor(texCoord * outSize);
    vec2 src = (dst + 0.5) * scale - 0.5;
    vec2 srcFloor = floor(src);
    vec2 frac = src - srcFloor;
    int phaseXInt = int(frac.x * float(PHASE_COUNT));
    int phaseYInt = int(frac.y * float(PHASE_COUNT));

    ivec2 origin = ivec2(srcFloor) - 2;
    ivec2 maxPos = srcSize - 1;
    float p[36];
    vec3 c00 = vec3(0.0);
    vec3 c01 = vec3(0.0);
    vec3 c10 = vec3(0.0);
    vec3 c11 = vec3(0.0);
    for (int r = 0; r < 6; ++r) {
        for (int c = 0; c < 6; ++c) {
            vec3 rgb = texelFetch(InSampler, clamp(origin + ivec2(c, r), ivec2(0), maxPos), 0).rgb;
            P(r, c) = getY(rgb);
            if (r == 2 && c == 2) c00 = rgb;
            if (r == 2 && c == 3) c01 = rgb;
            if (r == 3 && c == 2) c10 = rgb;
            if (r == 3 && c == 3) c11 = rgb;
        }
    }

    vec4 e00 = getEdgeMap(p, 0, 0);
    vec4 e01 = getEdgeMap(p, 0, 1);
    vec4 e10 = getEdgeMap(p, 1, 0);
    vec4 e11 = getEdgeMap(p, 1, 1);
    vec4 w = mix(mix(e00, e01, frac.x), mix(e10, e11, frac.x), frac.y);

    float baseWeight = 1.0 - w.x - w.y - w.z - w.w;
    float opY = filterNormal(p, phaseXInt, phaseYInt) * baseWeight;
    opY += addDirFilters(p, frac.x, frac.y, phaseXInt, phaseYInt, w);

    vec3 op = mix(mix(c00, c01, frac.x), mix(c10, c11, frac.x), frac.y);
    float corr = opY - getY(op);
    fragColor = vec4(op + corr, 1.0);
}
