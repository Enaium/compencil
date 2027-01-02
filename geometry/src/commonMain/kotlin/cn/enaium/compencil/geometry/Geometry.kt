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

import kotlin.math.sqrt

/** A point in device pixels. */
data class Offset(val x: Float, val y: Float) {

    val isSpecified: Boolean get() = !isUnspecified

    val isUnspecified: Boolean get() = x.isNaN() && y.isNaN()

    val isFinite: Boolean get() = x.isFinite() && y.isFinite()

    fun isValid(): Boolean = !x.isNaN() && !y.isNaN()

    fun getDistance(): Float = sqrt(x * x + y * y)

    fun getDistanceSquared(): Float = x * x + y * y

    operator fun plus(other: Offset): Offset = Offset(x + other.x, y + other.y)

    operator fun minus(other: Offset): Offset = Offset(x - other.x, y - other.y)

    operator fun times(factor: Float): Offset = Offset(x * factor, y * factor)

    operator fun div(factor: Float): Offset = Offset(x / factor, y / factor)

    operator fun rem(factor: Float): Offset = Offset(x % factor, y % factor)

    operator fun unaryMinus(): Offset = Offset(-x, -y)

    override fun toString(): String = "Offset($x, $y)"

    companion object {
        val Zero = Offset(0f, 0f)
        val Infinite = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        val Unspecified = Offset(Float.NaN, Float.NaN)
    }
}

/** A width/height pair in device pixels. */
data class Size(val width: Float, val height: Float) {

    val isSpecified: Boolean get() = !isUnspecified

    val isUnspecified: Boolean get() = width.isNaN() && height.isNaN()

    val center: Offset get() = Offset(width * 0.5f, height * 0.5f)

    fun isEmpty(): Boolean = isUnspecified || width <= 0f || height <= 0f

    operator fun plus(other: Size): Size = Size(width + other.width, height + other.height)

    operator fun minus(other: Size): Size = Size(width - other.width, height - other.height)

    operator fun times(factor: Float): Size = Size(width * factor, height * factor)

    operator fun div(factor: Float): Size = Size(width / factor, height / factor)

    val minDimension: Float get() = if (width < height) width else height

    val maxDimension: Float get() = if (width > height) width else height

    override fun toString(): String = "Size($width, $height)"

    companion object {
        val Zero = Size(0f, 0f)
        val Unspecified = Size(Float.NaN, Float.NaN)
    }
}

/** A rectangle in device pixels. [right] and [bottom] are exclusive. */
data class Rect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {

    val width: Float get() = right - left

    val height: Float get() = bottom - top

    val size: Size get() = Size(width, height)

    val center: Offset get() = Offset((left + right) * 0.5f, (top + bottom) * 0.5f)

    val minDimension: Float get() = minOf(width, height)

    val maxDimension: Float get() = maxOf(width, height)

    val topLeft: Offset get() = Offset(left, top)

    val topCenter: Offset get() = Offset(left + width * 0.5f, top)

    val topRight: Offset get() = Offset(right, top)

    val centerLeft: Offset get() = Offset(left, top + height * 0.5f)

    val centerRight: Offset get() = Offset(right, top + height * 0.5f)

    val bottomLeft: Offset get() = Offset(left, bottom)

    val bottomCenter: Offset get() = Offset(left + width * 0.5f, bottom)

    val bottomRight: Offset get() = Offset(right, bottom)

    val isEmpty: Boolean get() = left >= right || top >= bottom

    fun translate(dx: Float, dy: Float): Rect = Rect(left + dx, top + dy, right + dx, bottom + dy)

    fun translate(offset: Offset): Rect = translate(offset.x, offset.y)

    fun inflate(delta: Float): Rect = inflate(delta, delta)

    fun inflate(dx: Float, dy: Float): Rect = Rect(left - dx, top - dy, right + dx, bottom + dy)

    fun deflate(delta: Float): Rect = inflate(-delta)

    fun deflate(dx: Float, dy: Float): Rect = inflate(-dx, -dy)

