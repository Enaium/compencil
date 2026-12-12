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

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clipToBounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Maps illustration coordinates into the canvas without changing the aspect ratio. */
private class Artboard(private val canvas: DrawScope, width: Int, height: Int) {
    private val scale = min(canvas.size.width / width, canvas.size.height / height)
    private val left = (canvas.size.width - width * scale) / 2f
    private val top = (canvas.size.height - height * scale) / 2f

    fun rect(x: Int, y: Int, w: Int, h: Int) =
        Rect(left + x * scale, top + y * scale, left + (x + w) * scale, top + (y + h) * scale)

    fun box(x: Int, y: Int, w: Int, h: Int, radius: Int, color: Color) =
        canvas.drawRoundRect(rect(x, y, w, h), radius * scale, color)

    fun dot(x: Int, y: Int, radius: Int, color: Color) =
        canvas.drawCircle(point(x, y), radius * scale, color)

    fun line(x: Int, y: Int, endX: Int, endY: Int, width: Int, color: Color) =
        canvas.drawLine(point(x, y), point(endX, endY), color, width * scale)

    fun face(color: Color, vararg vertices: Int) {
        val path = Path().moveTo(left + vertices[0] * scale, top + vertices[1] * scale)
        for (i in 2 until vertices.size step 2) {
            path.lineTo(left + vertices[i] * scale, top + vertices[i + 1] * scale)
        }
        canvas.drawPath(path.close(), color)
    }

    fun check(x: Int, y: Int, color: Color) {
        line(x - 6, y, x - 2, y + 4, 2, color)
        line(x - 2, y + 4, x + 7, y - 5, 2, color)
    }

    fun plus(x: Int, y: Int, color: Color) {
        box(x - 6, y - 1, 12, 2, 1, color)
        box(x - 1, y - 6, 2, 12, 1, color)
    }

    private fun point(x: Int, y: Int) = Offset(left + x * scale, top + y * scale)
}

@Composable
internal fun FluentEmblem(modifier: Modifier) {
    Canvas(modifier) {
        with(Artboard(this, 36, 36)) {
            face(Color(0xff4933a3u), 5, 24, 14, 17, 29, 23, 21, 31)
            face(Color(0xff7274f5u), 5, 24, 21, 26, 29, 23, 21, 32)
            face(Color(0xff147dd7u), 5, 24, 11, 11, 28, 7, 21, 19)
            face(Color(0xff44cbf6u), 11, 11, 18, 4, 33, 5, 27, 12)
            face(Color(0xffa5efffu), 18, 4, 33, 5, 30, 8, 13, 9)
        }
    }
}

private const val ribbonWidth = 264
private const val ribbonHeight = 152
private const val pixelsPerUnit = 3

// The drawing scope translates paths but gradient endpoints stay in device space.
// Bake the lit surface once in its own coordinate system, then reuse the same texture at any origin.
private val ribbon by lazy { makeRibbon() }
private val dayGlow by lazy { makeGlow(0x859fff) }
private val nightGlow by lazy { makeGlow(0x7675de) }

@Composable
internal fun FluentHeroArt(modifier: Modifier, dark: Boolean) {
    val glow = if (dark) nightGlow else dayGlow
    Canvas(modifier.clipToBounds()) {
        drawImage(glow)
        drawImage(ribbon, Artboard(this, ribbonWidth, ribbonHeight).rect(0, 0, ribbonWidth, ribbonHeight))
    }
}

private fun makeGlow(rgb: Int): ImageBitmap {
    val width = 96
    val height = 64
    return ImageBitmap(width, height, IntArray(width * height) { index ->
        val dx = (index % width + 0.5f) * 2f / width - 1f
        val dy = (index / width + 0.5f) * 2f / height - 1f
        val light = (1f - dx * dx - dy * dy).coerceAtLeast(0f)
        ((58f * light * light).roundToInt() shl 24) or rgb
    })
}

