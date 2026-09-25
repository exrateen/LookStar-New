#version 150

layout(std140) uniform uTime { float time; };
layout(std140) uniform uResolution { vec2 resolution; };
layout(std140) uniform uColor { vec3 tintColor; };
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

const vec3 cobwebEps = vec3(0.001, 0.0, 0.0);
const float cobwebSq = 0.70710678;

float cobwebCell(vec3 p) {
    vec3 q = abs(mod(p + vec3(cos(p.z * 0.5), cos(p.x * 0.5), cos(p.y * 0.5)), 2.0) - 1.0);
    float a = q.x + q.y + q.z - min(min(q.x, q.y), q.z) - max(max(q.x, q.y), q.z);
    q = vec3(p.x + p.y, p.y + p.z, p.z + p.x) * cobwebSq;
    q = abs(mod(q, 2.0) - 1.0);
    float b = q.x + q.y + q.z - min(min(q.x, q.y), q.z) - max(max(q.x, q.y), q.z);
    return min(a, b);
}

vec3 cobwebNormal(vec3 p) {
    float o = cobwebCell(p);
    return normalize(o - vec3(
        cobwebCell(p - cobwebEps),
        cobwebCell(p - cobwebEps.zxy),
        cobwebCell(p - cobwebEps.yzx)
    ));
}

void main() {
    float alpha = params.x;
    float speed = params.y;
    float scale = params.z;
    float intensity = params.w;
    vec2 uvIn = gl_FragCoord.xy / resolution.xy;
    vec2 uv = uvIn * 2.0 - 1.0;

    vec2 m = vec2(sin(time * 0.3) * 0.3, cos(time * 0.2) * 0.3);

    vec3 origin = vec3(0.0, 0.0, time * 0.5 * speed);
    vec3 shift = vec3(m, 0.0);
    vec3 b = vec3(0.0);
    vec3 d = vec3(uv * 0.5, 1.0) / 32.0;
    vec3 t = vec3(0.5);

    for (int i = 0; i < 64; ++i) {
        float h = cobwebCell(b + shift + origin);
        b += h * 10.0 * d;
        t += h;
    }

    t /= 64.0;
    vec3 normal = cobwebNormal(b + shift + origin);
    float x = dot(normal, t);

    t = (t + pow(x, 4.0)) * (1.0 - t * 0.01) * tintColor.rgb;
    t *= b.z * 0.125;

    float vignette = 1.0 - length(uv * 0.5);
    vec3 col = t * 3.0 * vignette * intensity;

    fragColor = vec4(col, alpha * 0.7);
    fragColor.rgb = mix(fragColor.rgb, FogColor.rgb, lookstarFogFactor() * FogColor.a);
}
