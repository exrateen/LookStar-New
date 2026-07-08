#version 150

in vec3 Position;
in vec2 UV0;


layout (std140) uniform Uniforms {
    mat4 uMatrix;
    vec2 screenSize;
    float time;
    float alpha;
    vec4 baseColor;
    vec4 effectParams;
};

out vec2 texCoord;

void main() {


    gl_Position = uMatrix * vec4(Position, 1.0);


    texCoord = UV0;
}
