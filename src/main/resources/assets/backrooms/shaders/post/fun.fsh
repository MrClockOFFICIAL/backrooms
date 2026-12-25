#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>

// Level Fun, from the inside. Blur: soft, and doubled a little. Sat: how much colour there is. Pulse: the edges glow in time, a different colour each beat. Swim: how much it sways.

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform FunConfig {
    float Blur;
    float Sat;
    float Pulse;
    float Swim;
};

layout(location = 0) out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec2 c = texCoord - 0.5;
    vec2 p = texCoord + Swim * 0.004 * vec2(sin(c.y * 7.0 + t * 1.1), cos(c.x * 6.0 + t * 0.9)) * (1.0 - 0.6 * dot(c, c));
    vec2 r = vec2(InSize.y / InSize.x, 1.0) * 0.009 * Blur * (0.6 + 1.5 * dot(c, c));
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 20; i++) {
        float a = float(i) * 2.39996, d = sqrt((float(i) + 0.5) / 20.0);
        sum += texture(InSampler, clamp(p + vec2(cos(a), sin(a)) * d * r, 0.0, 1.0)).rgb;
    }
    sum /= 20.0;
    vec2 twice = vec2(0.012 * Blur * (0.6 + 0.4 * sin(t * 0.7)), 0.0);
    sum = mix(sum, texture(InSampler, clamp(p + twice, 0.0, 1.0)).rgb, clamp(0.3 * Swim, 0.0, 0.4));
    sum = max(mix(vec3(dot(sum, vec3(0.299, 0.587, 0.114))), sum, Sat), 0.0);
    if (Pulse > 0.0) {
        float beat = t * 1.9, on = pow(1.0 - fract(beat), 2.0);
        vec3 hue = 0.5 + 0.5 * cos(6.2832 * (floor(beat) * 0.381 + vec3(0.0, 0.33, 0.67)));
        sum += hue * on * Pulse * 0.42 * smoothstep(0.28, 0.72, length(c * vec2(1.0, 0.9)));
    }
    fragColor = vec4(sum, 1.0);
}
