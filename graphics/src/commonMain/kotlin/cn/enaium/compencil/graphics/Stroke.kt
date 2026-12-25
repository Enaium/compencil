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

package cn.enaium.compencil.graphics

enum class StrokeCap {
    Butt,
    Round,
    Square,
}

enum class StrokeJoin {
    Miter,
    Round,
    Bevel,
}

/** How [Path] point lists are connected when drawn with point primitives. */
enum class PointMode {
    /** Draws each point as a point of the stroke width. */
    Points,

    /** Draws line segments between consecutive pairs of points. */
    Lines,

    /** Draws line segments connecting every consecutive point in order. */
    Polygon,
}

/** How a path is painted: filled or stroked. */
sealed interface DrawStyle

/** Fills the interior of a path. */
data object Fill : DrawStyle

/** Optional dash pattern applied to a stroke. */
sealed interface PathEffect {

    data class Dash(val intervals: FloatArray, val phase: Float = 0f) : PathEffect {
        override fun equals(other: Any?): Boolean = other is Dash &&
            phase == other.phase &&
            intervals.contentEquals(other.intervals)

        override fun hashCode(): Int = 31 * intervals.contentHashCode() + phase.hashCode()
    }

    /** Rounds sharp corners while stroking a path. */
    data class Corner(val radius: Float) : PathEffect {
        init {
            require(radius >= 0f) { "Corner radius must be non-negative" }
        }
    }

    /** Applies [outer] first, then [inner], to the stroked contour. */
    data class Chain(val outer: PathEffect, val inner: PathEffect) : PathEffect

    /** Repeats [shape] along the path at [advance] intervals. */
    data class Stamped(
        val shape: Shape,
        val advance: Float,
        val phase: Float = 0f,
        val style: Stroke? = null,
    ) : PathEffect {
        init {
            require(advance > 0f) { "Stamp advance must be positive" }
        }
    }

    companion object
}

fun PathEffect.Companion.dashPathEffect(intervals: FloatArray, phase: Float = 0f): PathEffect {
    require(intervals.isNotEmpty() && intervals.all { it > 0f }) { "Dash intervals must be positive" }
    return PathEffect.Dash(intervals, phase)
}

fun PathEffect.Companion.cornerPathEffect(radius: Float): PathEffect = PathEffect.Corner(radius)

fun PathEffect.Companion.chainPathEffect(outer: PathEffect, inner: PathEffect): PathEffect =
    PathEffect.Chain(outer, inner)

fun PathEffect.Companion.stampedPathEffect(
    shape: Shape,
    advance: Float,
    phase: Float = 0f,
    style: Stroke? = null,
): PathEffect = PathEffect.Stamped(shape, advance, phase, style)

/** Compose-style stroke description used by vector paths and stroke outlines. */
data class Stroke(
    val width: Float = 0f,
    val miter: Float = 4f,
    val cap: StrokeCap = StrokeCap.Butt,
    val join: StrokeJoin = StrokeJoin.Miter,
    val pathEffect: PathEffect? = null,
) : DrawStyle {
    init {
        require(width >= 0f) { "Stroke width must be non-negative" }
        require(miter > 0f) { "Stroke miter must be positive" }
    }
}
