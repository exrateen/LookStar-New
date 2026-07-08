#version 410 core

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uRadii;
    float uZ;
    float _pad1;
    vec2 _pad2;
    vec4 uColors[9];
};

in vec2 vUV;
in vec2 vSize;
out vec4 fragColor;

vec4 getSampleColor(vec2 uv) {

    vec2 pos = uv * 2.0;


    int ix = int(clamp(floor(pos.x), 0.0, 1.0));
    int iy = int(clamp(floor(pos.y), 0.0, 1.0));


    vec2 f = fract(pos);


    int i00 = iy * 3 + ix;
    int i10 = iy * 3 + ix + 1;
    int i01 = (iy + 1) * 3 + ix;
    int i11 = (iy + 1) * 3 + ix + 1;


    return mix(
        mix(uColors[i00], uColors[i10], f.x),
        mix(uColors[i01], uColors[i11], f.x),
        f.y
    );
}






















void main() {
    vec2 halfSize = vSize * 0.5;
    vec2 p = vUV * vSize - halfSize;

    vec2 side = step(0.0, p);
    float radius = mix(
        mix(uRadii.z, uRadii.x, side.x),
        mix(uRadii.w, uRadii.y, side.x),
        side.y
    );

    vec2 d = abs(p) - halfSize + radius;
    float dist = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - radius;

    float alpha = 1.0 - smoothstep(-0.5, 0.5, dist);
    if (alpha <= 0.0) discard;

    vec4 color = getSampleColor(vUV);

    float noise = (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;

    fragColor = vec4(color.rgb + noise, color.a * alpha);
}