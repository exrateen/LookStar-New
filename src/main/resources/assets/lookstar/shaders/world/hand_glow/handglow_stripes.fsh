#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_stripesColor1 { vec3 stripesColor1; };
layout(std140) uniform u_stripesColor2 { vec3 stripesColor2; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_stripesParams { vec4 params; };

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
    float stripesSpeed = params.y;
    float stripesWidth = params.z;

    vec2 effectUv = uv;
    effectUv.x *= resolution.x / resolution.y;

    float diagonal = (effectUv.x + effectUv.y + time * stripesSpeed) / stripesWidth;
    float pattern = mod(floor(diagonal), 2.0);

    vec3 col = mix(stripesColor1, stripesColor2, pattern);
    vec4 effectColor = vec4(col, 1.0);
    vec4 finalHandColor = mix(originalColor, effectColor, 0.85);

    fragColor = vec4(finalHandColor.rgb * intensity, mask);
}
