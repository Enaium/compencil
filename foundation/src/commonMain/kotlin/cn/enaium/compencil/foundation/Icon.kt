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
import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.GroupFreeComposable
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
@GroupFreeComposable
@NonRestartableComposable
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

private fun PathBuilder.polyline(vararg points: Pair<Float, Float>) {
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) moveTo(x, y) else lineTo(x, y)
    }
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

    val ArrowForward = strokeIcon("ArrowForward") {
        polyline(5f to 12f, 19f to 12f)
        polyline(13f to 6f, 19f to 12f, 13f to 18f)
    }
    val ArrowDropDown = fillIcon("ArrowDropDown") {
        polyline(7f to 10f, 12f to 15f, 17f to 10f)
        close()
    }
    val ArrowUpward = strokeIcon("ArrowUpward") {
        polyline(12f to 19f, 12f to 5f)
        polyline(6f to 11f, 12f to 5f, 18f to 11f)
    }
    val ArrowDownward = strokeIcon("ArrowDownward") {
        polyline(12f to 5f, 12f to 19f)
        polyline(6f to 13f, 12f to 19f, 18f to 13f)
    }
    val ChevronLeft = strokeIcon("ChevronLeft") { polyline(15f to 6f, 9f to 12f, 15f to 18f) }
    val ChevronRight = strokeIcon("ChevronRight") { polyline(9f to 6f, 15f to 12f, 9f to 18f) }
    val ExpandMore = strokeIcon("ExpandMore") { polyline(6f to 9f, 12f to 15f, 18f to 9f) }
    val ExpandLess = strokeIcon("ExpandLess") { polyline(6f to 15f, 12f to 9f, 18f to 15f) }
    val Edit = strokeIcon("Edit") {
        polyline(4f to 20f, 8f to 19f, 20f to 7f, 17f to 4f, 5f to 16f)
        close()
    }
    val Delete = strokeIcon("Delete") {
        polyline(4f to 7f, 20f to 7f)
        polyline(9f to 7f, 9f to 4f, 15f to 4f, 15f to 7f)
        polyline(6f to 7f, 7f to 21f, 17f to 21f, 18f to 7f)
        polyline(10f to 11f, 10f to 17f)
        polyline(14f to 11f, 14f to 17f)
    }
    val Info = strokeIcon("Info") {
        circle(12f, 12f, 9f)
        polyline(12f to 11f, 12f to 17f)
        circle(12f, 7.5f, 0.8f)
    }
    val Warning = strokeIcon("Warning") {
        polyline(12f to 3f, 22f to 20f, 2f to 20f)
        close()
        polyline(12f to 9f, 12f to 14f)
        circle(12f, 17f, 0.8f)
    }
    val Error = strokeIcon("Error") {
        circle(12f, 12f, 9f)
        polyline(8f to 8f, 16f to 16f)
        polyline(16f to 8f, 8f to 16f)
    }
    val Lock = strokeIcon("Lock") {
        polyline(5f to 11f, 19f to 11f, 19f to 21f, 5f to 21f)
        close()
        polyline(8f to 11f, 8f to 7f, 12f to 4f, 16f to 7f, 16f to 11f)
        circle(12f, 16f, 1.2f)
    }
    val LockOpen = strokeIcon("LockOpen") {
        polyline(5f to 11f, 19f to 11f, 19f to 21f, 5f to 21f)
        close()
        polyline(8f to 11f, 8f to 7f, 12f to 4f, 16f to 7f)
    }
    val Email = strokeIcon("Email") {
        polyline(3f to 6f, 21f to 6f, 21f to 18f, 3f to 18f)
        close()
        polyline(3f to 6f, 12f to 13f, 21f to 6f)
    }
    val Phone = strokeIcon("Phone") {
        curveTo(6f, 3f, 4f, 5f, 5f, 9f)
        curveTo(7f, 15f, 9f, 17f, 15f, 19f)
        curveTo(19f, 20f, 21f, 18f, 21f, 15f)
        lineTo(16f, 13f)
        lineTo(14f, 15f)
        curveTo(12f, 14f, 10f, 12f, 9f, 10f)
        lineTo(11f, 8f)
        close()
    }
    val LocationOn = strokeIcon("LocationOn") {
        curveTo(12f, 22f, 5f, 14f, 5f, 9f)
        curveTo(5f, 5f, 8f, 2f, 12f, 2f)
        curveTo(16f, 2f, 19f, 5f, 19f, 9f)
        curveTo(19f, 14f, 12f, 22f, 12f, 22f)
        close()
        circle(12f, 9f, 2.5f)
    }
    val CalendarToday = strokeIcon("CalendarToday") {
        polyline(3f to 5f, 21f to 5f, 21f to 21f, 3f to 21f)
        close()
        polyline(3f to 10f, 21f to 10f)
        polyline(7f to 3f, 7f to 7f)
        polyline(17f to 3f, 17f to 7f)
    }
    val Refresh = strokeIcon("Refresh") {
        curveTo(20f, 12f, 20f, 17f, 16f, 19f)
        curveTo(12f, 21f, 7f, 20f, 4f, 16f)
        polyline(4f to 16f, 4f to 11f, 9f to 11f)
        polyline(4f to 16f, 9f to 16f)
    }
    val Share = strokeIcon("Share") {
        circle(18f, 5f, 2.5f)
        circle(6f, 12f, 2.5f)
        circle(18f, 19f, 2.5f)
        polyline(16f to 6f, 8f to 11f)
        polyline(8f to 13f, 16f to 18f)
    }
    val Download = strokeIcon("Download") {
        polyline(12f to 3f, 12f to 15f)
        polyline(7f to 10f, 12f to 15f, 17f to 10f)
        polyline(4f to 19f, 4f to 21f, 20f to 21f, 20f to 19f)
    }
    val Upload = strokeIcon("Upload") {
        polyline(12f to 16f, 12f to 4f)
        polyline(7f to 9f, 12f to 4f, 17f to 9f)
        polyline(4f to 19f, 4f to 21f, 20f to 21f, 20f to 19f)
    }
    val PlayArrow = fillIcon("PlayArrow") {
        polyline(7f to 4f, 20f to 12f, 7f to 20f)
        close()
    }
    val Pause = fillIcon("Pause") {
        polyline(7f to 5f, 10f to 5f, 10f to 19f, 7f to 19f)
        close()
        polyline(14f to 5f, 17f to 5f, 17f to 19f, 14f to 19f)
        close()
    }
    val Send = strokeIcon("Send") {
        polyline(3f to 20f, 21f to 12f, 3f to 4f, 7f to 12f)
        close()
        polyline(7f to 12f, 21f to 12f)
    }
    val FilterList = strokeIcon("FilterList") {
        polyline(3f to 6f, 21f to 6f)
        polyline(6f to 12f, 18f to 12f)
        polyline(10f to 18f, 14f to 18f)
    }
    val Notifications = strokeIcon("Notifications") {
        curveTo(5f, 17f, 7f, 15f, 7f, 10f)
        curveTo(7f, 5f, 17f, 5f, 17f, 10f)
        curveTo(17f, 15f, 19f, 17f, 19f, 17f)
        close()
        polyline(10f to 20f, 14f to 20f)
    }
    val AccountCircle = strokeIcon("AccountCircle") {
        circle(12f, 12f, 9f)
        circle(12f, 9f, 3f)
        curveTo(6f, 18f, 9f, 15f, 12f, 15f)
        curveTo(15f, 15f, 18f, 18f, 18f, 19f)
    }
    val ShoppingCart = strokeIcon("ShoppingCart") {
        polyline(2f to 4f, 5f to 4f, 7f to 16f, 19f to 16f, 21f to 8f, 6f to 8f)
        circle(8f, 20f, 1.5f)
        circle(18f, 20f, 1.5f)
    }
    val Bookmark = fillIcon("Bookmark") {
        polyline(6f to 3f, 18f to 3f, 18f to 21f, 12f to 17f, 6f to 21f)
        close()
    }
    val BookmarkBorder = strokeIcon("BookmarkBorder") {
        polyline(6f to 3f, 18f to 3f, 18f to 21f, 12f to 17f, 6f to 21f)
        close()
    }
    val ThumbUp = strokeIcon("ThumbUp") {
        polyline(7f to 11f, 10f to 4f, 13f to 11f, 13f to 14f, 19f to 14f)
        curveTo(21f, 14f, 20f, 19f, 18f, 19f)
        polyline(7f to 19f, 13f to 19f)
        polyline(4f to 11f, 7f to 11f, 7f to 19f, 4f to 19f)
        close()
    }
    val Visibility = strokeIcon("Visibility") {
        curveTo(2f, 12f, 7f, 5f, 12f, 5f)
        curveTo(17f, 5f, 22f, 12f, 22f, 12f)
        curveTo(17f, 19f, 7f, 19f, 2f, 12f)
        close()
        circle(12f, 12f, 3f)
    }
    val VisibilityOff = strokeIcon("VisibilityOff") {
        curveTo(2f, 12f, 7f, 5f, 12f, 5f)
        curveTo(17f, 5f, 22f, 12f, 22f, 12f)
        curveTo(17f, 19f, 7f, 19f, 2f, 12f)
        close()
        polyline(4f to 4f, 20f to 20f)
    }
    val Clear = strokeIcon("Clear") {
        polyline(6f to 6f, 18f to 18f)
        polyline(18f to 6f, 6f to 18f)
    }
    val Done = strokeIcon("Done") { polyline(5f to 13f, 10f to 18f, 19f to 6f) }
    val AddCircle = strokeIcon("AddCircle") {
        circle(12f, 12f, 9f)
        polyline(12f to 7f, 12f to 17f)
        polyline(7f to 12f, 17f to 12f)
    }
    val Remove = strokeIcon("Remove") { polyline(5f to 12f, 19f to 12f) }
    val MoreHoriz = ImageVector.Builder("MoreHoriz").apply {
        for (x in listOf(5f, 12f, 19f)) path(fill = Brush.Solid(Color.Black)) { circle(x, 12f, 1.6f) }
    }.build()
    val List = strokeIcon("List") {
        polyline(4f to 6f, 20f to 6f)
        polyline(4f to 12f, 20f to 12f)
        polyline(4f to 18f, 20f to 18f)
    }
    val GridView = strokeIcon("GridView") {
        polyline(4f to 4f, 10f to 4f, 10f to 10f, 4f to 10f)
        close()
        polyline(14f to 4f, 20f to 4f, 20f to 10f, 14f to 10f)
        close()
        polyline(4f to 14f, 10f to 14f, 10f to 20f, 4f to 20f)
        close()
        polyline(14f to 14f, 20f to 14f, 20f to 20f, 14f to 20f)
        close()
    }
    val Fullscreen = strokeIcon("Fullscreen") {
        polyline(4f to 9f, 4f to 4f, 9f to 4f)
        polyline(15f to 4f, 20f to 4f, 20f to 9f)
        polyline(20f to 15f, 20f to 20f, 15f to 20f)
        polyline(9f to 20f, 4f to 20f, 4f to 15f)
    }
    val VolumeUp = strokeIcon("VolumeUp") {
        polyline(3f to 9f, 7f to 9f, 12f to 4f, 12f to 20f, 7f to 15f, 3f to 15f)
        close()
        curveTo(15f, 9f, 17f, 10f, 17f, 12f)
        curveTo(17f, 14f, 15f, 15f, 15f, 15f)
    }
    val VolumeOff = strokeIcon("VolumeOff") {
        polyline(3f to 9f, 7f to 9f, 12f to 4f, 12f to 20f, 7f to 15f, 3f to 15f)
        close()
        polyline(16f to 9f, 21f to 14f)
        polyline(21f to 9f, 16f to 14f)
    }
    val Copy = strokeIcon("Copy") {
        polyline(8f to 8f, 20f to 8f, 20f to 20f, 8f to 20f)
        close()
        polyline(4f to 16f, 4f to 4f, 16f to 4f)
    }
    val Folder = strokeIcon("Folder") {
        polyline(3f to 6f, 10f to 6f, 12f to 8f, 21f to 8f, 21f to 19f, 3f to 19f)
        close()
    }
    val File = strokeIcon("File") {
        polyline(6f to 3f, 14f to 3f, 19f to 8f, 19f to 21f, 6f to 21f)
        close()
        polyline(14f to 3f, 14f to 8f, 19f to 8f)
    }
    val Save = strokeIcon("Save") {
        polyline(4f to 4f, 17f to 4f, 20f to 7f, 20f to 20f, 4f to 20f)
        close()
        polyline(7f to 4f, 7f to 9f, 16f to 9f, 16f to 4f)
        polyline(7f to 20f, 7f to 14f, 17f to 14f, 17f to 20f)
    }
    val Help = strokeIcon("Help") {
        circle(12f, 12f, 9f)
        curveTo(9f, 9f, 12f, 8f, 14f, 9f)
        curveTo(15f, 11f, 12f, 12f, 12f, 15f)
        circle(12f, 18f, 0.8f)
    }
}

val Icons.Default: Icons get() = Icons
