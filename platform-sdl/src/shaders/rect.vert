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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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
layout(set=1, binding=0, std140) uniform Draw { vec4 viewport; };
layout(location=0) in vec4 bounds;
layout(location=1) in vec4 color;
layout(location=0) out vec2 pixel;
layout(location=1) flat out vec4 boundsOut;
layout(location=2) flat out vec4 colorOut;
#define VERTEX gl_VertexIndex
#else
uniform vec4 viewport;
attribute vec4 bounds;
attribute vec4 color;
out vec2 pixel;
flat out vec4 boundsOut;
flat out vec4 colorOut;
#define VERTEX gl_VertexID
#endif

void main() {
    vec2 corner = vec2(VERTEX & 1, VERTEX >> 1);
    pixel = mix(bounds.xy, bounds.zw, corner);
    boundsOut = bounds;
    colorOut = color;
    gl_Position = vec4(pixel / viewport.xy * vec2(2.0, -2.0) + vec2(-1.0, 1.0), 0.0, 1.0);
}
