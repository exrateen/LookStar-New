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

mat3 rotX(float a) {
    float c = cos(a), s = sin(a);
    return mat3(1.0, 0.0, 0.0,
                0.0,   c,   s,
                0.0,  -s,   c);
}

mat3 rotY(float a) {
    float c = cos(a), s = sin(a);
    return mat3(  c, 0.0,   s,
                0.0, 1.0, 0.0,
                 -s, 0.0,   c);
}

float sat(float v) { return clamp(v, 0.0, 1.0); }

float hash21(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float hash31(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }

float noise2(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
               mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x), f.y);
}

float stars(vec3 d, float fade) {
    vec3 g = d * 156.0, c = floor(g), l = fract(g) - 0.5;
    float h = hash31(c);
    vec2 p = l.xz + l.y * vec2(0.34, -0.27);
    float r = dot(p, p), a = smoothstep(0.982, 1.0, h), ra = smoothstep(0.994, 1.0, h);
    float m = mix(0.55, 1.85, h);
    float co = exp(-r * mix(860.0, 1380.0, h));
    float ha = exp(-r * mix(58.0, 110.0, h));
    float bl = exp(-r * mix(14.0, 28.0, h));
    float ax = (exp(-abs(p.x)*92.0)*exp(-abs(p.y)*10.0)+exp(-abs(p.y)*92.0)*exp(-abs(p.x)*10.0)) * ra;
    vec2 q = mat2(0.7071,-0.7071,0.7071,0.7071) * p;
    float di = (exp(-abs(q.x)*120.0)*exp(-abs(q.y)*16.0)+exp(-abs(q.y)*120.0)*exp(-abs(q.x)*16.0)) * ra * 0.52;
    float mi = exp(-r*1900.0)*smoothstep(0.992,1.0,hash31(c+vec3(19.0,37.0,53.0)));
    float tw = 0.78+0.22*sin(time*920.0+h*71.0+ha*2.6);
    return (co*2.4+ha*0.72+bl*0.20+ax*0.72+di*0.40+mi*1.15)*a*m*tw*fade;
}

vec3 toneMap(vec3 c) { return c / (vec3(1.0) + c * 0.62); }

void main() {
    float alpha = params.x, speed = params.y, scale = params.z, intensity = params.w;
    vec2 cd = cameraData.xy;
    float fov = cameraData.z;

    vec2 uvIn = gl_FragCoord.xy / resolution.xy;
    vec2 uv = uvIn * 2.0 - 1.0;
    float aspect = resolution.x / resolution.y;

    float tanV = tan(radians(fov) * 0.5);
    vec3 rayV = normalize(vec3(uv.x * tanV * aspect, uv.y * tanV, 1.0));
    vec3 d = normalize(rotY(cd.x) * rotX(cd.y) * rayV);

    float fade = smoothstep(-0.18, 0.08, d.y) * (1.0 - smoothstep(0.985, 1.0, d.y) * 0.10);
    if (fade <= 0.001 || intensity <= 0.001) { fragColor = vec4(0.0); return; }

    vec3 picked = max(tintColor.rgb, vec3(0.02));
    vec3 accentA = mix(vec3(0.24, 0.30, 1.00), picked, 0.58);
    vec3 accentB = mix(vec3(0.86, 0.34, 1.00), picked, 0.56);

    float top = smoothstep(-0.10, 0.95, d.y);
    vec2 dome = d.xz * (2.15 + top * 0.72) + d.y * vec2(0.37, -0.29);

    vec3 color = mix(vec3(0.004, 0.006, 0.030), vec3(0.020, 0.030, 0.120), top);
    color += accentA * (0.025 + top * 0.075);

    float drift = time * 0.38;
    float haze = noise2(dome * vec2(2.7, 1.9) + vec2(drift * 0.55, drift * 0.18));
    float haze2 = noise2(dome * vec2(5.6, 3.8) + vec2(-drift * 0.42, drift * 0.27) + d.y * vec2(1.7, -0.8));

    float angle = atan(d.z, d.x);
    float spiral = sin(angle * 2.0 + d.y * 5.4 + drift * 1.42 + haze2 * 3.8) * 0.5 + 0.5;
    float arm = (1.0 - smoothstep(0.00, 0.16, abs(d.y - (0.25 + spiral * 0.30)))) * smoothstep(0.01, 0.88, d.y) * fade;
    float coreGlow = pow(sat(d.y), 2.1) * smoothstep(0.55, 0.95, noise2(dome * 1.34 + vec2(drift * 0.12)));
    float dustLane = smoothstep(0.46, 0.88, haze * 0.42 + haze2 * 0.58) * smoothstep(0.06, 0.82, d.y) * fade;
    float violetCore = pow(sat(1.0 - abs(d.x * 0.26 + d.z * 0.16)), 5.0) * smoothstep(0.18, 0.90, d.y) * fade;
    color += mix(accentA, accentB, spiral) * arm * 1.24;
    color += accentB * dustLane * 0.72;
    color += accentA * coreGlow * 0.54;
    color += vec3(0.72, 0.46, 1.0) * violetCore * 0.34;

    float s = stars(d, smoothstep(0.02, 0.38, d.y));
    float ds = stars(normalize(d + vec3(0.013, -0.006, 0.019)), smoothstep(0.10, 0.62, d.y)) * 0.36;

    vec3 sc = mix(vec3(0.64, 0.76, 1.0), vec3(1.0, 0.66, 1.0), hash31(floor(d * 97.0)));
    sc = mix(sc, vec3(1.0), 0.20);
    color += sc * s * 2.35 + mix(sc, accentB, 0.42) * ds * 1.18 + accentB * (s + ds) * 0.18;

    float sa = arm * 0.32 + dustLane * 0.22 + coreGlow * 0.14 + violetCore * 0.10;
    float oa = clamp((0.19 + sa + s * 0.54 + ds * 0.24) * fade, 0.0, 0.94);
    fragColor = vec4(clamp(toneMap(color * 1.26), 0.0, 1.0), clamp(oa * intensity, 0.0, 1.0));
    fragColor.rgb = mix(fragColor.rgb, FogColor.rgb, lookstarFogFactor() * FogColor.a);
}
