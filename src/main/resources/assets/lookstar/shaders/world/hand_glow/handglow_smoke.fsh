#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_smokeColor { vec3 smokeColor; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_smokeParams { vec4 params; };

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

out vec4 fragColor;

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

    vec2 smokeUv = (2.0 * uv - 1.0) * resolution.y / min(resolution.x, resolution.y);
    for (float i = 1.0; i < 10.0; i++)
    {
        smokeUv.x += 0.6 / i * cos(i * 2.5 * smokeUv.y + time);
        smokeUv.y += 0.6 / i * cos(i * 1.5 * smokeUv.x + time);
    }

    float smokePattern = 0.1 / abs(sin(time - smokeUv.y - smokeUv.x));
    vec3 col = smokeColor * smokePattern * intensity;
    vec4 effectColor = vec4(col, 1.0);
    vec4 finalHandColor = mix(originalColor, effectColor, 0.85);

    fragColor = vec4(finalHandColor.rgb, mask);
}
