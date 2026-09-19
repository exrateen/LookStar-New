#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_glassParams { vec4 params; };
layout(std140) uniform u_glassExtra { vec4 extra; };

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

out vec4 fragColor;

#define PI 3.14159265

vec4 liquidGlassBlur(sampler2D tex, vec2 uv, float dir, float qual, float size)
{
    vec2 radius = (size / resolution.y) / resolution;
    vec4 color = texture(tex, uv);
    float total = 1.0;
    for (float d = 0.0; d < PI; d += PI / dir)
    {
        for (float i = 1.0 / qual; i <= 1.0; i += 1.0 / qual)
        {
            vec2 offset = vec2(cos(d), sin(d)) * radius * i;
            color += texture(tex, uv + offset);
            total += 1.0;
        }
    }
    return color / total;
}

vec4 matteBlur(sampler2D tex, vec2 uv, float blurRadius)
{
    const float TAU = 6.28318530718;
    vec2 radius = blurRadius / resolution.xy;
    vec4 blur = texture(tex, uv);
    float step = TAU / 16.0;
    for (float d = 0.0; d < TAU; d += step)
    {
        for (float i = 0.2; i <= 1.0; i += 0.2)
        {
            blur += texture(tex, uv + vec2(cos(d), sin(d)) * radius * i);
        }
    }
    blur /= 81.0;
    return blur;
}

vec2 glassDistortion(vec2 uv, float time, float strength)
{
    float d1 = sin(uv.y * 10.0 + time * 2.0) * 0.01 * strength;
    float d2 = cos(uv.x * 8.0 - time * 1.5) * 0.01 * strength;
    vec2 center = vec2(0.5, 0.5);
    vec2 toCenter = uv - center;
    float dist = length(toCenter);
    vec2 radial = toCenter * sin(dist * 15.0 - time * 3.0) * 0.005 * strength;
    return vec2(d1 + radial.x, d2 + radial.y);
}

void main()
{
    vec2 uv = gl_FragCoord.xy / resolution;
    vec2 texelSize = 1.0 / textureSize(u_depthTexture, 0);

    float minDepth = 1.0;
    float centerDepth = texture(u_depthTexture, uv).r;
    for (int y = -1; y <= 1; y++)
    {
        for (int x = -1; x <= 1; x++)
        {
            vec2 offset = vec2(x, y) * texelSize;
            float neighborDepth = texture(u_depthTexture, uv + offset).r;
            minDepth = min(minDepth, neighborDepth);
        }
    }

    float mask = smoothstep(0.99, 0.98, minDepth);
    if (mask < 0.01)
    {
        fragColor = vec4(0.0);
        return;
    }

    float time = params.x;
    float blurSize = params.y;
    float quality = params.z;
    float direction = params.w;
    float refraction = extra.x;
    float glassOpacity = extra.y;
    bool enableChromatic = extra.z > 0.5;
    bool enableDistortion = extra.w > 0.5;

    vec2 distortedUV = uv;
    if (enableDistortion)
        distortedUV += glassDistortion(uv, time, refraction);

    vec4 handColor = texture(u_colorTexture, distortedUV);

    vec3 glassColor;
    if (centerDepth < 0.99)
    {
        glassColor = liquidGlassBlur(u_colorTexture, distortedUV, direction, quality, blurSize).rgb;
        if (enableChromatic)
        {
            float aberration = 0.003 * refraction;
            float r = liquidGlassBlur(u_colorTexture, distortedUV + vec2(aberration, 0.0), direction, quality, blurSize * 0.5).r;
            float b = liquidGlassBlur(u_colorTexture, distortedUV - vec2(aberration, 0.0), direction, quality, blurSize * 0.5).b;
            glassColor.r = r;
            glassColor.b = b;
        }
        glassColor *= 1.0;
    }
    else
    {
        glassColor = handColor.rgb;
    }

    float edgeStrength = 0.0;
    for (int y = -1; y <= 1; y++)
    {
        for (int x = -1; x <= 1; x++)
        {
            if (x == 0 && y == 0) continue;
            vec2 offset = vec2(x, y) * texelSize;
            float neighborDepth = texture(u_depthTexture, uv + offset).r;
            if (neighborDepth > 0.99 && centerDepth < 0.99)
            {
                float dist = length(vec2(x, y));
                edgeStrength += (1.0 / (dist + 0.1));
            }
        }
    }
    edgeStrength = clamp(edgeStrength * 0.1, 0.0, 1.0);

    vec3 highlight = vec3(1.0) * edgeStrength * 0.3;
    glassColor += highlight;

    float reflection = sin(time * 2.0 + uv.x * 20.0) * 0.5 + 0.5;
    reflection *= sin(time * 1.5 + uv.y * 15.0) * 0.5 + 0.5;
    glassColor += vec3(reflection * 0.1);

    vec3 finalColor = mix(handColor.rgb, glassColor, 0.7);
    float finalAlpha = mask * (0.3 + glassOpacity * 0.7);

    fragColor = vec4(finalColor * intensity, finalAlpha);
}
