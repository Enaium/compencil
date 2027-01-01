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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import java.io.File
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HarfBuzzTextEngineTest {

    @Test
    fun shapesLatinArabicAndCjkWithFontFallback() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            for (text in listOf("Hello shaping", "مرحبا بالعالم", "中文排版")) {
                val layout = engine.layout(request(text))
                assertTrue(layout.lines.isNotEmpty(), "no lines for $text")
                assertTrue(layout.width > 0 && layout.height > 0, "empty layout for $text")
                assertTrue(layout.lines.any { it.width > 0 }, "no advances for $text")
                assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 }, "no glyph mask for $text")
            }
        }
    }

    @Test
    fun glyphsSpanTheMeasuredAdvanceInsteadOfCollapsingAtTheOrigin() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(request("Components"))
            var minX = Int.MAX_VALUE
            var maxX = -1
            for (y in 0 until layout.mask.height) {
                for (x in 0 until layout.mask.width) {
                    if ((layout.mask.pixels[y * layout.mask.width + x] ushr 24) != 0) {
                        minX = minOf(minX, x)
                        maxX = maxOf(maxX, x)
                    }
                }
            }
            assertTrue(maxX >= 0, "no glyph pixels")
            assertTrue(maxX - minX > layout.width / 2, "glyphs collapsed at the left edge: bbox=$minX..$maxX width=${layout.width}")
        }
    }

    @Test
    fun systemFallbackCoversCjkWhenThePrimaryFaceDoesNot() {
        val latin = fixture(
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        val fallback = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(latin.readBytes(), listOf(fallback.readBytes())).use { engine ->
            val layout = engine.layout(request("中文排版"))
            assertTrue(layout.lines.isNotEmpty())
            assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 }, "system fallback produced no CJK mask")
        }
    }

    @Test
    fun spacesAdvanceTheDrawPen() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(request("A A"))
            var occupiedLeft = false
            var occupiedRight = false
            var gap = false
            val bbox = layout.mask.width
            for (x in 0 until bbox) {
                val occupied = (0 until layout.mask.height).any { y ->
                    (layout.mask.pixels[y * layout.mask.width + x] ushr 24) != 0
                }
                if (occupied && !gap) occupiedLeft = true
                if (!occupied && occupiedLeft) gap = true
                if (occupied && gap) occupiedRight = true
            }
            assertTrue(occupiedLeft && occupiedRight && gap, "space did not separate the two glyph runs")
        }
    }

    @Test
    fun colorEmojiKeepDistinctAdvancesInMixedText() {
        val engine = loadDesktopHarfBuzzTextEngine()
        assumeTrue(engine != null, "no supported desktop font is installed")
        engine!!.use {
            val layout = it.layout(
                TextMeasureRequest(
                    text = "Emoji · 😀 🚀 🎨 ✨",
                    style = TextStyle(fontSize = 36.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density(1f, 1f),
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            val colorMask = layout.colorMask
            assumeTrue(colorMask != null, "the host has no color emoji font")
            val occupied = (0 until colorMask!!.width).filter { x ->
                (0 until colorMask.height).any { y ->
                    (colorMask.pixels[y * colorMask.width + x] ushr 24) != 0
                }
            }
            var runs = 0
            var previous = -2
            for (x in occupied) {
                if (x > previous + 1) runs++
                previous = x
            }
            assertTrue(runs >= 3, "emoji color glyphs overlapped: occupied runs=$runs")
        }
    }

    @Test
    fun explicitTightLineHeightDoesNotClipDescenders() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            fun bottomBelowBaseline(lineHeight: Int): Int {
                val layout = engine.layout(
                    TextMeasureRequest(
                        text = "Typography",
                        style = TextStyle(fontSize = 32.sp, lineHeight = lineHeight.sp),
                        maxWidth = Int.MAX_VALUE,
                        maxHeight = Int.MAX_VALUE,
                        density = Density(1f, 1f),
                        layoutDirection = LayoutDirection.Ltr,
                    ),
                )
                val bottom = (0 until layout.mask.height).lastOrNull { y ->
                    (0 until layout.mask.width).any { x ->
                        (layout.mask.pixels[y * layout.mask.width + x] ushr 24) != 0
                    }
                } ?: error("no glyph ink")
                return bottom - layout.baseline
            }
            val tight = bottomBelowBaseline(40)
            val loose = bottomBelowBaseline(80)
            assertTrue(tight >= loose - 1, "descenders clipped by tight line height: $tight < $loose")
        }
    }

    @Test
    fun colorEmojiUseAColorMask() {
        val engine = loadDesktopHarfBuzzTextEngine()
        assumeTrue(engine != null, "no supported desktop font is installed")
        engine!!.use {
            val layout = it.layout(request("Hi 😀"))
            val colorMask = layout.colorMask
            assumeTrue(colorMask != null, "the host has no color emoji font")
            val colored = colorMask!!.pixels.count { pixel ->
                val alpha = pixel ushr 24
                val red = (pixel ushr 16) and 0xFF
                val green = (pixel ushr 8) and 0xFF
                val blue = pixel and 0xFF
                alpha != 0 && (red != green || green != blue)
            }
            assertTrue(colored > 20, "color emoji mask has no chromatic pixels")
        }
    }

    @Test
    fun drawsCffOutlinesThroughHarfBuzz() {
        val cff = fixture(
            "/System/Library/Fonts/LastResort.otf",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/opentype/urw-base35/StandardSymbolsPS.otf",
        )
        HarfBuzzTextEngine(cff.readBytes()).use { engine ->
            val layout = engine.layout(request("A"))
            assertTrue(layout.lines.isNotEmpty())
            assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 }, "CFF outlines produced no glyph mask")
        }
    }

    @Test
    fun searchPlaceholderHasNonEmptyLayout() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(TextMeasureRequest("Search components", TextStyle(fontSize = 14.sp), 200, 100,
                Density.Default, LayoutDirection.Ltr))
            assertTrue(layout.lines.isNotEmpty())
            assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 })
        }
    }

    @Test
    fun wrapsCjkWithoutSpaces() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(request("中文排版").copy(maxWidth = 52))
            assertTrue(layout.lines.size >= 2, "CJK line without spaces did not wrap: ${layout.lines.map { it.text }}")
            assertTrue(layout.lines.all { it.text.isNotEmpty() })
        }
    }

    @Test
    fun keepsClosingCjkPunctuationAtLineEnd() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(request("中文。排版").copy(maxWidth = 52))
            assertTrue(layout.lines.size >= 2, "CJK punctuation line did not wrap: ${layout.lines.map { it.text }}")
            assertTrue(
                layout.lines.drop(1).none { it.text.startsWith("。") },
                "line started with closing punctuation: ${layout.lines.map { it.text }}",
            )
        }
    }

    @Test
    fun keepsGraphemeClustersTogetherAcrossFallbackFaces() {
        val latin = fixture(
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        val fallback = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(latin.readBytes(), listOf(fallback.readBytes())).use { engine ->
            val layout = engine.layout(request("é 中文"))
            assertTrue(layout.lines.isNotEmpty())
            assertTrue(layout.mask.pixels.any { (it ushr 24) != 0 })
        }
    }

    @Test
    fun maxLinesEllipsisTruncatesTheMaskAndReportsAbsoluteOffsets() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(
                request("alpha beta gamma delta epsilon zeta")
                    .copy(maxWidth = 110, style = TextStyle(fontSize = 24.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)),
            )
            assertTrue(layout.lines.size == 1, "maxLines was ignored: ${layout.lines.map { it.text }}")
            assertTrue(layout.lines.single().text.endsWith("…"), "ellipsis missing: ${layout.lines.single().text}")
            assertTrue(layout.height <= layout.lineHeight, "mask height grew past one line: ${layout.height}")
            val wrapped = engine.layout(
                request("alpha beta gamma delta epsilon zeta").copy(maxWidth = 110),
            )
            assertTrue(wrapped.lines.size > 1, "test input did not wrap")
            assertTrue(wrapped.lines.drop(1).all { it.sourceStart > 0 }, "wrapped lines reported local offsets: ${wrapped.lines.map { it.sourceStart }}")
        }
    }

    @Test
    fun rtlStartAlignmentUsesTheRightEdge() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(
                TextMeasureRequest(
                    text = "مرحبا",
                    style = TextStyle(fontSize = 24.sp, textAlign = TextAlign.Start),
                    maxWidth = 200,
                    maxHeight = 100,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Rtl,
                ),
            )
            val line = layout.lines.single()
            assertTrue(line.left > 0, "RTL Start alignment stayed on the left: ${line.left}")
            assertTrue(line.left + line.width <= layout.width, "RTL line exceeded the alignment box")
        }
    }

    @Test
    fun weightAndItalicStylesChangeOutlinesAfterNormalCaching() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            fun mask(style: TextStyle): IntArray = engine.layout(
                TextMeasureRequest(
                    text = "Typography",
                    style = style,
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density(1f, 1f),
                    layoutDirection = LayoutDirection.Ltr,
                ),
            ).mask.pixels
            val normal = mask(TextStyle(fontSize = 20.sp))
            val bold = mask(TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold))
            val italic = mask(TextStyle(fontSize = 20.sp, fontStyle = FontStyle.Italic))
            assertFalse(normal.contentEquals(bold), "bold reused cached regular outlines")
            assertFalse(normal.contentEquals(italic), "italic reused cached upright outlines")
        }
    }

    @Test
    fun smallGlyphMasksRetainSmoothEdgeCoverage() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(
                TextMeasureRequest(
                    text = "The quick brown fox",
                    style = TextStyle(fontSize = 10.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density(1f, 1f),
                    layoutDirection = LayoutDirection.Ltr,
                ),
            )
            val coverageLevels = layout.mask.pixels
                .map { (it ushr 24) and 0xFF }
                .filter { it != 0 }
                .toSet()
            assertTrue(
                coverageLevels.size > 32,
                "small glyph edges collapsed to ${coverageLevels.size} coverage levels",
            )
        }
    }

    @Test
    fun degenerateConstraintsProducePositiveMasks() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        val style = TextStyle(fontSize = 24.sp)
        val requests = listOf(
            TextMeasureRequest("Components", style, 120, 0, Density.Default, LayoutDirection.Ltr),
            TextMeasureRequest("Components", style, 0, 0, Density.Default, LayoutDirection.Ltr),
            TextMeasureRequest("Components", style, -1, -1, Density.Default, LayoutDirection.Ltr),
            TextMeasureRequest(
                "Components",
                style.copy(textAlign = TextAlign.Center),
                0,
                0,
                Density.Default,
                LayoutDirection.Rtl,
            ),
            TextMeasureRequest("", style, 0, 0, Density.Default, LayoutDirection.Ltr),
            TextMeasureRequest("Components", style, Int.MAX_VALUE, 0, Density.Default, LayoutDirection.Ltr),
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            for (request in requests) {
                val layout = engine.layout(request)
                assertTrue(
                    layout.width > 0 && layout.height > 0,
                    "constraint ${request.maxWidth}x${request.maxHeight} produced ${layout.width}x${layout.height}",
                )
                assertTrue(
                    layout.mask.width > 0 && layout.mask.height > 0,
                    "constraint ${request.maxWidth}x${request.maxHeight} produced an empty mask",
                )
                layout.colorMask?.let { mask ->
                    assertTrue(mask.width > 0 && mask.height > 0, "color mask has non-positive dimensions")
                }
            }
        }
    }

    @Test
    fun layoutQueriesBuildClustersLazilyAndRemainAccurate() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        val engine = HarfBuzzTextEngine(font.readBytes())
        val layout = engine.layout(request("Item 123"))
        engine.close()
        val result = layout.asTextLayoutResult()
        val clusters = assertNotNull(layout.metadata?.lineClusters?.single())
        assertTrue(clusters.size > 1)
        assertEquals(0, clusters.first().start)
        assertEquals("Item 123".length, clusters.last().end)
        assertTrue(result.getBoundingBox(0).width > 0f)
        val caretX = result.getHorizontalPosition(3, usePrimaryDirection = true)
        val y = (result.getLineTop(0) + result.getLineBottom(0)) * 0.5f
        assertEquals(3, result.getOffsetForPosition(cn.enaium.compencil.geometry.Offset(caretX, y)))
    }

    @Test
    fun desktopLoaderProvidesAnEngine() {
        val engine = loadDesktopHarfBuzzTextEngine()
        assumeTrue(engine != null, "no supported desktop font is installed")
        engine!!.use {
            val layout = it.layout(request("Compencil"))
            assertTrue(layout.lines.isNotEmpty())
        }
    }

    @Test
    fun complexEmojiSequencesUseColorMasks() {
        val engine = loadDesktopHarfBuzzTextEngine()
        assumeTrue(engine != null, "no supported desktop font is installed")
        engine!!.use {
            val probe = it.layout(request("😀")).colorMask
            assumeTrue(probe != null, "the host has no color emoji font")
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
            val widths = HashMap<String, Int>()
            for (sample in samples) {
                val layout = it.layout(request(sample.text))
                val colorMask = layout.colorMask
                assertNotNull(colorMask, "complex emoji ${sample.text} produced no color mask")
                val ink = colorMask.pixels.count { pixel -> (pixel ushr 24) != 0 }
                assertTrue(ink > 0, "complex emoji ${sample.text} produced no ink")
                val colored = colorMask.pixels.count { pixel ->
                    val alpha = pixel ushr 24
                    val red = (pixel ushr 16) and 0xFF
                    val green = (pixel ushr 8) and 0xFF
                    val blue = pixel and 0xFF
                    alpha != 0 && (red != green || green != blue)
                }
                if (sample.requireColor) {
                    assertTrue(colored > 5, "complex emoji ${sample.text} produced no chromatic pixels")
                }
                widths[sample.text] = layout.width
            }
            assertTrue(
                (widths["🇨🇳🇺🇸"] ?: 0) > (widths["🇨🇳"] ?: 0),
                "adjacent regional-indicator flags merged into one cluster",
            )
        }
    }

    @Test
    fun languageTagNormalizationAndLocaleLoader() {
        assertEquals("ja-JP", normalizeLanguageTag("ja_JP.UTF-8"))
        assertEquals("zh-TW", normalizeLanguageTag("zh_TW@variant"))
        assertNull(normalizeLanguageTag(""))
        val engine = loadDesktopHarfBuzzTextEngine("ja-JP")
        assumeTrue(engine != null, "no supported desktop font is installed")
        engine!!.use {
            assertEquals("ja-JP", it.shapingLanguage)
            assertTrue(it.layout(request("Typography")).lines.isNotEmpty())
        }
    }

    @Test
    fun rtlMixedDigitsPlaceToTheLeftOfArabic() {
        val font = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/noto/NotoSansArabic-Regular.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        HarfBuzzTextEngine(font.readBytes()).use { engine ->
            val layout = engine.layout(
                TextMeasureRequest(
                    text = "مرحبا 123",
                    style = TextStyle(fontSize = 24.sp),
                    maxWidth = Int.MAX_VALUE,
                    maxHeight = Int.MAX_VALUE,
                    density = Density.Default,
                    layoutDirection = LayoutDirection.Rtl,
                ),
            )
            val result = layout.asTextLayoutResult()
            val arabic = result.getBoundingBox(0)
            val digit = result.getBoundingBox(6)
            assertTrue(arabic.width > 0f && digit.width > 0f)
            assertTrue(
                digit.left < arabic.left,
                "RTL mixed digits should sit left of Arabic: digit=$digit arabic=$arabic",
            )
        }
    }

    private fun request(text: String) = TextMeasureRequest(
        text = text,
        style = TextStyle(fontSize = 24.sp),
        maxWidth = Int.MAX_VALUE,
        maxHeight = Int.MAX_VALUE,
        density = Density.Default,
        layoutDirection = LayoutDirection.Ltr,
    )

    private fun fixture(vararg paths: String): File {
        val file = paths.map(::File).firstOrNull { it.isFile }
        assumeTrue(file != null, "Install one of the test fonts: ${paths.joinToString()}")
        return assertNotNull(file)
    }
}
