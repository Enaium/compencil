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
layout(set=1, binding=0, std140) uniform Draw { vec4 viewport; };
layout(location=0) in vec4 bounds;
layout(location=1) in vec4 shape;
layout(location=2) in vec4 radii;
layout(location=3) in vec4 color;
layout(location=4) in vec4 clip;
layout(location=5) in vec4 clipRadii;
layout(location=6) in vec4 width;
layout(location=0) out vec2 pixel;
layout(location=1) flat out vec4 shapeOut;
layout(location=2) flat out vec4 radiiOut;
layout(location=3) flat out vec4 colorOut;
layout(location=4) flat out vec4 clipOut;
layout(location=5) flat out vec4 clipRadiiOut;
layout(location=6) flat out vec4 widthOut;
#define VERTEX gl_VertexIndex
#else
uniform vec4 data[225];
out vec2 pixel;
flat out vec4 shapeOut;
flat out vec4 radiiOut;
flat out vec4 colorOut;
flat out vec4 clipOut;
flat out vec4 clipRadiiOut;
flat out vec4 widthOut;
#define VERTEX gl_VertexID
#define INSTANCE gl_InstanceID
#endif

void main() {
#ifdef VULKAN
    vec2 viewportSize = viewport.xy;
#else
    int base = 1 + INSTANCE * 7;
    vec4 bounds = data[base];
    vec4 shape = data[base + 1];
    vec4 radii = data[base + 2];
    vec4 color = data[base + 3];
    vec4 clip = data[base + 4];
    vec4 clipRadii = data[base + 5];
    vec4 width = data[base + 6];
    vec2 viewportSize = data[0].xy;
#endif
    vec2 corner = vec2(VERTEX & 1, VERTEX >> 1);
    pixel = mix(bounds.xy, bounds.zw, corner);
    shapeOut = shape;
    radiiOut = radii;
    colorOut = color;
    clipOut = clip;
    clipRadiiOut = clipRadii;
    widthOut = width;
    gl_Position = vec4(pixel / viewportSize * vec2(2.0, -2.0) + vec2(-1.0, 1.0), 0.0, 1.0);
}
