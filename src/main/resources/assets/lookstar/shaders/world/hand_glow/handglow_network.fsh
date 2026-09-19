#version 150

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_color1 { vec4 color; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_params { vec4 params; };

out vec4 fragColor;

#define NUM_LAYERS 3.0
#define S(a,b,t) smoothstep(a,b,t)

float n21(vec2 p) {
    vec3 a = fract(vec3(p.xyx) * vec3(213.897, 653.453, 253.098));
    a += dot(a, a.yzx + 79.76);
    return fract((a.x + a.y) * a.z);
}

vec2 getPos(vec2 id, vec2 offs, float t) {
    float n = n21(id + offs);
    float n1 = fract(n * 10.0);
    float n2 = fract(n * 100.0);
    float a = t + n;
    return offs + vec2(sin(a * n1), cos(a * n2)) * 0.4;
}

float dfLine(vec2 a, vec2 b, vec2 p) {
    vec2 pa = p - a;
    vec2 ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}

float lineValue(vec2 a, vec2 b, vec2 uv) {
    float d = dfLine(a, b, uv);
    float d2 = length(a - b);
    float fade = S(1.5, 0.5, d2) + S(0.05, 0.02, abs(d2 - 0.75));
    return S(0.04, 0.01, d) * fade;
}

float netLayer(vec2 st, float n, float t) {
    vec2 id = floor(st) + n;
    st = fract(st) - 0.5;

    vec2 p[9];
    int index = 0;
    for (float y = -1.0; y <= 1.0; y++) {
        for (float x = -1.0; x <= 1.0; x++) {
            p[index++] = getPos(id, vec2(x, y), t);
        }
    }

    float m = 0.0;
    float sparkle = 0.0;
    for (int i = 0; i < 9; i++) {
        m += lineValue(p[4], p[i], st);
        float d = length(st - p[i]);
        float s = (0.005 / (d * d)) * S(1.0, 0.7, d);
        float pulse = sin((fract(p[i].x) + fract(p[i].y) + t) * 5.0) * 0.4 + 0.6;
        sparkle += s * pulse * pulse * pulse;
    }

    m += lineValue(p[1], p[3], st);
    m += lineValue(p[1], p[5], st);
    m += lineValue(p[7], p[5], st);
    m += lineValue(p[7], p[3], st);
    m += sparkle * ((sin(t + n) + sin(t * 0.1)) * 0.25 + 0.5);
    return m;
}

float getMask(vec2 uv) {
    vec2 texelSize = 1.0 / vec2(textureSize(u_depthTexture, 0));
    float centerDepth = texture(u_depthTexture, uv).r;
    float minDepth = min(centerDepth, texture(u_depthTexture, uv + vec2(texelSize.x, 0.0)).r);
    minDepth = min(minDepth, texture(u_depthTexture, uv - vec2(texelSize.x, 0.0)).r);
    minDepth = min(minDepth, texture(u_depthTexture, uv + vec2(0.0, texelSize.y)).r);
    minDepth = min(minDepth, texture(u_depthTexture, uv - vec2(0.0, texelSize.y)).r);
    return smoothstep(0.99, 0.98, minDepth);
}

void main() {
    vec2 uv = gl_FragCoord.xy / resolution;
    vec4 originalColor = texture(u_colorTexture, uv);
    float mask = getMask(uv);
    if (mask < 0.01) {
        fragColor = vec4(0.0);
        return;
    }

    vec2 st = (uv - 0.5) * 2.0;
    st.x *= resolution.x / resolution.y;
    float t = params.x * 0.1;
    mat2 rot = mat2(cos(t), -sin(t), sin(t), cos(t));
    st *= rot;

    float m = 0.0;
    for (float i = 0.0; i < 1.0; i += 1.0 / NUM_LAYERS) {
        float z = fract(t + i);
        float size = mix(15.0, 1.0, z);
        float fade = S(0.0, 0.6, z) * S(1.0, 0.8, z);
        m += fade * netLayer(st * size, i, params.x);
    }

    float showBase = params.y > 0.5 ? 1.0 : 0.0;
    vec3 col = color.rgb * m;
    col += color.rgb * (-st.y * 0.5) * 0.3;
    col *= 1.0 - dot(st, st) * 0.3;
    if (color.a > 0.5) {
        col *= originalColor.rgb;
    }

    vec3 finalHandColor = mix(originalColor.rgb * showBase, col, 1.0);
    fragColor = vec4(finalHandColor * intensity, mask);
}
