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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.size
import kotlin.math.min

private data class Ink(val paper: Color, val middle: Color, val strong: Color, val light: Color)

private enum class Swatch(paper: UInt, accent: UInt, ink: UInt) {
    Lilac(0xffe9dfffU, 0xffb89bfaU, 0xff59399aU),
    Mint(0xffd4efdfU, 0xff8dcfa5U, 0xff20634dU),
    Peach(0xffffe4d2U, 0xfff6ad7dU, 0xff944b2dU),
    Blue(0xffdfe9ffU, 0xff9ab7f5U, 0xff39518dU),
    Rose(0xffffdfe7U, 0xffeda1b9U, 0xff8b3d62U),
    Lime(0xffe5edc6U, 0xffb8ce7fU, 0xff4d632dU);

    val day = Ink(Color(paper.toULong()), Color(accent.toULong()), Color(ink.toULong()), Color.White)
    val night = Ink(lerp(day.strong, Color.Black, .53f), day.strong, day.middle, day.paper)
}

private val GalleryArt.swatch get() = when (this) {
    GalleryArt.Buttons, GalleryArt.Tabs, GalleryArt.Divider, GalleryArt.Type -> Swatch.Lilac
    GalleryArt.AppBar, GalleryArt.Selection, GalleryArt.Progress, GalleryArt.Grid -> Swatch.Mint
    GalleryArt.Card, GalleryArt.Fab, GalleryArt.Slider, GalleryArt.Artwork -> Swatch.Peach
    GalleryArt.Field, GalleryArt.Navigation, GalleryArt.Scroll -> Swatch.Blue
    GalleryArt.Badge, GalleryArt.Chips, GalleryArt.Dialog, GalleryArt.Motion -> Swatch.Rose
    GalleryArt.List, GalleryArt.Layout, GalleryArt.Snackbar, GalleryArt.Switch -> Swatch.Lime
}

/** Scales a small illustration as a unit inside its allocated canvas. */
private class Illustration(val canvas: DrawScope, width: Float, height: Float) {
    val scale = min(canvas.size.width / width, canvas.size.height / height)
    val left = (canvas.size.width - width * scale) / 2
    val top = (canvas.size.height - height * scale) / 2
    fun point(x: Float, y: Float) = Offset(left + x * scale, top + y * scale)
    fun box(x: Int, y: Int, w: Int, h: Int, radius: Int, color: Color) {
        val rect = Rect(left + x * scale, top + y * scale, left + (x + w) * scale, top + (y + h) * scale)
        canvas.drawRoundRect(rect, radius * scale, color)
    }
    fun dot(x: Int, y: Int, r: Int, color: Color) = canvas.drawCircle(point(x.toFloat(), y.toFloat()), r * scale, color)
    fun line(x: Int, y: Int, x2: Int, y2: Int, width: Int, color: Color) = canvas.drawLine(
        point(x.toFloat(), y.toFloat()), point(x2.toFloat(), y2.toFloat()), color, width * scale,
    )
    fun polygon(color: Color, vararg xy: Int) {
        val path = Path().moveTo(left + xy[0] * scale, top + xy[1] * scale)
        for (i in 2 until xy.size step 2) path.lineTo(left + xy[i] * scale, top + xy[i + 1] * scale)
        canvas.drawPath(path.close(), color)
    }
    fun check(x: Int, y: Int, color: Color) {
        line(x - 6, y, x - 2, y + 4, 3, color)
        line(x - 2, y + 4, x + 7, y - 5, 3, color)
    }
    fun plus(x: Int, y: Int, r: Int, color: Color) {
        line(x - r, y, x + r, y, 3, color)
        line(x, y - r, x, y + r, 3, color)
    }
}

@Composable
internal fun GalleryMark() {
    Canvas(Modifier.size(32.dp).background(Color(0xff4c347aU), RoundedCornerShape(10.dp))) {
        with(Illustration(this, 32f, 32f)) {
            polygon(Color(0xffdac9ffU), 8, 23, 9, 17, 20, 6, 26, 12, 15, 23)
            polygon(Color.White, 8, 24, 9, 17, 15, 23)
            line(17, 10, 22, 15, 2, Color(0xff4c347aU))
        }
    }
}

