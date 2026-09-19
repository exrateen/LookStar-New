#version 150

layout(std140) uniform uTime { float time; };
layout(std140) uniform uResolution { vec2 resolution; };
layout(std140) uniform uColor { vec4 tintColor; };
layout(std140) uniform uParams { vec4 params; };
layout(std140) uniform uCamera { vec4 cameraData; };

out vec4 fragColor;

float g_skyPitch;
float g_tanHalfFov;
float g_aspect;
float g_intensity;
vec3 g_first;
vec3 g_second;

float fullSkyAmount(float skyHeight, float amount) {
    float lowerSky = 1.0 - smoothstep(-0.18, 0.18, skyHeight);
    float enabled = smoothstep(0.02, 0.18, amount);
    return clamp(mix(amount, max(amount, 0.96), lowerSky * enabled), 0.0, 1.0);
}

void main() {
    g_skyPitch = cameraData.y;
    g_tanHalfFov = tan(radians(cameraData.z) * 0.5);
    g_aspect = resolution.x / resolution.y;
    g_intensity = params.w;
    float sp = clamp(params.y * 10.0, 0.1, 50.0);
    float sc = clamp(params.z / 5.0, 0.2, 4.0);
    vec3 tint = max(tintColor.rgb, vec3(0.02));
    g_first = mix(tint, vec3(0.34, 0.64, 1.0), 0.5);
    g_second = mix(tint, vec3(0.75, 0.44, 1.0), 0.55);

    vec2 uvIn = gl_FragCoord.xy / resolution;
    vec2 ndc = uvIn * 2.0 - 1.0;
    vec3 viewDirection = normalize(vec3(ndc.x * g_aspect * g_tanHalfFov, ndc.y * g_tanHalfFov, -1.0));
    float skyHeight = viewDirection.y * cos(g_skyPitch) + viewDirection.z * sin(g_skyPitch);
    float gradient = clamp(smoothstep(-0.22 * sc, 0.86 * sc, skyHeight) + 0.06 * sin(time * sp * 0.4), 0.0, 1.0);
    vec3 gradientColor = mix(g_first, g_second, gradient) * (0.4 + g_intensity);
    float colorAlpha = 0.5;
    float amount = clamp(max(g_intensity, 0.0) * colorAlpha, 0.0, 1.0);

    fragColor = vec4(gradientColor, fullSkyAmount(skyHeight, amount) * clamp(params.x, 0.0, 1.0));
}