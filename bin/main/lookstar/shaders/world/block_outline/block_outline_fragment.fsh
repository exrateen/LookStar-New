#version 150

in vec2 texCoord;
out vec4 fragColor;

layout (std140) uniform Uniforms {
    mat4 uMatrix;
    vec2 screenSize;
    float time;
    float alpha;
    vec4 baseColor;
    vec4 effectParams;
};

float plasmaValue(vec2 uv, float t) {
    float v = 0.0;
    v += sin(uv.x * 10.0 + t);
    v += sin((uv.y * 10.0 + t) * 0.5);
    v += sin((uv.x * 10.0 + uv.y * 10.0 + t) * 0.5);

    vec2 c = uv * 10.0 - vec2(5.0);
    v += sin(sqrt(c.x * c.x + c.y * c.y + 1.0) + t);

    c = uv * 10.0 - vec2(5.0 + sin(t * 0.5) * 3.0, 5.0 + cos(t * 0.7) * 3.0);
    v += sin(sqrt(c.x * c.x + c.y * c.y + 1.0) + t * 1.5);
    return v * 0.2;
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

vec4 renderPlasma(vec2 uv) {
    float t = time * 0.8;
    float p = plasmaValue(uv, t);

    vec3 base = baseColor.rgb;
    float baseHue = 0.0;
    float baseVal = max(max(base.r, base.g), base.b);

    if (baseVal > 0.0) {
        float minVal = min(min(base.r, base.g), base.b);
        if (base.r >= base.g && base.r >= base.b) {
            baseHue = (base.g - base.b) / (baseVal - minVal + 0.001);
        } else if (base.g >= base.r && base.g >= base.b) {
            baseHue = 2.0 + (base.b - base.r) / (baseVal - minVal + 0.001);
        } else {
            baseHue = 4.0 + (base.r - base.g) / (baseVal - minVal + 0.001);
        }
        baseHue /= 6.0;
        if (baseHue < 0.0) baseHue += 1.0;
    }

    float flowHue = baseHue + p * 0.15 + sin(time * 0.3) * 0.05;
    float flowSat = 0.7 + sin(p * 3.14159) * 0.3;
    float flowVal = 0.8 + p * 0.4;

    vec3 color = hsv2rgb(vec3(flowHue, flowSat, flowVal));
    float glow = pow(abs(sin(p * 3.14159 * 2.0)), 2.0) * 0.5;
    color += baseColor.rgb * glow;
    color *= 0.8 + sin(time * 2.0 + p * 5.0) * 0.2;
    color = clamp(color, 0.0, 1.0);

    float finalAlpha = alpha * (0.3 + abs(sin(p * 3.14159)) * 0.4);
    return vec4(color, finalAlpha);
}

float nebulaRandom(vec2 pos) {
    return fract(sin(dot(pos.xy, vec2(13.9898, 78.233))) * 43758.5453123);
}

float nebulaNoise(vec2 pos) {
    vec2 i = floor(pos);
    vec2 f = fract(pos);
    float a = nebulaRandom(i + vec2(0.0, 0.0));
    float b = nebulaRandom(i + vec2(1.0, 0.0));
    float c = nebulaRandom(i + vec2(0.0, 1.0));
    float d = nebulaRandom(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float nebulaFbm(vec2 pos, float t) {
    float v = 0.0;
    float a = 0.5;
    vec2 shift = vec2(100.0);
    mat2 rot = mat2(cos(0.5), sin(0.5), -sin(0.5), cos(0.5));
    for (int i = 0; i < 5; i++) {
        float dir = mod(float(i), 2.0) > 0.5 ? 1.0 : -1.0;
        v += a * nebulaNoise(pos + dir * t * 0.3);
        pos = rot * pos * 2.0 + shift;
        a *= 0.5;
    }
    return v;
}

vec4 renderNebula(vec2 uv) {
    vec2 p = (uv * 2.0 - 1.0) * 3.0;

    vec2 q;
    q.x = nebulaFbm(p, time * 0.8);
    q.y = nebulaFbm(p + vec2(1.0), time * 0.6);

    vec2 r;
    r.x = nebulaFbm(p + q + vec2(1.7, 1.2), time * 0.7);
    r.y = nebulaFbm(p + q + vec2(8.3, 2.8), time * 0.9);

    float f = nebulaFbm(p + r, time);

    vec3 color1 = baseColor.rgb * 1.4;
    vec3 color2 = baseColor.rgb * 0.5;
    vec3 color3 = vec3(baseColor.r * 0.4, baseColor.g * 0.3, baseColor.b * 1.4);

    vec3 color = mix(color1, color2, clamp((f * f) * 4.0, 0.0, 1.0));
    color = mix(color, color1, clamp(length(q), 0.0, 1.0));
    color = mix(color, color3, clamp(abs(r.x), 0.0, 1.0));
    color = (f * f * f + 0.6 * f * f + 0.5 * f) * color;
    color = clamp(color * 1.8, 0.0, 1.0);

    return vec4(color, alpha * (0.15 + f * 0.25));
}

float starfieldField(vec3 p) {

    float strength =
    7.0
    + 0.03 *
    log(1.e-6 + fract(sin(time * 0.1) * 4373.11));

    float accum = 0.0;
    float prev = 0.0;
    float tw = 0.0;

    float mag = dot(p, p);

    p =
    abs(p) / mag
    + vec3(
    -0.5,
    -0.8 + 0.08 * sin(time * 0.17 + 2.0),
    -1.1 + 0.12 * cos(time * 0.11)
    );

    float w = exp(0.0);

    accum +=
    w *
    exp(
        -strength *
        pow(abs(mag - prev), 2.3)
    );

    tw += w;
    prev = mag;

    // меньше blobs но звёзды остаются
    return max(0.0, 4.2 * accum / tw - 0.82);
}

vec4 renderStarfield(vec2 uvIn) {

    vec2 uv =
    uvIn * 2.0 - 1.0;

    // УБРАН loop через cos()
    float speed = 0.0085;

    float rotTime =
    time * 0.035;

    mat2 rotXz =
    mat2(
    cos(0.9 + rotTime * 0.2),
    sin(0.9 + rotTime * 0.2),

    -sin(0.9 + rotTime * 0.2),
    cos(0.9 + rotTime * 0.2)
    );

    mat2 rotYz =
    mat2(
    cos(-0.6 + rotTime * 0.15),
    sin(-0.6 + rotTime * 0.15),

    -sin(-0.6 + rotTime * 0.15),
    cos(-0.6 + rotTime * 0.15)
    );

    float axy =
    0.9 + rotTime;

    mat2 rotXy =
    mat2(
    cos(axy),
    sin(axy),

    -sin(axy),
    cos(axy)
    );

    vec3 dir =
    vec3(uv * 0.900, 1.0);

    vec3 from =
    vec3(0.0);

    vec3 forward =
    vec3(0.0, 0.0, 1.0);

    // плавный бесконечный drift
    from.x +=
    1.8 * cos(time * 0.006)
    + time * 0.0007;

    from.y +=
    1.8 * sin(time * 0.004)
    + time * 0.0005;

    from.z +=
    time * 0.0035;

    dir.xy *= rotXy;
    forward.xy *= rotXy;

    dir.xz *= rotXz;
    forward.xz *= rotXz;

    dir.yz *= rotYz;
    forward.yz *= rotYz;

    from.xy *= -rotXy;
    from.xz *= rotXz;
    from.yz *= rotYz;

    float zoom =
    time * speed;

    from +=
    forward * zoom;

    // БЕЗ visible gif-loop
    float sampleShift =
    fract(zoom * 0.13);

    float zoffset =
    -sampleShift * 0.22;

    float s = 0.24;
    float s3 = s + 0.390 / 2.0;

    vec3 v =
    vec3(0.0);

    vec3 backCol =
    vec3(0.0);

    for (int r = 0; r < 5; r++) {

        vec3 p2 =
        from + (s + zoffset) * dir;

        vec3 p3 =
        from + (s3 + zoffset) * dir;

        // tile больше => loop менее заметен
        p2 =
        abs(
            vec3(1.25)
            - mod(p2, vec3(2.5))
        );

        p3 =
        abs(
            vec3(1.25)
            - mod(p3, vec3(2.5))
        );

        float t3 =
        starfieldField(p3);

        float pa = 0.0;
        float a = 0.0;

        for (int i = 0; i < 14; i++) {

            p2 =
            abs(p2)
            / dot(p2, p2)
            - 0.79;

            float d =
            abs(length(p2) - pa);

            a +=
            i > 7
            ? min(12.0, d)
            : d;

            pa = length(p2);
        }

        // ВОЗВРАЩАЕМ яркость звёзд
        a *= a * a;

        float fade =
        pow(
            0.560,
            max(
                0.0,
                float(r) - sampleShift
            )
        );

        v += fade;

        if (r == 0)
        fade *= 1.0 - sampleShift;

        if (r == 4)
        fade *= sampleShift;

        // ЯРКИЕ STARS
        v +=
        vec3(
        s,
        s * s,
        s * s * s * s
        )
        * a
        * 0.0032
        * fade;

        // softer nebula
        float nebula =
        smoothstep(
            0.15,
            1.2,
            t3
        );

        backCol +=
        vec3(
        0.35 * nebula * nebula,
        0.18 * nebula,
        0.8 * t3
        ) * fade;

        s += 0.390;
        s3 += 0.390;
    }

    v =
    mix(
        vec3(length(v)),
        v,
        0.82
    );

    vec4 result =
    vec4(v * 0.0105, 1.0)
    + vec4(backCol * 0.045, 1.0);

    // мягкий tint
    result.rgb =
    mix(
        result.rgb,
        result.rgb
        * baseColor.rgb
        * 1.25,
        0.35
    );

    return vec4(
    result.rgb,
    alpha * 0.42
    );
}

const vec3 cobwebEps =
vec3(0.001, 0.0, 0.0);

const float cobwebSq =
0.70710678;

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
    return normalize(o - vec3(cobwebCell(p - cobwebEps), cobwebCell(p - cobwebEps.zxy), cobwebCell(p - cobwebEps.yzx)));
}

vec4 renderCobweb(vec2 uv) {
    vec2 p = uv * 2.0 - 1.0;
    vec2 m = vec2(sin(time * 0.3) * 0.3, cos(time * 0.2) * 0.3);

    vec3 origin = vec3(0.0, 0.0, time * 0.5);
    vec3 shift = vec3(m, 0.0);
    vec3 b = vec3(0.0);
    vec3 dir = vec3(p, 1.0) / 32.0;
    vec3 t = vec3(0.5);

    for (int i = 0; i < 64; ++i) {
        float h = cobwebCell(b + shift + origin);
        b += h * 10.0 * dir;
        t += h;
    }

    t /= 64.0;
    vec3 normal = cobwebNormal(b + shift + origin);
    float x = dot(normal, t);

    t = (t + pow(x, 4.0)) * (1.0 - t * 0.01) * baseColor.rgb;
    t *= b.z * 0.125;

    float vignette = 1.0 - length(p * 0.5);
    return vec4(t * 3.0 * vignette, alpha * 0.7);
}

vec4 renderSolid(vec2 uv) {
    vec2 edgeUv = abs(uv - 0.5) * 2.0;
    float edge = pow(max(edgeUv.x, edgeUv.y), 10.0);
    vec3 color = mix(baseColor.rgb, baseColor.rgb * 1.5, edge);
    return vec4(color, alpha);
}

void main() {
    int effectMode = int(effectParams.x + 0.5);

    if (effectMode == 1) {
        fragColor = renderNebula(texCoord);
    } else if (effectMode == 2) {
        fragColor = renderStarfield(texCoord);
    } else if (effectMode == 3) {
        fragColor = renderCobweb(texCoord);
    } else if (effectMode == 4) {
        fragColor = renderSolid(texCoord);
    } else {
        fragColor = renderPlasma(texCoord);
    }
}
