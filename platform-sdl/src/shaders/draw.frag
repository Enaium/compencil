#ifdef VULKAN
layout(set=2, binding=0) uniform sampler2D parameters;
layout(set=2, binding=1) uniform sampler2D image;
#ifdef COMPENCIL_YUV
layout(set=2, binding=2) uniform sampler2D yuvChroma;
#endif
layout(location=0) in vec2 pixel;
layout(location=1) flat in int record;
layout(location=0) out vec4 result;
#else
uniform sampler2D parameters;
uniform sampler2D image;
#ifdef COMPENCIL_YUV
uniform sampler2D yuvChroma;
#endif
in vec2 pixel;
flat in int record;
out vec4 result;
#endif

#ifdef COMPENCIL_YUV

float yuvLinearToSrgb(float value) {
    float v = clamp(value, 0.0, 1.0);
    return v <= 0.0031308 ? v * 12.92 : 1.055 * pow(v, 1.0 / 2.4) - 0.055;
}

float yuvTonemap(float value) {
    return value / (1.0 + value);
}

float yuvPqToSdr(float value) {
    float clamped = clamp(value, 0.0, 1.0);
    float m1 = 0.1593017578125;
    float m2 = 78.84375;
    float c1 = 0.8359375;
    float c2 = 18.8515625;
    float c3 = 18.6875;
    float p = pow(clamped, 1.0 / m2);
    float luminance = pow(max(p - c1, 0.0) / max(c2 - c3 * p, 1e-6), 1.0 / m1);
    return yuvLinearToSrgb(yuvTonemap(luminance / 10.0));
}

float yuvHlgToSdr(float value) {
    float clamped = clamp(value, 0.0, 1.0);
    float a = 0.17883277;
    float b = 0.28466892;
    float c = 0.55991073;
    float linear = clamped <= 0.5 ? clamped * clamped / 3.0 : (exp((clamped - c) / a) + b) / 12.0;
    return yuvLinearToSrgb(yuvTonemap(linear * 2.0));
}

vec3 yuvBt2020To709(vec3 color) {
    vec3 c = clamp(color, 0.0, 1.0);
    return vec3(
        1.6605 * c.r - 0.5876 * c.g - 0.0728 * c.b,
        -0.1246 * c.r + 1.1329 * c.g - 0.0083 * c.b,
        -0.0182 * c.r - 0.1006 * c.g + 1.1187 * c.b
    );
}
#endif

// Each RGBA8 texel holds one little-endian word. The command, clip and brush
// tables grow with the display list, independently of shader uniform limits.
uvec4 bytesAt(int i) {
    int width = textureSize(parameters, 0).x;
    return uvec4(texelFetch(parameters, ivec2(i % width, i / width), 0) * 255.0 + 0.5);
}
uint word(int i) {
    uvec4 b = bytesAt(i);
    return b.x | (b.y << 8u) | (b.z << 16u) | (b.w << 24u);
}
float scalar(int i) { return uintBitsToFloat(word(i)); }
vec2 pairAt(int i) { return vec2(scalar(i), scalar(i+1)); }
vec4 rectAt(int i) { return vec4(pairAt(i), pairAt(i+2)); }
vec4 colorAt(int i) { return vec4(bytesAt(i)) / 255.0; }
vec2 localPoint(int i, vec2 p) { return pairAt(i)*p.x + pairAt(i+2)*p.y + pairAt(i+4); }

bool rounded(vec2 p, vec4 rect, vec4 radii) {
    if (any(lessThan(p, rect.xy)) || any(greaterThanEqual(p, rect.zw))) return false;
    vec2 halfSize = (rect.zw - rect.xy) * 0.5;
    vec2 d = p - (rect.xy + halfSize);
    float r = d.y < 0.0 ? (d.x < 0.0 ? radii.x : radii.y) : (d.x < 0.0 ? radii.w : radii.z);
    vec2 q = max(abs(d) - halfSize + r, 0.0);
    return dot(q,q) <= r*r;
}