    fun intersect(other: Rect): Rect {
        val l = maxOf(left, other.left)
        val t = maxOf(top, other.top)
        val r = minOf(right, other.right)
        val b = minOf(bottom, other.bottom)
        return if (l >= r || t >= b) Empty else Rect(l, t, r, b)
    }

    fun intersect(otherLeft: Float, otherTop: Float, otherRight: Float, otherBottom: Float): Rect =
        Rect(
            maxOf(left, otherLeft),
            maxOf(top, otherTop),
            minOf(right, otherRight),
            minOf(bottom, otherBottom),
        )

    fun overlaps(other: Rect): Boolean = left < other.right && other.left < right &&
        top < other.bottom && other.top < bottom

    operator fun contains(point: Offset): Boolean =
        point.x >= left && point.x < right && point.y >= top && point.y < bottom

    operator fun contains(rect: Rect): Boolean =
        rect.left >= left && rect.top >= top && rect.right <= right && rect.bottom <= bottom

    fun roundToIntRect(): IntRect = IntRect(
        left = left.roundToIntCompat(),
        top = top.roundToIntCompat(),
        right = right.roundToIntCompat(),
        bottom = bottom.roundToIntCompat(),
    )

    fun toPx(density: Float): Rect = Rect(left * density, top * density, right * density, bottom * density)

    override fun toString(): String = "Rect($left, $top, $right, $bottom)"

    companion object {
        val Zero = Rect(0f, 0f, 0f, 0f)
        val Empty = Rect(0f, 0f, 0f, 0f)

        fun fromLTWH(left: Float, top: Float, width: Float, height: Float): Rect =
            Rect(left, top, left + width, top + height)

        fun fromOffsetSize(offset: Offset, size: Size): Rect =
            Rect(offset.x, offset.y, offset.x + size.width, offset.y + size.height)
    }
}

/** An integer point in device pixels. */
data class IntOffset(val x: Int, val y: Int) {

    operator fun plus(other: IntOffset): IntOffset = IntOffset(x + other.x, y + other.y)

    operator fun minus(other: IntOffset): IntOffset = IntOffset(x - other.x, y - other.y)

    operator fun times(factor: Int): IntOffset = IntOffset(x * factor, y * factor)

    operator fun times(operand: Float): IntOffset = IntOffset(
        (x * operand).roundToIntCompat(),
        (y * operand).roundToIntCompat(),
    )

    operator fun div(operand: Float): IntOffset = IntOffset(
        (x / operand).roundToIntCompat(),
        (y / operand).roundToIntCompat(),
    )

    operator fun rem(operand: Int): IntOffset = IntOffset(x % operand, y % operand)

    operator fun unaryMinus(): IntOffset = IntOffset(-x, -y)

    override fun toString(): String = "IntOffset($x, $y)"

    companion object {
        val Zero = IntOffset(0, 0)
        val Max = IntOffset(Int.MAX_VALUE, Int.MAX_VALUE)
        val Unspecified = IntOffset(Int.MIN_VALUE, Int.MIN_VALUE)
    }
}

/** An integer width/height pair in device pixels. */
data class IntSize(val width: Int, val height: Int) {

    val isEmpty: Boolean get() = width <= 0 || height <= 0

    operator fun plus(other: IntSize): IntSize = IntSize(width + other.width, height + other.height)

    operator fun minus(other: IntSize): IntSize = IntSize(width - other.width, height - other.height)

    operator fun times(factor: Int): IntSize = IntSize(width * factor, height * factor)

    operator fun div(other: Int): IntSize = IntSize(width / other, height / other)

    fun toSize(): Size = Size(width.toFloat(), height.toFloat())

    override fun toString(): String = "IntSize($width, $height)"

    companion object {
        val Zero = IntSize(0, 0)
        val Unspecified = IntSize(Int.MIN_VALUE, Int.MIN_VALUE)
    }
}

