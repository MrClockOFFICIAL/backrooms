#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:globals.glsl>

// A jumpscare's lens: smeared outwards as something comes at it, sideways as it's wrenched round, and the colours apart for a moment when it's hit.

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform ScareConfig {
    float Rush;
    float Whip;
    float Fringe;
    float Murk;
    float Close;
    float Burn;
};

layout(location = 0) out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float rough(vec2 p) { return noise(p) * 0.55 + noise(p * 2.3 + 7.0) * 0.3 + noise(p * 5.1 + 3.0) * 0.15; }

void main() {
    vec2 c = texCoord - 0.5;
    vec2 smear = c * 0.24 * Rush + vec2(0.13 * Whip, 0.0);
    vec2 apart = c * 0.035 * Fringe;
    float t = GameTime * 1200.0;
    vec2 wide = c * vec2(OutSize.x / OutSize.y, 1.0);
    vec2 wob = Murk * 0.05 * (vec2(rough(wide * 5.0 + vec2(0.0, t * 0.6)), rough(wide * 5.0 + vec2(9.0, -t * 0.5))) - 0.5);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 24; i++) {
        vec2 p = texCoord + smear * ((float(i) + 0.5) / 24.0 - 0.5);
        sum.r += texture(InSampler, clamp(wob + p + apart, 0.0, 1.0)).r;
        sum.g += texture(InSampler, clamp(wob + p, 0.0, 1.0)).g;
        sum.b += texture(InSampler, clamp(wob + p - apart, 0.0, 1.0)).b;
    }
    vec3 col = sum / 24.0;
    if (Murk > 0.0) {                                                       // slime over the lens: blurred, thick in places
        vec3 soft = vec3(0.0);
        for (int i = 0; i < 16; i++) {
            float a = float(i) * 2.39996, r = sqrt((float(i) + 0.5) / 16.0) * 0.022 * Murk;
            soft += texture(InSampler, clamp(texCoord + wob + vec2(cos(a) * OutSize.y / OutSize.x, sin(a)) * r, 0.0, 1.0)).rgb;
        }
        soft /= 16.0;
        float thick = smoothstep(0.35, 0.75, rough(wide * 3.0 + vec2(0.0, t * 0.25)));
        float lum = dot(soft, vec3(0.3, 0.55, 0.15));
        col = mix(soft, vec3(0.70, 0.70, 0.66) * (0.25 + lum * 0.9), Murk * (0.35 + 0.5 * thick));
    }
    if (Close > 0.0) {                                                      // the dark comes in from the edges, not evenly
        float edge = length(wide) + (rough(wide * 4.0 + t * 0.15) - 0.5) * 0.22, open = mix(1.25, -0.25, Close);
        col *= 1.0 - smoothstep(open - 0.30, open + 0.05, edge);
    }
    if (Burn > 0.0) {                                                       // film stuck in the gate: brown, a glowing rim, then the bare lamp
        float at = length(wide - vec2(0.06, 0.03)) * 0.8 + (rough(wide * 6.0) - 0.5) * 0.45, hole = Burn * 1.35 - 0.15, d = at - hole;
        col = mix(col, col * vec3(0.55, 0.30, 0.12), smoothstep(0.26, 0.05, d));
        col = mix(col, vec3(1.0, 0.45, 0.08), smoothstep(0.055, 0.02, d) * smoothstep(-0.03, 0.01, d));
        col = mix(col, vec3(1.0, 0.98, 0.92), smoothstep(0.02, -0.02, d));
    }
    fragColor = vec4(col, 1.0);
}
