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

out vec2 texCoord;

void main() {
    vec2 positions[6];
    positions[0] = vec2(0.0, 0.0);
    positions[1] = vec2(1.0, 0.0);
    positions[2] = vec2(1.0, 1.0);
    positions[3] = vec2(0.0, 0.0);
    positions[4] = vec2(1.0, 1.0);
    positions[5] = vec2(0.0, 1.0);

    vec2 vertex = positions[gl_VertexID];
    vec2 position = uRect.xy + vertex * uRect.zw;

    gl_Position = uProjection * vec4(position, 0.0, 1.0);
    texCoord = vertex;
}
