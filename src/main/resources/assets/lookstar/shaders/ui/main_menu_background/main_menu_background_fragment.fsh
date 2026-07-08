#version 150

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uResolutionTime;
};

out vec4 fragColor;

mat2 m(float a) {
    float c = cos(a);
    float s = sin(a);
    return mat2(c, -s, s, c);
}

float map(vec3 p, float time) {
    p.xz *= m(time * 0.4);
    p.xy *= m(time * 0.1);

    vec3 q = p * 2.0 + time;
    return length(p + vec3(sin(time * 0.7))) * log(length(p) + 1.0)
    + sin(q.x + sin(q.z + sin(q.y))) * 0.5
    - 1.0;
}

void main() {
    vec2 resolution = max(uResolutionTime.xy, vec2(1.0));
    float time = uResolutionTime.z;

    vec2 a = gl_FragCoord.xy / resolution.y - vec2(0.9, 0.5);
    vec3 color = vec3(0.0);
    float distance = 2.5;

    for (int i = 0; i <= 5; i++) {
        vec3 p = vec3(0.0, 0.0, 4.0) + normalize(vec3(a, -1.0)) * distance;
        float rz = map(p, time);
        float f = clamp((rz - map(p + 0.1, time)) * 0.5, -0.1, 1.0);
        vec3 light = vec3(0.1, 0.3, 0.4) + vec3(5.0, 2.5, 3.0) * f;
        color = color * light + smoothstep(2.5, 0.0, rz) * 0.6 * light;
        distance += min(rz, 1.0);
    }

    vec3 vignettePosition = vec3(gl_FragCoord.xy / resolution.xy - 0.5, 0.0);
    float vignette = 1.0 - smoothstep(0.15, 0.85, length(vignettePosition.xy));
    color *= 0.58 + vignette * 0.42;

    fragColor = vec4(color, 1.0);
}
