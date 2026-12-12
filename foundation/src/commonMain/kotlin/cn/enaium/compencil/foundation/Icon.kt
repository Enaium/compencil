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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.semantics
import kotlin.math.min

/**
 * A resolution-independent icon description drawn on a 24x24 grid.
 */
class ImageVector(
    val name: String,
    val viewportWidth: Float = 24f,
    val viewportHeight: Float = 24f,
    val draw: DrawScope.(scale: Float, tint: Color) -> Unit,
)

@Composable
fun Icon(
    image: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics {
            role = SemanticsRole.Image
            label = contentDescription
            this.contentDescription = contentDescription
        }
    } else {
        modifier
    }
    Canvas(semanticsModifier) {
        val scale = min(size.width / image.viewportWidth, size.height / image.viewportHeight)
        image.draw(this, scale, tint)
    }
}

private fun DrawScope.iconLine(x1: Float, y1: Float, x2: Float, y2: Float, scale: Float, color: Color) {
    drawLine(
        Offset(x1 * scale, y1 * scale),
        Offset(x2 * scale, y2 * scale),
        color,
        (2f * scale).coerceAtLeast(1f),
    )
}

private fun DrawScope.iconCircle(cx: Float, cy: Float, radius: Float, scale: Float, color: Color) {
    val segments = 24
    var previous = Offset((cx + radius) * scale, cy * scale)
    for (index in 1..segments) {
        val angle = index * 2.0 * kotlin.math.PI / segments
        val next = Offset((cx + radius * kotlin.math.cos(angle)).toFloat() * scale, (cy + radius * kotlin.math.sin(angle)).toFloat() * scale)
        drawLine(previous, next, color, (2f * scale).coerceAtLeast(1f))
        previous = next
    }
}

private fun scaledPath(scale: Float, build: Path.() -> Unit): Path = Path().apply(build).transformed(Matrix.scale(scale, scale))

object Icons {

    val Add = ImageVector("Add") { scale, tint ->
        iconLine(12f, 5f, 12f, 19f, scale, tint)
        iconLine(5f, 12f, 19f, 12f, scale, tint)
    }

    val Close = ImageVector("Close") { scale, tint ->
        iconLine(6f, 6f, 18f, 18f, scale, tint)
        iconLine(18f, 6f, 6f, 18f, scale, tint)
    }

    val Check = ImageVector("Check") { scale, tint ->
        iconLine(5f, 13f, 10f, 18f, scale, tint)
        iconLine(10f, 18f, 19f, 6f, scale, tint)
    }

    val Menu = ImageVector("Menu") { scale, tint ->
        iconLine(4f, 7f, 20f, 7f, scale, tint)
        iconLine(4f, 12f, 20f, 12f, scale, tint)
        iconLine(4f, 17f, 20f, 17f, scale, tint)
    }

    val Search = ImageVector("Search") { scale, tint ->
        iconCircle(10f, 10f, 6f, scale, tint)
        iconLine(15f, 15f, 20f, 20f, scale, tint)
    }

    val ArrowBack = ImageVector("ArrowBack") { scale, tint ->
        iconLine(19f, 12f, 5f, 12f, scale, tint)
        iconLine(5f, 12f, 11f, 6f, scale, tint)
        iconLine(5f, 12f, 11f, 18f, scale, tint)
    }

    val MoreVert = ImageVector("MoreVert") { scale, tint ->
        drawCircle(Offset(12f * scale, 6f * scale), 1.6f * scale, tint)
        drawCircle(Offset(12f * scale, 12f * scale), 1.6f * scale, tint)
        drawCircle(Offset(12f * scale, 18f * scale), 1.6f * scale, tint)
    }

    val Star = ImageVector("Star") { scale, tint ->
        val path = scaledPath(scale) {
            moveTo(12f, 3f)
            lineTo(15f, 9f)
            lineTo(21f, 10f)
            lineTo(17f, 14.5f)
            lineTo(18f, 21f)
            lineTo(12f, 18f)
            lineTo(6f, 21f)
            lineTo(7f, 14.5f)
            lineTo(3f, 10f)
            lineTo(9f, 9f)
            close()
        }
        drawPath(path, tint)
    }

    val Home = ImageVector("Home") { scale, tint ->
        val path = scaledPath(scale) {
            moveTo(4f, 11f)
            lineTo(12f, 4f)
            lineTo(20f, 11f)
            lineTo(20f, 20f)
            lineTo(14f, 20f)
            lineTo(14f, 14f)
            lineTo(10f, 14f)
            lineTo(10f, 20f)
            lineTo(4f, 20f)
            close()
        }
        drawPath(path, tint)
    }

    val Favorite = ImageVector("Favorite") { scale, tint ->
        val path = scaledPath(scale) {
            moveTo(12f, 20f)
            cubicTo(6f, 15f, 3f, 12f, 3f, 8.5f)
            cubicTo(3f, 6f, 5f, 4f, 7.5f, 4f)
            cubicTo(9.5f, 4f, 11f, 5f, 12f, 6.5f)
            cubicTo(13f, 5f, 14.5f, 4f, 16.5f, 4f)
            cubicTo(19f, 4f, 21f, 6f, 21f, 8.5f)
            cubicTo(21f, 12f, 18f, 15f, 12f, 20f)
            close()
        }
        drawPath(path, tint)
    }

    val Settings = ImageVector("Settings") { scale, tint ->
        iconCircle(12f, 12f, 5f, scale, tint)
        iconLine(12f, 2f, 12f, 5f, scale, tint)
        iconLine(12f, 19f, 12f, 22f, scale, tint)
        iconLine(2f, 12f, 5f, 12f, scale, tint)
        iconLine(19f, 12f, 22f, 12f, scale, tint)
    }

    val Person = ImageVector("Person") { scale, tint ->
        drawCircle(Offset(12f * scale, 8f * scale), 4f * scale, tint)
        val path = scaledPath(scale) {
            moveTo(4f, 21f)
            cubicTo(4f, 16f, 8f, 14f, 12f, 14f)
            cubicTo(16f, 14f, 20f, 16f, 20f, 21f)
            close()
        }
        drawPath(path, tint)
    }
}

val Icons.Default: Icons get() = Icons
