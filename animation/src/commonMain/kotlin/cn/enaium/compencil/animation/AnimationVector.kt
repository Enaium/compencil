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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.ColorSpace
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import kotlin.math.roundToInt

/**
 * A fixed-size numeric representation of an animatable value.
 *
 * Implementations expose indexed coordinates so animations can combine and
 * interpolate values without knowing their domain type.
 */
interface AnimationVector {

    val size: Int

    operator fun get(index: Int): Float
}

/** A writable [AnimationVector] used by animation samplers. */
interface MutableAnimationVector : AnimationVector {

    operator fun set(index: Int, value: Float)

    fun reset()

    fun copy(): MutableAnimationVector
}

class AnimationVector1D(var value: Float = 0f) : MutableAnimationVector {

    override val size: Int get() = 1

    override fun get(index: Int): Float = if (index == 0) value else throw IndexOutOfBoundsException("index: $index, size: 1")

    override fun set(index: Int, value: Float) {
        if (index == 0) this.value = value else throw IndexOutOfBoundsException("index: $index, size: 1")
    }

    override fun reset() {
        value = 0f
    }

    override fun copy(): MutableAnimationVector = AnimationVector1D(value)

    override fun equals(other: Any?): Boolean = other is AnimationVector1D && other.value == value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = "AnimationVector1D($value)"
}

class AnimationVector2D(
    var v1: Float = 0f,
    var v2: Float = 0f,
) : MutableAnimationVector {

    override val size: Int get() = 2

    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        else -> throw IndexOutOfBoundsException("index: $index, size: 2")
    }

    override fun set(index: Int, value: Float) {
        when (index) {
            0 -> v1 = value
            1 -> v2 = value
            else -> throw IndexOutOfBoundsException("index: $index, size: 2")
        }
    }

    override fun reset() {
        v1 = 0f
        v2 = 0f
    }

    override fun copy(): MutableAnimationVector = AnimationVector2D(v1, v2)

    override fun equals(other: Any?): Boolean =
        other is AnimationVector2D && other.v1 == v1 && other.v2 == v2

    override fun hashCode(): Int = 31 * v1.hashCode() + v2.hashCode()

    override fun toString(): String = "AnimationVector2D($v1, $v2)"
}

class AnimationVector3D(
    var v1: Float = 0f,
    var v2: Float = 0f,
    var v3: Float = 0f,
) : MutableAnimationVector {

    override val size: Int get() = 3

    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        2 -> v3
        else -> throw IndexOutOfBoundsException("index: $index, size: 3")
    }

    override fun set(index: Int, value: Float) {
        when (index) {
            0 -> v1 = value
            1 -> v2 = value
            2 -> v3 = value
            else -> throw IndexOutOfBoundsException("index: $index, size: 3")
        }
    }

    override fun reset() {
        v1 = 0f
        v2 = 0f
        v3 = 0f
    }

    override fun copy(): MutableAnimationVector = AnimationVector3D(v1, v2, v3)

    override fun equals(other: Any?): Boolean =
        other is AnimationVector3D && other.v1 == v1 && other.v2 == v2 && other.v3 == v3

    override fun hashCode(): Int = 31 * (31 * v1.hashCode() + v2.hashCode()) + v3.hashCode()

    override fun toString(): String = "AnimationVector3D($v1, $v2, $v3)"
}

class AnimationVector4D(
    var v1: Float = 0f,
    var v2: Float = 0f,
    var v3: Float = 0f,
    var v4: Float = 0f,
) : MutableAnimationVector {

    /** Non-sRGB color space carried by [ColorConverter]; null means sRGB or non-color data. */
    internal var colorSpace: ColorSpace? = null

    override val size: Int get() = 4

    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        2 -> v3
        3 -> v4
        else -> throw IndexOutOfBoundsException("index: $index, size: 4")
    }

    override fun set(index: Int, value: Float) {
        when (index) {
            0 -> v1 = value
            1 -> v2 = value
            2 -> v3 = value
            3 -> v4 = value
            else -> throw IndexOutOfBoundsException("index: $index, size: 4")
        }
    }

    override fun reset() {
        v1 = 0f
        v2 = 0f
        v3 = 0f
        v4 = 0f
    }

    override fun copy(): MutableAnimationVector = AnimationVector4D(v1, v2, v3, v4).also { it.colorSpace = colorSpace }

    override fun equals(other: Any?): Boolean =
        other is AnimationVector4D && other.v1 == v1 && other.v2 == v2 && other.v3 == v3 && other.v4 == v4

    override fun hashCode(): Int =
        31 * (31 * (31 * v1.hashCode() + v2.hashCode()) + v3.hashCode()) + v4.hashCode()

    override fun toString(): String = "AnimationVector4D($v1, $v2, $v3, $v4)"
}

