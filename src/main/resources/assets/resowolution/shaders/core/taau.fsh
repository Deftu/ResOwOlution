#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D ColorSampler;
uniform sampler2D DepthSampler;
uniform sampler2D HistorySampler;
#ifdef HAND_MASK
uniform sampler2D HandDepthSampler;
uniform sampler2D NoHandDepthSampler;
#endif
#ifdef REACTIVE_MASK
uniform sampler2D OpaqueDepthSampler;
#endif
#ifdef OBJECT_MOTION
uniform sampler2D ObjectMotionSampler;
#endif
#ifdef COLOR_REACTIVE
uniform sampler2D ReferenceColorSampler;
#endif
#ifdef TAAU_UNIFORM_BLOCK
layout(std140) uniform TaauInfo {
    mat4 Reprojection;
    vec2 RenderSize;
    vec2 OutSize;
    vec2 Jitter;
    float HistoryWeight;
    vec4 MotionRect;
};
#else
uniform vec2 RenderSize;
uniform vec2 OutSize;
uniform vec2 Jitter;
uniform mat4 Reprojection;
uniform float HistoryWeight;
uniform vec4 MotionRect;
#endif

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;
#ifdef DUAL_OUTPUT
layout(location = 1) out vec4 screenColor;
#endif

#define TEX(s, uv) texture(s, uv)

const float REACTIVE_ALPHA = 0.35;
const float ENTITY_ALPHA = 0.12;
// Above the 8-bit rounding of passes that leave a pixel as is.
const float REACTIVE_COLOR_STEP = 1.5 / 255.0;

vec3 toYCoCg(vec3 color) {
    return vec3(
        dot(color, vec3(0.25, 0.5, 0.25)),
        dot(color, vec3(0.5, 0.0, -0.5)),
        dot(color, vec3(-0.25, 0.5, -0.25))
    );
}

vec3 fromYCoCg(vec3 color) {
    return vec3(color.x + color.y - color.z, color.x + color.z, color.x - color.y - color.z);
}

float sampleWeight(vec2 delta) {
    return exp(-2.29 * dot(delta, delta));
}

vec3 sampleColor(vec2 texel) {
    return TEX(ColorSampler, texel / RenderSize).rgb;
}

vec3 sampleHistory(vec2 uv) {
#ifdef FAST_HISTORY
    return TEX(HistorySampler, uv).rgb;
#else
    vec2 samplePos = uv * OutSize;
    vec2 texPos1 = floor(samplePos - 0.5) + 0.5;
    vec2 f = samplePos - texPos1;

    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
    vec2 w3 = f * f * (-0.5 + 0.5 * f);
    vec2 w12 = w1 + w2;

    vec2 texPos0 = (texPos1 - 1.0) / OutSize;
    vec2 texPos3 = (texPos1 + 2.0) / OutSize;
    vec2 texPos12 = (texPos1 + w2 / w12) / OutSize;

    vec3 result = TEX(HistorySampler, vec2(texPos12.x, texPos0.y)).rgb * (w12.x * w0.y)
        + TEX(HistorySampler, vec2(texPos0.x, texPos12.y)).rgb * (w0.x * w12.y)
        + TEX(HistorySampler, texPos12).rgb * (w12.x * w12.y)
        + TEX(HistorySampler, vec2(texPos3.x, texPos12.y)).rgb * (w3.x * w12.y)
        + TEX(HistorySampler, vec2(texPos12.x, texPos3.y)).rgb * (w12.x * w3.y);
    float weight = w12.x * w0.y + w0.x * w12.y + w12.x * w12.y + w3.x * w12.y + w12.x * w3.y;
    return max(result / weight, vec3(0.0));
#endif
}

#ifdef OBJECT_MOTION
bool objectMotionAt(vec2 uv, out vec2 pixels, out bool reactive) {
    vec4 encoded = TEX(ObjectMotionSampler, uv);
#ifdef DECODE_PACKED
    vec4 bytes = floor(encoded * 255.0 + 0.5);
    pixels = ((bytes.xz * 256.0 + bytes.yw) / 65535.0 - 0.5) * PACKED_RANGE;
    reactive = mod(bytes.w, 2.0) > 0.5;
    return bytes.x + bytes.y > 0.0;
#else
    pixels = encoded.xy;
    reactive = encoded.z > 0.5;
    return encoded.a > 0.5;
#endif
}
#endif

