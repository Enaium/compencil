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
layout(location=0) in vec2 pixel;
layout(location=1) flat in vec4 shapeOut;
layout(location=2) flat in vec4 radiiOut;
layout(location=3) flat in vec4 color0Out;
layout(location=4) flat in vec4 color1Out;
layout(location=5) flat in vec4 gradOut;
layout(location=6) flat in vec4 clipOut;
layout(location=7) flat in vec4 clipRadiiOut;
layout(location=0) out vec4 result;
#else
in vec2 pixel;
flat in vec4 shapeOut;
flat in vec4 radiiOut;
flat in vec4 color0Out;
flat in vec4 color1Out;
flat in vec4 gradOut;
flat in vec4 clipOut;
flat in vec4 clipRadiiOut;
out vec4 result;
#endif

void main() {
    vec2 halfSize = (shapeOut.zw - shapeOut.xy) * 0.5;
    vec2 d = pixel - (shapeOut.xy + halfSize);
    float r = d.y < 0.0 ? (d.x < 0.0 ? radiiOut.x : radiiOut.y) : (d.x < 0.0 ? radiiOut.w : radiiOut.z);
    vec2 q = abs(d) - halfSize + r;
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float coverage = clamp(0.5 - sd / max(fwidth(sd), 0.0001), 0.0, 1.0);
    if (clipOut.z > clipOut.x && clipOut.w > clipOut.y) {
        vec2 clipHalf = (clipOut.zw - clipOut.xy) * 0.5;
        vec2 clipD = pixel - (clipOut.xy + clipHalf);
        float clipR = clipD.y < 0.0 ? (clipD.x < 0.0 ? clipRadiiOut.x : clipRadiiOut.y) : (clipD.x < 0.0 ? clipRadiiOut.w : clipRadiiOut.z);
        vec2 clipQ = abs(clipD) - clipHalf + clipR;
        float clipSd = length(max(clipQ, 0.0)) + min(max(clipQ.x, clipQ.y), 0.0) - clipR;
        coverage = min(coverage, clamp(0.5 - clipSd / max(fwidth(clipSd), 0.0001), 0.0, 1.0));
    }
    if (coverage <= 0.0) discard;
    float t = clamp(dot(pixel - gradOut.xy, gradOut.zw), 0.0, 1.0);
    vec4 color = mix(color0Out, color1Out, t);
    result = vec4(color.rgb, color.a * coverage);
}
