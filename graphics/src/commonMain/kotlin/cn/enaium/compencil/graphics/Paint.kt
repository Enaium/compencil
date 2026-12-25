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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset

/** Whether a [Paint] fills or strokes shapes. */
enum class PaintingStyle {
    Fill,
    Stroke,
}

/** A mutable paint description matching Compose's graphics paint surface. */
class Paint {

    var color: Color = Color.Black

    var alpha: Float = 1f

    var isAntiAlias: Boolean = true

    var style: PaintingStyle = PaintingStyle.Fill

    var strokeWidth: Float = 0f

    var strokeCap: StrokeCap = StrokeCap.Butt

    var strokeJoin: StrokeJoin = StrokeJoin.Miter

    var strokeMiterLimit: Float = 4f

    var pathEffect: PathEffect? = null

    var blendMode: BlendMode = BlendMode.SrcOver

    var colorFilter: ColorFilter? = null

    var filterQuality: FilterQuality = FilterQuality.Bilinear

    /** Returns the stroke properties represented by this paint. */
    fun asStroke(): Stroke = Stroke(
        width = strokeWidth,
        miter = strokeMiterLimit,
        cap = strokeCap,
        join = strokeJoin,
        pathEffect = pathEffect,
    )

    fun reset() {
        color = Color.Black
        alpha = 1f
        isAntiAlias = true
        style = PaintingStyle.Fill
        strokeWidth = 0f
        strokeCap = StrokeCap.Butt
        strokeJoin = StrokeJoin.Miter
        strokeMiterLimit = 4f
        pathEffect = null
        blendMode = BlendMode.SrcOver
        colorFilter = null
        filterQuality = FilterQuality.Bilinear
    }
}

/** A composable-compatible shadow description. */
data class Shadow(
    val color: Color = Color.Black,
    val offset: Offset = Offset.Zero,
    val blurRadius: Float = 0f,
)

/** How vertices are connected by [Vertices]. */
enum class VertexMode {
    Triangles,
    TriangleStrip,
    TriangleFan,
}

/**
 * Triangle geometry for [cn.enaium.compencil.ui.DrawScope.drawVertices].
 *
 * Positions are in the draw scope's local coordinate space. Optional colors
 * are interpolated per triangle by the draw scope; indices reference positions
 * when supplied.
 */
class Vertices(
    val vertexMode: VertexMode,
    val positions: List<Offset>,
    val textureCoordinates: List<Offset>? = null,
    val colors: List<Color>? = null,
    val indices: List<Int>? = null,
) {

    init {
        require(positions.isNotEmpty()) { "Vertices requires at least one position" }
        require(textureCoordinates == null || textureCoordinates.size == positions.size) {
            "Texture coordinates must match the position count"
        }
        require(colors == null || colors.size == positions.size) {
            "Vertex colors must match the position count"
        }
        indices?.forEach { index ->
            require(index in positions.indices) { "Vertex index $index is out of bounds" }
        }
    }

    /** Returns triangle index triples in positions space. */
    fun triangles(): List<IntArray> {
        val source = indices ?: positions.indices.toList()
        if (source.size < 3) return emptyList()
        val result = ArrayList<IntArray>()
        when (vertexMode) {
            VertexMode.Triangles -> {
                var index = 0
                while (index + 2 < source.size) {
                    result.add(intArrayOf(source[index], source[index + 1], source[index + 2]))
                    index += 3
                }
            }
            VertexMode.TriangleStrip -> {
                for (index in 0 until source.size - 2) {
                    if (index % 2 == 0) {
                        result.add(intArrayOf(source[index], source[index + 1], source[index + 2]))
                    } else {
                        result.add(intArrayOf(source[index + 1], source[index], source[index + 2]))
                    }
                }
            }
            VertexMode.TriangleFan -> {
                for (index in 1 until source.size - 1) {
                    result.add(intArrayOf(source[0], source[index], source[index + 1]))
                }
            }
        }
        return result
    }
}