private fun mixRgb(a: Int, b: Int, amount: Double): Int {
    val t = (256 * amount.coerceIn(0.0, 1.0)).roundToInt()
    val s = 256 - t
    val redBlue = (((a and 0xff00ff) * s + (b and 0xff00ff) * t) ushr 8) and 0xff00ff
    val green = (((a and 0x00ff00) * s + (b and 0x00ff00) * t) ushr 8) and 0x00ff00
    return redBlue or green
}

/** Projects a broad helical strip. Each scanline meets the cylinder once on each face per turn. */
private fun makeRibbon(): ImageBitmap {
    val width = ribbonWidth * pixelsPerUnit
    val height = ribbonHeight * pixelsPerUnit
    val pixels = IntArray(width * height)
    val tilt = IntArray(width) { x -> ((width / 2 - x) * 0.25).roundToInt() }
    val start = -0.83 * PI
    val end = 2.55 * PI
    val radius = 42.5
    val centerY = 76.0
    val circumference = 2 * PI

    for (row in floor((centerY - radius) * pixelsPerUnit).toInt() until ceil((centerY + radius) * pixelsPerUnit).toInt()) {
        val sine = ((row + 0.5) / pixelsPerUnit - centerY) / radius
        val angle = asin(sine.coerceIn(-1.0, 1.0))
        // Paint the inside of every curl before the front face occludes it.
        for (side in 0..1) {
            val back = side == 0
            val base = if (back) PI - angle else angle
            for (turn in -1..1) {
                val theta = base + turn * circumference
                if (theta < start || theta > end) continue
                val progress = (theta - start) / (end - start)
                val depth = cos(theta)
                val centerX = 39.0 + 187.0 * progress - 20.0 * depth
                val halfWidth = 18.0 + 7.0 * sin(PI * progress)
                val left = (centerX - halfWidth) * pixelsPerUnit
                val right = (centerX + halfWidth) * pixelsPerUnit
                val baseColor = if (back) mixRgb(0x12519c, 0x52349f, progress)
                    else mixRgb(0x058ed6, 0x7958e5, progress)
                val gloss = if (back) mixRgb(0x67d9f1, 0xaf9cfc, progress)
                    else mixRgb(0x8df5ff, 0xcac1ff, progress)
                val reflection = (1.0 - abs(sine + 0.42) * 0.85).coerceAtLeast(0.0)
                val lit = mixRgb(baseColor, gloss, reflection * reflection * if (back) 0.48 else 0.94)
                val shade = mixRgb(baseColor, 0x29216e, if (back) 0.50 else 0.28)
                for (x in floor(left).toInt() until ceil(right).toInt()) {
                    val across = (x + 0.5 - left) / (right - left)
                    val rim = (1.0 - abs(across - 0.018) * 34.0).coerceAtLeast(0.0)
                    val surface = mixRgb(lit, shade, across * across * 0.86)
                    val rgb = mixRgb(surface, gloss, rim * 0.85)
                    val alpha = (min(right - x, x + 1 - left).coerceIn(0.0, 1.0) * 255).roundToInt()
                    val index = (row + tilt[x]) * width + x
                    val behind = pixels[index]
                    pixels[index] = if (alpha < 255 && behind ushr 24 == 255) {
                        (0xff shl 24) or mixRgb(behind, rgb, alpha / 255.0)
                    } else (alpha shl 24) or rgb
                }
            }
        }
    }
    return ImageBitmap(width, height, pixels)
}

private class MiniatureColors(dark: Boolean) {
    val ice = if (dark) Color(0xff1a293eu) else Color(0xffe6f0f8u)
    val periwinkle = if (dark) Color(0xff23273fu) else Color(0xffebedfaU)
    val lavender = if (dark) Color(0xff2b273eu) else Color(0xfff1ecf8u)
    val surface = if (dark) Color(0xff394358u) else Color(0xfffdfdffu)
    val border = if (dark) Color(0xff64718au) else Color(0xffbbc8dcu)
    val muted = if (dark) Color(0xff8393b0u) else Color(0xffa0aec6u)
    val ink = if (dark) Color(0xffcfdbf6u) else Color(0xff566883u)
    val blue = if (dark) Color(0xff587ee0u) else Color(0xff4165c6u)
    val blueEdge = if (dark) Color(0xff8aa6fau) else Color(0xff3856abu)
    val tint = if (dark) Color(0xff424d78u) else Color(0xffd6dff9u)
    val shadow = if (dark) Color(0x590a101eu) else Color(0x20374878u)
    val green = if (dark) Color(0xff78cbc5u) else Color(0xff23877du)
}

