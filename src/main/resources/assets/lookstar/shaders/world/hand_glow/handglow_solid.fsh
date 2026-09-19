#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_color1 { vec3 color1; };
layout(std140) uniform u_color2 { vec3 color2; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_params { vec4 params; };

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

out vec4 fragColor;

vec3 createVerticalGradient(vec2 coord, vec3 c1, vec3 c2, float t)
{
    float factor = coord.y + t;
    factor = sin(factor * 3.14159 * 2.0) * 0.5 + 0.5;
    return mix(c1, c2, factor);
}

void main()
{
    vec2 uv = gl_FragCoord.xy / resolution;
    vec4 originalColor = texture(u_colorTexture, uv);
    vec2 texelSize = 1.0 / textureSize(u_depthTexture, 0);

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
    float effectAlpha = intensity;

    vec3 gradientColor = createVerticalGradient(uv, color1, color2, time);
    float brightness = 0.85 + sin(time * 6.28318) * 0.15;
    gradientColor *= brightness;

    vec4 effectColor = vec4(gradientColor, 1.0);
    vec4 finalHandColor = mix(originalColor, effectColor, effectAlpha);

    fragColor = vec4(finalHandColor.rgb, mask);
}
