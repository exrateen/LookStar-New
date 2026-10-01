#version 150

layout (std140) uniform BlurData {
    vec4 uParams;
    vec4 uColor;
};

in vec2 vUV;
out vec4 fragColor;

uniform sampler2D Sampler0;

const int RADIUS = 24;

void main() {
    vec2 uStep = uParams.xy;
    float sigma = max(uParams.z, 0.0001);

    float sum = 0.0;
    float weight = 0.0;

    for (int i = -RADIUS; i <= RADIUS; i++) {
        float offset = float(i);
        float w = exp(-0.5 * offset * offset / (sigma * sigma));
        sum += texture(Sampler0, vUV + uStep * offset).a * w;
        weight += w;
    }

    fragColor = vec4(uColor.rgb, sum / max(weight, 0.0001));
}