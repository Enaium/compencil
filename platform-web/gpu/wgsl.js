// Copyright (c) 2026 Enaium. MIT license.
const shader = `
struct Vertex {
    @builtin(position) position: vec4f,
    @location(0) local: vec2f,
    @location(1) device: vec2f,
    @location(2) uv: vec2f,
    @location(3) @interpolate(flat) index: u32,
};
@vertex fn vs(@location(0) pos: vec2f, @location(1) local: vec2f, @location(2) deviceXY: vec2f,
              @location(3) uv: vec2f, @location(4) record: f32) -> Vertex {
    return Vertex(vec4f(pos, 0, 1), local, deviceXY, uv, u32(record));
}
@group(0) @binding(0) var<storage, read> records: array<vec4f>;
@group(1) @binding(0) var image: texture_2d<f32>;
@group(1) @binding(1) var imageSampler: sampler;
fn coverage(point: vec2f, size: vec2f, r: vec4f) -> f32 {
    if (min(size.x, size.y) <= 0.0) { return 0.0; }
    let centered = point - size * 0.5;
    let radius = select(select(r.z, r.w, centered.x < 0.0), select(r.y, r.x, centered.x < 0.0), centered.y < 0.0);
    let q = abs(centered) - size * 0.5 + radius;
    let distance = length(max(q, vec2f(0))) + min(max(q.x, q.y), 0.0) - radius;
    return clamp(0.5 - distance, 0.0, 1.0);
}
fn pathCoverage(point: vec2f, first: u32, count: u32, evenOdd: bool) -> f32 {
    if (count == 0u) { return 1.0; }
    var covered = 0.0;
    for (var sampleIndex = 0; sampleIndex < 4; sampleIndex++) {
        let sx: f32 = select(-0.25, 0.25, sampleIndex == 1 || sampleIndex == 3);
        let sy: f32 = select(-0.25, 0.25, sampleIndex >= 2);
        let samplePoint = point + vec2f(sx, sy);
        var winding: i32 = 0;
        var inside = false;
        for (var e = 0u; e < count; e++) {
            let edge = records[first + e];
            let a = edge.xy; let b = edge.zw;
            if ((a.y <= samplePoint.y) != (b.y <= samplePoint.y)) {
                let x = a.x + (samplePoint.y - a.y) * (b.x - a.x) / (b.y - a.y);
                if (x > samplePoint.x) {
                    if (evenOdd) { inside = !inside; }
                    else if (b.y > a.y) { winding += 1; } else { winding -= 1; }
                }
            }
        }
        if (select(winding != 0, inside, evenOdd)) { covered += 0.25; }
    }
    return covered;
}
fn paint(local: vec2f, brush: vec4f, axes: vec4f) -> vec4f {
    if (brush.x == 0.0) { return vec4f(1); }
    let first = u32(brush.y); let count = u32(brush.z);
    if (count == 0u) { return vec4f(0); }
    let delta = local - axes.xy;
    var t = 0.0;
    if (brush.x == 1.0) {
        let len2 = dot(axes.zw, axes.zw);
        if (len2 > 0.0) { t = dot(delta, axes.zw) / len2; }
    } else if (brush.x == 2.0) {
        if (axes.z > 0.0) { t = length(delta) / axes.z; }
    } else { t = fract(atan2(delta.y, delta.x) / 6.283185307 + 0.5 - axes.z / 360.0); }
    if (brush.w == 1.0) { t = fract(t); }
    if (brush.w == 2.0) { t = 1.0 - abs((t - 2.0 * floor(t / 2.0)) - 1.0); }
    if (count == 1u || t <= 0.0) { return records[first + 1u]; }
    if (t >= 1.0) { return records[first + count * 2u - 1u]; }
    for (var i = 1u; i < count; i++) {
        let j = first + i * 2u; let right = records[j].x;
        if (t <= right || i + 1u == count) {
            let left = records[j - 2u].x;
            var f = 0.0;
            if (right > left) { f = clamp((t - left) / (right - left), 0.0, 1.0); }
            return mix(records[j - 1u], records[j + 1u], f);
        }
    }
    return vec4f(0);
}
@fragment fn fs(v: Vertex) -> @location(0) vec4f {
    let i = v.index; let shape = records[i]; let radii = records[i + 1u];
    var alpha = coverage(v.local, shape.xy, radii);
    if (shape.z > 0.0) {
        alpha = max(0.0, alpha - coverage(v.local - shape.z, shape.xy - 2.0 * shape.z, max(radii - shape.z, vec4f(0))));
    }
    for (var clip = i32(records[i + 5u].x); clip >= 0; clip = i32(records[u32(clip) + 2u].x)) {
        let bounds = records[u32(clip)];
        let info = records[u32(clip) + 2u];
        if (info.y == 0.0) {
            alpha *= coverage(v.device - bounds.xy, bounds.zw, records[u32(clip) + 1u]);
        } else {
            let path = records[u32(clip) + 1u];
            if (path.y > 0.0) {
                if (v.device.x < bounds.x - 0.5 || v.device.y < bounds.y - 0.5 ||
                    v.device.x > bounds.x + bounds.z + 0.5 || v.device.y > bounds.y + bounds.w + 0.5) {
                    alpha = 0.0;
                } else {
                    alpha *= pathCoverage(v.device, u32(path.x), u32(path.y), path.z != 0.0);
                }
            } else {
                alpha = 0.0;
            }
        }
        if (alpha <= 0.0) { break; }
    }
    if (shape.w == 3.0) {
        // Layer targets are premultiplied and share the top-left texture origin.
        let sampleColor = textureSampleLevel(image, imageSampler, v.uv, 0.0);
        let layerAlpha = records[i + 2u].a * alpha;
        return vec4f(sampleColor.rgb * layerAlpha, sampleColor.a * layerAlpha);
    }
    let local = v.local + records[i + 5u].yz;
    var color = records[i + 2u] * paint(local, records[i + 3u], records[i + 4u]);
    if (shape.w != 0.0) {
        let sampleColor = textureSampleLevel(image, imageSampler, v.uv, 0.0);
        if (shape.w == 1.0) { color *= sampleColor; } else { alpha *= sampleColor.a; }
    }
    color.a *= alpha;
    return vec4f(color.rgb * color.a, color.a);
}`;

