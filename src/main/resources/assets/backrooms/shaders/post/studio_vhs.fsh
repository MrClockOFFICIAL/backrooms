#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>

// The Studio's tape look: a little soft, a little washed out, colours that bleed sideways, fine noise, and now and then a line that rolls up the picture.
// Strength fades it in and out; Tear is one sharp tracking fault.

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform VhsConfig {
    float Strength;
    float Tear;
};

layout(location = 0) out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

vec3 yuv(vec3 c) {
    return vec3(dot(c, vec3(0.299, 0.587, 0.114)), dot(c, vec3(-0.147, -0.289, 0.436)), dot(c, vec3(0.615, -0.515, -0.100)));
}

vec3 rgb(vec3 c) {
    return vec3(c.x + 1.140 * c.z, c.x - 0.395 * c.y - 0.581 * c.z, c.x + 2.032 * c.y);
}

void main() {
    vec4 clean = texture(InSampler, texCoord);
    float seconds = GameTime * 1200.0;
    float frame = floor(mod(seconds, 64.0) * 24.0);
    float lines = 300.0;                                         // as many as a tape has, more or less
    float row = floor(texCoord.y * lines);
    vec2 uv = texCoord;

    // each line starts a hair early or late
    uv.x += (hash(vec2(row, frame)) - 0.5) * 0.0011;
    // the bottom edge, where the heads change over
    float foot = smoothstep(0.035, 0.0, texCoord.y);
    uv.x += foot * (0.010 + 0.012 * hash(vec2(row, frame + 7.0)));

    // a tracking line: one second in eleven, rolling up
    float t = mod(seconds, 11.0);
    float at = t * 1.1 - 0.05;
    float band = t < 1.1 ? smoothstep(0.03, 0.0, abs(texCoord.y - at)) : 0.0;
    uv.x += band * 0.012 * (hash(vec2(row, frame + 3.0)) - 0.2);

    // the tear: the picture slides out of true in slabs
    float slab = floor(texCoord.y * 14.0 + hash(vec2(frame, 2.0)) * 3.0);
    uv.x += Tear * (hash(vec2(slab, frame)) - 0.5) * 0.22 + Tear * 0.03 * sin(texCoord.y * 40.0 + frame);
    uv.y += Tear * 0.02 * (hash(vec2(frame, 9.0)) - 0.5);

    // brightness is a little soft; colour is much softer, and late
    vec2 px = vec2(1.0 / 520.0, 0.0);
    float y = 0.0;
    y += yuv(texture(InSampler, uv - px * 0.7).rgb).x * 0.28;
    y += yuv(texture(InSampler, uv).rgb).x * 0.44;
    y += yuv(texture(InSampler, uv + px * 0.7).rgb).x * 0.28;
    vec2 c = vec2(0.0);
    for (int i = 0; i < 6; i++) c += yuv(texture(InSampler, uv - px * (float(i) * 1.3 - 1.2)).rgb).yz / 6.0;

    float grain = hash(vec2(floor(texCoord.x * 540.0), row) + frame * 1.7) - 0.5;
    float streak = step(0.9965, hash(vec2(floor(texCoord.x * 60.0) + frame, row * 1.3 + frame)));
    y = 0.055 + y * 0.90;                                        // blacks that never get to black
    y += grain * 0.055 + streak * 0.10 * (0.25 + band + Tear * 3.0);
    y += band * (0.10 + 0.25 * hash(vec2(floor(texCoord.x * 200.0), row + frame))) + foot * grain * 0.5;
    y += Tear * 0.35 * step(0.72, hash(vec2(row, frame + 5.0))) * hash(vec2(floor(texCoord.x * 130.0), row + frame));
    y *= 0.985 + 0.015 * sin(row * 3.14159);

    vec3 tape = rgb(vec3(y, c * 0.74)) * vec3(1.015, 1.0, 0.975);
    fragColor = vec4(mix(clean.rgb, clamp(tape, 0.0, 1.0), Strength), 1.0);
}
