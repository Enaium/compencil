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

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A 4x4 transform matrix using the column-major layout
 *
 * ```
 * | m00 m01 m02 m03 |      values = [m00, m10, m20, m30,
 * | m10 m11 m12 m13 |                m01, m11, m21, m31,
 * | m20 m21 m22 m23 |                m02, m12, m22, m32,
 * | m30 m31 m32 m33 |                m03, m13, m23, m33]
 * ```
 *
 * and mapping column vectors `v' = this * v`. Translation lives in
 * `m03, m13, m23` (indices 12, 13, 14). This is the Compose-style matrix API
 * kept separate from the immutable 2D [Matrix]; use [toMatrix] / [fromMatrix]
 * (or [toMatrix4]) to cross the boundary. Perspective transforms are only
 * meaningful on this 4x4 type; [toMatrix] extracts the 2D affine corner.
 */
class Matrix4(values: FloatArray = identityValues()) {

    private val data: FloatArray = values.copyOf()

    init {
        require(values.size == 16) { "Matrix4 requires 16 values, got ${values.size}" }
    }

    /** A copy of the raw column-major values. */
    val values: FloatArray get() = data.copyOf()

    operator fun get(row: Int, column: Int): Float = data[column * 4 + row]

    operator fun set(row: Int, column: Int, value: Float) {
        data[column * 4 + row] = value
    }

    /** Resets this matrix to identity. */
    fun reset(): Matrix4 {
        for (index in 0 until 16) data[index] = if (index % 5 == 0) 1f else 0f
        return this
    }

    /** Appends a translation in the matrix's coordinate space (`this = this * T`). */
    fun translate(x: Float = 0f, y: Float = 0f, z: Float = 0f): Matrix4 {
        val tx = data[0] * x + data[4] * y + data[8] * z + data[12]
        val ty = data[1] * x + data[5] * y + data[9] * z + data[13]
        val tz = data[2] * x + data[6] * y + data[10] * z + data[14]
        val tw = data[3] * x + data[7] * y + data[11] * z + data[15]
        data[12] = tx
        data[13] = ty
        data[14] = tz
        data[15] = tw
        return this
    }

    /** Appends a scale in the matrix's coordinate space (`this = this * S`). */
    fun scale(x: Float = 1f, y: Float = 1f, z: Float = 1f): Matrix4 {
        for (row in 0 until 4) {
            data[row] *= x
            data[4 + row] *= y
            data[8 + row] *= z
        }
        return this
    }

    /** Appends a rotation around the X axis, in degrees. */
    fun rotateX(degrees: Float): Matrix4 = rotate(degrees, 1f, 0f, 0f)

    /** Appends a rotation around the Y axis, in degrees. */
    fun rotateY(degrees: Float): Matrix4 = rotate(degrees, 0f, 1f, 0f)

    /** Appends a rotation around the Z axis, in degrees. */
    fun rotateZ(degrees: Float): Matrix4 = rotate(degrees, 0f, 0f, 1f)