const blendShader = `
struct VSOut {
    @builtin(position) pos: vec4f,
    @location(0) uv: vec2f,
};
@vertex fn vs(@builtin(vertex_index) index: u32) -> VSOut {
    var positions = array<vec2f, 4>(vec2f(-1, -1), vec2f(1, -1), vec2f(-1, 1), vec2f(1, 1));
    let p = positions[index];
    var out: VSOut;
    out.pos = vec4f(p, 0, 1);
    out.uv = vec2f(p.x * 0.5 + 0.5, 0.5 - p.y * 0.5);
    return out;
}
struct BlendParams { mode: vec4f };
@group(0) @binding(0) var sourceTexture: texture_2d<f32>;
@group(0) @binding(1) var destinationTexture: texture_2d<f32>;
@group(0) @binding(2) var blendSampler: sampler;
@group(1) @binding(0) var<uniform> params: BlendParams;
fn hardLight(s: f32, d: f32) -> f32 {
    if (s <= 0.5) { return 2.0 * s * d; }
    return 1.0 - 2.0 * (1.0 - s) * (1.0 - d);
}
fn softLight(s: f32, d: f32) -> f32 {
    if (s <= 0.5) { return d - (1.0 - 2.0 * s) * d * (1.0 - d); }
    var x: f32;
    if (d <= 0.25) { x = ((16.0 * d - 12.0) * d + 4.0) * d; }
    else { x = sqrt(d); }
    return d + (2.0 * s - 1.0) * (x - d);
}
fn blendChannel(mode: i32, s: f32, d: f32) -> f32 {
    if (mode == 16) { return hardLight(d, s); }
    if (mode == 17) { return min(s, d); }
    if (mode == 18) { return max(s, d); }
    if (mode == 19) {
        if (d == 0.0) { return 0.0; }
        if (s == 1.0) { return 1.0; }
        return min(d / (1.0 - s), 1.0);
    }
    if (mode == 20) {
        if (d == 1.0) { return 1.0; }
        if (s == 0.0) { return 0.0; }
        return 1.0 - min((1.0 - d) / s, 1.0);
    }
    if (mode == 21) { return hardLight(s, d); }
    if (mode == 22) { return softLight(s, d); }
    if (mode == 23) { return abs(s - d); }
    if (mode == 24) { return s + d - 2.0 * s * d; }
    return s;
}
fn luminance(c: vec3f) -> f32 { return 0.3 * c.x + 0.59 * c.y + 0.11 * c.z; }
fn setSat(c: vec3f, saturation: f32) -> vec3f {
    let mn = min(min(c.x, c.y), c.z);
    let mx = max(max(c.x, c.y), c.z);
    if (mx <= mn) { return vec3f(0.0); }
    return (c - vec3f(mn)) * (saturation / (mx - mn));
}
fn clipColor(cIn: vec3f) -> vec3f {
    var c = cIn;
    let lum = luminance(c);
    let mn = min(min(c.x, c.y), c.z);
    let mx = max(max(c.x, c.y), c.z);
    if (mn < 0.0) {
        let denom = lum - mn;
        if (denom != 0.0) { c = vec3f(lum) + (c - vec3f(lum)) * (lum / denom); }
    }
    if (mx > 1.0) {
        let denom = mx - lum;
        if (denom != 0.0) { c = vec3f(lum) + (c - vec3f(lum)) * ((1.0 - lum) / denom); }
    }
    return c;
}
fn setLum(c: vec3f, lum: f32) -> vec3f {
    return clipColor(c + vec3f(lum - luminance(c)));
}
fn nonSeparable(mode: i32, s: vec3f, d: vec3f) -> vec3f {
    if (mode == 25) {
        return setLum(setSat(s, max(max(d.x, d.y), d.z) - min(min(d.x, d.y), d.z)), luminance(d));
    }
    if (mode == 26) {
        return setLum(setSat(d, max(max(s.x, s.y), s.z) - min(min(s.x, s.y), s.z)), luminance(d));
    }
    if (mode == 27) { return setLum(s, luminance(d)); }
    return setLum(d, luminance(s));
}
@fragment fn fs(v: VSOut) -> @location(0) vec4f {
    let s = textureSampleLevel(sourceTexture, blendSampler, v.uv, 0.0);
    let d = textureSampleLevel(destinationTexture, blendSampler, v.uv, 0.0);
    let mode = i32(params.mode.x + 0.5);
    if (mode < 0) { return s; }
    let srcA = clamp(s.a, 0.0, 1.0);
    let dstA = clamp(d.a, 0.0, 1.0);
    var src = vec3f(0.0);
    if (srcA > 0.0001) { src = s.rgb / srcA; }
    var dst = vec3f(0.0);
    if (dstA > 0.0001) { dst = d.rgb / dstA; }
    let outA = srcA + dstA - srcA * dstA;
    if (outA <= 0.0) { return vec4f(0.0); }
    var premul: vec3f;
    if (mode >= 25) {
        let blended = nonSeparable(mode, src, dst);
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    } else {
        let blended = vec3f(
            blendChannel(mode, src.x, dst.x),
            blendChannel(mode, src.y, dst.y),
            blendChannel(mode, src.z, dst.z)
        );
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    }
    return vec4f(clamp(premul, vec3f(0.0), vec3f(1.0)), outA);
}
`;

