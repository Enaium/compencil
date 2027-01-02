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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat

/**
 * A vertical arrangement of children inside a column.
 */
fun interface VerticalArrangement {

    /** Additional space between children, when this arrangement defines one. */
    val spacing: Dp get() = Dp.Zero

    fun arrange(
        totalHeight: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        density: Density,
    ): IntArray

    fun arrange(
        totalHeight: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
    ): IntArray = arrange(totalHeight, sizes, layoutDirection, Density.Default)

    companion object {
        val Top: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            offsets(total, sizes)
        }

        val Bottom: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            offsets(total, sizes, start = (total - sizes.sum()).toFloat())
        }

        val Center: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            offsets(total, sizes, start = (total - sizes.sum()) / 2f)
        }

        val SpaceBetween: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            offsets(total, sizes, gap = free(total, sizes, sizes.size - 1))
        }

        val SpaceAround: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            val gap = free(total, sizes, sizes.size)
            offsets(total, sizes, start = gap / 2f, gap = gap)
        }

        val SpaceEvenly: VerticalArrangement = VerticalArrangement { total, sizes, _, _ ->
            val free = free(total, sizes, gapCount = sizes.size + 1)
            offsets(total, sizes, free, free)
        }

        fun spacedBy(space: Dp): VerticalArrangement = when (space.value) {
            2f -> SpacedVertical2
            4f -> SpacedVertical4
            6f -> SpacedVertical6
            8f -> SpacedVertical8
            10f -> SpacedVertical10
            12f -> SpacedVertical12
            16f -> SpacedVertical16
            else -> SpacedVerticalArrangement(space)
        }
    }
}

/**
 * A horizontal arrangement of children inside a row.
 */
fun interface HorizontalArrangement {

    /** Additional space between children, when this arrangement defines one. */
    val spacing: Dp get() = Dp.Zero

    fun arrange(
        totalWidth: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        density: Density,
    ): IntArray

    fun arrange(
        totalWidth: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
    ): IntArray = arrange(totalWidth, sizes, layoutDirection, Density.Default)

    companion object {
        val Start: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            offsets(total, sizes, rtl = direction.isRtl)
        }

        val End: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            offsets(total, sizes, start = (total - sizes.sum()).toFloat(), rtl = direction.isRtl)
        }

        val Center: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            offsets(total, sizes, start = (total - sizes.sum()) / 2f, rtl = direction.isRtl)
        }

        val SpaceBetween: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            offsets(total, sizes, gap = free(total, sizes, sizes.size - 1), rtl = direction.isRtl)
        }

        val SpaceAround: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            val gap = free(total, sizes, sizes.size)
            offsets(total, sizes, start = gap / 2f, gap = gap, rtl = direction.isRtl)
        }

        val SpaceEvenly: HorizontalArrangement = HorizontalArrangement { total, sizes, direction, _ ->
            val gap = free(total, sizes, sizes.size + 1)
            offsets(total, sizes, start = gap, gap = gap, rtl = direction.isRtl)
        }

        fun spacedBy(space: Dp): HorizontalArrangement = when (space.value) {
            2f -> SpacedHorizontal2
            4f -> SpacedHorizontal4
            6f -> SpacedHorizontal6
            8f -> SpacedHorizontal8
            10f -> SpacedHorizontal10
            12f -> SpacedHorizontal12
            16f -> SpacedHorizontal16
            else -> SpacedHorizontalArrangement(space)
        }
    }
}

private data class SpacedVerticalArrangement(val space: Dp) : VerticalArrangement {
    override val spacing: Dp get() = space

    override fun arrange(
        totalHeight: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        density: Density,
    ): IntArray = offsets(
        totalHeight,
        sizes,
        gap = with(density) { space.roundToPx() }.toFloat(),
    )
}

private val SpacedVertical2 = SpacedVerticalArrangement(2.dp)
private val SpacedVertical4 = SpacedVerticalArrangement(4.dp)
private val SpacedVertical6 = SpacedVerticalArrangement(6.dp)
private val SpacedVertical8 = SpacedVerticalArrangement(8.dp)
private val SpacedVertical10 = SpacedVerticalArrangement(10.dp)
private val SpacedVertical12 = SpacedVerticalArrangement(12.dp)
private val SpacedVertical16 = SpacedVerticalArrangement(16.dp)
private val SpacedHorizontal2 = SpacedHorizontalArrangement(2.dp)
private val SpacedHorizontal4 = SpacedHorizontalArrangement(4.dp)
private val SpacedHorizontal6 = SpacedHorizontalArrangement(6.dp)
private val SpacedHorizontal8 = SpacedHorizontalArrangement(8.dp)
private val SpacedHorizontal10 = SpacedHorizontalArrangement(10.dp)
private val SpacedHorizontal12 = SpacedHorizontalArrangement(12.dp)
private val SpacedHorizontal16 = SpacedHorizontalArrangement(16.dp)

private data class SpacedHorizontalArrangement(val space: Dp) : HorizontalArrangement {
    override val spacing: Dp get() = space

    override fun arrange(
        totalWidth: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        density: Density,
    ): IntArray {
        val gap = with(density) { space.roundToPx() }.toFloat()
        return offsets(totalWidth, sizes, gap = gap, rtl = layoutDirection.isRtl)
    }
}

internal fun VerticalArrangement.fastSpacing(): Dp? = when {
    this === VerticalArrangement.Top -> Dp.Zero
    this is SpacedVerticalArrangement -> space
    else -> null
}

internal fun HorizontalArrangement.fastSpacing(): Dp? = when {
    this === HorizontalArrangement.Start -> Dp.Zero
    this is SpacedHorizontalArrangement -> space
    else -> null
}

private fun free(total: Int, sizes: IntArray, gapCount: Int): Float =
    if (gapCount <= 0) 0f else (total - sizes.sum()).coerceAtLeast(0).toFloat() / gapCount

private fun offsets(total: Int, sizes: IntArray, start: Float = 0f, gap: Float = 0f, rtl: Boolean = false): IntArray {
    val result = IntArray(sizes.size)
    var cursor = start
    for (index in sizes.indices) {
        val offset = cursor.roundToIntCompat()
        result[index] = if (rtl) total - offset - sizes[index] else offset
        cursor += sizes[index] + gap
    }
    return result
}

/** Aligns a child inside a row. */
val AlignTop: Alignment = Alignment.TopCenter

val AlignBottom: Alignment = Alignment.BottomCenter

val CenterVertically: Alignment = Alignment.Center
