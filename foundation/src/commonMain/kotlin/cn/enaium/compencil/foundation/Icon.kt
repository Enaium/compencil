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
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathBuilder
import cn.enaium.compencil.graphics.StrokeCap
import cn.enaium.compencil.graphics.StrokeJoin
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BitmapPainter
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Painter
import cn.enaium.compencil.ui.rememberVectorPainter
import cn.enaium.compencil.ui.size

@Composable
fun Icon(
    image: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = rememberVectorPainter(image),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

/** Foundation icon for a [Painter], tinted with [tint]. */
@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        colorFilter = ColorFilter.tint(tint),
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/** Foundation icon for an [ImageBitmap], tinted with [tint]. */
@Composable
fun Icon(
    image: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = LocalContentColor.current,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    Icon(
        painter = remember(image) { BitmapPainter(image) },
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

private fun strokeIcon(
    name: String,
    strokeWidth: Float = 2f,
    pathBuilder: PathBuilder.() -> Unit,
): ImageVector = ImageVector.Builder(name).path(
    stroke = Brush.Solid(Color.Black),
    strokeLineWidth = strokeWidth,
    strokeLineCap = StrokeCap.Butt,
    strokeLineJoin = StrokeJoin.Miter,
    pathBuilder = pathBuilder,
).build()

private fun fillIcon(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name).path(
        fill = Brush.Solid(Color.Black),
        pathBuilder = pathBuilder,
    ).build()

private fun PathBuilder.circle(cx: Float, cy: Float, radius: Float) {
    addPath(Path().addCircle(Offset(cx, cy), radius))
}

object Icons {

    val Add = strokeIcon("Add") {
        moveTo(12f, 5f)
        lineTo(12f, 19f)
        moveTo(5f, 12f)
        lineTo(19f, 12f)
    }

    val Close = strokeIcon("Close") {
        moveTo(6f, 6f)
        lineTo(18f, 18f)
        moveTo(18f, 6f)
        lineTo(6f, 18f)
    }

    val Check = strokeIcon("Check") {
        moveTo(5f, 13f)
        lineTo(10f, 18f)
        lineTo(19f, 6f)
    }

    val Menu = strokeIcon("Menu") {
        moveTo(4f, 7f)
        lineTo(20f, 7f)
        moveTo(4f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 17f)
        lineTo(20f, 17f)
    }

    val Search = strokeIcon("Search") {
        circle(10f, 10f, 6f)
        moveTo(15f, 15f)
        lineTo(20f, 20f)
    }

    val ArrowBack = strokeIcon("ArrowBack") {
        moveTo(19f, 12f)
        lineTo(5f, 12f)
        moveTo(5f, 12f)
        lineTo(11f, 6f)
        moveTo(5f, 12f)
        lineTo(11f, 18f)
    }

    val MoreVert = ImageVector.Builder("MoreVert").apply {
        for (y in listOf(6f, 12f, 18f)) {
            path(fill = Brush.Solid(Color.Black)) {
                circle(12f, y, 1.6f)
            }
        }
    }.build()

    val Star = fillIcon("Star") {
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

    val Home = fillIcon("Home") {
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

    val Favorite = fillIcon("Favorite") {
        moveTo(12f, 20f)
        curveTo(6f, 15f, 3f, 12f, 3f, 8.5f)
        curveTo(3f, 6f, 5f, 4f, 7.5f, 4f)
        curveTo(9.5f, 4f, 11f, 5f, 12f, 6.5f)
        curveTo(13f, 5f, 14.5f, 4f, 16.5f, 4f)
        curveTo(19f, 4f, 21f, 6f, 21f, 8.5f)
        curveTo(21f, 12f, 18f, 15f, 12f, 20f)
        close()
    }

    val Settings = strokeIcon("Settings") {
        circle(12f, 12f, 5f)
        moveTo(12f, 2f)
        lineTo(12f, 5f)
        moveTo(12f, 19f)
        lineTo(12f, 22f)
        moveTo(2f, 12f)
        lineTo(5f, 12f)
        moveTo(19f, 12f)
        lineTo(22f, 12f)
    }

    val Person = ImageVector.Builder("Person").apply {
        path(fill = Brush.Solid(Color.Black)) {
            circle(12f, 8f, 4f)
        }
        path(fill = Brush.Solid(Color.Black)) {
            moveTo(4f, 21f)
            curveTo(4f, 16f, 8f, 14f, 12f, 14f)
            curveTo(16f, 14f, 20f, 16f, 20f, 21f)
            close()
        }
    }.build()
}

val Icons.Default: Icons get() = Icons
