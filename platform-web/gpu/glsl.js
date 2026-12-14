// Copyright (c) 2026 Enaium. MIT license.
const vertex = `#version 300 es
layout(location=0) in vec2 position;
layout(location=1) in vec2 local;
layout(location=2) in vec2 device;
layout(location=3) in vec2 uv;
layout(location=4) in float record;
out highp vec2 p, xy, st;
flat out highp int index;
void main() {
    gl_Position = vec4(position, 0, 1);
    p = local; xy = device; st = uv; index = int(record);
}`;

const fragment = `#version 300 es
precision highp float;
precision highp int;
uniform highp sampler2D records;
uniform sampler2D image;
in vec2 p, xy, st;
flat in int index;
out vec4 pixel;
vec4 row(int i) {
    int width = textureSize(records, 0).x;
    return texelFetch(records, ivec2(i % width, i / width), 0);
}
float coverage(vec2 point, vec2 size, vec4 r) {
    if (min(size.x, size.y) <= 0.0) return 0.0;
    vec2 centered = point - size * 0.5;
    float radius = centered.y < 0.0 ? (centered.x < 0.0 ? r.x : r.y) : (centered.x < 0.0 ? r.w : r.z);
    vec2 q = abs(centered) - size * 0.5 + radius;
    float distance = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    return clamp(0.5 - distance, 0.0, 1.0);
}
vec4 paint(vec4 brush, vec4 axes) {
    if (brush.x == 0.0) return vec4(1);
    int first = int(brush.y), count = int(brush.z);
    if (count == 0) return vec4(0);
    vec2 delta = xy - axes.xy;
    float t = 0.0;
    if (brush.x == 1.0) {
        float len2 = dot(axes.zw, axes.zw);
        if (len2 > 0.0) t = dot(delta, axes.zw) / len2;
    } else if (brush.x == 2.0) {
        if (axes.z > 0.0) t = length(delta) / axes.z;
    } else t = fract(atan(delta.y, delta.x) / 6.283185307 + 0.5 - axes.z / 360.0);
    if (brush.w == 1.0) t = fract(t);
    if (brush.w == 2.0) t = 1.0 - abs(mod(t, 2.0) - 1.0);
    if (count == 1 || t <= 0.0) return row(first + 1);
    if (t >= 1.0) return row(first + count * 2 - 1);
    for (int i = 1; i < count; ++i) {
        int j = first + i * 2;
        float right = row(j).x;
        if (t <= right || i + 1 == count) {
            float left = row(j - 2).x;
            float f = right <= left ? 0.0 : clamp((t - left) / (right - left), 0.0, 1.0);
            return mix(row(j - 1), row(j + 1), f);
        }
    }
    return vec4(0);
}
void main() {
    vec4 shape = row(index), radii = row(index + 1);
    float alpha = coverage(p, shape.xy, radii);
    if (shape.z > 0.0) alpha = max(0.0, alpha - coverage(p - shape.z, shape.xy - 2.0 * shape.z, max(radii - shape.z, 0.0)));
    for (int i = int(row(index + 5).x); i >= 0; i = int(row(i + 2).x)) {
        vec4 clip = row(i);
        alpha *= coverage(xy - clip.xy, clip.zw, row(i + 1));
    }
    vec4 color = row(index + 2) * paint(row(index + 3), row(index + 4));
    if (shape.w != 0.0) {
        vec4 sampleColor = texture(image, st);
        if (shape.w == 1.0) color *= sampleColor; else alpha *= sampleColor.a;
    }
    color.a *= alpha;
    pixel = vec4(color.rgb * color.a, color.a);
}`;

const backdropVertex = `#version 300 es
layout(location=0) in vec2 position;
out vec2 uv;
void main() {
    uv = position * 0.5 + 0.5;
    gl_Position = vec4(position, 0, 1);
}`;

const backdropFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
uniform vec2 texel;
uniform float radius;
in vec2 uv;
out vec4 pixel;
void main() {
    vec4 c = texture(source, uv) * 0.25;
    c += texture(source, uv + vec2(texel.x * radius, 0.0)) * 0.125;
    c += texture(source, uv - vec2(texel.x * radius, 0.0)) * 0.125;
    c += texture(source, uv + vec2(0.0, texel.y * radius)) * 0.125;
    c += texture(source, uv - vec2(0.0, texel.y * radius)) * 0.125;
    c += texture(source, uv + texel * radius) * 0.0625;
    c += texture(source, uv - texel * radius) * 0.0625;
    c += texture(source, uv + vec2(texel.x, -texel.y) * radius) * 0.0625;
    c += texture(source, uv + vec2(-texel.x, texel.y) * radius) * 0.0625;
    pixel = c;
}`;

const copyFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
in vec2 uv;
out vec4 pixel;
void main() { pixel = texture(source, uv); }`;
