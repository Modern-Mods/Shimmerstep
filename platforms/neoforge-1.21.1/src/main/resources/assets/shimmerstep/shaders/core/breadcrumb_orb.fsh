#version 150

#moj_import <fog.glsl>

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform float GameTime;

in float vertexDistance;
in vec4 vertexColor;
in vec2 instanceData;
in vec3 localNormal;
in vec3 viewPosition;
in vec3 viewNormal;

out vec4 fragColor;

const float TAU = 6.28318530718;

float hash(vec3 value) {
    value = fract(value * 0.3183099 + vec3(0.1, 0.2, 0.3));
    value *= 17.0;
    return fract(value.x * value.y * value.z * (value.x + value.y + value.z));
}

float noise(vec3 value) {
    vec3 cell = floor(value);
    vec3 offset = fract(value);
    offset = offset * offset * (3.0 - 2.0 * offset);

    float c000 = hash(cell + vec3(0.0, 0.0, 0.0));
    float c100 = hash(cell + vec3(1.0, 0.0, 0.0));
    float c010 = hash(cell + vec3(0.0, 1.0, 0.0));
    float c110 = hash(cell + vec3(1.0, 1.0, 0.0));
    float c001 = hash(cell + vec3(0.0, 0.0, 1.0));
    float c101 = hash(cell + vec3(1.0, 0.0, 1.0));
    float c011 = hash(cell + vec3(0.0, 1.0, 1.0));
    float c111 = hash(cell + vec3(1.0, 1.0, 1.0));

    float lower = mix(mix(c000, c100, offset.x), mix(c010, c110, offset.x), offset.y);
    float upper = mix(mix(c001, c101, offset.x), mix(c011, c111, offset.x), offset.y);
    return mix(lower, upper, offset.z);
}

void main() {
    vec3 normal = normalize(viewNormal);
    vec3 viewDirection = normalize(-viewPosition);
    float facing = max(dot(normal, viewDirection), 0.0);
    float fresnel = pow(1.0 - abs(dot(normal, viewDirection)), 2.4);

    float time = GameTime * 24000.0;
    float phase = instanceData.x * TAU;
    float broadNoise = noise(normalize(localNormal) * 4.0 + vec3(phase, time * 0.012, phase * 0.7));
    float detailNoise = noise(normalize(localNormal) * 13.0 + vec3(time * 0.035, phase * 1.9, -time * 0.018));
    float wave = 0.5 + 0.5 * sin(time * 0.075 + phase + dot(normalize(localNormal), vec3(4.0, 2.0, 6.0)));
    float pulse = 0.96 + 0.045 * sin(time * 0.032 + phase + sin(time * 0.011 + phase * 1.7));
    float shimmer = pulse * (0.91 + broadNoise * 0.065 + detailNoise * 0.035 + wave * 0.025);

    float core = pow(facing, 0.72);
    vec3 color = mix(vertexColor.rgb, vec3(1.0), core * 0.92);
    color += vertexColor.rgb * fresnel * 0.20;

    float opacity = vertexColor.a * shimmer * (0.72 + core * 0.28 + fresnel * 0.08);
    color *= opacity * (0.75 + core * 1.15 + fresnel * 0.12);
    fragColor = vec4(color, opacity) * ColorModulator * linear_fog_fade(vertexDistance, FogStart, FogEnd);
}