/**
 * An arbitrary-dimensional [MutableAnimationVector] backed by a float array.
 *
 * Dimensions greater than four are represented with this vector, so any
 * [TwoWayConverter] can map a value type to as many coordinates as it needs.
 */
class AnimationVectorND(values: FloatArray) : MutableAnimationVector {

    private var values: FloatArray = values

    constructor(size: Int) : this(FloatArray(size))
    constructor(values: List<Float>) : this(values.toFloatArray())

    override val size: Int get() = values.size

    override fun get(index: Int): Float = values[index]

    override fun set(index: Int, value: Float) {
        values[index] = value
    }

    override fun reset() {
        values.fill(0f)
    }

    override fun copy(): MutableAnimationVector = AnimationVectorND(values.copyOf())

    /** Returns a copy of the underlying coordinates. */
    fun toFloatArray(): FloatArray = values.copyOf()

    override fun equals(other: Any?): Boolean = other is AnimationVectorND && other.values.contentEquals(values)

    override fun hashCode(): Int = values.contentHashCode()

    override fun toString(): String = "AnimationVectorND(${values.joinToString(", ")})"

    companion object {

        /** Creates a vector from the supplied coordinates. */
        fun of(vararg values: Float): AnimationVectorND = AnimationVectorND(values)

        /** Creates a vector from the supplied coordinates. */
        operator fun invoke(vararg values: Float): AnimationVectorND = AnimationVectorND(values)

        /** Creates a zero-initialized vector with [size] dimensions. */
        fun zero(size: Int): AnimationVectorND = AnimationVectorND(size)
    }
}

/** Immutable snapshot of an arbitrary-dimensional animation value. */
class ImmutableAnimationVectorND(private val values: FloatArray) : AnimationVector {

    constructor(values: List<Float>) : this(values.toFloatArray())

    override val size: Int get() = values.size

    override fun get(index: Int): Float = values[index]

    fun toFloatArray(): FloatArray = values.copyOf()

    override fun equals(other: Any?): Boolean =
        other is ImmutableAnimationVectorND && other.values.contentEquals(values)

    override fun hashCode(): Int = values.contentHashCode()

    override fun toString(): String = "ImmutableAnimationVectorND(${values.joinToString(", ")})"
}

/** Immutable one-dimensional snapshot of an animation value. */
data class ImmutableAnimationVector1D(val value: Float) : AnimationVector {
    override val size: Int get() = 1
    override fun get(index: Int): Float =
        if (index == 0) value else throw IndexOutOfBoundsException("index: $index, size: 1")
}

/** Immutable two-dimensional snapshot of an animation value. */
data class ImmutableAnimationVector2D(val v1: Float, val v2: Float) : AnimationVector {
    override val size: Int get() = 2
    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        else -> throw IndexOutOfBoundsException("index: $index, size: 2")
    }
}

/** Immutable three-dimensional snapshot of an animation value. */
data class ImmutableAnimationVector3D(val v1: Float, val v2: Float, val v3: Float) : AnimationVector {
    override val size: Int get() = 3
    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        2 -> v3
        else -> throw IndexOutOfBoundsException("index: $index, size: 3")
    }
}

/** Immutable four-dimensional snapshot of an animation value. */
data class ImmutableAnimationVector4D(
    val v1: Float,
    val v2: Float,
    val v3: Float,
    val v4: Float,
) : AnimationVector {
    override val size: Int get() = 4
    override fun get(index: Int): Float = when (index) {
        0 -> v1
        1 -> v2
        2 -> v3
        3 -> v4
        else -> throw IndexOutOfBoundsException("index: $index, size: 4")
    }
}

/** Converts a value-domain type to and from its numeric animation vector. */
interface TwoWayConverter<T, V : AnimationVector> {

    val convertToVector: (T) -> V

    val convertFromVector: (V) -> T
}

fun <T, V : AnimationVector> TwoWayConverter(
    convertToVector: (T) -> V,
    convertFromVector: (V) -> T,
): TwoWayConverter<T, V> = object : TwoWayConverter<T, V> {
    override val convertToVector: (T) -> V = convertToVector
    override val convertFromVector: (V) -> T = convertFromVector
}

