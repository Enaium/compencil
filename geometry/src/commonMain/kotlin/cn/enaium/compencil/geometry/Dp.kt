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


package cn.enaium.compencil.geometry

import kotlin.jvm.JvmInline
import kotlin.math.roundToInt

/**
 * Density-independent pixels. One [Dp] equals one pixel at a density of 1.0.
 *
 * Values are stored as [Float] so that layouts can retain sub-pixel precision
 * until they are converted to device pixels.
 */
@JvmInline
value class Dp(val value: Float) : Comparable<Dp> {

    val isSpecified: Boolean get() = !value.isNaN()

    val isUnspecified: Boolean get() = value.isNaN()

    operator fun plus(other: Dp): Dp = Dp((value + other.value) + 0f)

    operator fun minus(other: Dp): Dp = Dp((value - other.value) + 0f)

    operator fun times(other: Float): Dp = Dp((value * other) + 0f)

    operator fun times(other: Int): Dp = Dp((value * other) + 0f)

    operator fun div(other: Float): Dp = Dp((value / other) + 0f)

    operator fun div(other: Int): Dp = Dp((value / other) + 0f)

    operator fun div(other: Dp): Float = value / other.value

    operator fun unaryMinus(): Dp = Dp(-value + 0f)

    override fun compareTo(other: Dp): Int =
        if (value.isNaN() || other.value.isNaN()) 0 else value.compareTo(other.value)

    override fun toString(): String = if (this == Unspecified) "Dp.Unspecified" else "${value}dp"

    companion object {
        val Zero = Dp(0f)
        val Hairline = Dp(0f)
        val Infinity = Dp(Float.POSITIVE_INFINITY)
        val Unspecified = Dp(Float.NaN)

        fun max(a: Dp, b: Dp): Dp = if (a.value >= b.value) a else b

        fun min(a: Dp, b: Dp): Dp = if (a.value <= b.value) a else b
    }
}

/** Scaled pixels, used for font sizes. */
@JvmInline
value class Sp(val value: Float) : Comparable<Sp> {

    val isSpecified: Boolean get() = !value.isNaN()

    operator fun plus(other: Sp): Sp = Sp(value + other.value)

    operator fun minus(other: Sp): Sp = Sp(value - other.value)

    operator fun times(other: Float): Sp = Sp(value * other)

    operator fun div(other: Float): Sp = Sp(value / other)

    operator fun unaryMinus(): Sp = Sp(-value)

    override fun compareTo(other: Sp): Int = value.compareTo(other.value)

    override fun toString(): String = if (this == Unspecified) "Sp.Unspecified" else "${value}sp"

    companion object {
        val Zero = Sp(0f)
        val Unspecified = Sp(Float.NaN)
    }
}

/** Converts between logical units and device pixels. */
interface Density {

    val density: Float

    val fontScale: Float

    fun Dp.toPx(): Float = value * density

    fun Dp.roundToPx(): Int = (value * density).roundToIntCompat()

    fun Float.toDp(): Dp = Dp(this / density)

    fun Int.toDp(): Dp = Dp(this / density)

    fun Int.toSp(): Sp = Sp(this / (density * fontScale))

    fun Sp.toPx(): Float = value * density * fontScale

    fun Sp.toDp(): Dp = Dp((value * fontScale * density) / density)

    fun Float.toSp(): Sp = Sp(this / (density * fontScale))

    fun DpRect.toRect(): Rect = Rect(left.toPx(), top.toPx(), right.toPx(), bottom.toPx())

    fun DpSize.toSize(): Size =
        if (isSpecified) Size(width.toPx(), height.toPx()) else Size.Unspecified

    fun Size.toDpSize(): DpSize =
        if (isSpecified) DpSize(width.toDp(), height.toDp()) else DpSize.Unspecified

    companion object {
        val Default: Density = object : Density {
            override val density: Float = 1f
            override val fontScale: Float = 1f
        }
    }
}

fun Float.roundToIntCompat(): Int {
    if (isNaN()) return 0
    if (this >= Int.MAX_VALUE) return Int.MAX_VALUE
    if (this <= Int.MIN_VALUE) return Int.MIN_VALUE
    val floor = kotlin.math.floor(this)
    val fraction = this - floor
    return if (fraction >= 0.5f) (floor + 1f).toInt() else floor.toInt()
}

/** Multiplies two [Dp] values component-wise, useful for proportional sizing. */
operator fun Dp.times(other: Dp): Dp = Dp(value * other.value)

operator fun Float.times(other: Dp): Dp = Dp((this * other.value) + 0f)

operator fun Double.times(other: Dp): Dp = Dp((toFloat() * other.value) + 0f)

