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
layout(location=0) in vec2 pixel;
layout(location=1) flat in vec4 rectOut;
layout(location=2) flat in vec4 uvOut;
layout(location=3) flat in vec4 colorOut;
layout(location=4) flat in vec4 clipOut;
layout(location=5) flat in vec4 clipRadiiOut;
layout(location=0) out vec4 result;
#else
uniform sampler2D image;
in vec2 pixel;
flat in vec4 rectOut;
flat in vec4 uvOut;
flat in vec4 colorOut;
flat in vec4 clipOut;
flat in vec4 clipRadiiOut;
out vec4 result;
#endif

void main() {
    vec2 t = (pixel - rectOut.xy) / max(rectOut.zw - rectOut.xy, vec2(0.0001));
    t = clamp(t, 0.0, 1.0);
    vec2 uv = mix(uvOut.xy, uvOut.zw, t);
    vec2 texelSize = 1.0 / vec2(textureSize(image, 0));
    vec4 texel = texture(image, uv) * 0.2270270270;
    texel += texture(image, uv + vec2(texelSize.x, 0.0)) * 0.125;
    texel += texture(image, uv - vec2(texelSize.x, 0.0)) * 0.125;
    texel += texture(image, uv + vec2(0.0, texelSize.y)) * 0.125;
    texel += texture(image, uv - vec2(0.0, texelSize.y)) * 0.125;
    texel += texture(image, uv + texelSize) * 0.0625;
    texel += texture(image, uv - texelSize) * 0.0625;
    texel += texture(image, uv + vec2(texelSize.x, -texelSize.y)) * 0.0625;
    texel += texture(image, uv + vec2(-texelSize.x, texelSize.y)) * 0.0625;
    float coverage = 1.0;
    if (clipOut.z > clipOut.x && clipOut.w > clipOut.y) {
        vec2 clipHalf = (clipOut.zw - clipOut.xy) * 0.5;
        vec2 clipD = pixel - (clipOut.xy + clipHalf);
        float clipR = clipD.y < 0.0 ? (clipD.x < 0.0 ? clipRadiiOut.x : clipRadiiOut.y) : (clipD.x < 0.0 ? clipRadiiOut.w : clipRadiiOut.z);
        vec2 clipQ = abs(clipD) - clipHalf + clipR;
        float clipSd = length(max(clipQ, 0.0)) + min(max(clipQ.x, clipQ.y), 0.0) - clipR;
        coverage = clamp(0.5 - clipSd / max(fwidth(clipSd), 0.0001), 0.0, 1.0);
    }
    if (coverage <= 0.0) discard;
    result = vec4(colorOut.rgb * texel.rgb, colorOut.a * texel.a * coverage);
}
