#version 150

layout (std140) uniform LyricsData {
    vec4 uText;
    vec4 uAccent;
    vec4 uGlow;
    vec4 uTiming;
    vec4 uGlowColor;
    vec4 uShimmer;
};

in vec2 vTexCoord;
in vec4 vColor;
in float vPxRange;
in vec2 vLocal;

out vec4 fragColor;

uniform sampler2D Sampler0;

const float EDGE_GAMMA = 0.8;
const float MAX_SOFTNESS = 9.0;
const float NOISE_FREQUENCY = 1.35;
const float REVEAL_SWEEP_WEIGHT = 0.62;
const float REVEAL_NOISE_WEIGHT = 0.38;
const float REVEAL_OVERSHOOT = 1.18;
const float REVEAL_LEAD = 0.09;
const float REVEAL_EDGE_WIDTH = 0.085;
const float EXIT_EDGE_WIDTH = 0.07;
const float EXIT_DRIFT = 0.45;
const float SHIMMER_SPEED = 0.55;
const float SHIMMER_WIDTH = 0.16;
const float SHIMMER_SLANT = 0.035;
const float GLOW_FIELD_SCALE = 2.0;
const float GLOW_SHAPE_BASE = 6.0;
const float GLOW_MIN_RADIUS = 0.25;
const float EMBER_GAIN = 1.6;
const float EMBER_LIFT = 0.35;
const float ALPHA_CUTOFF = 0.004;
const float SUNG_TINT = 0.62;
const float SUNG_LIFT = 0.18;
const float FILL_EDGE_WIDTH = 0.045;
const float FILL_EDGE_GAIN = 0.9;
const float GRADIENT_TINT = 0.75;
const float GRADIENT_WAVE_SPEED = 0.35;

float median(vec3 color) {
    return max(min(color.r, color.g), min(max(color.r, color.g), color.b));
}

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 cell = floor(p);
    vec2 local = fract(p);
    local = local * local * (3.0 - 2.0 * local);

    float a = hash21(cell);
    float b = hash21(cell + vec2(1.0, 0.0));
    float c = hash21(cell + vec2(0.0, 1.0));
    float d = hash21(cell + vec2(1.0, 1.0));

    return mix(mix(a, b, local.x), mix(c, d, local.x), local.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float amplitude = 0.5;

    for (int i = 0; i < 4; i++) {
        sum += amplitude * valueNoise(p);
        p *= 2.03;
        amplitude *= 0.5;
    }

    return sum;
}

void main() {
    vec4 glyph = texture(Sampler0, vTexCoord);
    float dist = median(glyph.rgb) - 0.5 + uGlow.w;
    vec2 unitRange = vec2(vPxRange) / vec2(textureSize(Sampler0, 0));
    vec2 screenTexSize = vec2(1.0) / fwidth(vTexCoord);
    float screenPxRange = max(0.5 * dot(unitRange, screenTexSize), 1.0);

    float reveal = clamp(uTiming.x, 0.0, 1.0);
    float leave = clamp(uTiming.y, 0.0, 1.0);
    float glyphScale = max(uText.w, 1.0E-3);
    float frequency = uShimmer.z > 0.0 ? uShimmer.z : NOISE_FREQUENCY;

    vec2 local = vec2(vLocal.x, vLocal.y - uShimmer.w) / glyphScale;
    float along = clamp(vLocal.x / max(uText.y, 1.0E-3), 0.0, 1.0);

    float grain = fbm(local * frequency + vec2(uAccent.a * 17.0, 0.0));
    float exitGrain = fbm(local * frequency * 1.7 - vec2(0.0, uText.z * EXIT_DRIFT));

    float front = reveal * REVEAL_OVERSHOOT - REVEAL_LEAD;
    float threshold = along * REVEAL_SWEEP_WEIGHT + grain * REVEAL_NOISE_WEIGHT;
    float revealMask = smoothstep(threshold - REVEAL_EDGE_WIDTH, threshold, front);
    float revealEdge = revealMask * (1.0 - smoothstep(threshold, threshold + REVEAL_EDGE_WIDTH * 2.0, front));
    revealEdge *= 1.0 - reveal;

    float exitMask = smoothstep(leave - EXIT_EDGE_WIDTH, leave, exitGrain);
    float exitEdge = exitMask * (1.0 - smoothstep(leave, leave + EXIT_EDGE_WIDTH * 2.0, exitGrain));
    exitEdge *= step(0.001, leave);

    float visible = revealMask * exitMask;
    vec3 accent = uAccent.rgb;

    float softness = uGlow.z * mix(MAX_SOFTNESS, 1.0, smoothstep(0.0, 1.0, reveal));
    float alpha = pow(smoothstep(-softness, softness, dist * screenPxRange), EDGE_GAMMA);

    float band = fract(uText.z * SHIMMER_SPEED - along - local.y * SHIMMER_SLANT);
    float shimmer = smoothstep(0.0, SHIMMER_WIDTH, band) * (1.0 - smoothstep(SHIMMER_WIDTH, SHIMMER_WIDTH * 2.0, band));

    float gradientWave = 0.5 + 0.5 * sin((along - uText.z * GRADIENT_WAVE_SPEED) * 3.14159);
    vec3 base = mix(vColor.rgb, accent + vec3(0.12), uTiming.w * GRADIENT_TINT * gradientWave);

    float sung = clamp(uTiming.z, 0.0, 1.0);
    float filled = step(along, sung) * step(0.001, sung);
    vec3 sungColor = mix(base, accent + vec3(SUNG_LIFT), SUNG_TINT);
    base = mix(base, sungColor, filled);
    float fillEdge = (1.0 - smoothstep(0.0, FILL_EDGE_WIDTH, abs(along - sung))) * step(0.001, sung) * step(sung, 0.999);
    base += (accent + vec3(0.5)) * fillEdge * FILL_EDGE_GAIN;

    base += accent * shimmer * uShimmer.y;
    float ember = clamp((revealEdge + exitEdge) * EMBER_GAIN, 0.0, 1.0);
    vec3 rgb = mix(base, accent + vec3(EMBER_LIFT), ember);

    float bodyAlpha = alpha * visible;
    float glow = 0.0;

    if (uGlow.y > 0.0) {
        float outside = clamp(-dist * GLOW_FIELD_SCALE, 0.0, 1.0);
        float shape = GLOW_SHAPE_BASE / max(uGlow.x, GLOW_MIN_RADIUS);
        glow = pow(1.0 - outside, shape) * uGlow.y * uGlowColor.a * visible;
        rgb = mix(uGlowColor.rgb, rgb, alpha);
    }

    float outAlpha = max(bodyAlpha, glow) * vColor.a;

    if (outAlpha <= ALPHA_CUTOFF) {
        discard;
    }

    fragColor = vec4(rgb, outAlpha);
}