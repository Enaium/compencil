/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

#ifdef VULKAN
layout(set=2, binding=0) uniform sampler2D image;
layout(set=2, binding=1) uniform sampler2D stops;
layout(location=0) in vec2 pixel;
layout(location=1) flat in vec4 rectOut;
layout(location=2) flat in vec4 uvOut;
layout(location=3) flat in vec4 colorOut;
layout(location=4) flat in vec4 clipOut;
layout(location=5) flat in vec4 clipRadiiOut;
layout(location=0) out vec4 result;
#else
uniform sampler2D image;
uniform sampler2D stops;
in vec2 pixel;
flat in vec4 rectOut;
flat in vec4 uvOut;
flat in vec4 colorOut;
flat in vec4 clipOut;
flat in vec4 clipRadiiOut;
out vec4 result;
#endif

vec2 mirrorCoord(vec2 uv) {
    vec2 t = mod(uv, 2.0);
    return mix(t, 2.0 - t, step(1.0, t));
}

vec4 sampleBlurSource(vec2 uv, int tile) {
    if (tile == 1) uv = fract(uv);
    else if (tile == 2) uv = mirrorCoord(uv);
    return texture(image, uv);
}

void main() {
    vec2 t = (pixel - rectOut.xy) / max(rectOut.zw - rectOut.xy, vec2(0.0001));
    t = clamp(t, 0.0, 1.0);
    vec2 uv = mix(uvOut.xy, uvOut.zw, t);
    // The flat clip inputs carry the blur program: the low nibble of
    // clipOut.x selects a fixed/anisotropic/progressive kernel, the upper
    // nibble selects repeat/mirror wrapping, and the remaining floats hold
    // the per-pass step or gradient endpoints/stop radii.
    float program = clipOut.x;
    bool finalGrain = program >= 128.0;
    if (finalGrain) program -= 128.0;
    bool verticalAxis = program >= 64.0;
    if (verticalAxis) program -= 64.0;
    int tile = int(floor(program / 16.0 + 0.001));
    int kind = int(program - float(tile * 16) + 0.5);
    vec3 c = clipOut.yzw;
    vec4 r = clipRadiiOut;
    vec2 stepScale;
    float grainAmount = 0.0;
    bool lutKind = kind == 5 || kind == 6 || kind == 7 || kind == 8 || kind == 9;
    if (lutKind) {
        float fraction = 0.0;
        if (kind == 5) {
            vec2 start = c.xy;
            vec2 end = vec2(c.z, r.x);
            vec2 dir = end - start;
            float density = max(r.y, 0.0001);
            fraction = clamp(dot(pixel / density - start, dir) / max(dot(dir, dir), 0.0001), 0.0, 1.0);
        } else if (kind == 6) {
            fraction = clamp((pixel.y - rectOut.y) / max(rectOut.w - rectOut.y, 0.0001), 0.0, 1.0);
        } else if (kind == 7) {
            fraction = clamp((pixel.x - rectOut.x) / max(rectOut.z - rectOut.x, 0.0001), 0.0, 1.0);
        } else if (kind == 8) {
            fraction = clamp(length(pixel - c.xy) / max(c.z, 0.0001), 0.0, 1.0);
        }
        float position = fraction * 1023.0;
        int index0 = int(floor(position));
        int index1 = min(index0 + 1, 1023);
        float weight = position - float(index0);
        vec4 lut0 = texelFetch(stops, ivec2(index0, 0), 0);
        vec4 lut1 = texelFetch(stops, ivec2(index1, 0), 0);
        vec4 lut = mix(lut0, lut1, weight);
        float stepValue = (floor(lut.r * 255.0 + 0.5) * 256.0 + floor(lut.g * 255.0 + 0.5)) / 65535.0 * 64.0;
        grainAmount = (floor(lut.b * 255.0 + 0.5) * 256.0 + floor(lut.a * 255.0 + 0.5)) / 65535.0 * 64.0;
        stepScale = vec2(stepValue);
    } else if (kind == 1) {
        vec2 start = c.xy;
        vec2 end = vec2(c.z, r.x);
        vec2 dir = end - start;
        float density = max(r.w, 0.0001);
        float normalized = clamp(dot(pixel / density - start, dir) / max(dot(dir, dir), 0.0001), 0.0, 1.0);
        stepScale = vec2(mix(r.y, r.z, normalized) * density);
    } else if (kind == 2 || kind == 3) {
        float coordinate = kind == 2
            ? (pixel.y - rectOut.y) / max(rectOut.w - rectOut.y, 0.0001)
            : (pixel.x - rectOut.x) / max(rectOut.z - rectOut.x, 0.0001);
        float fraction = clamp((coordinate - r.x) / max(r.y - r.x, 0.0001), 0.0, 1.0);
        stepScale = vec2(mix(c.x, c.y, fraction) * c.z);
    } else if (kind == 4) {
        float normalized = length(pixel - c.xy) / max(c.z, 0.0001);
        float fraction = clamp((normalized - r.z) / max(r.w - r.z, 0.0001), 0.0, 1.0);
        stepScale = vec2(mix(r.x, r.y, fraction));
    } else {
        stepScale = abs(c.xy);
    }
    stepScale = clamp(stepScale, vec2(0.0001), vec2(64.0));
    vec2 texelSize = 1.0 / vec2(textureSize(image, 0));
    vec4 texel;
    if (kind == 0 || kind == 9) {
        vec2 offset = texelSize * stepScale;
        texel = sampleBlurSource(uv, tile) * 0.25;
        texel += sampleBlurSource(uv + vec2(offset.x, 0.0), tile) * 0.125;
        texel += sampleBlurSource(uv - vec2(offset.x, 0.0), tile) * 0.125;
        texel += sampleBlurSource(uv + vec2(0.0, offset.y), tile) * 0.125;
        texel += sampleBlurSource(uv - vec2(0.0, offset.y), tile) * 0.125;
        texel += sampleBlurSource(uv + offset, tile) * 0.0625;
        texel += sampleBlurSource(uv - offset, tile) * 0.0625;
        texel += sampleBlurSource(uv + vec2(offset.x, -offset.y), tile) * 0.0625;
        texel += sampleBlurSource(uv + vec2(-offset.x, offset.y), tile) * 0.0625;
    } else {
        // Progressive gradients run as two separable single-axis passes.
        // Fixed Gaussian weights at 0.25*sigma tap spacing avoid repeated
        // diffusion across the gradient while keeping each pixel's radius.
        vec2 axis = (verticalAxis ? vec2(0.0, 1.0) : vec2(1.0, 0.0)) * 0.25 * stepScale * texelSize;
        texel = sampleBlurSource(uv, tile) * 0.1031526189;
        texel += (sampleBlurSource(uv + axis, tile) + sampleBlurSource(uv - axis, tile)) * 0.0999789464;
        texel += (sampleBlurSource(uv + axis * 2.0, tile) + sampleBlurSource(uv - axis * 2.0, tile)) * 0.0910318666;
        texel += (sampleBlurSource(uv + axis * 3.0, tile) + sampleBlurSource(uv - axis * 3.0, tile)) * 0.0778636818;
        texel += (sampleBlurSource(uv + axis * 4.0, tile) + sampleBlurSource(uv - axis * 4.0, tile)) * 0.0625652260;
        texel += (sampleBlurSource(uv + axis * 5.0, tile) + sampleBlurSource(uv - axis * 5.0, tile)) * 0.0472267103;
        texel += (sampleBlurSource(uv + axis * 6.0, tile) + sampleBlurSource(uv - axis * 6.0, tile)) * 0.0334887522;
        texel += (sampleBlurSource(uv + axis * 7.0, tile) + sampleBlurSource(uv - axis * 7.0, tile)) * 0.0223083183;
        texel += (sampleBlurSource(uv + axis * 8.0, tile) + sampleBlurSource(uv - axis * 8.0, tile)) * 0.0139601889;
    }
    result = vec4(colorOut.rgb * texel.rgb, colorOut.a * texel.a);
    if (finalGrain && lutKind && grainAmount > 0.0) {
        ivec2 grainPixel = ivec2(floor(pixel));
        uint hash = uint(grainPixel.x) * 374761393u + uint(grainPixel.y) * 668265263u;
        hash = (hash ^ (hash >> 13u)) * 1274126177u;
        hash = hash ^ (hash >> 16u);
        float noise = (float(hash & 255u) / 255.0 - 0.5) * grainAmount / 255.0;
        result = vec4(clamp(result.rgb + vec3(noise * result.a), 0.0, 1.0), result.a);
    }
}
