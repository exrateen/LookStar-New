#version 150

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uResolutionTime;
    vec4 uRayColor;
    vec4 uRaySettings1;
    vec4 uRaySettings2;
    vec4 uRaySettings3;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    float time = mod(uResolutionTime.z * uResolutionTime.w, 1000.0);
    vec2 res = uResolutionTime.xy;
    vec4 rayColor = uRayColor;
    float sourceX = uRaySettings1.x;
    float sourceY = uRaySettings1.y;
    float intensity = uRaySettings1.z;
    float alpha = uRaySettings1.w;
    float rayCount = uRaySettings2.x;
    float distFalloff = uRaySettings2.y;
    float topGlowStrength = uRaySettings2.z;
    float angleOffset = uRaySettings2.w;
    float scale = uRaySettings3.x;
    float thickness = uRaySettings3.y;
    float rayFill = uRaySettings3.z;

    vec2 uv = vec2(texCoord.x, 1.0 - texCoord.y);

    vec2 p = (uv - vec2(sourceX, sourceY)) / scale;
    p.x *= res.x / res.y;

    float angle = atan(p.x, -p.y) + angleOffset;
    float dist = length(p);

    float r1 = sin(angle * rayCount + time);
    float r2 = cos(angle * rayCount * 1.5 - time * 1.3);
    float r3 = sin(angle * rayCount * 0.5 + time * 0.7);

    float rays = (r1 + r2 + r3) / 3.0;
    rays = rays * 0.5 + 0.5;

    rays = smoothstep(0.1 - rayFill * 0.5, 0.9 + rayFill * 0.5, rays);

    float falloff = 1.0 - smoothstep(0.0, distFalloff, dist);

    float totalIntensity = rays * falloff * (uv.y * 0.5 + 0.5);
    float topGulin = (1.0 - uv.y) * 0.8 * topGlowStrength;
    totalIntensity += topGulin;

    totalIntensity *= intensity;

    vec3 col = rayColor.rgb * totalIntensity * rayColor.a;

    col *= smoothstep(0.0, 0.05, uv.y);

    fragColor = vec4(col, totalIntensity * alpha);
}
