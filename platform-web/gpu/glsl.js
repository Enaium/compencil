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

const progressiveFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
uniform vec2 size;
uniform int kind;
uniform vec2 p0;
uniform vec2 p1;
uniform float falloff;
uniform float grain;
uniform float maxRadius;
uniform int stopCount;
uniform vec2 stops[16];
uniform float applyGrain;
in vec2 uv;
out vec4 pixel;
float radiusAt(vec2 pixelPos, vec2 uvTop) {
    if (kind == 0) return stops[0].y;
    float t = 0.0;
    if (kind == 1) {
        vec2 dir = p1 - p0;
        t = dot(pixelPos - p0, dir) / max(dot(dir, dir), 0.000001);
    } else if (kind == 2) {
        t = uvTop.y;
    } else if (kind == 3) {
        t = uvTop.x;
    } else {
        t = length(pixelPos - p0) / max(falloff, 0.000001);
    }
    t = clamp(t, 0.0, 1.0);
    int count = max(stopCount, 1);
    if (t <= stops[0].x) return stops[0].y;
    for (int i = 1; i < 16; ++i) {
        if (i >= count) break;
        if (t <= stops[i].x) {
            float span = max(stops[i].x - stops[i - 1].x, 0.00001);
            return mix(stops[i - 1].y, stops[i].y, clamp((t - stops[i - 1].x) / span, 0.0, 1.0));
        }
    }
    return stops[count - 1].y;
}
void main() {
    vec2 uvTop = vec2(uv.x, 1.0 - uv.y);
    vec2 pixelPos = vec2(uv.x * size.x, uvTop.y * size.y);
    float radius = radiusAt(pixelPos, uvTop);
    vec2 offset = vec2(radius / max(size.x, 1.0), radius / max(size.y, 1.0));
    vec4 c = texture(source, uv) * 0.25;
    c += texture(source, uv + vec2(offset.x, 0.0)) * 0.125;
    c += texture(source, uv - vec2(offset.x, 0.0)) * 0.125;
    c += texture(source, uv + vec2(0.0, offset.y)) * 0.125;
    c += texture(source, uv - vec2(0.0, offset.y)) * 0.125;
    c += texture(source, uv + offset) * 0.0625;
    c += texture(source, uv - offset) * 0.0625;
    c += texture(source, uv + vec2(offset.x, -offset.y)) * 0.0625;
    c += texture(source, uv + vec2(-offset.x, offset.y)) * 0.0625;
    if (applyGrain > 0.5 && grain > 0.0 && radius > 0.0) {
        ivec2 ip = ivec2(floor(pixelPos));
        uint hash = uint(ip.x) * 374761393u + uint(ip.y) * 668265263u;
        hash = (hash ^ (hash >> 13u)) * 1274126177u;
        hash = hash ^ (hash >> 16u);
        float amount = grain * (radius / max(maxRadius, 0.0001)) * 64.0;
        float noise = (float(hash & 255u) / 255.0 - 0.5) * amount / 255.0;
        c = vec4(clamp(c.rgb + vec3(noise * c.a), 0.0, 1.0), c.a);
    }
    pixel = c;
}`;

const copyFragment = `#version 300 es
precision highp float;
uniform sampler2D source;
in vec2 uv;
out vec4 pixel;
void main() { pixel = texture(source, uv); }`;

const blendFragment = `#version 300 es
precision highp float;
uniform sampler2D sourceTexture;
uniform sampler2D destinationTexture;
uniform vec4 params;
in vec2 uv;
out vec4 pixel;
float hardLight(float s, float d) {
    return s <= 0.5 ? 2.0 * s * d : 1.0 - 2.0 * (1.0 - s) * (1.0 - d);
}
float softLight(float s, float d) {
    if (s <= 0.5) return d - (1.0 - 2.0 * s) * d * (1.0 - d);
    float x = d <= 0.25 ? ((16.0 * d - 12.0) * d + 4.0) * d : sqrt(d);
    return d + (2.0 * s - 1.0) * (x - d);
}
float blendChannel(int mode, float s, float d) {
    if (mode == 16) return hardLight(d, s);
    if (mode == 17) return min(s, d);
    if (mode == 18) return max(s, d);
    if (mode == 19) {
        if (d == 0.0) return 0.0;
        if (s == 1.0) return 1.0;
        return min(d / (1.0 - s), 1.0);
    }
    if (mode == 20) {
        if (d == 1.0) return 1.0;
        if (s == 0.0) return 0.0;
        return 1.0 - min((1.0 - d) / s, 1.0);
    }
    if (mode == 21) return hardLight(s, d);
    if (mode == 22) return softLight(s, d);
    if (mode == 23) return abs(s - d);
    if (mode == 24) return s + d - 2.0 * s * d;
    return s;
}
float luminance(vec3 c) { return 0.3 * c.r + 0.59 * c.g + 0.11 * c.b; }
vec3 setSat(vec3 c, float saturation) {
    float mn = min(min(c.r, c.g), c.b);
    float mx = max(max(c.r, c.g), c.b);
    if (mx <= mn) return vec3(0.0);
    return (c - vec3(mn)) * (saturation / (mx - mn));
}
void clipColor(inout vec3 c) {
    float lum = luminance(c);
    float mn = min(min(c.r, c.g), c.b);
    float mx = max(max(c.r, c.g), c.b);
    if (mn < 0.0) {
        float denom = lum - mn;
        if (denom != 0.0) c = vec3(lum) + (c - vec3(lum)) * (lum / denom);
    }
    if (mx > 1.0) {
        float denom = mx - lum;
        if (denom != 0.0) c = vec3(lum) + (c - vec3(lum)) * ((1.0 - lum) / denom);
    }
}
vec3 setLum(vec3 c, float lum) {
    vec3 outColor = c + vec3(lum - luminance(c));
    clipColor(outColor);
    return outColor;
}
vec3 nonSeparable(int mode, vec3 s, vec3 d) {
    if (mode == 25) return setLum(setSat(s, max(max(d.r, d.g), d.b) - min(min(d.r, d.g), d.b)), luminance(d));
    if (mode == 26) return setLum(setSat(d, max(max(s.r, s.g), s.b) - min(min(s.r, s.g), s.b)), luminance(d));
    if (mode == 27) return setLum(s, luminance(d));
    return setLum(d, luminance(s));
}
void main() {
    vec4 s = texture(sourceTexture, uv);
    vec4 d = texture(destinationTexture, uv);
    int mode = int(params.x + 0.5);
    if (mode < 0) { pixel = s; return; }
    float srcA = clamp(s.a, 0.0, 1.0);
    float dstA = clamp(d.a, 0.0, 1.0);
    vec3 src = srcA > 0.0001 ? s.rgb / srcA : vec3(0.0);
    vec3 dst = dstA > 0.0001 ? d.rgb / dstA : vec3(0.0);
    float outA = srcA + dstA - srcA * dstA;
    vec3 premul;
    if (mode >= 25) {
        vec3 blended = nonSeparable(mode, src, dst);
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    } else {
        vec3 blended = vec3(
            blendChannel(mode, src.r, dst.r),
            blendChannel(mode, src.g, dst.g),
            blendChannel(mode, src.b, dst.b)
        );
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    }
    if (outA <= 0.0) { pixel = vec4(0.0); return; }
    pixel = vec4(clamp(premul, 0.0, 1.0), outA);
}`;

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