vec4 brushAt(int i) {
    int kind = int(word(i));
    if (kind == 0) return colorAt(i+1);
    vec2 d = pixel - pairAt(i+1);
    vec2 arg = pairAt(i+3);
    float t;
    if (kind == 1) t = dot(d, arg);
    else if (kind == 2) t = length(d) * arg.x;
    else t = fract(atan(d.y, d.x) / 6.283185307 + 0.5 - arg.x);
    int tile = int(word(i+5));
    if (tile == 1) t = fract(t);
    if (tile == 2) t = 1.0 - abs(mod(t, 2.0) - 1.0);
    int n = int(word(i+6));
    int stop = i+7;
    if (n == 0) return vec4(0.0);
    if (n == 1 || t <= 0.0) return colorAt(stop+1);
    if (t >= 1.0) return colorAt(stop+2*n-1);
    for (int j=1; j<n-1 && t>scalar(stop+2); ++j) stop+=2;
    float a = scalar(stop), b = scalar(stop+2);
    return mix(colorAt(stop+1), colorAt(stop+3), b>a ? clamp((t-a)/(b-a),0.0,1.0) : 0.0);
}

bool insideClip(vec2 samplePoint) {
    // Clip links reference the transform active when each clip was pushed.
    // Record layout: parent, kind, inverse matrix (6), payload.
    for (int clip=int(word(record+1)); clip!=0; clip=int(word(clip))) {
        vec2 p = localPoint(clip+2,samplePoint);
        if (int(word(clip+1)) == 1) {
            int winding = 0;
            int edges = int(word(clip+9));
            for (int edge=clip+10; edge<clip+10+edges*4; edge+=4) {
                vec4 e = rectAt(edge);
                if ((e.y<=p.y) != (e.w<=p.y) && e.x+(p.y-e.y)*(e.z-e.x)/(e.w-e.y)>p.x)
                    winding += e.w>e.y ? 1 : -1;
            }
            if (word(clip+8)==0u ? winding==0 : (winding&1)==0) return false;
        } else if (!rounded(p,rectAt(clip+8),rectAt(clip+12))) return false;
    }
    return true;
}

float clipCoverage(vec2 samplePoint) {
    if (int(word(record+1)) == 0) return 1.0;
    float covered = 0.0;
    for (int i=0; i<4; ++i) {
        vec2 d = vec2(i&1,i>>1)*0.5 - 0.25;
        if (insideClip(samplePoint + d)) covered += 0.25;
    }
    return covered;
}