internal fun createMutableVector(size: Int): MutableAnimationVector = when (size) {
    1 -> AnimationVector1D()
    2 -> AnimationVector2D()
    3 -> AnimationVector3D()
    4 -> AnimationVector4D()
    else -> {
        require(size > 0) { "Animation vector dimension must be positive: $size" }
        AnimationVectorND(size)
    }
}

/** Copies the vector coordinates into a newly allocated list. */
fun AnimationVector.toList(): List<Float> = List(size) { get(it) }

/** Copies the vector coordinates into a newly allocated array. */
fun AnimationVector.toFloatArray(): FloatArray = FloatArray(size) { get(it) }

/** Converts [FloatArray] values to an [AnimationVectorND]. */
val FloatArrayVectorConverter: TwoWayConverter<FloatArray, AnimationVectorND> =
    TwoWayConverter(
        convertToVector = { AnimationVectorND(it.copyOf()) },
        convertFromVector = { it.toFloatArray() },
    )

/** Converts `List<Float>` values to an [AnimationVectorND]. */
val FloatListVectorConverter: TwoWayConverter<List<Float>, AnimationVectorND> =
    TwoWayConverter(
        convertToVector = { AnimationVectorND(it.toFloatArray()) },
        convertFromVector = { it.toList() },
    )

/** Builds an arbitrary-dimensional converter from coordinate callbacks. */
fun <T> floatArrayConverter(
    toFloatArray: (T) -> FloatArray,
    fromFloatArray: (FloatArray) -> T,
): TwoWayConverter<T, AnimationVectorND> = TwoWayConverter(
    convertToVector = { AnimationVectorND(toFloatArray(it)) },
    convertFromVector = { fromFloatArray(it.toFloatArray()) },
)

/** Builds an arbitrary-dimensional converter from list callbacks. */
fun <T> floatListConverter(
    toFloatList: (T) -> List<Float>,
    fromFloatList: (List<Float>) -> T,
): TwoWayConverter<T, AnimationVectorND> = TwoWayConverter(
    convertToVector = { AnimationVectorND(toFloatList(it).toFloatArray()) },
    convertFromVector = { fromFloatList(it.toList()) },
)

internal fun AnimationVector.copyToMutable(): MutableAnimationVector {
    val out = createMutableVector(size)
    for (index in 0 until size) out[index] = get(index)
    if (this is AnimationVector4D && out is AnimationVector4D) out.colorSpace = colorSpace
    return out
}

internal fun AnimationVector.copyInto(out: MutableAnimationVector) {
    for (index in 0 until out.size) out[index] = get(index)
}

internal fun AnimationVector.isZero(threshold: Float = 0f): Boolean {
    for (index in 0 until size) {
        if (kotlin.math.abs(get(index)) > threshold) return false
    }
    return true
}

internal fun AnimationVector.maxAbs(): Float {
    var result = 0f
    for (index in 0 until size) {
        val value = kotlin.math.abs(get(index))
        if (value > result) result = value
    }
    return result
}

internal fun lerpVectors(
    start: AnimationVector,
    end: AnimationVector,
    fraction: Float,
    out: MutableAnimationVector,
) {
    for (index in 0 until out.size) {
        out[index] = start[index] + (end[index] - start[index]) * fraction
    }
}

internal val FloatConverter: TwoWayConverter<Float, AnimationVector1D> =
    TwoWayConverter({ AnimationVector1D(it) }, { it.value })

internal val IntConverter: TwoWayConverter<Int, AnimationVector1D> =
    TwoWayConverter({ AnimationVector1D(it.toFloat()) }, { floatToInt(it.value) })

internal val DpConverter: TwoWayConverter<Dp, AnimationVector1D> =
    TwoWayConverter({ AnimationVector1D(it.value) }, { Dp(it.value) })

internal val ColorConverter: TwoWayConverter<Color, AnimationVector4D> =
    TwoWayConverter(
        convertToVector = {
            AnimationVector4D(it.red.toFloat(), it.green.toFloat(), it.blue.toFloat(), it.alpha.toFloat()).also { vector ->
                vector.colorSpace = it.colorSpace.takeIf { space -> space != ColorSpace.Srgb }
            }
        },
        convertFromVector = {
            Color.fromArgb(
                alpha = colorChannel(it.v4),
                red = colorChannel(it.v1),
                green = colorChannel(it.v2),
                blue = colorChannel(it.v3),
                colorSpace = it.colorSpace ?: ColorSpace.Srgb,
            )
        },
    )

