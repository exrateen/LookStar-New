#version 150

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uResolutionTime;
    vec4 uAccentColor;
    vec4 uColor1;
    vec4 uColor2;
    vec4 uAlphaInfo;
};

out vec2 texCoord;
out vec4 vertexColor;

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
    vertexColor = vec4(1.0);
}