/** An integer rectangle in device pixels; [right] and [bottom] are exclusive. */
data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {

    val width: Int get() = right - left

    val height: Int get() = bottom - top

    val size: IntSize get() = IntSize(width, height)

    val minDimension: Int get() = minOf(kotlin.math.abs(width), kotlin.math.abs(height))

    val maxDimension: Int get() = maxOf(kotlin.math.abs(width), kotlin.math.abs(height))

    val topLeft: IntOffset get() = IntOffset(left, top)

    val topCenter: IntOffset get() = IntOffset(left + width / 2, top)

    val topRight: IntOffset get() = IntOffset(right, top)

    val centerLeft: IntOffset get() = IntOffset(left, top + height / 2)

    val center: IntOffset get() = IntOffset(left + width / 2, top + height / 2)

    val centerRight: IntOffset get() = IntOffset(right, top + height / 2)

    val bottomLeft: IntOffset get() = IntOffset(left, bottom)

    val bottomCenter: IntOffset get() = IntOffset(left + width / 2, bottom)

    val bottomRight: IntOffset get() = IntOffset(right, bottom)

    val isEmpty: Boolean get() = left >= right || top >= bottom

    fun contains(x: Int, y: Int): Boolean = x >= left && x < right && y >= top && y < bottom

    fun contains(point: IntOffset): Boolean = contains(point.x, point.y)

    fun translate(dx: Int, dy: Int): IntRect = IntRect(left + dx, top + dy, right + dx, bottom + dy)

    fun translate(offset: IntOffset): IntRect = translate(offset.x, offset.y)

    fun inflate(delta: Int): IntRect = IntRect(left - delta, top - delta, right + delta, bottom + delta)

    fun deflate(delta: Int): IntRect = inflate(-delta)

    fun overlaps(other: IntRect): Boolean =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom

    fun intersect(other: IntRect): IntRect {
        val l = maxOf(left, other.left)
        val t = maxOf(top, other.top)
        val r = minOf(right, other.right)
        val b = minOf(bottom, other.bottom)
        return if (l >= r || t >= b) Zero else IntRect(l, t, r, b)
    }

    fun toRect(): Rect = Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    override fun toString(): String = "IntRect($left, $top, $right, $bottom)"

    companion object {
        val Zero = IntRect(0, 0, 0, 0)
        val Unspecified = IntRect(Int.MIN_VALUE, Int.MIN_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)

        fun fromLTWH(left: Int, top: Int, width: Int, height: Int): IntRect =
            IntRect(left, top, left + width, top + height)
    }
}

/** Corner radii in device pixels, ordered clockwise from the top-left corner. */
data class CornerRadius(
    val topLeft: Float = 0f,
    val topRight: Float = 0f,
    val bottomRight: Float = 0f,
    val bottomLeft: Float = 0f,
) {

    /** Creates a corner radius with the same value on all four corners. */
    constructor(radius: Float) : this(radius, radius, radius, radius)

    val isZero: Boolean
        get() = topLeft == 0f && topRight == 0f && bottomRight == 0f && bottomLeft == 0f

    fun scaled(factor: Float): CornerRadius =
        CornerRadius(topLeft * factor, topRight * factor, bottomRight * factor, bottomLeft * factor)

    fun clampedTo(rect: Rect): CornerRadius {
        val maxRadius = minOf(rect.width, rect.height) * 0.5f
        if (maxRadius <= 0f) return Zero
        return CornerRadius(
            topLeft.coerceIn(0f, maxRadius),
            topRight.coerceIn(0f, maxRadius),
            bottomRight.coerceIn(0f, maxRadius),
            bottomLeft.coerceIn(0f, maxRadius),
        )
    }

    companion object {
        val Zero = CornerRadius()

        fun all(radius: Float): CornerRadius = CornerRadius(radius, radius, radius, radius)
    }
}

/** Insets expressed in [Dp]. */
data class Insets(
    val left: Dp = Dp.Zero,
    val top: Dp = Dp.Zero,
    val right: Dp = Dp.Zero,
    val bottom: Dp = Dp.Zero,
) {

    val horizontal: Dp get() = left + right

    val vertical: Dp get() = top + bottom

    val start: Dp get() = left

    val end: Dp get() = right

    operator fun plus(other: Insets): Insets = Insets(
        left + other.left,
        top + other.top,
        right + other.right,
        bottom + other.bottom,
    )

    fun toPx(density: Density): InsetsPx = with(density) {
        InsetsPx(left.toPx(), top.toPx(), right.toPx(), bottom.toPx())
    }

    companion object {
        val Zero = Insets()
    }
}