@Composable
internal fun LibraryGlyph(library: GalleryLibrary, tint: Color) {
    Canvas(Modifier.size(19.dp)) {
        with(Illustration(this, 24f, 24f)) {
            when (library) {
                GalleryLibrary.Material -> {
                    polygon(tint, 6, 2, 12, 11, 0, 11)
                    dot(18, 7, 5, tint)
                    box(3, 14, 17, 8, 4, tint)
                }
                GalleryLibrary.Foundation -> for (r in 0..1) for (c in 0..1) box(2 + 11*c, 2 + 11*r, 8, 8, 2, tint)
            }
        }
    }
}

internal fun heroBackground(library: GalleryLibrary, dark: Boolean): Color {
    val swatch = when (library) {
        GalleryLibrary.Material -> Swatch.Lilac
        GalleryLibrary.Foundation -> Swatch.Mint
    }
    return if (dark) swatch.night.paper else swatch.day.paper
}

@Composable
internal fun GalleryHeroArt(modifier: Modifier) {
    Canvas(modifier.clipToBounds()) {
        with(Illustration(this, 220f, 150f)) {
            val purple = Color(0xff7853bdU)
            val ink = Color(0xff382b54U)
            val mint = Color(0xffa8d9abU)
            val peach = Color(0xffffb489U)
            // Overlapping geometric specimens echo the shapes used by the controls below.
            box(92, 11, 105, 94, 46, mint)
            box(119, 31, 55, 54, 27, ink)
            box(129, 41, 35, 34, 17, mint)
            for ((x, y) in petals) dot(75 + x, 76 + y, 27, purple)
            dot(75, 76, 25, Color(0xffddccffU))
            dot(75, 76, 11, ink)
            polygon(peach, 147, 70, 160, 93, 185, 84, 177, 109, 200, 122, 174, 128, 176, 149, 152, 137, 136, 155, 132, 134, 108, 135, 121, 114, 102, 99, 129, 97)
            dot(151, 114, 7, ink)
        }
    }
}

private val petals = listOf(0 to -27, 19 to -19, 27 to 0, 19 to 19, 0 to 27, -19 to 19, -27 to 0, -19 to -19)

@Composable
internal fun ComponentArtwork(art: GalleryArt, dark: Boolean, modifier: Modifier) {
    val colors = if (dark) art.swatch.night else art.swatch.day
    Canvas(modifier.background(colors.paper)) {
        with(Illustration(this, 165f, 94f)) { specimen(art, colors) }
    }
}

