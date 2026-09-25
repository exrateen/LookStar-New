#version 150

layout(std140) uniform uTime { float time; };
layout(std140) uniform uResolution { vec2 resolution; };
layout(std140) uniform uColor { vec4 tintColor; };
layout(std140) uniform uParams { vec4 params; };
layout(std140) uniform uCamera { vec4 cameraData; };
layout(std140) uniform Fog {
    vec4 FogColor;
    float FogEnvironmentalStart;
    float FogEnvironmentalEnd;
    float FogRenderDistanceStart;
    float FogRenderDistanceEnd;
    float FogSkyEnd;
    float FogCloudsEnd;
};

float lookstarFogFactor() {
    vec2 llNdc = gl_FragCoord.xy / resolution.xy * 2.0 - 1.0;
    float llTan = tan(radians(cameraData.z) * 0.5);
    float llAspect = resolution.x / resolution.y;
    float llY = cos(cameraData.y) * (llNdc.y * llTan) - sin(cameraData.y);
    float llZ = sin(cameraData.y) * (llNdc.y * llTan) + cos(cameraData.y);
    float llX = llNdc.x * llTan * llAspect;
    float llHoriz = sqrt(llX * llX + llZ * llZ) / max(sqrt(llX * llX + llZ * llZ + llY * llY), 0.0001);
    float llDist = FogEnvironmentalEnd * llHoriz;
    return clamp((llDist - FogEnvironmentalStart) / max(FogEnvironmentalEnd - FogEnvironmentalStart, 0.0001), 0.0, 1.0);
}

out vec4 fragColor;

const float TAU = 6.28318530718;
const int MAX_ITER = 5;

float p_time;
float p_skyPitch;
float p_skyYaw;
float p_tanHalfFov;
float p_aspect;
float p_intensity;
float p_scale;
vec3 p_tint;

vec3 getSkyDirection(vec3 viewDirection) {
    float pitchCos = cos(p_skyPitch);
    float pitchSin = sin(p_skyPitch);
    vec3 pitchedDirection = normalize(vec3(
            viewDirection.x,
            viewDirection.y * pitchCos + viewDirection.z * pitchSin,
            viewDirection.z * pitchCos - viewDirection.y * pitchSin
    ));
    float yawCos = cos(p_skyYaw);
    float yawSin = sin(p_skyYaw);
    return normalize(vec3(
            pitchedDirection.x * yawCos + pitchedDirection.z * yawSin,
            pitchedDirection.y,
            pitchedDirection.z * yawCos - pitchedDirection.x * yawSin
    ));
}

float fullSkyAmount(float skyHeight, float amount) {
    float lowerSky = 1.0 - smoothstep(-0.18, 0.18, skyHeight);
    float enabled = smoothstep(0.02, 0.18, amount);
    return clamp(mix(amount, max(amount, 0.96), lowerSky * enabled), 0.0, 1.0);
}

vec3 aquaColor(vec3 worldDirection) {
    float skyHeight = abs(worldDirection.y);
    vec2 uv = worldDirection.xz / max(0.36 + skyHeight, 0.32);
    vec2 p = mod((uv * (1.35 * p_scale) + vec2(p_time * 0.018, -p_time * 0.012)) * TAU, TAU) - 250.0;
    vec2 i = p;
    float c = 1.0;
    float inten = 0.005;
    float localTime = p_time * 0.45 + 23.0;

    for (int n = 0; n < MAX_ITER; n++) {
        float t = localTime * (1.0 - (3.5 / float(n + 1)));
        i = p + vec2(cos(t - i.x) + sin(t + i.y), sin(t - i.y) + cos(t + i.x));
        c += 1.0 / length(vec2(p.x / (sin(i.x + t) / inten), p.y / (cos(i.y + t) / inten)));
    }

    c /= float(MAX_ITER);
    c = 1.17 - pow(c, 1.4);
    vec3 color = vec3(pow(abs(c), 8.0));
    color = clamp(color + vec3(0.0, 0.35, 0.50), 0.0, 1.0);

    float zenith = 1.0 - smoothstep(0.86, 1.0, skyHeight);
    vec3 base = mix(vec3(0.02, 0.06, 0.10), vec3(0.04, 0.18, 0.26), smoothstep(0.0, 0.72, skyHeight));
    return mix(base, color, zenith);
}

void main() {
    p_time = time * clamp(params.y * 10.0, 0.1, 50.0);
    p_skyPitch = cameraData.y;
    p_skyYaw = cameraData.x;
    p_tanHalfFov = tan(radians(cameraData.z) * 0.5);
    p_aspect = resolution.x / resolution.y;
    p_intensity = params.w;
    p_scale = clamp(params.z / 5.0, 0.2, 4.0);
    p_tint = max(tintColor.rgb, vec3(0.02));

    vec2 uvIn = gl_FragCoord.xy / resolution;
    vec2 ndc = uvIn * 2.0 - 1.0;
    vec3 viewDirection = normalize(vec3(ndc.x * p_aspect * p_tanHalfFov, ndc.y * p_tanHalfFov, -1.0));
    vec3 skyDirection = getSkyDirection(viewDirection);
    vec3 shaderColor = aquaColor(skyDirection) * p_tint * (0.4 + p_intensity);
    float amount = clamp(max(p_intensity, 0.0) * 0.84, 0.0, 1.0);
    float coverage = fullSkyAmount(skyDirection.y, amount);

    fragColor = vec4(clamp(shaderColor, 0.0, 1.0), coverage * clamp(params.x, 0.0, 1.0));
    fragColor.rgb = mix(fragColor.rgb, FogColor.rgb, lookstarFogFactor() * FogColor.a);
}