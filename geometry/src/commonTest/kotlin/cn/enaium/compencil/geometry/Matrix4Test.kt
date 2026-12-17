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

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Matrix4Test {

    @Test
    fun identityAndTranslationMapPoints() {
        assertTrue(Matrix4.identity().isIdentity)
        assertEquals(Offset(3f, 4f), Matrix4.identity().map(Offset(3f, 4f)))
        val moved = Matrix4().translate(10f, 20f, 5f)
        assertEquals(Offset(13f, 24f), moved.map(Offset(3f, 4f)))
        val mapped = moved.map4D(3f, 4f, 5f, 1f)
        assertEquals(13f, mapped[0])
        assertEquals(24f, mapped[1])
        assertEquals(10f, mapped[2])
        assertEquals(1f, mapped[3])
    }

    @Test
    fun scaleAndRotationsComposeLikeThe2dMatrix() {
        val scaled = Matrix4().scale(2f, 3f, 1f)
        assertEquals(Offset(4f, 9f), scaled.map(Offset(2f, 3f)))

        val rotated = Matrix4().rotateZ(90f)
        assertOffsetClose(Offset(0f, 1f), rotated.map(Offset(1f, 0f)))

        val rotatedX = Matrix4().rotateX(90f).map4D(0f, 1f, 0f, 1f)
        assertFloatClose(0f, rotatedX[0])
        assertFloatClose(0f, rotatedX[1])
        assertFloatClose(1f, rotatedX[2])

        val rotatedY = Matrix4().rotateY(90f).map4D(0f, 0f, 1f, 1f)
        assertFloatClose(1f, rotatedY[0])
        assertFloatClose(0f, rotatedY[2])

        val axis = Matrix4().rotate(90f, 0f, 0f, 2f)
        assertOffsetClose(Offset(0f, 1f), axis.map(Offset(1f, 0f)))
        val lengthPreserved = Matrix4().rotate(60f, 1f, 2f, 3f).map4D(1f, 2f, 3f, 1f)
        assertFloatClose(kotlin.math.sqrt(14f), kotlin.math.sqrt(
            lengthPreserved[0] * lengthPreserved[0] +
                lengthPreserved[1] * lengthPreserved[1] +
                lengthPreserved[2] * lengthPreserved[2],
        ))
    }

    @Test
    fun timesReturnsComposedMatrixWithoutMutatingOperands() {
        val translate = Matrix4.translation(10f, 0f)
        val rotate = Matrix4().rotateZ(90f)
        val before = rotate.values.copyOf()
        val composed = translate * rotate
        assertEquals(Offset(10f, 1f), composed.map(Offset(1f, 0f)))
        assertTrue(before.contentEquals(rotate.values))
        assertTrue(translate.isIdentity.not())

        val multiplied = Matrix4().multiply(translate).multiply(rotate)
        assertOffsetClose(composed.map(Offset(2f, 3f)), multiplied.map(Offset(2f, 3f)))
    }

    @Test
    fun invertRestoresIdentityAndRejectsSingularMatrices() {
        val matrix = Matrix4()
            .translate(12f, -7f, 3f)
            .rotateZ(35f)
            .scale(2f, 0.5f, 1f)
        val inverse = matrix.inverted()
        assertNotNull(inverse)
        val identity = matrix * inverse
        for (row in 0 until 4) {
            for (column in 0 until 4) {
                val expected = if (row == column) 1f else 0f
                assertFloatClose(expected, identity[row, column], 1e-3f)
            }
        }
        val point = Offset(4f, 9f)
        assertOffsetClose(point, inverse.map(matrix.map(point)))

        val singular = Matrix4().scale(0f, 1f, 1f)
        val singularValues = singular.values
        assertFalse(singular.invert())
        assertTrue(singularValues.contentEquals(singular.values))
        assertNull(singular.inverted())
    }

    @Test
    fun mapsWithPerspectiveDivision() {
        val perspective = Matrix4().apply {
            this[3, 2] = 1f
        }
        val mapped = perspective.map(2f, 0f, 1f)
        assertFloatClose(1f, mapped.x)
        assertFloatClose(0f, mapped.y)
        val raw = perspective.map4D(2f, 0f, 1f, 1f)
        assertFloatClose(2f, raw[0])
        assertFloatClose(2f, raw[3])
    }

    @Test
    fun convertsBetween2dMatrixAndMatrix4() {
        val affine = Matrix(a = 2f, b = 0.5f, c = -0.25f, d = 3f, tx = 7f, ty = -4f)
        val matrix4 = affine.toMatrix4()
        for (point in listOf(Offset.Zero, Offset(1f, 2f), Offset(-3f, 5f))) {
            assertOffsetClose(affine.map(point), matrix4.map(point))
        }
        assertEquals(affine, matrix4.toMatrix())
        assertEquals(matrix4, Matrix4.fromMatrix(affine))
        assertEquals(matrix4, Matrix4().setFrom(affine))
        assertEquals(matrix4, Matrix4().setFrom(matrix4))
        assertEquals(matrix4.hashCode(), matrix4.toMatrix().toMatrix4().hashCode())
        assertTrue(matrix4.toString().startsWith("Matrix4(["))
    }

    @Test
    fun valuesAreCopiedAndEqualityUsesContent() {
        val values = FloatArray(16) { if (it % 5 == 0) 1f else 0f }
        val matrix = Matrix4(values)
        values[0] = 99f
        assertEquals(1f, matrix[0, 0])
        val exported = matrix.values
        exported[0] = 42f
        assertEquals(1f, matrix[0, 0])
        assertEquals(matrix, Matrix4())
    }

    private fun assertOffsetClose(expected: Offset, actual: Offset, tolerance: Float = 1e-4f) {
        assertFloatClose(expected.x, actual.x, tolerance)
        assertFloatClose(expected.y, actual.y, tolerance)
    }

    private fun assertFloatClose(expected: Float, actual: Float, tolerance: Float = 1e-4f) {
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected but was $actual")
    }
}