operator fun Int.times(other: Dp): Dp = Dp((this * other.value) + 0f)

fun min(a: Dp, b: Dp): Dp = if (a.value <= b.value) a else b

fun max(a: Dp, b: Dp): Dp = if (a.value >= b.value) a else b

fun Dp.coerceIn(minimumValue: Dp, maximumValue: Dp): Dp =
    Dp(value.coerceIn(minimumValue.value, maximumValue.value))

fun Dp.coerceAtLeast(minimumValue: Dp): Dp =
    Dp(value.coerceAtLeast(minimumValue.value))

fun Dp.coerceAtMost(maximumValue: Dp): Dp =
    Dp(value.coerceAtMost(maximumValue.value))

val Dp.isFinite: Boolean get() = value.isFinite()

fun Dp.takeOrElse(block: () -> Dp): Dp = if (isSpecified) this else block()

fun lerp(start: Dp, stop: Dp, fraction: Float): Dp =
    Dp(start.value + (stop.value - start.value) * fraction + 0f)

val Int.dp: Dp get() = Dp(toFloat())
val Float.dp: Dp get() = Dp(this + 0f)
val Double.dp: Dp get() = Dp(toFloat() + 0f)

/** Creates a [Density] with the given scale factors. */
fun Density(density: Float, fontScale: Float = 1f): Density {
    require(density > 0f) { "density must be positive" }
    require(fontScale > 0f) { "fontScale must be positive" }
    return object : Density {
        override val density: Float = density
        override val fontScale: Float = fontScale
    }
}

/** A two-dimensional offset expressed in density-independent pixels. */
data class DpOffset(val x: Dp, val y: Dp) {

    val isSpecified: Boolean get() = !isUnspecified

    val isUnspecified: Boolean get() = x.isUnspecified && y.isUnspecified

    operator fun minus(other: DpOffset): DpOffset = DpOffset(x - other.x, y - other.y)

    operator fun plus(other: DpOffset): DpOffset = DpOffset(x + other.x, y + other.y)

    fun takeOrElse(block: () -> DpOffset): DpOffset = if (isSpecified) this else block()

    companion object {
        val Zero: DpOffset = DpOffset(Dp.Zero, Dp.Zero)
        val Unspecified: DpOffset = DpOffset(Dp.Unspecified, Dp.Unspecified)
    }
}

/** A two-dimensional size expressed in density-independent pixels. */
data class DpSize(val width: Dp, val height: Dp) {

    val isSpecified: Boolean get() = !isUnspecified

    val isUnspecified: Boolean get() = width.isUnspecified && height.isUnspecified

    val center: DpOffset get() = DpOffset(width / 2f, height / 2f)

    operator fun minus(other: DpSize): DpSize = DpSize(width - other.width, height - other.height)

    operator fun plus(other: DpSize): DpSize = DpSize(width + other.width, height + other.height)

    operator fun times(other: Int): DpSize = DpSize(width * other, height * other)

    operator fun times(other: Float): DpSize = DpSize(width * other, height * other)

    operator fun div(other: Int): DpSize = DpSize(width / other, height / other)

    operator fun div(other: Float): DpSize = DpSize(width / other, height / other)

    fun takeOrElse(block: () -> DpSize): DpSize = if (isSpecified) this else block()

    companion object {
        val Zero: DpSize = DpSize(Dp.Zero, Dp.Zero)
        val Unspecified: DpSize = DpSize(Dp.Unspecified, Dp.Unspecified)
    }
}

operator fun Int.times(size: DpSize): DpSize = size * this

operator fun Float.times(size: DpSize): DpSize = size * this

fun lerp(start: DpOffset, stop: DpOffset, fraction: Float): DpOffset = DpOffset(
    lerp(start.x, stop.x, fraction),
    lerp(start.y, stop.y, fraction),
)

fun lerp(start: DpSize, stop: DpSize, fraction: Float): DpSize = DpSize(
    lerp(start.width, stop.width, fraction),
    lerp(start.height, stop.height, fraction),
)

/** A four-dimensional bounds expressed in density-independent pixels. */
data class DpRect(
    val left: Dp,
    val top: Dp,
    val right: Dp,
    val bottom: Dp,
) {

    constructor(origin: DpOffset, size: DpSize) : this(
        origin.x,
        origin.y,
        origin.x + size.width,
        origin.y + size.height,
    )

    val width: Dp get() = right - left

    val height: Dp get() = bottom - top

    val size: DpSize get() = DpSize(width, height)

    companion object {
        val Zero: DpRect = DpRect(Dp.Zero, Dp.Zero, Dp.Zero, Dp.Zero)
    }
}
