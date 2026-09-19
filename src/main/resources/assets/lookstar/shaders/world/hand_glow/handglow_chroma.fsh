#version 150

layout(std140) uniform u_resolution { vec2 resolution; };
layout(std140) uniform u_intensity { float intensity; };
layout(std140) uniform u_chromaParams { vec4 params; };

uniform sampler2D u_colorTexture;
uniform sampler2D u_depthTexture;

out vec4 fragColor;

vec3 hsv2rgb(vec3 c)
{
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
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
    float chromaSpeed = params.y;
    float chromaSaturation = params.z;
    float chromaBrightness = params.w;

    float hue = fract(uv.y * 0.5 + uv.x * 0.3 + time * chromaSpeed);
    float mytheria = sin(uv.y * 10.0 + time * 3.0) * 0.05;
    hue += mytheria;

    vec3 chromaColor = hsv2rgb(vec3(hue, chromaSaturation, chromaBrightness));
    float pulse = 0.9 + sin(time * 4.0) * 0.1;
    chromaColor *= pulse;

    vec4 effectColor = vec4(chromaColor, 1.0);
    vec4 finalHandColor = mix(originalColor, effectColor, 0.85);

    fragColor = vec4(finalHandColor.rgb * intensity, mask);
}
