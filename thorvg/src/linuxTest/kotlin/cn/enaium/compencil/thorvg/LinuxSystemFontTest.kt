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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import platform.posix.R_OK
import platform.posix.access
import platform.posix.fopen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LinuxSystemFontTest {
    @Test
    fun linuxSystemFontChainLoadsSimplifiedChineseCjk() {
        val roots = listOf(
            "/usr/share/fonts/noto-cjk",
            "/usr/share/fonts/google-noto-cjk",
            "/usr/share/fonts/opentype/noto",
            "/usr/share/fonts/truetype/noto",
            "/usr/share/fonts/truetype/wqy",
            "/usr/share/fonts/wqy-zenhei",
            "/usr/share/fonts/wenquanyi/wqy-zenhei",
            "/usr/share/fonts/truetype/droid",
            "/usr/share/fonts/droid",
            "/usr/share/fonts/adobe-source-han-sans",
        )
        val installed = roots.asSequence()
            .flatMap { root -> linuxCjkFontFileNames.asSequence().map { name -> "$root/$name" } }
            .firstOrNull { path -> access(path, R_OK) == 0 }
        if (installed == null) {
            println("LinuxSystemFontTest: no CJK font installed; skipping")
            return
        }

        val fonts = loadDesktopFontData("Linux", null) { path -> readFont(fopen(path, "rb")) }
        assertNotNull(fonts, "Linux system fonts failed to load")
        println(
            "LinuxSystemFontTest fonts: " + fonts.faceSources.joinToString { source ->
                "family=${source.family.ifEmpty { "<primary>" }} index=${source.index} bytes=${source.bytes.size}"
            },
        )
        assertTrue(
            fonts.faceSources.size >= 2,
            "CJK font $installed is installed but no CJK fallback was loaded: ${fonts.faceSources.size} face(s)",
        )
        val cjk = fonts.faceSources[1]
        if (installed.contains("NotoSansCJK") || installed.contains("NotoSerifCJK")) {
            assertEquals(2, cjk.index, "Noto CJK collection did not select the Simplified Chinese face")
            assertTrue(cjk.family.contains("CJK SC", ignoreCase = true), "unexpected CJK family: ${cjk.family}")
        }

        val engine = loadDesktopHarfBuzzTextEngine()
        assertNotNull(engine, "Linux HarfBuzz system engine failed to load")
        engine.use {
            val layout = it.layout(
                TextMeasureRequest(
                    text = "中文排版",
                    style = TextStyle(fontSize = 16.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            assertTrue(layout.width > 0 && layout.height > 0, "CJK layout produced no size")
            assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 }, "CJK layout produced no glyph mask")

            val emojiLayout = it.layout(
                TextMeasureRequest(
                    text = "Emoji · 😀 🚀 🎨 ✨",
                    style = TextStyle(fontSize = 20.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            val colorMask = emojiLayout.colorMask
            val emojiFont = loadDesktopColorFontPath("Linux", null) { path -> access(path, R_OK) == 0 }
            if (colorMask != null) {
                val first = colorMask.pixels.firstOrNull { (it ushr 24) != 0 }
                assertNotNull(first, "color emoji mask is empty")
                val fr = (first ushr 16) and 0xFF
                val fg = (first ushr 8) and 0xFF
                val fb = first and 0xFF
                val chromatic = colorMask.pixels.count { pixel ->
                    if ((pixel ushr 24) == 0) return@count false
                    val r = (pixel ushr 16) and 0xFF
                    val g = (pixel ushr 8) and 0xFF
                    val b = pixel and 0xFF
                    kotlin.math.abs(r - fr) > 8 || kotlin.math.abs(g - fg) > 8 || kotlin.math.abs(b - fb) > 8
                }
                println("LinuxSystemFontTest emoji: colorMask=${colorMask.width}x${colorMask.height} chromatic=$chromatic")
                assertTrue(chromatic > 20, "color emoji mask has no chromatic pixels")
            } else if (emojiFont != null) {
                throw AssertionError("Linux color emoji font $emojiFont was installed but no color mask was produced")
            } else {
                println("LinuxSystemFontTest: no color emoji font installed; skipping emoji check")
            }
        }
    }
}
