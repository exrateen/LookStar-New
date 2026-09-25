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

float p_time;
vec3 p_cameraPosition;
float p_skyPitch;
float p_skyYaw;
float p_tanHalfFov;
float p_aspect;
float p_intensity;
float p_scale;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

float hash(float p) {
    return fract(sin(p * 91.3458) * 47453.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);

    return mix(
            mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
            mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
            u.y
    );
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.55;

    for (int i = 0; i < 5; i++) {
        value += noise(p) * amplitude;
        p = mat2(1.62, 1.10, -1.10, 1.62) * p + vec2(18.7, 7.3);
        amplitude *= 0.52;
    }

    return value;
}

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
    return clamp(mix(amount, max(amount, 0.97), lowerSky * enabled), 0.0, 1.0);
}

vec3 overcastSky(vec3 worldDirection) {
    float skyHeight = clamp(worldDirection.y * 0.5 + 0.5, 0.0, 1.0);
    vec2 cameraDrift = p_cameraPosition.xz * 0.0009;
    vec2 cloudUv = (worldDirection.xz / max(0.28 + abs(worldDirection.y), 0.24)) * p_scale;
    cloudUv += cameraDrift + vec2(p_time * 0.012, -p_time * 0.009);

    float broadClouds = fbm(cloudUv * 1.55);
    float tornClouds = fbm(cloudUv * 4.15 + broadClouds * 1.70);
    float stormVeins = fbm(cloudUv * vec2(9.0, 2.1) + vec2(p_time * -0.04, p_time * 0.01));
    float cloudMass = smoothstep(0.24, 0.88, broadClouds * 0.78 + tornClouds * 0.50);
    float underside = 1.0 - smoothstep(0.48, 0.96, skyHeight);
    float horizonMist = 1.0 - smoothstep(0.02, 0.52, skyHeight);

    vec3 horizon = vec3(0.28, 0.31, 0.33);
    vec3 zenith = vec3(0.055, 0.065, 0.085);
    vec3 base = mix(horizon, zenith, smoothstep(0.0, 1.0, skyHeight));
    vec3 cloudLight = vec3(0.35, 0.37, 0.39);
    vec3 cloudDark = vec3(0.035, 0.040, 0.055);
    vec3 clouds = mix(cloudLight, cloudDark, cloudMass * (0.60 + underside * 0.48));

    float streakShadow = fbm(cloudUv * vec2(0.65, 2.4) + vec2(0.0, p_time * 0.035));
    vec3 sky = mix(base, clouds, 0.58 + cloudMass * 0.34);
    sky *= 0.58 + streakShadow * 0.13 - stormVeins * underside * 0.13;
    sky = mix(sky, vec3(0.30, 0.33, 0.35), horizonMist * 0.24);

    return sky;
}

float lightningPulse() {
    float stormTime = p_time * 3.20;
    float cell = floor(stormTime);
    float local = fract(stormTime);
    float strike = step(0.58, hash(cell));
    float firstFlash = exp(-local * 28.0);
    float secondFlash = exp(-abs(local - 0.16) * 36.0) * 0.55;
    float afterGlow = exp(-abs(local - 0.32) * 18.0) * 0.22;

    return strike * clamp(firstFlash + secondFlash + afterGlow, 0.0, 1.0);
}

float lightningBolt(vec3 worldDirection, float pulse) {
    if (pulse <= 0.001 || worldDirection.y < 0.05) {
        return 0.0;
    }

    float stormCell = floor(p_time * 3.20);
    float anchor = mix(-0.62, 0.62, hash(stormCell + 3.1));
    vec2 uv = vec2(worldDirection.x - anchor, worldDirection.y - 0.18);
    uv.x += sin(uv.y * 28.0 + hash(stormCell + 9.2) * 6.2831) * 0.022;
    uv.x += sin(uv.y * 57.0 + p_time * 0.85) * 0.010;

    float mainBolt = (1.0 - smoothstep(0.006, 0.030, abs(uv.x))) * smoothstep(0.02, 0.22, uv.y)
            * (1.0 - smoothstep(0.76, 1.02, uv.y));
    float branchA = (1.0 - smoothstep(0.004, 0.022, abs(uv.x - uv.y * 0.34 + 0.13)))
            * smoothstep(0.20, 0.36, uv.y) * (1.0 - smoothstep(0.36, 0.56, uv.y));
    float branchB = (1.0 - smoothstep(0.004, 0.020, abs(uv.x + uv.y * 0.27 - 0.16)))
            * smoothstep(0.34, 0.48, uv.y) * (1.0 - smoothstep(0.48, 0.68, uv.y));

    return clamp((mainBolt + branchA * 0.55 + branchB * 0.42) * pulse, 0.0, 1.0);
}

void main() {
    p_time = time * clamp(params.y * 10.0, 0.1, 50.0);
    p_cameraPosition = vec3(0.0);
    p_skyPitch = cameraData.y;
    p_skyYaw = cameraData.x;
    p_tanHalfFov = tan(radians(cameraData.z) * 0.5);
    p_aspect = resolution.x / resolution.y;
    p_intensity = params.w;
    p_scale = clamp(params.z / 5.0, 0.2, 4.0);

    vec2 uvIn = gl_FragCoord.xy / resolution;
    vec2 ndc = uvIn * 2.0 - 1.0;
    vec3 viewDirection = normalize(vec3(ndc.x * p_aspect * p_tanHalfFov, ndc.y * p_tanHalfFov, -1.0));
    vec3 skyDirection = getSkyDirection(viewDirection);

    vec3 color = overcastSky(skyDirection) * max(tintColor.rgb, vec3(0.02)) * (0.4 + p_intensity);
    float amount = clamp(max(p_intensity, 0.0) * 0.92, 0.0, 1.0);
    float skyBlend = fullSkyAmount(skyDirection.y, amount);

    float pulse = lightningPulse() * amount;
    float bolt = lightningBolt(skyDirection, pulse);
    float cloudFlash = pulse * smoothstep(0.02, 0.82, skyDirection.y) * (0.35 + fbm(skyDirection.xz * 9.0) * 0.45);
    vec3 lightningColor = vec3(0.76, 0.84, 0.92);
    color += lightningColor * cloudFlash * skyBlend * 0.42;
    color = mix(color, lightningColor, clamp(bolt * skyBlend, 0.0, 0.86));

    float vignette = 1.0 - smoothstep(0.25, 1.35, length(ndc * vec2(0.72, 1.0)));
    color *= mix(0.52, 0.92, vignette);
    color = mix(vec3(dot(color, vec3(0.299, 0.587, 0.114))), color, 0.58);

    fragColor = vec4(color, skyBlend * clamp(params.x, 0.0, 1.0));
    fragColor.rgb = mix(fragColor.rgb, FogColor.rgb, lookstarFogFactor() * FogColor.a);
}