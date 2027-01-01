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
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontSynthesis
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import platform.posix.R_OK
import platform.posix.access
import platform.posix.fopen
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    @Test
    fun linuxEngineUsesRealWeightItalicMonoSerifAndCjkFaces() {
        val engine = loadDesktopHarfBuzzTextEngine("en-US")
        assertNotNull(engine, "Linux HarfBuzz system engine failed to load")
        engine.use {
            println(
                "LinuxSystemFontTest primary=${it.primaryFamilyName} " +
                    "diagnostics=${it.fontDiagnostics}",
            )
            assertFalse(
                it.fontDiagnostics.any { warning -> warning.contains("No CJK", ignoreCase = true) },
                "CJK fallback reported missing: ${it.fontDiagnostics}",
            )
            fun layout(text: String, style: TextStyle) = it.layout(
                TextMeasureRequest(text, style, Int.MAX_VALUE, Int.MAX_VALUE, Density.Default, LayoutDirection.Ltr),
            )
            val none = FontSynthesis.None
            val normal = layout("Typography", TextStyle(fontSize = 32.sp, fontSynthesis = none))
            val bold = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, fontSynthesis = none))
            val italic = layout("Typography", TextStyle(fontSize = 32.sp, fontStyle = FontStyle.Italic, fontSynthesis = none))
            val thin = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Thin, fontSynthesis = none))
            val black = layout("Typography", TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Black, fontSynthesis = none))
            assertFalse(normal.mask.pixels.contentEquals(bold.mask.pixels), "bold did not select a real bold face")
            assertFalse(normal.mask.pixels.contentEquals(italic.mask.pixels), "italic did not select a real italic face")
            assertFalse(thin.mask.pixels.contentEquals(black.mask.pixels), "weight selection did not change real faces")

            val serif = layout("Typography", TextStyle(fontSize = 32.sp, fontFamily = FontFamily.Serif))
            assertFalse(normal.mask.pixels.contentEquals(serif.mask.pixels), "serif did not select a serif face")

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
            assertTrue(monoI > 0f && abs(monoI - monoW) < 0.1f, "monospace advances differed: $monoI vs $monoW")
            assertTrue(advance("Typography", FontFamily.Cursive) > 0f, "cursive family fell back to an empty layout")

            val cjkNormal = layout("中文排版", TextStyle(fontSize = 24.sp, fontSynthesis = none))
            val cjkBold = layout("中文排版", TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, fontSynthesis = none))
            assertTrue(cjkNormal.mask.pixels.any { (it ushr 24) != 0 }, "CJK layout produced no glyph mask")
            assertFalse(cjkNormal.mask.pixels.contentEquals(cjkBold.mask.pixels), "CJK bold did not select a real bold face")
        }
    }

    @Test
    fun linuxEngineSelectsLocaleCjkFaceAndScriptFallbacks() {
        val zh = loadDesktopHarfBuzzTextEngine("zh-CN")
        val ja = loadDesktopHarfBuzzTextEngine("ja-JP")
        assertNotNull(zh, "zh-CN Linux engine failed to load")
        assertNotNull(ja, "ja-JP Linux engine failed to load")
        zh.use { zhEngine ->
            ja.use { jaEngine ->
                assertEquals("ja-JP", jaEngine.shapingLanguage)
                fun request(text: String) = TextMeasureRequest(
                    text,
                    TextStyle(fontSize = 32.sp),
                    Int.MAX_VALUE,
                    Int.MAX_VALUE,
                    Density.Default,
                    LayoutDirection.Ltr,
                )
                val zhBone = zhEngine.layout(request("骨"))
                val jaBone = jaEngine.layout(request("骨"))
                assertTrue(zhBone.mask.pixels.any { (it ushr 24) != 0 }, "zh-CN CJK layout produced no ink")
                assertTrue(jaBone.mask.pixels.any { (it ushr 24) != 0 }, "ja-JP CJK layout produced no ink")
                assertFalse(
                    zhBone.mask.pixels.contentEquals(jaBone.mask.pixels),
                    "ja-JP and zh-CN did not select different CJK locale faces",
                )
            }
        }

        val engine = loadDesktopHarfBuzzTextEngine("en-US")
        assertNotNull(engine, "en-US Linux engine failed to load")
        engine.use {
            val scripts = listOf(
                "नमस्ते" to "NotoSansDevanagari-Regular.ttf",
                "สวัสดี" to "NotoSansThai-Regular.ttf",
                "বাংলা" to "NotoSansBengali-Regular.ttf",
                "தமிழ்" to "NotoSansTamil-Regular.ttf",
                "עברית" to "NotoSansHebrew-Regular.ttf",
                "العربية" to "NotoSansArabic-Regular.ttf",
            )
            for ((text, fontFile) in scripts) {
                val fontPath = listOf(
                    "/usr/share/fonts/noto/$fontFile",
                    "/usr/share/fonts/truetype/noto/$fontFile",
                    "/usr/share/fonts/opentype/noto/$fontFile",
                ).firstOrNull { path -> access(path, R_OK) == 0 }
                if (fontPath == null) {
                    println("LinuxSystemFontTest: $fontFile not installed; skipping $text")
                    continue
                }
                val layout = it.layout(
                    TextMeasureRequest(
                        text,
                        TextStyle(fontSize = 24.sp),
                        Int.MAX_VALUE,
                        Int.MAX_VALUE,
                        Density.Default,
                        LayoutDirection.Ltr,
                    ),
                )
                assertTrue(
                    layout.mask.pixels.any { value -> (value ushr 24) != 0 },
                    "$text did not render through lazy fallback $fontFile",
                )
            }
        }
    }

    @Test
    fun linuxEngineRendersComplexEmojiClusters() {
        val emojiFont = loadDesktopColorFontPath("Linux", null) { path -> access(path, R_OK) == 0 }
        if (emojiFont == null) {
            println("LinuxSystemFontTest: no color emoji font installed; skipping complex emoji check")
            return
        }
        val engine = loadDesktopHarfBuzzTextEngine("en-US")
        assertNotNull(engine, "Linux HarfBuzz system engine failed to load")
        engine.use {
            data class EmojiSample(val text: String, val requireColor: Boolean)
            val samples = listOf(
                EmojiSample("👨‍👩‍👧‍👦", requireColor = false),
                EmojiSample("👩‍💻", requireColor = true),
                EmojiSample("🏳️‍🌈", requireColor = true),
                EmojiSample("🇨🇳", requireColor = true),
                EmojiSample("🇨🇳🇺🇸", requireColor = true),
                EmojiSample("👍🏽", requireColor = true),
                EmojiSample("1️⃣", requireColor = true),
                EmojiSample("❤️", requireColor = true),
            )
            val failures = ArrayList<String>()
            val widths = HashMap<String, Int>()
            for ((text, requireColor) in samples) {
                val layout = it.layout(
                    TextMeasureRequest(
                        text,
                        TextStyle(fontSize = 32.sp),
                        Int.MAX_VALUE,
                        Int.MAX_VALUE,
                        Density.Default,
                        LayoutDirection.Ltr,
                    ),
                )
                val colorMask = layout.colorMask
                assertNotNull(colorMask, "complex emoji $text produced no color mask")
                val ink = colorMask.pixels.count { (it ushr 24) != 0 }
                val colored = colorMask.pixels.count { pixel ->
                    val alpha = pixel ushr 24
                    val red = (pixel ushr 16) and 0xFF
                    val green = (pixel ushr 8) and 0xFF
                    val blue = pixel and 0xFF
                    alpha != 0 && (red != green || green != blue)
                }
                widths[text] = layout.width
                if (ink <= 0) failures.add("$text produced no ink")
                if (requireColor && colored <= 5) failures.add("$text produced no chromatic pixels (ink=$ink colored=$colored)")
            }
            assertTrue(failures.isEmpty(), "complex emoji check failed: $failures")
            assertTrue(
                (widths["🇨🇳🇺🇸"] ?: 0) > (widths["🇨🇳"] ?: 0),
                "adjacent regional-indicator flags merged into one cluster: ${widths["🇨🇳"]} -> ${widths["🇨🇳🇺🇸"]}",
            )
        }
    }
}
