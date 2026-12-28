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
float pathCoverage(vec2 point, int first, int count, bool evenOdd) {
    if (count == 0) return 1.0;
    float covered = 0.0;
    for (int sampleIndex = 0; sampleIndex < 4; ++sampleIndex) {
        vec2 samplePoint = point + vec2(
            (sampleIndex == 0 || sampleIndex == 2) ? -0.25 : 0.25,
            sampleIndex < 2 ? -0.25 : 0.25
        );
        int winding = 0;
        bool inside = false;
        for (int edgeIndex = 0; edgeIndex < count; ++edgeIndex) {
            vec4 edge = row(first + edgeIndex);
            vec2 a = edge.xy, b = edge.zw;
            if ((a.y <= samplePoint.y) != (b.y <= samplePoint.y)) {
                float x = a.x + (samplePoint.y - a.y) * (b.x - a.x) / (b.y - a.y);
                if (x > samplePoint.x) {
                    if (evenOdd) inside = !inside;
                    else winding += b.y > a.y ? 1 : -1;
                }
            }
        }
        if (evenOdd ? inside : winding != 0) covered += 0.25;
    }
    return covered;
}
vec4 paint(vec2 local, vec4 brush, vec4 axes) {
    if (brush.x == 0.0) return vec4(1);
    int first = int(brush.y), count = int(brush.z);
    if (count == 0) return vec4(0);
    vec2 delta = local - axes.xy;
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
        vec4 info = row(i + 2);
        if (info.y == 0.0) {
            alpha *= coverage(xy - clip.xy, clip.zw, row(i + 1));
        } else {
            vec4 path = row(i + 1);
            if (path.y > 0.0) {
                if (xy.x < clip.x - 0.5 || xy.y < clip.y - 0.5 ||
                    xy.x > clip.x + clip.z + 0.5 || xy.y > clip.y + clip.w + 0.5) {
                    alpha = 0.0;
                } else {
                    alpha *= pathCoverage(xy, int(path.x), int(path.y), path.z != 0.0);
                }
            } else {
                alpha = 0.0;
            }
        }
        if (alpha <= 0.0) break;
    }
    if (shape.w == 3.0) {
        // Layer targets are premultiplied; WebGL framebuffer rows run bottom-up.
        vec4 sampleColor = texture(image, vec2(st.x, 1.0 - st.y));
        float layerAlpha = row(index + 2).a * alpha;
        pixel = vec4(sampleColor.rgb * layerAlpha, sampleColor.a * layerAlpha);
        return;
    }
    vec2 local = p + row(index + 5).yz;
    vec4 color = row(index + 2) * paint(local, row(index + 3), row(index + 4));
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
uniform vec2 radius;
in vec2 uv;
out vec4 pixel;
void main() {
    vec4 c = texture(source, uv) * 0.25;
    c += texture(source, uv + vec2(texel.x * radius.x, 0.0)) * 0.125;
    c += texture(source, uv - vec2(texel.x * radius.x, 0.0)) * 0.125;
    c += texture(source, uv + vec2(0.0, texel.y * radius.y)) * 0.125;
    c += texture(source, uv - vec2(0.0, texel.y * radius.y)) * 0.125;
    c += texture(source, uv + vec2(texel.x * radius.x, texel.y * radius.y)) * 0.0625;
    c += texture(source, uv - vec2(texel.x * radius.x, texel.y * radius.y)) * 0.0625;
    c += texture(source, uv + vec2(texel.x * radius.x, -texel.y * radius.y)) * 0.0625;
    c += texture(source, uv + vec2(-texel.x * radius.x, texel.y * radius.y)) * 0.0625;
    pixel = c;
}`;

const copyFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
in vec2 uv;
out vec4 pixel;
void main() { pixel = texture(source, uv); }`;

const filterFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
uniform vec2 texel;
uniform vec2 offset;
uniform float kind;
uniform vec4 rows[4];
uniform vec4 bias;
in vec2 uv;
out vec4 pixel;
void main() {
    vec2 sampleUv = uv + vec2(-offset.x * texel.x, offset.y * texel.y);
    if (any(lessThan(sampleUv, vec2(0.0))) || any(greaterThan(sampleUv, vec2(1.0)))) {
        pixel = vec4(0.0);
        return;
    }
    vec4 texelColor = texture(source, sampleUv);
    if (kind < 0.5) { pixel = texelColor; return; }
    float a = texelColor.a;
    vec3 straight = a > 0.0001 ? texelColor.rgb / a : vec3(0.0);
    vec4 c = vec4(straight, a);
    vec4 outColor = clamp(vec4(
        dot(rows[0], c) + bias.x,
        dot(rows[1], c) + bias.y,
        dot(rows[2], c) + bias.z,
        dot(rows[3], c) + bias.w
    ), 0.0, 1.0);
    pixel = vec4(outColor.rgb * outColor.a, outColor.a);
}`;
