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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PathParserTest {

    @Test
    fun parsesAbsoluteAndRelativeCommands() {
        val nodes = PathParser.parse("M10 10 l5 0 v5 h-5 z")
        assertEquals(PathNode.MoveTo(10f, 10f), nodes[0])
        assertEquals(PathNode.LineTo(15f, 10f), nodes[1])
        assertEquals(PathNode.LineTo(15f, 15f), nodes[2])
        assertEquals(PathNode.LineTo(10f, 15f), nodes[3])
        assertEquals(PathNode.Close, nodes[4])
    }

    @Test
    fun resolvesReflectedControls() {
        val nodes = PathParser.parse("M0 0 C1 2 3 4 5 6 S7 8 9 10 Q11 12 13 14 T15 16")
        assertEquals(
            PathNode.CubicTo(1f, 2f, 3f, 4f, 5f, 6f),
            nodes[1],
        )
        assertEquals(
            PathNode.CubicTo(7f, 8f, 7f, 8f, 9f, 10f),
            nodes[2],
        )
        assertTrue(nodes[3] is PathNode.QuadTo)
        assertTrue(nodes[4] is PathNode.QuadTo)
    }

    @Test
    fun parsesEllipticalArcAndFlattensIt() {
        val nodes = PathParser.parse("M2 10 A8 8 0 1 1 18 10")
        val arc = nodes[1]
        assertTrue(arc is PathNode.ArcTo)
        val path = Path().addPathNodes(nodes)
        val points = path.flatten()
        assertTrue(points.isNotEmpty())
        val bounds = path.bounds()
        assertTrue(bounds.width > 10f)
        assertTrue(bounds.height > 5f)
    }

    @Test
    fun relativePathNodesTransformLikeTheirAbsoluteForm() {
        val relative = Path().apply {
            moveTo(2f, 3f)
            lineToRelative(4f, 1f)
            quadToRelative(2f, 2f, 3f, 0f)
        }
        val absolute = Path().addPathNodes(relative.toAbsoluteNodes())
        val matrix = cn.enaium.compencil.geometry.Matrix(
            a = 2f, b = 0f, c = 0f, d = 2f, tx = 5f, ty = 7f,
        )
        val a = relative.transformed(matrix).flatten()
        val b = absolute.transformed(matrix).flatten()
        assertEquals(a.size, b.size)
        for (index in a.indices) {
            assertTrue(a[index].contentEquals(b[index]))
        }
    }
}
