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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontSynthesis
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import java.io.File
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LinuxDesktopFontTest {
    @Test
    fun linuxJvmEngineUsesRealFacesAndFallbacks() {
        assumeTrue(System.getProperty("os.name").startsWith("Linux", ignoreCase = true))
        val engine = loadDesktopTextEngine("en-US")
        assertNotNull(engine, "Linux JVM desktop text engine failed to load")
        engine.use {
            fun layout(text: String, style: TextStyle) = it.layout(
                TextMeasureRequest(text, style, Int.MAX_VALUE, Int.MAX_VALUE, Density.Default, LayoutDirection.Ltr),
            )
            val none = FontSynthesis.None
            val normal = layout("Typography", TextStyle(fontSize = 32.sp, fontSynthesis = none))
            val bold = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, fontSynthesis = none))
            val italic = layout("Typography", TextStyle(fontSize = 32.sp, fontStyle = FontStyle.Italic, fontSynthesis = none))
            val thin = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Thin, fontSynthesis = none))
            val black = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Black, fontSynthesis = none))
            val serif = layout("Typography", TextStyle(fontSize = 32.sp, fontFamily = FontFamily.Serif))
            assertFalse(normal.mask.pixels.contentEquals(bold.mask.pixels), "bold face missing on Linux JVM")
            assertFalse(normal.mask.pixels.contentEquals(italic.mask.pixels), "italic face missing on Linux JVM")
            assertFalse(thin.mask.pixels.contentEquals(black.mask.pixels), "weight faces missing on Linux JVM")
            assertFalse(normal.mask.pixels.contentEquals(serif.mask.pixels), "serif face missing on Linux JVM")

            fun advance(text: String, family: FontFamily) = it.measureAdvance(
                TextMeasureRequest(
                    text,
                    TextStyle(fontSize = 20.sp, fontFamily = family),
                    Int.MAX_VALUE,
                    Int.MAX_VALUE,
                    Density.Default,
                    LayoutDirection.Ltr,
                ),
            )
            val monoI = advance("iiii", FontFamily.Monospace)
            val monoW = advance("WWWW", FontFamily.Monospace)
            assertTrue(monoI > 0f && abs(monoI - monoW) < 0.1f, "monospace family did not resolve on Linux JVM")
            assertFalse(
                it.fontDiagnostics.any { warning -> warning.contains("No CJK", ignoreCase = true) },
                "CJK fallback reported missing: ${it.fontDiagnostics}",
            )
        }
    }

    @Test
    fun linuxJvmEngineSelectsLocaleCjkAndRendersScriptsAndEmoji() {
        assumeTrue(System.getProperty("os.name").startsWith("Linux", ignoreCase = true))
        val cjkInstalled = listOf(
            "/usr/share/fonts/noto-cjk/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/google-noto-cjk/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
        ).any { File(it).isFile }
        assumeTrue(cjkInstalled, "Noto CJK is not installed")

        fun request(text: String) = TextMeasureRequest(
            text,
            TextStyle(fontSize = 32.sp),
            Int.MAX_VALUE,
            Int.MAX_VALUE,
            Density.Default,
            LayoutDirection.Ltr,
        )
        val zh = loadDesktopTextEngine("zh-CN")
        val ja = loadDesktopTextEngine("ja-JP")
        assertNotNull(zh)
        assertNotNull(ja)
        zh.use { zhEngine ->
            ja.use { jaEngine ->
                val zhLayout = zhEngine.layout(request("骨"))
                val jaLayout = jaEngine.layout(request("骨"))
                assertTrue(zhLayout.mask.pixels.any { (it ushr 24) != 0 })
                assertTrue(jaLayout.mask.pixels.any { (it ushr 24) != 0 })
                assertFalse(
                    zhLayout.mask.pixels.contentEquals(jaLayout.mask.pixels),
                    "JVM locale did not select different CJK faces",
                )
            }
        }

        val engine = loadDesktopTextEngine("en-US")
        assertNotNull(engine)
        engine.use {
            val scripts = listOf(
                "नमस्ते" to "NotoSansDevanagari-Regular.ttf",
                "สวัสดี" to "NotoSansThai-Regular.ttf",
                "বাংলা" to "NotoSansBengali-Regular.ttf",
                "தமிழ்" to "NotoSansTamil-Regular.ttf",
            )
            for ((text, fontName) in scripts) {
                val installed = listOf(
                    "/usr/share/fonts/noto/$fontName",
                    "/usr/share/fonts/truetype/noto/$fontName",
                    "/usr/share/fonts/opentype/noto/$fontName",
                ).any { File(it).isFile }
                if (!installed) continue
                val scriptLayout = it.layout(request(text))
                assertTrue(
                    scriptLayout.mask.pixels.any { value -> (value ushr 24) != 0 },
                    "$text did not render through fallback $fontName",
                )
            }

            val emojiInstalled = listOf(
                "/usr/share/fonts/noto/NotoColorEmoji.ttf",
                "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf",
                "/usr/share/fonts/truetype/noto-emoji/NotoColorEmoji.ttf",
                "/usr/share/fonts/google-noto-emoji/NotoColorEmoji.ttf",
            ).any { File(it).isFile }
            assumeTrue(emojiInstalled, "Noto Color Emoji is not installed")
            for (text in listOf("👩‍💻", "🏳️‍🌈", "🇨🇳🇺🇸", "👍🏽", "1️⃣", "❤️")) {
                val layout = it.layout(request(text))
                val mask = layout.colorMask
                assertNotNull(mask, "JVM complex emoji $text produced no color mask")
                val ink = mask.pixels.count { pixel -> (pixel ushr 24) != 0 }
                assertTrue(ink > 0, "JVM complex emoji $text produced no ink")
            }
        }
    }
}
