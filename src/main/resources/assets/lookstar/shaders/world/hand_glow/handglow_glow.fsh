#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_glowColor { vec3 glowColor; };
layout(std140) uniform u_radius { float radius; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_glowParams { vec4 params; };

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

out vec4 fragColor;

void main()
{
    vec2 uv = gl_FragCoord.xy / resolution;
    vec4 originalColor = texture(u_colorTexture, uv);
    vec2 texelSize = 1.0 / textureSize(u_depthTexture, 0);

    float centerDepth = texture(u_depthTexture, uv).r;
    float minDepth = 1.0;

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
    bool fillGlow = params.y > 0.5;
    float glowPower = params.z;
    float glowDispersion = params.w;

    float edgeStrength = 0.0;
    float outwardGlow = 0.0;

    int disperseRadius = int(glowDispersion);

    for (int y = -disperseRadius; y <= disperseRadius; y++)
    {
        for (int x = -disperseRadius; x <= disperseRadius; x++)
        {
            if (x == 0 && y == 0) continue;

            vec2 offset = vec2(x, y) * texelSize;
            float neighborDepth = texture(u_depthTexture, uv + offset).r;
            float dist = length(vec2(x, y));

            if (neighborDepth > 0.99 && centerDepth < 0.99)
                edgeStrength += (1.0 / (dist + 0.1));

            if (centerDepth > 0.99 && neighborDepth < 0.99)
            {
                float falloff = 1.0 - (dist / float(disperseRadius));
                falloff = pow(falloff, 2.5);
                outwardGlow += falloff * 0.2;
            }
        }
    }

    edgeStrength = clamp(edgeStrength * 0.15, 0.0, 1.0);
    outwardGlow = clamp(outwardGlow, 0.0, 1.0);

    float pulse = 0.9 + sin(time * 2.0) * 0.1;

    if (centerDepth > 0.99 && outwardGlow > 0.01)
    {
        vec3 glow = glowColor * outwardGlow * glowPower * pulse * radius * 10.0;
        fragColor = vec4(glow, outwardGlow * 0.8);
        return;
    }

    vec3 finalColor;
    if (fillGlow)
    {
        vec3 handGlow = glowColor * radius * 10.0;
        vec3 edgeGlow = glowColor * edgeStrength * glowPower * pulse * 2.5;
        finalColor = mix(originalColor.rgb, handGlow + edgeGlow, 0.75);
    }
    else
    {
        vec3 edgeGlow = glowColor * edgeStrength * glowPower * pulse * radius * 25.0;
        finalColor = originalColor.rgb + edgeGlow;
    }

    fragColor = vec4(finalColor * intensity, mask);
}
