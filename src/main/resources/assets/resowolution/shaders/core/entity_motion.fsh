#version 330
#extension GL_ARB_separate_shader_objects : require

#ifndef MAX_ENTITIES
#define MAX_ENTITIES 64
#endif

uniform sampler2D DepthSampler;
#ifdef ENTITY_MASK
uniform sampler2D PreEntityDepthSampler;
#endif
#ifdef COLOR_REACTIVE
uniform sampler2D SceneColorSampler;
uniform sampler2D ReferenceColorSampler;
#endif
#ifdef ENTITY_MOTION_UNIFORM_BLOCK
layout(std140) uniform EntityMotionInfo {
    mat4 InvViewProj;
    mat4 PrevViewProj;
    vec2 RenderSize;
    vec2 Jitter;
    int Count;
    float MotionSignY;
    int TagCount;
    int ReactiveCount;
    vec4 ActiveRect;
    vec4 Entities[MAX_ENTITIES * 3];
};
#else
uniform mat4 InvViewProj;
uniform mat4 PrevViewProj;
uniform vec2 RenderSize;
uniform vec2 Jitter;
uniform int Count;
uniform float MotionSignY;
uniform int TagCount;
uniform int ReactiveCount;
uniform vec4 ActiveRect;
uniform vec4 Entities[MAX_ENTITIES * 3];
#endif

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

#define TEX(s, uv) texture(s, uv)

// Above the 8-bit rounding of composite passes that leave a pixel untouched.
const float REACTIVE_COLOR_STEP = 1.5 / 255.0;

// Packed: 16 bits per axis, y's low bit is the reactive flag. An x code of 0 is reserved for reactive
// pixels no object covers.
vec4 encodeMotion(vec2 motion, bool reactive) {
#ifdef PACKED_OUTPUT
    vec2 code = clamp(floor((motion / PACKED_RANGE + 0.5) * 65535.0 + 0.5), 1.0, 65535.0);
    code.y = floor(code.y / 2.0) * 2.0 + (reactive ? 1.0 : 0.0);
    vec2 high = floor(code / 256.0);
    vec2 low = code - high * 256.0;
    return vec4(high.x, low.x, high.y, low.y) / 255.0;
#else
    return vec4(motion, reactive ? 1.0 : 0.0, 1.0);
#endif
}

vec4 encodeReactive(bool reactive) {
    if (!reactive) {
        return vec4(0.0);
    }
#ifdef PACKED_OUTPUT
    return vec4(0.0, 0.0, 0.0, 1.0 / 255.0);
#else
    return vec4(0.0, 0.0, 1.0, 0.0);
#endif
}

vec4 reproject(vec3 previous, vec2 uv, bool reactive) {
    vec4 clip = PrevViewProj * vec4(previous, 1.0);
    if (clip.w <= 0.0) {
        return encodeReactive(reactive);
    }
    vec2 motion = (uv - (clip.xy / clip.w * 0.5 + 0.5)) * RenderSize;
    motion.y *= MotionSignY;
    return encodeMotion(motion, reactive);
}

void main() {
    vec2 center = floor(texCoord * RenderSize) + 0.5;
    // Nothing tracked reaches past ActiveRect, and readers ignore the texture outside it.
    if (any(lessThan(center, ActiveRect.xy)) || any(greaterThanEqual(center, ActiveRect.zw))) {
        discard;
    }
    vec2 depthUv = center / RenderSize;
    bool reactive = false;
#ifdef COLOR_REACTIVE
    vec3 colorChange = abs(TEX(SceneColorSampler, depthUv).rgb - TEX(ReferenceColorSampler, depthUv).rgb);
    reactive = max(colorChange.r, max(colorChange.g, colorChange.b)) > REACTIVE_COLOR_STEP;
#endif
    fragColor = encodeReactive(reactive);
    float depth = TEX(DepthSampler, depthUv).r;
    vec2 uv = (center - Jitter) / RenderSize;
#ifdef DEPTH_ZERO_TO_ONE
    float ndcDepth = depth;
#else
    float ndcDepth = depth * 2.0 - 1.0;
#endif
    vec4 world = InvViewProj * vec4(uv * 2.0 - 1.0, ndcDepth, 1.0);
    // An infinite far plane puts the sky at w = 0, where the result is only a direction.
    bool farAway = abs(world.w) < 1e-6;

    // Name tag backgrounds write no depth, so tags are found by ray casting.
    if (TagCount > 0) {
        vec4 eyeH = InvViewProj * vec4(0.0, 0.0, 1.0, 0.0);
        vec3 eye = eyeH.xyz / eyeH.w;
        vec3 ray = farAway ? world.xyz : world.xyz / world.w - eye;
        for (int j = 0; j < MAX_ENTITIES; j++) {
            if (j >= TagCount) {
                break;
            }
            int i = Count + ReactiveCount + j;
            vec4 origin = Entities[i * 3];
            vec4 edgeU = Entities[i * 3 + 1];
            vec4 edgeV = Entities[i * 3 + 2];
            vec3 normal = cross(edgeU.xyz, edgeV.xyz);
            float facing = dot(normal, ray);
            if (abs(facing) < 1e-12) {
                continue;
            }
            float t = dot(normal, origin.xyz - eye) / facing;
            if (t <= 0.0 || (!farAway && t > 1.001)) {
                continue;
            }
            vec3 offset = eye + ray * t - origin.xyz;
            float s = dot(offset, edgeU.xyz) / dot(edgeU.xyz, edgeU.xyz);
            float r = dot(offset, edgeV.xyz) / dot(edgeV.xyz, edgeV.xyz);
            if (s < 0.0 || s > 1.0 || r < 0.0 || r > 1.0) {
                continue;
            }
            fragColor = reproject(eye + ray * t - vec3(origin.w, edgeU.w, edgeV.w), uv, reactive);
            return;
        }
    }

    if (farAway) {
        return;
    }
#ifdef ENTITY_MASK
    if (depth == TEX(PreEntityDepthSampler, depthUv).r) {
        return;
    }
#endif
    vec3 position = world.xyz / world.w;

    for (int i = 0; i < MAX_ENTITIES; i++) {
        if (i >= Count) {
            break;
        }
        vec4 boxMin = Entities[i * 3];
        vec4 boxMax = Entities[i * 3 + 1];
        if (any(lessThan(position, boxMin.xyz)) || any(greaterThan(position, boxMax.xyz))) {
            continue;
        }

        vec4 delta = Entities[i * 3 + 2];
        vec2 local = position.xz - vec2(boxMin.w, boxMax.w);
        float c = cos(delta.w);
        float s = sin(delta.w);
        vec3 previous = vec3(
            local.x * c + local.y * s + boxMin.w,
            position.y,
            -local.x * s + local.y * c + boxMax.w
        ) - delta.xyz;
        fragColor = reproject(previous, uv, reactive);
        return;
    }

    for (int j = 0; j < MAX_ENTITIES; j++) {
        if (j >= ReactiveCount) {
            break;
        }
        int i = Count + j;
        if (all(greaterThanEqual(position, Entities[i * 3].xyz)) && all(lessThanEqual(position, Entities[i * 3 + 1].xyz))) {
            fragColor = encodeReactive(true);
            return;
        }
    }
}