/** Insets expressed in device pixels. */
data class InsetsPx(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
) {

    val horizontal: Float get() = left + right

    val vertical: Float get() = top + bottom

    fun deflate(rect: Rect): Rect = Rect(rect.left + left, rect.top + top, rect.right - right, rect.bottom - bottom)

    fun inflate(rect: Rect): Rect = Rect(rect.left - left, rect.top - top, rect.right + right, rect.bottom + bottom)

    companion object {
        val Zero = InsetsPx()
    }
}

/**
 * A 2D alignment expressed as horizontal and vertical bias in `[-1, 1]`.
 * Negative values align to the start/top of the available space.
 */
class Alignment private constructor(
    val horizontalBias: Float,
    val verticalBias: Float,
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {

    fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection): IntOffset = IntOffset(
        alignX(size.width, space.width, layoutDirection),
        alignY(size.height, space.height),
    )

    /** Computes only the horizontal alignment offset without allocating an [IntOffset]. */
    fun alignX(sizeWidth: Int, spaceWidth: Int, layoutDirection: LayoutDirection): Int {
        val delta = spaceWidth - sizeWidth
        if (delta == 0) return 0
        val xBias = if (layoutDirection == LayoutDirection.Rtl) -horizontalBias else horizontalBias
        if (xBias == -1f) return 0
        if (xBias == 1f) return delta
        return (delta * (xBias + 1f) * 0.5f).roundToIntCompat()
    }

    /** Computes only the vertical alignment offset without allocating an [IntOffset]. */
    fun alignY(sizeHeight: Int, spaceHeight: Int): Int {
        val delta = spaceHeight - sizeHeight
        if (delta == 0) return 0
        if (verticalBias == -1f) return 0
        if (verticalBias == 1f) return delta
        return (delta * (verticalBias + 1f) * 0.5f).roundToIntCompat()
    }

    fun align(size: Size, space: Size, layoutDirection: LayoutDirection): Offset {
        val xBias = if (layoutDirection == LayoutDirection.Rtl) -horizontalBias else horizontalBias
        return Offset(
            (space.width - size.width) * (xBias + 1f) * 0.5f,
            (space.height - size.height) * (verticalBias + 1f) * 0.5f,
        )
    }

    override fun equals(other: Any?): Boolean =
        other is Alignment && horizontalBias == other.horizontalBias && verticalBias == other.verticalBias

    override fun hashCode(): Int = 31 * horizontalBias.hashCode() + verticalBias.hashCode()

    override fun toString(): String = "Alignment($horizontalBias, $verticalBias)"

    companion object {
        internal fun create(horizontalBias: Float, verticalBias: Float): Alignment =
            Alignment(horizontalBias, verticalBias, Unit)

        val TopStart = Alignment(-1f, -1f)
        val TopCenter = Alignment(0f, -1f)
        val TopEnd = Alignment(1f, -1f)
        val CenterStart = Alignment(-1f, 0f)
        val Center = Alignment(0f, 0f)
        val CenterEnd = Alignment(1f, 0f)
        val BottomStart = Alignment(-1f, 1f)
        val BottomCenter = Alignment(0f, 1f)
        val BottomEnd = Alignment(1f, 1f)

        fun horizontal(horizontalBias: Float): Alignment = Alignment(horizontalBias, 0f)

        fun vertical(verticalBias: Float): Alignment = Alignment(0f, verticalBias)
    }
}

enum class LayoutDirection {
    Ltr,
    Rtl,
    ;

    val isRtl: Boolean get() = this == Rtl
}

/** Constructs a rectangle from its top-left offset and size. */
fun Rect(offset: Offset, size: Size): Rect =
    Rect(offset.x, offset.y, offset.x + size.width, offset.y + size.height)