const backdropShader = `
struct VSOut {
    @builtin(position) pos: vec4f,
    @location(0) uv: vec2f,
};
@vertex fn vs(@builtin(vertex_index) index: u32) -> VSOut {
    var positions = array<vec2f, 4>(vec2f(-1, -1), vec2f(1, -1), vec2f(-1, 1), vec2f(1, 1));
    let p = positions[index];
    var out: VSOut;
    out.pos = vec4f(p, 0, 1);
    out.uv = vec2f(p.x * 0.5 + 0.5, 0.5 - p.y * 0.5);
    return out;
}
struct Params { texel: vec2f, radius: vec2f };
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var sourceSampler: sampler;
@group(1) @binding(0) var<uniform> params: Params;
@fragment fn blur(v: VSOut) -> @location(0) vec4f {
    let offset = params.texel * params.radius;
    var c = textureSample(source, sourceSampler, v.uv) * 0.25;
    c += textureSample(source, sourceSampler, v.uv + vec2f(offset.x, 0.0)) * 0.125;
    c += textureSample(source, sourceSampler, v.uv - vec2f(offset.x, 0.0)) * 0.125;
    c += textureSample(source, sourceSampler, v.uv + vec2f(0.0, offset.y)) * 0.125;
    c += textureSample(source, sourceSampler, v.uv - vec2f(0.0, offset.y)) * 0.125;
    c += textureSample(source, sourceSampler, v.uv + offset) * 0.0625;
    c += textureSample(source, sourceSampler, v.uv - offset) * 0.0625;
    c += textureSample(source, sourceSampler, v.uv + vec2f(offset.x, -offset.y)) * 0.0625;
    c += textureSample(source, sourceSampler, v.uv + vec2f(-offset.x, offset.y)) * 0.0625;
    return c;
}
@fragment fn copy(v: VSOut) -> @location(0) vec4f {
    return textureSample(source, sourceSampler, v.uv);
}
`;

