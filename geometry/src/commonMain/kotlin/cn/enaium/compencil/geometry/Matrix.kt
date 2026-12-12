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

import kotlin.math.cos
import kotlin.math.sin

/**
 * A 2D affine transform using the column-major layout
 *
 * ```
 * | a c tx |
 * | b d ty |
 * | 0 0  1 |
 * ```
 *
 * and mapping `(x, y)` to `(a*x + c*y + tx, b*x + d*y + ty)`.
 */
data class Matrix(
    val a: Float = 1f,
    val b: Float = 0f,
    val c: Float = 0f,
    val d: Float = 1f,
    val tx: Float = 0f,
    val ty: Float = 0f,
) {

    /** Applies this transform to a point. */
    fun map(point: Offset): Offset = Offset(
        a * point.x + c * point.y + tx,
        b * point.x + d * point.y + ty,
    )

    /** Applies this transform to a vector, ignoring translation. */
    fun mapVector(x: Float, y: Float): Offset = Offset(a * x + c * y, b * x + d * y)

    /** Returns `this * other`, so [other] is applied first and then this transform. */
    operator fun times(other: Matrix): Matrix = Matrix(
        a = a * other.a + c * other.b,
        b = b * other.a + d * other.b,
        c = a * other.c + c * other.d,
        d = b * other.c + d * other.d,
        tx = a * other.tx + c * other.ty + tx,
        ty = b * other.tx + d * other.ty + ty,
    )

    fun translated(dx: Float, dy: Float): Matrix = this * Matrix(tx = dx, ty = dy)

    fun scaled(scaleX: Float, scaleY: Float): Matrix = this * Matrix(a = scaleX, d = scaleY)

    fun rotated(degrees: Float): Matrix = this * rotation(degrees)

    fun inverted(): Matrix? {
        val determinant = a * d - b * c
        if (determinant == 0f) return null
        val inverse = 1f / determinant
        return Matrix(
            a = d * inverse,
            b = -b * inverse,
            c = -c * inverse,
            d = a * inverse,
            tx = (c * ty - d * tx) * inverse,
            ty = (b * tx - a * ty) * inverse,
        )
    }

    val isIdentity: Boolean
        get() = a == 1f && b == 0f && c == 0f && d == 1f && tx == 0f && ty == 0f

    /** True when this transform only offsets geometry, leaving axis-aligned shapes axis-aligned. */
    val isTranslationOnly: Boolean
        get() = a == 1f && b == 0f && c == 0f && d == 1f

    companion object {
        val Identity = Matrix()

        fun translation(dx: Float, dy: Float): Matrix = Matrix(tx = dx, ty = dy)

        fun scale(scaleX: Float, scaleY: Float): Matrix = Matrix(a = scaleX, d = scaleY)

        fun rotation(degrees: Float): Matrix {
            val radians = degrees * kotlin.math.PI.toFloat() / 180f
            val cos = cos(radians)
            val sin = sin(radians)
            return Matrix(a = cos, b = sin, c = -sin, d = cos)
        }

        fun rotationAroundPivot(degrees: Float, pivot: Offset): Matrix =
            translation(pivot.x, pivot.y) * rotation(degrees) * translation(-pivot.x, -pivot.y)

        fun scaleAroundPivot(scaleX: Float, scaleY: Float, pivot: Offset): Matrix =
            translation(pivot.x, pivot.y) * scale(scaleX, scaleY) * translation(-pivot.x, -pivot.y)
    }
}
