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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Dp

/**
 * Compose-compatible blur effect constructor in the UI package. It resolves the
 * UI [BlurredEdgeTreatment] shape into the graphics-layer edge treatment and
 * returns the graphics [cn.enaium.compencil.graphics.BlurEffect] filter.
 */
fun BlurEffect(
    radiusX: Dp,
    radiusY: Dp = radiusX,
    edgeTreatment: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle,
): cn.enaium.compencil.graphics.BlurEffect {
    val shape = edgeTreatment.shape
    val resolved = if (shape == null) {
        cn.enaium.compencil.graphics.BlurredEdgeTreatment.Unbounded
    } else {
        cn.enaium.compencil.graphics.BlurredEdgeTreatment(shape)
    }
    return cn.enaium.compencil.graphics.BlurEffect(radiusX, radiusY, resolved)
}
