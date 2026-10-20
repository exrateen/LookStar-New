#version 410 core

layout (std140) uniform Uniforms {
    mat4 uProjection;
    vec4 uRect;
    vec4 uRadii;
    float uThickness;
    float uZ;
    vec2 _pad;          // размер фреймбуфера в пикселях
    vec4 uColors[9];
};

out vec2 vUV;
flat out vec2 vPixSize;
flat out vec4 vRadiiPx;
flat out float vThickPx;
flat out float vAlphaMul;

void main() {
    vec2 vertices[4] = vec2[](
            vec2(0.0, 0.0),
            vec2(1.0, 0.0),
            vec2(1.0, 1.0),
            vec2(0.0, 1.0)
    );

    int indices[6] = int[](0, 1, 2, 2, 3, 0);
    vec2 vertex = vertices[indices[gl_VertexID]];

    vec2 fb = _pad;

    // углы прямоугольника -> пиксели фреймбуфера
    vec4 c0 = uProjection * vec4(uRect.xy, uZ, 1.0);
    vec4 c1 = uProjection * vec4(uRect.xy + uRect.zw, uZ, 1.0);
    vec2 a = (c0.xy / c0.w * 0.5 + 0.5) * fb;
    vec2 b = (c1.xy / c1.w * 0.5 + 0.5) * fb;

    // реальный масштаб: GUI-единица -> физический пиксель
    vec2 k = abs(b - a) / max(uRect.zw, vec2(1e-4));
    float s = 0.5 * (k.x + k.y);

    // привязка краёв к сетке пикселей (минимум 1 пиксель)
    vec2 ra = floor(a + 0.5);
    vec2 rb = floor(b + 0.5);
    vec2 sg = vec2(b.x >= a.x ? 1.0 : -1.0, b.y >= a.y ? 1.0 : -1.0);
    rb = ra + sg * max(abs(rb - ra), vec2(1.0));

    vPixSize = abs(rb - ra);

    // толщина: целое число пикселей, недостаток компенсируем альфой
    float tp = uThickness * s;
    float snapped = max(1.0, floor(tp + 0.5));
    vThickPx = snapped;
    vAlphaMul = min(1.0, tp / snapped);

    // радиусы в пикселях, не больше половины меньшей стороны
    vRadiiPx = min(uRadii * s, vec4(min(vPixSize.x, vPixSize.y) * 0.5));

    vUV = vertex;
    vec2 pxPos = mix(ra, rb, vertex);
    gl_Position = vec4(pxPos / fb * 2.0 - 1.0, c0.z / c0.w, 1.0);
}