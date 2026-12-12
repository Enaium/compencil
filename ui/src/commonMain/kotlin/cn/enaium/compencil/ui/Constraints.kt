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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import kotlin.math.roundToInt
import cn.enaium.compencil.geometry.Size

/**
 * Measurement constraints. `Int.MAX_VALUE` represents an unbounded dimension.
 */
data class Constraints(
    val minWidth: Int = 0,
    val maxWidth: Int = Int.MAX_VALUE,
    val minHeight: Int = 0,
    val maxHeight: Int = Int.MAX_VALUE,
) {

    init {
        require(minWidth <= maxWidth) { "minWidth $minWidth > maxWidth $maxWidth" }
        require(minHeight <= maxHeight) { "minHeight $minHeight > maxHeight $maxHeight" }
    }

    val hasFixedWidth: Boolean get() = minWidth == maxWidth

    val hasFixedHeight: Boolean get() = minHeight == maxHeight

    val hasBoundedWidth: Boolean get() = maxWidth != Int.MAX_VALUE

    val hasBoundedHeight: Boolean get() = maxHeight != Int.MAX_VALUE

    val isZero: Boolean get() = maxWidth == 0 || maxHeight == 0

    fun constrainWidth(width: Int): Int = width.coerceIn(minWidth, maxWidth)

    fun constrainHeight(height: Int): Int = height.coerceIn(minHeight, maxHeight)

    fun constrain(size: IntSize): IntSize = IntSize(constrainWidth(size.width), constrainHeight(size.height))

    fun constrainWidth(width: Float): Int = constrainWidth(width.roundToIntSafe())

    fun constrainHeight(height: Float): Int = constrainHeight(height.roundToIntSafe())

    /** Returns constraints that keep the same maximum but drop the minimum. */
    fun loosen(): Constraints = Constraints(0, maxWidth, 0, maxHeight)

    /** Returns constraints with fixed dimensions. */
    fun tighten(): Constraints = Constraints(minWidth, minWidth, minHeight, minHeight)

    fun offset(horizontal: Int, vertical: Int): Constraints = Constraints(
        (minWidth + horizontal).coerceAtLeast(0),
        if (maxWidth == Int.MAX_VALUE) Int.MAX_VALUE else (maxWidth + horizontal).coerceAtLeast(0),
        (minHeight + vertical).coerceAtLeast(0),
        if (maxHeight == Int.MAX_VALUE) Int.MAX_VALUE else (maxHeight + vertical).coerceAtLeast(0),
    )

    fun shrink(horizontal: Int, vertical: Int): Constraints = Constraints(
        (minWidth - horizontal).coerceAtLeast(0),
        if (maxWidth == Int.MAX_VALUE) Int.MAX_VALUE else (maxWidth - horizontal).coerceAtLeast(0),
        (minHeight - vertical).coerceAtLeast(0),
        if (maxHeight == Int.MAX_VALUE) Int.MAX_VALUE else (maxHeight - vertical).coerceAtLeast(0),
    )

    fun expand(horizontal: Int, vertical: Int): Constraints = Constraints(
        (minWidth + horizontal).coerceAtLeast(0),
        if (maxWidth == Int.MAX_VALUE) Int.MAX_VALUE else (maxWidth + horizontal).coerceAtLeast(0),
        (minHeight + vertical).coerceAtLeast(0),
        if (maxHeight == Int.MAX_VALUE) Int.MAX_VALUE else (maxHeight + vertical).coerceAtLeast(0),
    )

    fun withMinWidth(width: Int): Constraints = copy(minWidth = width.coerceAtMost(maxWidth))

    fun withMinHeight(height: Int): Constraints = copy(minHeight = height.coerceAtMost(maxHeight))

    fun withMaxWidth(width: Int): Constraints = copy(maxWidth = width.coerceAtLeast(minWidth))

    fun withMaxHeight(height: Int): Constraints = copy(maxHeight = height.coerceAtLeast(minHeight))

    fun fixedWidth(): Constraints = copy(minWidth = maxWidth)

    fun fixedHeight(): Constraints = copy(minHeight = maxHeight)

    fun toSize(): Size = Size(maxWidth.toFloat(), maxHeight.toFloat())

    companion object {
        const val Infinity: Int = Int.MAX_VALUE

        val Unbounded: Constraints = Constraints(0, Infinity, 0, Infinity)

        fun fixed(width: Int, height: Int): Constraints =
            Constraints(width, width, height, height)

        fun fixed(size: IntSize): Constraints = fixed(size.width, size.height)

        fun loose(width: Int = Infinity, height: Int = Infinity): Constraints =
            Constraints(0, width, 0, height)

        fun minWidth(width: Int): Constraints = Constraints(width, Infinity, 0, Infinity)

        fun minHeight(height: Int): Constraints = Constraints(0, Infinity, height, Infinity)
    }
}


internal fun Float.roundToIntSafe(): Int {
    if (isNaN()) return 0
    if (this >= Int.MAX_VALUE) return Int.MAX_VALUE
    if (this <= Int.MIN_VALUE) return Int.MIN_VALUE
    return roundToInt()
}
