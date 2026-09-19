#version 150

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uResolutionTime;
    vec4 uAccentColor;
    vec4 uColor1;
    vec4 uColor2;
    vec4 uAlphaInfo;
};

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p * 2.07 + vec2(13.7, 7.1);
        a *= 0.5;
    }
    return v;
}

void main() {
    float time = uResolutionTime.z;
    float speed = uResolutionTime.w;
    vec4 accentColor = uAccentColor;
    float alpha = uAlphaInfo.x;

    float t = time * speed;
    vec2 uv = texCoord;

    float d = uv.y;

    vec2 dripUv = vec2(uv.x * 3.2, d * 0.72);

    vec2 q = vec2(fbm(dripUv + vec2(0.0, t * 0.050)),
                  fbm(dripUv + vec2(5.2, 1.3) - vec2(0.0, t * 0.037)));
    vec2 r = vec2(fbm(dripUv + 3.4 * q + vec2(1.7, 9.2) + t * 0.021),
                  fbm(dripUv + 3.4 * q + vec2(8.3, 2.8) - t * 0.016));
    float melt = fbm(dripUv + 3.1 * r);

    float meltDx = fbm(dripUv + vec2(0.035, 0.0) + 3.1 * r) - melt;
    float slope = clamp(abs(meltDx) * 26.0, 0.0, 1.0);

    float fall = exp(-max(d - 0.055, 0.0) / 0.150);

    float bodyMask = pow(clamp(melt * 1.55, 0.0, 1.0), 1.6);
    float body = fall * (0.34 + 0.92 * bodyMask);

    float phase = melt * 2.35 + uv.x * 0.30 + t * 0.030;

    vec3 teal   = uColor1.rgb;
    vec3 cyan   = uColor2.rgb;
    vec3 violet = mix(vec3(0.240, 0.185, 0.560), accentColor.rgb, 0.55);

    vec3 shimmer = mix(teal, cyan, 0.5 + 0.5 * sin(6.28318 * phase));
    shimmer = mix(shimmer, violet, 0.22 * (0.5 + 0.5 * sin(6.28318 * phase + 2.1)));

    vec3 color = shimmer * body;

    float spec = pow(slope, 2.4) * fall * (0.35 + 0.65 * bodyMask);
    color += mix(vec3(0.55, 0.95, 0.88), vec3(1.0), 0.35) * spec * 0.50;

    vec2 flowUv = vec2(uv.x * 1.9, d * 0.30 - t * 0.028);
    float flow = fbm(flowUv + 2.2 * vec2(fbm(flowUv), fbm(flowUv + 4.1)));
    float flowMask = pow(clamp(flow * 1.7 - 0.35, 0.0, 1.0), 2.1);
    float flowFall = 0.30 + 0.70 * exp(-d / 1.05);

    float flowPhase = flow * 2.0 + d * 0.70 + t * 0.024;
    vec3 flowTint = mix(teal, cyan, 0.5 + 0.5 * sin(6.28318 * flowPhase));
    flowTint = mix(flowTint, violet, 0.50 * (0.5 + 0.5 * sin(6.28318 * flowPhase + 1.7)));
    color += flowTint * flowMask * flowFall * 0.62;

    color += vec3(0.006, 0.011, 0.011);

    color += (hash12(uv * 1913.0 + fract(t)) - 0.5) * 0.010;

    color = max(color, vec3(0.0));
    color *= vertexColor.rgb;

    fragColor = vec4(color, alpha);
}