private val dayColors = MiniatureColors(false)
private val nightColors = MiniatureColors(true)

@Composable
internal fun FluentThumbnail(family: FluentFamily, modifier: Modifier, dark: Boolean) {
    val c = if (dark) nightColors else dayColors
    val ground = when (family) {
        FluentFamily.Buttons, FluentFamily.CompoundButtons, FluentFamily.SplitButtons, FluentFamily.ToggleButtons,
        FluentFamily.IconButtons, FluentFamily.Badges, FluentFamily.ProgressIndicators -> c.periwinkle
        FluentFamily.Cards, FluentFamily.AvatarsAndPersonas, FluentFamily.Dividers -> c.lavender
        FluentFamily.Checkboxes, FluentFamily.RadioButtons, FluentFamily.Switches, FluentFamily.Sliders,
        FluentFamily.TextFields, FluentFamily.SearchBoxes, FluentFamily.MessageBars -> c.ice
    }
    Canvas(modifier.background(ground).clipToBounds()) {
        Artboard(this, 160, 88).specimen(family, c)
    }
}

private fun Artboard.panel(x: Int, y: Int, w: Int, h: Int, radius: Int, c: MiniatureColors, filled: Boolean = false) {
    box(x + 1, y + 3, w, h, radius, c.shadow)
    box(x, y, w, h, radius, if (filled) c.blueEdge else c.border)
    box(x + 1, y + 1, w - 2, h - 2, radius - 1, if (filled) c.blue else c.surface)
}