void main() {
    vec2 renderPos = texCoord * RenderSize + Jitter;
    vec2 center = floor(renderPos) + 0.5;
    vec2 delta = center - renderPos;

    vec3 c0 = sampleColor(center);
    vec3 c1 = sampleColor(center + vec2(-1.0, 0.0));
    vec3 c2 = sampleColor(center + vec2(1.0, 0.0));
    vec3 c3 = sampleColor(center + vec2(0.0, -1.0));
    vec3 c4 = sampleColor(center + vec2(0.0, 1.0));

    float w0 = sampleWeight(delta);
    float w1 = sampleWeight(delta + vec2(-1.0, 0.0));
    float w2 = sampleWeight(delta + vec2(1.0, 0.0));
    float w3 = sampleWeight(delta + vec2(0.0, -1.0));
    float w4 = sampleWeight(delta + vec2(0.0, 1.0));
    vec3 current = (c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + c4 * w4) / (w0 + w1 + w2 + w3 + w4);

    vec3 y0 = toYCoCg(c0);
    vec3 y1 = toYCoCg(c1);
    vec3 y2 = toYCoCg(c2);
    vec3 y3 = toYCoCg(c3);
    vec3 y4 = toYCoCg(c4);
    vec3 minColor = min(y0, min(min(y1, y2), min(y3, y4)));
    vec3 maxColor = max(y0, max(max(y1, y2), max(y3, y4)));

    float depth = TEX(DepthSampler, center / RenderSize).r;
    vec2 sampleUv = (center - Jitter) / RenderSize;
#ifdef DEPTH_ZERO_TO_ONE
    float ndcDepth = depth;
#else
    float ndcDepth = depth * 2.0 - 1.0;
#endif
    vec4 previous = Reprojection * vec4(sampleUv * 2.0 - 1.0, ndcDepth, 1.0);
    vec2 motion = previous.xy / max(previous.w, 1e-6) * 0.5 + 0.5 - sampleUv;
    bool reprojected = previous.w > 0.0;
#ifdef OBJECT_MOTION
    vec2 entityPixels = vec2(0.0);
    bool objectReactive = false;
    bool entity = false;
    // Outside MotionRect the texture holds stale frames.
    if (all(greaterThanEqual(center, MotionRect.xy)) && all(lessThan(center, MotionRect.zw))) {
        entity = objectMotionAt(center / RenderSize, entityPixels, objectReactive);
    }
    if (entity) {
        motion = -entityPixels / RenderSize;
        reprojected = true;
    }
#endif
    bool hand = false;
#ifdef HAND_MASK
    vec2 handUv = center / RenderSize;
    hand = TEX(HandDepthSampler, handUv).r != TEX(NoHandDepthSampler, handUv).r;
    if (hand) {
        motion = vec2(0.0);
        reprojected = true;
    }
#endif
    vec2 historyUv = texCoord + motion;

    float alpha = mix(0.04, 0.16, w0);
    alpha = mix(alpha, 0.35, clamp(length(motion * OutSize) / 128.0, 0.0, 1.0));
#ifdef REACTIVE_MASK
    if (!hand && depth != TEX(OpaqueDepthSampler, center / RenderSize).r) {
        alpha = max(alpha, REACTIVE_ALPHA);
    }
#endif
#ifdef COLOR_REACTIVE
    vec3 colorChange = abs(c0 - TEX(ReferenceColorSampler, center / RenderSize).rgb);
    if (!hand && max(colorChange.r, max(colorChange.g, colorChange.b)) > REACTIVE_COLOR_STEP) {
        alpha = max(alpha, REACTIVE_ALPHA);
    }
#endif
#ifdef OBJECT_MOTION
    if (entity && !hand) {
        alpha = max(alpha, ENTITY_ALPHA);
    }
    if (objectReactive && !hand) {
        alpha = max(alpha, REACTIVE_ALPHA);
    }
#endif
    if (!reprojected || any(lessThan(historyUv, vec2(0.0))) || any(greaterThan(historyUv, vec2(1.0)))) {
        alpha = 1.0;
    }
    alpha = mix(1.0, alpha, HistoryWeight);

    vec3 history = clamp(toYCoCg(sampleHistory(historyUv)), minColor, maxColor);
    vec4 result = vec4(fromYCoCg(mix(history, toYCoCg(current), alpha)), 1.0);
    fragColor = result;
#ifdef DUAL_OUTPUT
    screenColor = result;
#endif
}