/**
 * Converts both endpoints to a common color space so channel interpolation is
 * physically consistent. The start's color space is preserved; a null metadata
 * value denotes sRGB.
 */
internal fun normalizeColorVectorSpaces(start: MutableAnimationVector, end: MutableAnimationVector) {
    if (start !is AnimationVector4D || end !is AnimationVector4D) return
    if (start.colorSpace == null && end.colorSpace == null) return
    val common = start.colorSpace ?: ColorSpace.Srgb
    val endSpace = end.colorSpace ?: ColorSpace.Srgb
    if (endSpace != common) {
        val converted = Color.fromArgb(
            alpha = colorChannel(end.v4),
            red = colorChannel(end.v1),
            green = colorChannel(end.v2),
            blue = colorChannel(end.v3),
            colorSpace = endSpace,
        ).convert(common)
        end.v1 = converted.red.toFloat()
        end.v2 = converted.green.toFloat()
        end.v3 = converted.blue.toFloat()
        end.v4 = converted.alpha.toFloat()
    }
    val metadata = common.takeIf { it != ColorSpace.Srgb }
    start.colorSpace = metadata
    end.colorSpace = metadata
}

internal val OffsetConverter: TwoWayConverter<Offset, AnimationVector2D> =
    TwoWayConverter({ AnimationVector2D(it.x, it.y) }, { Offset(it.v1, it.v2) })

internal val SizeConverter: TwoWayConverter<Size, AnimationVector2D> =
    TwoWayConverter({ AnimationVector2D(it.width, it.height) }, { Size(it.v1, it.v2) })

internal val RectConverter: TwoWayConverter<Rect, AnimationVector4D> =
    TwoWayConverter(
        { AnimationVector4D(it.left, it.top, it.right, it.bottom) },
        { Rect(it.v1, it.v2, it.v3, it.v4) },
    )

internal val IntOffsetConverter: TwoWayConverter<IntOffset, AnimationVector2D> =
    TwoWayConverter(
        { AnimationVector2D(it.x.toFloat(), it.y.toFloat()) },
        { IntOffset(floatToInt(it.v1), floatToInt(it.v2)) },
    )

internal val IntSizeConverter: TwoWayConverter<IntSize, AnimationVector2D> =
    TwoWayConverter(
        { AnimationVector2D(it.width.toFloat(), it.height.toFloat()) },
        { IntSize(floatToInt(it.v1), floatToInt(it.v2)) },
    )

private fun colorChannel(value: Float): Int = when {
    value.isNaN() -> 0
    else -> value.roundToInt().coerceIn(0, 255)
}

private fun floatToInt(value: Float): Int = when {
    value.isNaN() -> 0
    value >= Int.MAX_VALUE.toFloat() -> Int.MAX_VALUE
    value <= Int.MIN_VALUE.toFloat() -> Int.MIN_VALUE
    else -> value.roundToInt()
}

/** Built-in vector converter for a [Float]. */
val Float.Companion.VectorConverter: TwoWayConverter<Float, AnimationVector1D> get() = FloatConverter

/** Built-in vector converter for an [Int]. */
val Int.Companion.VectorConverter: TwoWayConverter<Int, AnimationVector1D> get() = IntConverter

/** Built-in vector converter for a [Dp]. */
val Dp.Companion.VectorConverter: TwoWayConverter<Dp, AnimationVector1D> get() = DpConverter

/** Built-in vector converter for a [Color]. */
val Color.Companion.VectorConverter: TwoWayConverter<Color, AnimationVector4D> get() = ColorConverter

/** Built-in vector converter for an [Offset]. */
val Offset.Companion.VectorConverter: TwoWayConverter<Offset, AnimationVector2D> get() = OffsetConverter

/** Built-in vector converter for a [Size]. */
val Size.Companion.VectorConverter: TwoWayConverter<Size, AnimationVector2D> get() = SizeConverter

/** Built-in vector converter for a [Rect]. */
val Rect.Companion.VectorConverter: TwoWayConverter<Rect, AnimationVector4D> get() = RectConverter

/** Built-in vector converter for an [IntOffset]. */
val IntOffset.Companion.VectorConverter: TwoWayConverter<IntOffset, AnimationVector2D> get() = IntOffsetConverter

/** Built-in vector converter for an [IntSize]. */
val IntSize.Companion.VectorConverter: TwoWayConverter<IntSize, AnimationVector2D> get() = IntSizeConverter