private fun Artboard.specimen(family: FluentFamily, c: MiniatureColors) {
    when (family) {
        FluentFamily.CompoundButtons -> {
            panel(27, 21, 106, 46, 6, c)
            box(37, 31, 17, 24, 2, c.tint)
            line(41, 38, 50, 38, 2, c.blue)
            line(41, 43, 50, 43, 2, c.blue)
            box(64, 36, 51, 5, 2, c.ink)
            box(64, 47, 37, 3, 1, c.muted)
        }
        FluentFamily.SplitButtons -> {
            panel(29, 27, 102, 34, 5, c, filled = true)
            box(41, 42, 44, 4, 2, Color.White)
            box(101, 29, 1, 30, 0, c.tint)
            line(111, 42, 116, 47, 2, Color.White)
            line(116, 47, 121, 42, 2, Color.White)
        }
        FluentFamily.ToggleButtons -> {
            panel(30, 27, 48, 34, 5, c, filled = true)
            check(54, 43, Color.White)
            panel(82, 27, 48, 34, 5, c)
            box(97, 42, 18, 3, 1, c.muted)
        }
        FluentFamily.IconButtons -> {
            panel(59, 23, 42, 42, 6, c)
            plus(80, 44, c.blue)
        }
        FluentFamily.Buttons -> {
            panel(60, 19, 72, 31, 5, c)
            box(76, 32, 40, 4, 2, c.muted)
            panel(28, 37, 76, 32, 5, c, filled = true)
            plus(44, 53, Color.White)
            box(58, 51, 32, 4, 2, Color.White)
        }
        FluentFamily.Checkboxes, FluentFamily.RadioButtons -> {
            val radio = family == FluentFamily.RadioButtons
            for (row in 0..1) {
                val y = 31 + row * 26
                if (radio) {
                    dot(47, y, 10, if (row == 0) c.blueEdge else c.border)
                    dot(47, y, 8, c.surface)
                    if (row == 0) dot(47, y, 5, c.blue)
                } else {
                    panel(37, y - 10, 20, 20, 4, c, filled = row == 0)
                    if (row == 0) check(47, y, Color.White)
                }
                box(66, y - 2, if (row == 0) 54 else 38, 4, 2, if (row == 0) c.ink else c.muted)
            }
        }
        FluentFamily.Switches -> {
            panel(45, 26, 70, 36, 18, c, filled = true)
            dot(96, 45, 13, c.blueEdge)
            dot(96, 43, 13, Color.White)
        }
        FluentFamily.Sliders -> {
            box(22, 41, 116, 5, 2, c.border)
            box(22, 41, 70, 5, 2, c.blue)
            dot(91, 45, 12, c.shadow)
            dot(91, 43, 12, c.border)
            dot(91, 43, 11, c.surface)
            dot(91, 43, 7, c.blue)
        }
        FluentFamily.TextFields, FluentFamily.SearchBoxes -> {
            panel(21, 27, 118, 34, 5, c)
            box(24, 58, 112, 3, 1, c.blue)
            if (family == FluentFamily.SearchBoxes) {
                dot(39, 42, 6, c.ink)
                dot(39, 42, 4, c.surface)
                line(43, 46, 48, 51, 2, c.ink)
                box(56, 42, 39, 4, 2, c.muted)
            } else {
                box(32, 41, 46, 4, 2, c.ink)
                box(83, 35, 2, 16, 1, c.blue)
            }
        }
        FluentFamily.AvatarsAndPersonas -> {
            panel(18, 20, 124, 48, 8, c)
            dot(44, 44, 16, c.tint)
            dot(44, 39, 6, c.blue)
            box(34, 47, 20, 8, 4, c.blue)
            dot(56, 55, 5, c.surface)
            dot(56, 55, 4, c.green)
            box(71, 37, 48, 4, 2, c.ink)
            box(71, 47, 32, 3, 1, c.muted)
        }
        FluentFamily.Badges -> {
            panel(46, 25, 65, 41, 5, c)
            line(48, 29, 79, 49, 2, c.muted)
            line(79, 49, 109, 29, 2, c.muted)
            dot(109, 26, 13, c.surface)
            dot(109, 26, 10, c.blue)
            check(109, 26, Color.White)
        }
        FluentFamily.MessageBars -> {
            panel(16, 28, 128, 32, 5, c)
            box(17, 31, 3, 26, 1, c.green)
            dot(36, 44, 8, c.green)
            line(32, 44, 35, 47, 2, Color.White)
            line(35, 47, 40, 41, 2, Color.White)
            box(51, 39, 56, 4, 2, c.ink)
            box(51, 48, 41, 3, 1, c.muted)
            line(127, 41, 133, 47, 2, c.muted)
            line(127, 47, 133, 41, 2, c.muted)
        }
        FluentFamily.ProgressIndicators -> {
            dot(42, 44, 14, c.border)
            dot(42, 44, 10, c.periwinkle)
            dot(42, 32, 3, c.blue)
            box(66, 41, 70, 6, 3, c.border)
            box(66, 41, 44, 6, 3, c.blue)
        }
        FluentFamily.Dividers -> {
            panel(33, 13, 94, 62, 6, c)
            box(45, 25, 46, 4, 2, c.ink)
            box(45, 33, 32, 3, 1, c.muted)
            box(41, 43, 78, 2, 1, c.blue)
            box(45, 53, 56, 4, 2, c.ink)
            box(45, 61, 38, 3, 1, c.muted)
        }
        FluentFamily.Cards -> {
            panel(55, 13, 70, 53, 5, c)
            panel(36, 22, 70, 53, 5, c)
            box(42, 28, 58, 23, 3, c.tint)
            face(c.muted, 46, 48, 60, 34, 76, 48)
            face(c.blue, 65, 48, 78, 37, 92, 48)
            dot(89, 34, 3, c.surface)
            box(44, 57, 38, 4, 2, c.ink)
            box(44, 65, 26, 3, 1, c.muted)
        }
    }
}
