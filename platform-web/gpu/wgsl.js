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
