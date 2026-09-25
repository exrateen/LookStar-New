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

float hash21(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float starfieldField(vec3 p) {
    float strength = 7.0 + 0.03 * log(1e-6 + fract(sin(time * 0.1) * 4373.11));
    float accum = 0.0;
    float prev = 0.0;
    float tw = 0.0;
    float mag = dot(p, p);
    p = abs(p) / mag + vec3(-0.5, -0.8 + 0.08 * sin(time * 0.17 + 2.0), -1.1 + 0.12 * cos(time * 0.11));
    float w = 1.0;
    accum += w * exp(-strength * pow(abs(mag - prev), 2.3));
    tw += w;
    prev = mag;
    return max(0.0, 4.2 * accum / tw - 0.82);
}

void main() {
    float alpha = params.x;
    float speed = params.y;
    float intensity = params.w;
    vec2 cameraDir = cameraData.xy;
    float fov = cameraData.z;

    vec2 uvIn = gl_FragCoord.xy / resolution.xy;
    vec2 uv = uvIn * 2.0 - 1.0;
    float aspect = resolution.x / resolution.y;

    float tanV = tan(radians(fov) * 0.5);
    vec3 rayV = normalize(vec3(uv.x * tanV * aspect, uv.y * tanV, 1.0));
    vec3 dir = rotY(cameraDir.x) * rotX(cameraDir.y) * rayV;

    float rotTime = time * 0.035;
    float axy = 0.9 + rotTime;

    mat2 rotXz = mat2(
        cos(0.9 + rotTime * 0.2), sin(0.9 + rotTime * 0.2),
       -sin(0.9 + rotTime * 0.2), cos(0.9 + rotTime * 0.2)
    );
    mat2 rotYz = mat2(
        cos(-0.6 + rotTime * 0.15), sin(-0.6 + rotTime * 0.15),
       -sin(-0.6 + rotTime * 0.15), cos(-0.6 + rotTime * 0.15)
    );
    mat2 rotXy = mat2(
        cos(axy), sin(axy),
       -sin(axy), cos(axy)
    );

    vec3 from = vec3(0.0);
    vec3 forward = vec3(0.0, 0.0, 1.0);

    from.x += 1.8 * cos(time * 0.006) + time * 0.0007;
    from.y += 1.8 * sin(time * 0.004) + time * 0.0005;
    from.z += time * 0.0035;

    vec3 d = dir;
    d.xy *= rotXy;
    forward.xy *= rotXy;
    d.xz *= rotXz;
    forward.xz *= rotXz;
    d.yz *= rotYz;
    forward.yz *= rotYz;

    from.xy *= -rotXy;
    from.xz *= rotXz;
    from.yz *= rotYz;

    float zoom = time * speed * 0.0085;
    from += forward * zoom;

    float sampleShift = fract(zoom * 0.13);
    float zoffset = -sampleShift * 0.22;
    float s = 0.24;
    float s3 = s + 0.390 / 2.0;

    vec3 v = vec3(0.0);
    vec3 backCol = vec3(0.0);

    for (int r = 0; r < 5; r++) {
        vec3 p2 = from + (s + zoffset) * d;
        vec3 p3 = from + (s3 + zoffset) * d;

        p2 = abs(vec3(1.25) - mod(p2, vec3(2.5)));
        p3 = abs(vec3(1.25) - mod(p3, vec3(2.5)));

        float t3 = starfieldField(p3);
        float pa = 0.0;
        float a = 0.0;

        for (int i = 0; i < 14; i++) {
            p2 = abs(p2) / dot(p2, p2) - 0.79;
            float d2 = abs(length(p2) - pa);
            a += i > 7 ? min(12.0, d2) : d2;
            pa = length(p2);
        }

        a *= a * a;

        float fade = pow(0.560, max(0.0, float(r) - sampleShift));
        v += fade;

        if (r == 0) fade *= 1.0 - sampleShift;
        if (r == 4) fade *= sampleShift;

        v += vec3(s, s * s, s * s * s * s) * a * 0.0012 * fade;

        float nebula = smoothstep(0.15, 1.2, t3);
        backCol += vec3(0.35 * nebula * nebula, 0.18 * nebula, 0.8 * t3) * fade;

        s += 0.390;
        s3 += 0.390;
    }

    v = mix(vec3(length(v)), v, 0.82);

    vec4 result = vec4(v * 0.0105, 1.0) + vec4(backCol * 0.045, 1.0);
    result.rgb = mix(result.rgb, result.rgb * tintColor.rgb * 1.25, 0.35);

    fragColor = vec4(result.rgb, alpha * 0.42 * intensity);
    fragColor.rgb = mix(fragColor.rgb, FogColor.rgb, lookstarFogFactor() * FogColor.a);
}
