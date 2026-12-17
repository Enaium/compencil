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
import cn.enaium.compencil.geometry.LayoutDirection

/** Which intrinsic measurement should be used to size a dimension. */
enum class IntrinsicSize {
    /** The smallest size that does not clip the content. */
    Min,

    /** The natural size of the content without wrapping it further. */
    Max,
}

/**
 * A measured child that can be positioned by its parent. Placement coordinates
 * are absolute device pixels.
 */
interface Placeable {

    val width: Int

    val height: Int

    fun place(x: Int, y: Int)
}

/** A positioned child. Coordinates are absolute device pixels. */
fun interface Placement {

    fun place(originX: Int, originY: Int)
}

/** The result of measuring a layout node. */
class MeasureResult(
    val width: Int,
    val height: Int,
    val placement: Placement,
) {

    constructor(width: Int, height: Int) : this(width, height, Placement { _, _ -> })
}

/** A child that can be measured with constraints and intrinsic queries. */
interface Measurable {

    fun measure(constraints: Constraints): Placeable

    fun minIntrinsicWidth(height: Int): Int

    fun maxIntrinsicWidth(height: Int): Int

    fun minIntrinsicHeight(width: Int): Int

    fun maxIntrinsicHeight(width: Int): Int
}

/** Access to density and layout direction while measuring. */
interface MeasureScope {

    val density: Density

    val layoutDirection: LayoutDirection

    fun layout(width: Int, height: Int, placement: Placement): MeasureResult

    fun layout(width: Int, height: Int): MeasureResult =
        layout(width, height, Placement { _, _ -> })
}

internal class MeasureScopeImpl(
    override val density: Density,
    override val layoutDirection: LayoutDirection,
) : MeasureScope {

    override fun layout(width: Int, height: Int, placement: Placement): MeasureResult =
        MeasureResult(width, height, placement)
}

/** The measurement algorithm of a layout node. */
fun interface MeasurePolicy {

    fun measure(
        scope: MeasureScope,
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult

    /** The minimum intrinsic width of this layout's content for the given [height]. */
    fun minIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int = 0

    /** The minimum intrinsic height of this layout's content for the given [width]. */
    fun minIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int = 0

    /** The maximum intrinsic width of this layout's content for the given [height]. */
    fun maxIntrinsicWidth(scope: MeasureScope, measurables: List<Measurable>, height: Int): Int = 0

    /** The maximum intrinsic height of this layout's content for the given [width]. */
    fun maxIntrinsicHeight(scope: MeasureScope, measurables: List<Measurable>, width: Int): Int = 0
}