/** Constructs the smallest rectangle enclosing two opposite corners. */
fun Rect(topLeft: Offset, bottomRight: Offset): Rect =
    Rect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)

/** Constructs a square rectangle that bounds a circle. */
fun Rect(center: Offset, radius: Float): Rect =
    Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)

/** Constructs a rectangle from its top-left offset and size. */
fun IntRect(offset: IntOffset, size: IntSize): IntRect =
    IntRect(offset.x, offset.y, offset.x + size.width, offset.y + size.height)

/** Constructs the smallest integer rectangle enclosing two opposite corners. */
fun IntRect(topLeft: IntOffset, bottomRight: IntOffset): IntRect =
    IntRect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)

/** Constructs a square integer rectangle that bounds a circle. */
fun IntRect(center: IntOffset, radius: Int): IntRect =
    IntRect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)

/** Constructs an alignment from horizontal and vertical bias values. */
fun Alignment(horizontalBias: Float, verticalBias: Float): Alignment =
    Alignment.create(horizontalBias, verticalBias)

fun Offset.takeOrElse(block: () -> Offset): Offset = if (isSpecified) this else block()

fun Size.takeOrElse(block: () -> Size): Size = if (isSpecified) this else block()

fun Size.toRect(): Rect = Rect(Offset.Zero, this)

operator fun Int.times(size: Size): Size = size * toFloat()

operator fun Double.times(size: Size): Size = size * toFloat()

operator fun Float.times(size: Size): Size = size * this

operator fun Int.times(size: IntSize): IntSize = size * this

fun IntSize.toIntRect(): IntRect = IntRect(0, 0, width, height)

val IntSize.center: IntOffset get() = IntOffset(width / 2, height / 2)

fun Size.toIntSize(): IntSize = IntSize(width.toInt(), height.toInt())

fun Size.roundToIntSize(): IntSize = IntSize(width.roundToIntCompat(), height.roundToIntCompat())

fun IntOffset.toOffset(): Offset = Offset(x.toFloat(), y.toFloat())

operator fun Offset.plus(offset: IntOffset): Offset = Offset(x + offset.x, y + offset.y)

operator fun Offset.minus(offset: IntOffset): Offset = Offset(x - offset.x, y - offset.y)

operator fun IntOffset.plus(offset: Offset): Offset = Offset(x + offset.x, y + offset.y)

operator fun IntOffset.minus(offset: Offset): Offset = Offset(x - offset.x, y - offset.y)

fun Offset.round(): IntOffset = IntOffset(x.roundToIntCompat(), y.roundToIntCompat())

fun lerp(start: Offset, stop: Offset, fraction: Float): Offset = Offset(
    start.x + (stop.x - start.x) * fraction,
    start.y + (stop.y - start.y) * fraction,
)

fun lerp(start: Size, stop: Size, fraction: Float): Size = Size(
    start.width + (stop.width - start.width) * fraction,
    start.height + (stop.height - start.height) * fraction,
)

fun lerp(start: IntOffset, stop: IntOffset, fraction: Float): IntOffset = IntOffset(
    (start.x + (stop.x - start.x) * fraction).roundToIntCompat(),
    (start.y + (stop.y - start.y) * fraction).roundToIntCompat(),
)

fun lerp(start: IntRect, stop: IntRect, fraction: Float): IntRect = IntRect(
    (start.left + (stop.left - start.left) * fraction).roundToIntCompat(),
    (start.top + (stop.top - start.top) * fraction).roundToIntCompat(),
    (start.right + (stop.right - start.right) * fraction).roundToIntCompat(),
    (start.bottom + (stop.bottom - start.bottom) * fraction).roundToIntCompat(),
)

/** Component-wise linear interpolation of two rectangles. */
fun lerp(start: Rect, stop: Rect, fraction: Float): Rect = Rect(
    start.left + (stop.left - start.left) * fraction,
    start.top + (stop.top - start.top) * fraction,
    start.right + (stop.right - start.right) * fraction,
    start.bottom + (stop.bottom - start.bottom) * fraction,
)
