#version 150

layout (std140) uniform BlurData {
    vec4 uParams;
    vec4 uColor;
};

in vec2 vUV;
out vec4 fragColor;

uniform sampler2D Sampler0;

void main() {
    float mask = texture(Sampler0, vUV).a;
    float alpha = clamp(mask * uParams.w * uColor.a, 0.0, 1.0);

    if (alpha <= 0.0) discard;

    fragColor = vec4(uColor.rgb * alpha, alpha);
}