float roundedDistance(vec2 p, vec4 rect, vec4 radii) {
    vec2 halfSize = (rect.zw - rect.xy) * 0.5;
    vec2 d = p - (rect.xy + halfSize);
    float r = d.y < 0.0 ? (d.x < 0.0 ? radii.x : radii.y) : (d.x < 0.0 ? radii.w : radii.z);
    vec2 q = abs(d) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

bool covers(vec2 samplePoint, int kind, int shape) {
    if (!insideClip(samplePoint)) return false;
    vec2 p = localPoint(record+4, samplePoint);
    vec4 rect = rectAt(shape);
    if (kind == 3) {
        int winding = 0, end = shape+6+int(word(shape+4))*4;
        for (int edge=shape+6; edge<end; edge+=4) {
            vec4 e = rectAt(edge);
            if ((e.y<=p.y) != (e.w<=p.y) && e.x+(p.y-e.y)*(e.z-e.x)/(e.w-e.y)>p.x)
                winding += e.w>e.y ? 1 : -1;
        }
        return word(shape+5)==0u ? winding!=0 : (winding&1)!=0;
    }
    if (kind == 4 || kind == 5 || kind == 6 || kind == 0) return all(greaterThanEqual(p,rect.xy)) && all(lessThan(p,rect.zw));
    vec4 radii = rectAt(shape+4);
    if (!rounded(p,rect,radii)) return false;
    if (kind != 2) return true;
    float w = scalar(shape+8);
    return !rounded(p,rect+vec4(w,w,-w,-w),max(radii-w,0.0));
}

// Samples an offscreen layer texture and applies the optional composited
// filter (color matrix followed by a pixel-space offset). Layer textures are
// premultiplied; color matrices operate on straight RGBA channels.
vec4 layerTexel(int record, vec4 rect, vec4 uv, vec2 p) {
    vec2 size = max(rect.zw - rect.xy, vec2(0.0001));
    vec2 t = (p - rect.xy) / size;
    vec2 offset = pairAt(record + 39);
    vec2 sampleT = t - offset / max(size, vec2(1.0));
    if (any(lessThan(sampleT, vec2(0.0))) || any(greaterThan(sampleT, vec2(1.0)))) return vec4(0.0);
    vec4 texel = texture(image, mix(uv.xy, uv.zw, sampleT));
    if (int(word(record + 18)) == 0) return texel;
    float a = texel.a;
    vec3 straight = a > 0.0001 ? texel.rgb / a : vec3(0.0);
    int m = record + 19;
    float r = scalar(m + 0) * straight.r + scalar(m + 1) * straight.g + scalar(m + 2) * straight.b + scalar(m + 3) * a + scalar(m + 4);
    float g = scalar(m + 5) * straight.r + scalar(m + 6) * straight.g + scalar(m + 7) * straight.b + scalar(m + 8) * a + scalar(m + 9);
    float b = scalar(m + 10) * straight.r + scalar(m + 11) * straight.g + scalar(m + 12) * straight.b + scalar(m + 13) * a + scalar(m + 14);
    float outA = scalar(m + 15) * straight.r + scalar(m + 16) * straight.g + scalar(m + 17) * straight.b + scalar(m + 18) * a + scalar(m + 19);
    vec4 filtered = clamp(vec4(r, g, b, outA), 0.0, 1.0);
    return vec4(filtered.rgb * filtered.a, filtered.a);
}

#ifdef COMPENCIL_YUV
vec4 sampleImage(vec2 uv, int record) {
    float luma = texture(image, uv).r;
    vec2 chroma = texture(yuvChroma, uv).rg;
    float cb = chroma.x - 0.5;
    float cr = chroma.y - 0.5;
    if (scalar(record + 18) > 0.5) {
        luma = (luma - 16.0 / 255.0) * (255.0 / 219.0);
        cb *= 255.0 / 224.0;
        cr *= 255.0 / 224.0;
    }
    float kr = scalar(record + 19);
    float kb = scalar(record + 20);
    float kg = 1.0 - kr - kb;
    float r = luma + 2.0 * (1.0 - kr) * cr;
    float g = luma - (2.0 * kb * (1.0 - kb) / kg) * cb - (2.0 * kr * (1.0 - kr) / kg) * cr;
    float b = luma + 2.0 * (1.0 - kb) * cb;
    float transfer = scalar(record + 21);
    if (transfer > 1.5 && transfer < 2.5) {
        r = yuvPqToSdr(r); g = yuvPqToSdr(g); b = yuvPqToSdr(b);
    } else if (transfer > 2.5) {
        r = yuvHlgToSdr(r); g = yuvHlgToSdr(g); b = yuvHlgToSdr(b);
    } else if (transfer > 0.5) {
        r = yuvLinearToSrgb(r); g = yuvLinearToSrgb(g); b = yuvLinearToSrgb(b);
    } else if (abs(kr - 0.2627) < 0.001 && abs(kb - 0.0593) < 0.001) {
        vec3 mapped = yuvBt2020To709(vec3(r, g, b));
        r = yuvLinearToSrgb(mapped.r); g = yuvLinearToSrgb(mapped.g); b = yuvLinearToSrgb(mapped.b);
    }
    return vec4(clamp(vec3(r, g, b), 0.0, 1.0), 1.0);
}
#else
vec4 sampleImage(vec2 uv, int record) {
    return texture(image, uv);
}
#endif

void main() {
    int kind = int(word(record));
    // Axis-aligned or transformed solid rectangles are the dominant UI primitive.
    // Skip four-sample supersampling and the generic clip/brush walk for them.
    if (kind == 0 && int(word(record+1)) == 0) {
        int brush = int(word(record+2));
        if (int(word(brush)) == 0) {
            vec4 rect = rectAt(record+10);
            vec2 p = localPoint(record+4,pixel);
            if (all(greaterThanEqual(p,rect.xy)) && all(lessThan(p,rect.zw))) {
                vec4 color = colorAt(brush+1);
                vec2 near = clamp(min(p-rect.xy,rect.zw-p)+0.5,0.0,1.0);
                color.a *= scalar(record+3) * near.x * near.y;
                result = color;
                return;
            }
            discard;
        }
    }
    int shape = record+10;
    // Rounded borders are thin rings but their bounds cover the whole control.
    // Computing the ring once avoids four supersampled clip/brush walks.
    if (kind == 2) {
        vec2 p = localPoint(record+4,pixel);
        vec4 rect = rectAt(shape);
        vec4 radii = rectAt(shape+4);
        float width = max(scalar(shape+8), 0.0);
        float outer = roundedDistance(p, rect, radii);
        float inner = roundedDistance(p, rect + vec4(width,width,-width,-width),
            max(radii - width, 0.0));
        float aa = max(fwidth(outer), 0.0001);
        float coverage = clamp(0.5 - outer/aa, 0.0, 1.0) *
            (1.0 - clamp(0.5 - inner/aa, 0.0, 1.0));
        if (width <= 0.0) coverage = 0.0;
        if (coverage <= 0.0) discard;
        coverage = min(coverage, clipCoverage(pixel));
        if (coverage <= 0.0) discard;
        vec4 color = brushAt(int(word(record+2)));
        result = vec4(color.rgb, color.a * scalar(record+3) * coverage);
        return;
    }
    // Analytic coverage for axis-aligned/transformed rectangles and rounded
    // rectangles avoids four supersampled insideClip/brush evaluations per
    // pixel. This matters for gradients, rotated text masks and large cards.
    if (kind == 0 || kind == 1) {
        vec2 p = localPoint(record+4, pixel);
        vec4 rect = rectAt(shape);
        float coverage;
        if (kind == 0) {
            vec2 aa = max(fwidth(p), vec2(0.0001));
            vec2 ext = min(p - rect.xy, rect.zw - p);
            coverage = clamp(ext.x / aa.x + 0.5, 0.0, 1.0) *
                clamp(ext.y / aa.y + 0.5, 0.0, 1.0);
        } else {
            float sd = roundedDistance(p, rect, rectAt(shape + 4));
            coverage = clamp(0.5 - sd / max(fwidth(sd), 0.0001), 0.0, 1.0);
        }
        if (coverage <= 0.0) discard;
        coverage = min(coverage, clipCoverage(pixel));
        if (coverage <= 0.0) discard;
        vec4 color = brushAt(int(word(record+2)));
        result = vec4(color.rgb, color.a * scalar(record+3) * coverage);
        return;
    }
    if (kind == 4 || kind == 5 || kind == 6) {
        vec2 p = localPoint(record+4, pixel);
        vec4 rect = rectAt(shape);
        vec2 aa = max(fwidth(p), vec2(0.0001));
        vec2 ext = min(p - rect.xy, rect.zw - p);
        float coverage = clamp(ext.x / aa.x + 0.5, 0.0, 1.0) *
            clamp(ext.y / aa.y + 0.5, 0.0, 1.0);
        if (coverage <= 0.0) discard;
        coverage = min(coverage, clipCoverage(pixel));
        if (coverage <= 0.0) discard;
        vec4 color = brushAt(int(word(record+2)));
        vec4 uv = rectAt(shape + 4);
        vec2 t = (p - rect.xy) / (rect.zw - rect.xy);
        vec4 texel = kind == 6 ? layerTexel(record, rect, uv, p) : sampleImage(mix(uv.xy, uv.zw, t), record);
        if (kind == 4) color *= texel;
        else if (kind == 5) color.a *= texel.a;
        else {
            float amount = scalar(record+3) * coverage;
            result = vec4(color.rgb * texel.rgb * amount, color.a * texel.a * amount);
            return;
        }
        result = vec4(color.rgb, color.a * scalar(record+3) * coverage);
        return;
    }
    // Sample in physical pixels so transformed edges retain their coverage.
    float coverage = 0.0;
    for (int i=0; i<4; ++i) {
        vec2 d = vec2(i&1,i>>1)*0.5 - 0.25;
        if (covers(pixel+d,kind,shape)) coverage += 0.25;
    }
    if (coverage==0.0) discard;
    vec4 color = brushAt(int(word(record+2)));
    if (kind==4 || kind==5 || kind==6) {
        vec4 rect = rectAt(shape), uv = rectAt(shape+4);
        vec2 p = localPoint(record+4,pixel);
        vec2 t = (p-rect.xy)/(rect.zw-rect.xy);
        vec4 texel = kind==6 ? layerTexel(record,rect,uv,p) : sampleImage(mix(uv.xy,uv.zw,t),record);
        if (kind==4) color *= texel;
        else if (kind==5) color.a *= texel.a;
        else {
            float amount = scalar(record+3) * coverage;
            result = vec4(color.rgb * texel.rgb * amount, color.a * texel.a * amount);
            return;
        }
    }
    result = vec4(color.rgb, color.a * scalar(record+3) * coverage);
}
