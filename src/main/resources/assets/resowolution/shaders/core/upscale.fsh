#version 330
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

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

#define SAMPLE(uv) texture(InSampler, uv)
#define SOURCE_SIZE vec2(textureSize(InSampler, 0))

vec4 catmullRom(vec2 uv) {
    vec2 size = SOURCE_SIZE;
    vec2 samplePos = uv * size;
    vec2 texPos1 = floor(samplePos - 0.5) + 0.5;
    vec2 f = samplePos - texPos1;

    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
    vec2 w3 = f * f * (-0.5 + 0.5 * f);

    vec2 w12 = w1 + w2;
    vec2 texPos0 = (texPos1 - 1.0) / size;
    vec2 texPos3 = (texPos1 + 2.0) / size;
    vec2 texPos12 = (texPos1 + w2 / w12) / size;

    vec4 result = vec4(0.0);
    result += SAMPLE(vec2(texPos0.x, texPos0.y)) * w0.x * w0.y;
    result += SAMPLE(vec2(texPos12.x, texPos0.y)) * w12.x * w0.y;
    result += SAMPLE(vec2(texPos3.x, texPos0.y)) * w3.x * w0.y;
    result += SAMPLE(vec2(texPos0.x, texPos12.y)) * w0.x * w12.y;
    result += SAMPLE(vec2(texPos12.x, texPos12.y)) * w12.x * w12.y;
    result += SAMPLE(vec2(texPos3.x, texPos12.y)) * w3.x * w12.y;
    result += SAMPLE(vec2(texPos0.x, texPos3.y)) * w0.x * w3.y;
    result += SAMPLE(vec2(texPos12.x, texPos3.y)) * w12.x * w3.y;
    result += SAMPLE(vec2(texPos3.x, texPos3.y)) * w3.x * w3.y;
    return result;
}

float lanczos2(float x) {
    x = abs(x);
    if (x < 1e-5) return 1.0;
    if (x >= 2.0) return 0.0;
    float px = 3.14159265359 * x;
    return 2.0 * sin(px) * sin(px * 0.5) / (px * px);
}

vec4 lanczos(vec2 uv) {
    vec2 size = SOURCE_SIZE;
    vec2 pos = uv * size - 0.5;
    vec2 base = floor(pos);
    vec2 f = pos - base;

    vec4 sum = vec4(0.0);
    float weights = 0.0;
    vec4 low = vec4(1e9);
    vec4 high = vec4(-1e9);
    for (int y = -1; y <= 2; y++) {
        float wy = lanczos2(float(y) - f.y);
        for (int x = -1; x <= 2; x++) {
            vec2 texel = clamp(base + vec2(float(x), float(y)), vec2(0.0), size - 1.0);
            vec4 color = SAMPLE((texel + 0.5) / size);
            float w = lanczos2(float(x) - f.x) * wy;
            sum += color * w;
            weights += w;
            if (x >= 0 && x <= 1 && y >= 0 && y <= 1) {
                low = min(low, color);
                high = max(high, color);
            }
        }
    }
    return clamp(sum / weights, low, high);
}

void main() {
#if FILTER == 2
    fragColor = catmullRom(texCoord);
#elif FILTER == 3
    fragColor = lanczos(texCoord);
#else
    fragColor = SAMPLE(texCoord);
#endif
}