const progressiveShader = `
struct VSOut {
    @builtin(position) pos: vec4f,
    @location(0) uv: vec2f,
};
@vertex fn vs(@builtin(vertex_index) index: u32) -> VSOut {
    var positions = array<vec2f, 4>(vec2f(-1, -1), vec2f(1, -1), vec2f(-1, 1), vec2f(1, 1));
    let p = positions[index];
    var out: VSOut;
    out.pos = vec4f(p, 0, 1);
    out.uv = vec2f(p.x * 0.5 + 0.5, 0.5 - p.y * 0.5);
    return out;
}
struct ProgressiveParams {
    size: vec2f,
    p0: vec2f,
    p1: vec2f,
    falloff: f32,
    grain: f32,
    maxRadius: f32,
    kind: f32,
    stopCount: f32,
    applyGrain: f32,
    stops: array<vec4f, 8>,
};
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var sourceSampler: sampler;
@group(1) @binding(0) var<uniform> params: ProgressiveParams;
fn stopAt(index: u32) -> vec2f {
    let entry = params.stops[index >> 1u];
    if ((index & 1u) == 0u) { return vec2f(entry.x, entry.y); }
    return vec2f(entry.z, entry.w);
}
fn radiusAt(pixelPos: vec2f, uvTop: vec2f) -> f32 {
    if (params.kind < 0.5) { return stopAt(0u).y; }
    var t = 0.0;
    if (params.kind < 1.5) {
        let dir = params.p1 - params.p0;
        t = dot(pixelPos - params.p0, dir) / max(dot(dir, dir), 0.000001);
    } else if (params.kind < 2.5) {
        t = uvTop.y;
    } else if (params.kind < 3.5) {
        t = uvTop.x;
    } else {
        t = length(pixelPos - params.p0) / max(params.falloff, 0.000001);
    }
    t = clamp(t, 0.0, 1.0);
    let count = max(u32(params.stopCount), 1u);
    if (t <= stopAt(0u).x) { return stopAt(0u).y; }
    var i = 1u;
    loop {
        if (i >= 16u || i >= count) { break; }
        let right = stopAt(i);
        if (t <= right.x) {
            let left = stopAt(i - 1u);
            let span = max(right.x - left.x, 0.00001);
            return mix(left.y, right.y, clamp((t - left.x) / span, 0.0, 1.0));
        }
        i = i + 1u;
    }
    return stopAt(count - 1u).y;
}
@fragment fn fs(v: VSOut) -> @location(0) vec4f {
    let pixelPos = vec2f(v.uv.x * params.size.x, v.uv.y * params.size.y);
    let radius = radiusAt(pixelPos, v.uv);
    let offset = vec2f(radius / max(params.size.x, 1.0), radius / max(params.size.y, 1.0));
    var c = textureSampleLevel(source, sourceSampler, v.uv, 0.0) * 0.25;
    c += textureSampleLevel(source, sourceSampler, v.uv + vec2f(offset.x, 0.0), 0.0) * 0.125;
    c += textureSampleLevel(source, sourceSampler, v.uv - vec2f(offset.x, 0.0), 0.0) * 0.125;
    c += textureSampleLevel(source, sourceSampler, v.uv + vec2f(0.0, offset.y), 0.0) * 0.125;
    c += textureSampleLevel(source, sourceSampler, v.uv - vec2f(0.0, offset.y), 0.0) * 0.125;
    c += textureSampleLevel(source, sourceSampler, v.uv + offset, 0.0) * 0.0625;
    c += textureSampleLevel(source, sourceSampler, v.uv - offset, 0.0) * 0.0625;
    c += textureSampleLevel(source, sourceSampler, v.uv + vec2f(offset.x, -offset.y), 0.0) * 0.0625;
    c += textureSampleLevel(source, sourceSampler, v.uv + vec2f(-offset.x, offset.y), 0.0) * 0.0625;
    if (params.applyGrain > 0.5 && params.grain > 0.0 && radius > 0.0) {
        let ip = vec2i(floor(pixelPos));
        var hash = u32(ip.x) * 374761393u + u32(ip.y) * 668265263u;
        hash = (hash ^ (hash >> 13u)) * 1274126177u;
        hash = hash ^ (hash >> 16u);
        let amount = params.grain * (radius / max(params.maxRadius, 0.0001)) * 64.0;
        let noise = (f32(hash & 255u) / 255.0 - 0.5) * amount / 255.0;
        c = vec4f(clamp(c.rgb + vec3f(noise * c.a), vec3f(0.0), vec3f(1.0)), c.a);
    }
    return c;
}
`;

