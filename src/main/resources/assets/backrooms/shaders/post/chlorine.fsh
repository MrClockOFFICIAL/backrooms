#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>

// Chlorine in your eyes: everything soft, more so towards the edges, and swimming a little. Strength is how bad it is just now.

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform ChlorineConfig {
    float Strength;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 c = texCoord - 0.5;
    float far = 0.55 + 1.6 * dot(c, c);
    vec2 r = vec2(InSize.y / InSize.x, 1.0) * 0.011 * Strength * far;
    vec3 sum = texture(InSampler, texCoord).rgb;
    float w = 1.0;
    for (int i = 0; i < 24; i++) {
        float a = float(i) * 2.39996, d = sqrt((float(i) + 0.5) / 24.0);
        sum += texture(InSampler, clamp(texCoord + vec2(cos(a), sin(a)) * d * r, 0.0, 1.0)).rgb;
        w += 1.0;
    }
    fragColor = vec4(sum / w, 1.0);
}