    /**
     * Appends a rotation of [degrees] around the axis `(axisX, axisY, axisZ)`.
     * The axis is normalized first; a zero-length axis is a no-op.
     */
    fun rotate(degrees: Float, axisX: Float, axisY: Float, axisZ: Float): Matrix4 {
        val length = sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ)
        if (length == 0f || degrees == 0f) return this
        val x = axisX / length
        val y = axisY / length
        val z = axisZ / length
        val radians = degrees * (PI / 180.0)
        val c = cos(radians).toFloat()
        val s = sin(radians).toFloat()
        val t = 1f - c
        // Rotation matrix, column-major.
        val r = Matrix4(
            floatArrayOf(
                t * x * x + c, t * x * y + s * z, t * x * z - s * y, 0f,
                t * x * y - s * z, t * y * y + c, t * y * z + s * x, 0f,
                t * x * z + s * y, t * y * z - s * x, t * z * z + c, 0f,
                0f, 0f, 0f, 1f,
            ),
        )
        return multiply(r)
    }

    /** Multiplies this matrix by [other] in place (`this = this * other`). */
    fun multiply(other: Matrix4): Matrix4 {
        val a = data.copyOf()
        val b = other.data
        for (column in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) sum += a[k * 4 + row] * b[column * 4 + k]
                data[column * 4 + row] = sum
            }
        }
        return this
    }

    /** Returns `this * other` without mutating either matrix. */
    operator fun times(other: Matrix4): Matrix4 = Matrix4(data).multiply(other)

    operator fun timesAssign(other: Matrix4) {
        multiply(other)
    }

    /** Alias for [multiply] returning a new matrix, useful for readable pipelines. */
    fun multipliedBy(other: Matrix4): Matrix4 = this * other

    /**
     * Inverts this matrix in place. Returns false when the matrix is singular,
     * leaving the receiver unchanged.
     */
    fun invert(): Boolean {
        // Row-major working copies make Gauss-Jordan elimination easier to read.
        val m = FloatArray(16) { val row = it / 4; val column = it % 4; data[column * 4 + row] }
        val inverse = FloatArray(16) { if (it / 4 == it % 4) 1f else 0f }
        for (column in 0 until 4) {
            var pivot = column
            var pivotValue = abs(m[column * 4 + column])
            for (row in column + 1 until 4) {
                val candidate = abs(m[row * 4 + column])
                if (candidate > pivotValue) {
                    pivotValue = candidate
                    pivot = row
                }
            }
            if (pivotValue < 1e-7f) return false
            if (pivot != column) {
                for (k in 0 until 4) {
                    val swap = m[column * 4 + k]
                    m[column * 4 + k] = m[pivot * 4 + k]
                    m[pivot * 4 + k] = swap
                    val inverseSwap = inverse[column * 4 + k]
                    inverse[column * 4 + k] = inverse[pivot * 4 + k]
                    inverse[pivot * 4 + k] = inverseSwap
                }
            }
            val divisor = m[column * 4 + column]
            for (k in 0 until 4) {
                m[column * 4 + k] /= divisor
                inverse[column * 4 + k] /= divisor
            }
            for (row in 0 until 4) {
                if (row == column) continue
                val factor = m[row * 4 + column]
                if (factor == 0f) continue
                for (k in 0 until 4) {
                    m[row * 4 + k] -= factor * m[column * 4 + k]
                    inverse[row * 4 + k] -= factor * inverse[column * 4 + k]
                }
            }
        }
        for (row in 0 until 4) {
            for (column in 0 until 4) {
                data[column * 4 + row] = inverse[row * 4 + column]
            }
        }
        return true
    }

    /** Returns a new inverted matrix, or null when this matrix is singular. */
    fun inverted(): Matrix4? {
        val copy = Matrix4(data)
        return if (copy.invert()) copy else null
    }

    /**
     * Transforms a 4D vector by this matrix without perspective division.
     * Returns `[x, y, z, w]`.
     */
    fun map4D(x: Float = 0f, y: Float = 0f, z: Float = 0f, w: Float = 1f): FloatArray = floatArrayOf(
        data[0] * x + data[4] * y + data[8] * z + data[12] * w,
        data[1] * x + data[5] * y + data[9] * z + data[13] * w,
        data[2] * x + data[6] * y + data[10] * z + data[14] * w,
        data[3] * x + data[7] * y + data[11] * z + data[15] * w,
    )

    /** Maps a 3D point and projects it into 2D with perspective division. */
    fun map(x: Float, y: Float, z: Float = 0f): Offset {
        val projected = map4D(x, y, z, 1f)
        val w = projected[3]
        return if (w != 0f && w != 1f) Offset(projected[0] / w, projected[1] / w) else Offset(projected[0], projected[1])
    }

    /** Maps a 2D point at z = 0 and projects it with perspective division. */
    fun map(point: Offset): Offset = map(point.x, point.y, 0f)

    /** Maps a direction vector (w = 0), applying perspective division when present. */
    fun mapVector(x: Float, y: Float, z: Float = 0f): Offset {
        val mapped = map4D(x, y, z, 0f)
        val w = mapped[3]
        return if (w != 0f && w != 1f) Offset(mapped[0] / w, mapped[1] / w) else Offset(mapped[0], mapped[1])
    }

    /** Copies the 2D affine corner of this matrix into a new [Matrix]. */
    fun toMatrix(): Matrix = Matrix(
        a = data[0],
        b = data[1],
        c = data[4],
        d = data[5],
        tx = data[12],
        ty = data[13],
    )

    /** Replaces this matrix with another 4x4 matrix. */
    fun setFrom(matrix: Matrix4): Matrix4 {
        matrix.data.copyInto(data)
        return this
    }

    /** Replaces this matrix with the 4x4 embedding of a 2D affine [Matrix]. */
    fun setFrom(matrix: Matrix): Matrix4 {
        reset()
        data[0] = matrix.a
        data[1] = matrix.b
        data[4] = matrix.c
        data[5] = matrix.d
        data[12] = matrix.tx
        data[13] = matrix.ty
        return this
    }

    val isIdentity: Boolean
        get() {
            for (index in 0 until 16) {
                val expected = if (index % 5 == 0) 1f else 0f
                if (data[index] != expected) return false
            }
            return true
        }

    override fun equals(other: Any?): Boolean = other is Matrix4 && data.contentEquals(other.data)

    override fun hashCode(): Int = data.contentHashCode()

    override fun toString(): String = buildString {
        append("Matrix4([")
        for (row in 0 until 4) {
            for (column in 0 until 4) {
                if (column > 0) append(", ")
                append(data[column * 4 + row])
            }
            if (row < 3) append("; ")
        }
        append("])")
    }

    companion object {
        val Identity: Matrix4 get() = Matrix4()

        private fun identityValues(): FloatArray =
            FloatArray(16) { if (it % 5 == 0) 1f else 0f }

        fun identity(): Matrix4 = Matrix4()

        fun translation(x: Float = 0f, y: Float = 0f, z: Float = 0f): Matrix4 =
            Matrix4().translate(x, y, z)

        fun scale(x: Float = 1f, y: Float = 1f, z: Float = 1f): Matrix4 =
            Matrix4().scale(x, y, z)

        fun rotation(degrees: Float, axisX: Float, axisY: Float, axisZ: Float): Matrix4 =
            Matrix4().rotate(degrees, axisX, axisY, axisZ)

        /** Creates a 4x4 matrix from [values] in column-major order. */
        fun fromValues(values: FloatArray): Matrix4 = Matrix4(values)

        /** Embeds a 2D affine [Matrix] into a new 4x4 matrix. */
        fun fromMatrix(matrix: Matrix): Matrix4 = Matrix4().setFrom(matrix)
    }
}

/** Embeds this 2D affine transform into a new 4x4 matrix with z = 0, w = 1. */
fun Matrix.toMatrix4(): Matrix4 = Matrix4.fromMatrix(this)
