#ifdef VULKAN
layout(location = 0) out vec2 uv;
#define VERTEX gl_VertexIndex
#else
out vec2 uv;
#define VERTEX gl_VertexID
#endif

void main() {
    vec2 corner = vec2(float(VERTEX & 1), float(VERTEX >> 1));
#ifdef VULKAN
    uv = vec2(corner.x, 1.0 - corner.y);
#else
    uv = corner;
#endif
    gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);
}
