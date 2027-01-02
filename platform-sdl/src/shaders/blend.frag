#ifdef VULKAN
layout(set=2, binding=0) uniform sampler2D sourceTexture;
layout(set=2, binding=1) uniform sampler2D destinationTexture;
layout(set=3, binding=0, std140) uniform BlendParams { vec4 params; };
layout(location=0) in vec2 uv;
layout(location=0) out vec4 result;
#else
uniform sampler2D sourceTexture;
uniform sampler2D destinationTexture;
uniform vec4 params;
in vec2 uv;
out vec4 result;
#endif

float hardLight(float s, float d) {
    return s <= 0.5 ? 2.0 * s * d : 1.0 - 2.0 * (1.0 - s) * (1.0 - d);
}

float softLight(float s, float d) {
    if (s <= 0.5) return d - (1.0 - 2.0 * s) * d * (1.0 - d);
    float x = d <= 0.25 ? ((16.0 * d - 12.0) * d + 4.0) * d : sqrt(d);
    return d + (2.0 * s - 1.0) * (x - d);
}

float blendChannel(int mode, float s, float d) {
    if (mode == 15) return hardLight(d, s); // Overlay
    if (mode == 16) return min(s, d); // Darken
    if (mode == 17) return max(s, d); // Lighten
    if (mode == 18) { // ColorDodge
        if (d == 0.0) return 0.0;
        if (s == 1.0) return 1.0;
        return min(d / (1.0 - s), 1.0);
    }
    if (mode == 19) { // ColorBurn
        if (d == 1.0) return 1.0;
        if (s == 0.0) return 0.0;
        return 1.0 - min((1.0 - d) / s, 1.0);
    }
    if (mode == 20) return hardLight(s, d); // HardLight
    if (mode == 21) return softLight(s, d); // SoftLight
    if (mode == 22) return abs(s - d); // Difference
    if (mode == 23) return s + d - 2.0 * s * d; // Exclusion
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
    if (mode == 25) return setLum(setSat(s, max(max(d.r, d.g), d.b) - min(min(d.r, d.g), d.b)), luminance(d)); // Hue
    if (mode == 26) return setLum(setSat(d, max(max(s.r, s.g), s.b) - min(min(s.r, s.g), s.b)), luminance(d)); // Saturation
    if (mode == 27) return setLum(s, luminance(d)); // Color
    return setLum(d, luminance(s)); // Luminosity
}

void main() {
    vec4 s = texture(sourceTexture, uv);
    vec4 d = texture(destinationTexture, uv);
    int mode = int(params.x + 0.5);
    if (mode < 0) {
        result = s;
        return;
    }
    float srcA = clamp(s.a, 0.0, 1.0);
    float dstA = clamp(d.a, 0.0, 1.0);
    vec3 src = srcA > 0.0001 ? s.rgb / srcA : vec3(0.0);
    vec3 dst = dstA > 0.0001 ? d.rgb / dstA : vec3(0.0);
    float outA;
    vec3 premul;
    if (mode >= 25) {
        vec3 blended = nonSeparable(mode, src, dst);
        outA = srcA + dstA - srcA * dstA;
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    } else {
        outA = srcA + dstA - srcA * dstA;
        vec3 blended = vec3(
            blendChannel(mode, src.r, dst.r),
            blendChannel(mode, src.g, dst.g),
            blendChannel(mode, src.b, dst.b)
        );
        premul = (1.0 - dstA) * srcA * src + (1.0 - srcA) * dstA * dst + srcA * dstA * blended;
    }
    if (outA <= 0.0) {
        result = vec4(0.0);
        return;
    }
    result = vec4(clamp(premul, 0.0, 1.0), outA);
}