const filterShader = `
struct VSOut {
    @builtin(position) pos: vec4f,
    @location(0) uv: vec2f,
};
@vertex fn vs(@builtin(vertex_index) index: u32) -> VSOut {
    var positions = array<vec2f, 4>(vec2f(-1, -1), vec2f(1, -1), vec2f(-1, 1), vec2f(1, 1));
    let p = positions[index];
    var out: VSOut;
    out.pos = vec4f(p, 0, 1);
    out.uv = vec2f(p.x * 0.5 + 0.5, 0.5 - p.y * 0.5);
    return out;
}
struct FilterParams {
    offset: vec2f,
    size: vec2f,
    kind: f32,
    p0: f32,
    p1: f32,
    p2: f32,
    r0: vec4f,
    r1: vec4f,
    r2: vec4f,
    r3: vec4f,
    bias: vec4f,
};
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var sourceSampler: sampler;
@group(1) @binding(0) var<uniform> params: FilterParams;
@fragment fn fs(v: VSOut) -> @location(0) vec4f {
    let sampleUv = v.uv + vec2f(-params.offset.x / params.size.x, -params.offset.y / params.size.y);
    if (sampleUv.x < 0.0 || sampleUv.x > 1.0 || sampleUv.y < 0.0 || sampleUv.y > 1.0) {
        return vec4f(0.0);
    }
    let texel = textureSampleLevel(source, sourceSampler, sampleUv, 0.0);
    if (params.kind < 0.5) { return texel; }
    let a = texel.a;
    let straight = select(vec3f(0.0), texel.rgb / max(a, 0.0001), a > 0.0001);
    let c = vec4f(straight, a);
    let outColor = clamp(vec4f(
        dot(params.r0, c) + params.bias.x,
        dot(params.r1, c) + params.bias.y,
        dot(params.r2, c) + params.bias.z,
        dot(params.r3, c) + params.bias.w
    ), vec4f(0.0), vec4f(1.0));
    return vec4f(outColor.rgb * outColor.a, outColor.a);
}
`;
