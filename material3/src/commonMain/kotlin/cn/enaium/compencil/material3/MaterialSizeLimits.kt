/*
 * MIT License
 *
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
package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope

internal class MaterialSizeLimits(
    private val minHeight: Dp = Dp.Zero,
    private val minWidth: Dp = Dp.Zero,
    private val maxWidth: Dp? = null,
) : LayoutModifier {
    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val limits = with(scope.density) {
            constraints.copy(
                minHeight = constraints.constrainHeight(minHeight.roundToPx()),
                minWidth = constraints.constrainWidth(minWidth.roundToPx()),
                maxWidth = maxWidth?.let { constraints.constrainWidth(it.roundToPx()) } ?: constraints.maxWidth,
            )
        }
        val child = measurable.measure(limits)
        return scope.layout(child.width, child.height, child::place)
    }
}