private fun Illustration.specimen(art: GalleryArt, colors: Ink) {
    val (paper, middle, ink, light) = colors
    when (art) {
        GalleryArt.Buttons, GalleryArt.Chips -> {
            box(20, 28, 82, 39, 20, ink)
            if (art == GalleryArt.Chips) check(41, 48, light) else plus(42, 48, 6, light)
            box(55, 46, 27, 4, 2, light)
            box(110, 28, 37, 39, 19, middle)
            dot(128, 47, 5, ink)
        }
        GalleryArt.Fab -> {
            box(55, 23, 58, 56, 17, middle)
            box(50, 17, 58, 56, 17, ink)
            plus(79, 45, 11, light)
        }
        GalleryArt.Selection, GalleryArt.Switch -> {
            if (art == GalleryArt.Switch) {
                box(42, 26, 82, 43, 22, ink)
                dot(101, 47, 15, light)
                check(101, 47, ink)
            } else {
                box(41, 30, 35, 35, 8, ink)
                check(59, 47, light)
                dot(108, 47, 18, ink); dot(108, 47, 13, paper); dot(108, 47, 8, middle)
            }
        }
        GalleryArt.Slider, GalleryArt.Progress -> {
            box(19, 41, 128, 12, 6, middle)
            box(19, 41, 78, 12, 6, ink)
            if (art == GalleryArt.Slider) { box(91, 26, 8, 42, 4, ink); dot(139, 47, 2, paper) }
        }
        GalleryArt.Field, GalleryArt.Snackbar -> {
            val dark = art == GalleryArt.Snackbar
            box(14, 27, 137, 43, 9, if (dark) ink else middle)
            if (!dark) box(16, 29, 133, 39, 7, light)
            box(28, 46, 55, 4, 2, if (dark) light else ink)
            if (dark) box(111, 42, 25, 12, 6, middle) else line(89, 39, 89, 57, 2, ink)
        }
        GalleryArt.Card, GalleryArt.Dialog, GalleryArt.Artwork -> {
            box(45, 23, 89, 59, 9, middle)
            box(32, 12, 89, 61, 9, if (art == GalleryArt.Artwork) ink else light)
            if (art == GalleryArt.Dialog) {
                box(42, 24, 45, 5, 2, ink); box(42, 36, 65, 3, 1, middle); box(82, 51, 28, 12, 6, ink)
            } else {
                box(40, 19, 73, 34, 5, if (art == GalleryArt.Artwork) light else paper)
                polygon(middle, 45, 49, 64, 29, 84, 49)
                polygon(ink, 70, 49, 85, 33, 104, 49)
                dot(97, 28, 4, middle); box(42, 61, 46, 4, 2, middle)
            }
        }
        GalleryArt.AppBar, GalleryArt.Navigation, GalleryArt.Tabs -> {
            box(24, 19, 117, 58, 8, light)
            if (art == GalleryArt.AppBar) {
                box(28, 23, 109, 20, 5, ink)
                for (y in 29..35 step 3) line(35, y, 43, y, 1, light)
                box(50, 31, 40, 4, 2, light); dot(126, 33, 4, middle)
            } else {
                val y = if (art == GalleryArt.Tabs) 33 else 60
                box(33, y - 7, 32, 14, 7, middle)
                for (x in listOf(49, 83, 116)) dot(x, y, 4, ink)
                if (art == GalleryArt.Tabs) box(36, 46, 26, 3, 1, ink)
            }
        }
        GalleryArt.Badge -> {
            dot(78, 48, 28, middle); dot(78, 40, 9, ink); box(62, 53, 32, 12, 6, ink)
            dot(101, 27, 13, paper); dot(101, 27, 10, ink); dot(101, 27, 3, light)
        }
        GalleryArt.List, GalleryArt.Scroll, GalleryArt.Divider -> {
            box(30, 12, 105, 71, 9, light)
            for (i in 0..2) {
                val y = 21 + i * 20
                box(40, y, 12, 12, 4, middle); box(59, y + 4, 46 - i * 6, 4, 2, ink)
                if (i < 2 && art == GalleryArt.Divider) box(39, y + 15, 84, 2, 1, middle)
            }
            if (art == GalleryArt.Scroll) box(124, 27, 4, 22, 2, ink)
        }
        GalleryArt.Grid, GalleryArt.Layout -> {
            box(41, 18, 37, 26, 5, ink); box(83, 18, 41, 26, 5, middle)
            if (art == GalleryArt.Layout) box(41, 49, 83, 27, 5, middle)
            else { box(41, 49, 37, 27, 5, middle); box(83, 49, 41, 27, 5, ink) }
        }
        GalleryArt.Type -> {
            line(47, 67, 64, 26, 6, ink); line(64, 26, 82, 67, 6, ink); line(53, 54, 76, 54, 5, ink)
            dot(102, 54, 14, middle); dot(102, 54, 8, paper); box(111, 40, 6, 28, 2, middle)
        }
        GalleryArt.Motion -> {
            dot(52, 55, 18, middle); dot(73, 48, 20, lerp(middle, ink, .45f)); dot(96, 40, 22, ink)
            dot(102, 34, 5, light)
        }
    }
}
