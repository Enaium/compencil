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
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontSynthesis
import cn.enaium.compencil.graphics.text.FontVariation
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import java.io.File
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopSystemFontTest {

    @Test
    fun macOsSystemUiFontIsPreferredOverArial() {
        val requested = ArrayList<String>()
        val pingFangAsset = "/System/Library/AssetsV2/com_apple_MobileAsset_Font8/asset.asset/AssetData/PingFang.ttc"
        val fonts = loadDesktopFontData("Mac OS X", null, listOf(pingFangAsset)) { path ->
            requested.add(path)
            when (path) {
                "/System/Library/Fonts/SFNS.ttf" -> byteArrayOf(1)
                "/System/Library/Fonts/SFNSItalic.ttf" -> byteArrayOf(2)
                "/System/Library/Fonts/SFNSMono.ttf" -> byteArrayOf(3)
                "/System/Library/Fonts/Hiragino Sans GB.ttc" -> byteArrayOf(4)
                "/System/Library/Fonts/Supplemental/Arial Unicode.ttf" -> byteArrayOf(5)
                pingFangAsset -> byteArrayOf(6)
                else -> null
            }
        }
        assertNotNull(fonts)
        assertContentEquals(byteArrayOf(1), fonts.primary)
        assertContentEquals(byteArrayOf(2), fonts.italic)
        assertContentEquals(byteArrayOf(3), fonts.monospace)
        assertEquals(2, fonts.fallbacks.size)
        assertContentEquals(byteArrayOf(6), fonts.fallbacks[0])
        assertContentEquals(byteArrayOf(5), fonts.fallbacks[1])
        assertEquals(3, fonts.faceSources[1].index)
        assertFalse(
            requested.contains("/System/Library/Fonts/Hiragino Sans GB.ttc"),
            "macOS loader read another CJK TTC after finding PingFang UI",
        )
        assertTrue(
            requested.indexOf("/System/Library/Fonts/SFNS.ttf") <
                requested.indexOf("/System/Library/Fonts/Supplemental/Arial Unicode.ttf"),
            "macOS loader must try SFNS before Arial Unicode",
        )
    }

    @Test
    fun macOsFallsBackToHiraginoWhenPingFangIsAbsent() {
        val fonts = loadDesktopFontData("Mac OS X", null) { path ->
            when (path) {
                "/System/Library/Fonts/SFNS.ttf" -> byteArrayOf(1)
                "/System/Library/Fonts/Hiragino Sans GB.ttc" -> byteArrayOf(4)
                "/System/Library/Fonts/Supplemental/Arial Unicode.ttf" -> byteArrayOf(5)
                else -> null
            }
        }
        assertNotNull(fonts)
        assertContentEquals(byteArrayOf(1), fonts.primary)
        assertEquals(2, fonts.fallbacks.size)
        assertContentEquals(byteArrayOf(4), fonts.fallbacks[0])
        assertContentEquals(byteArrayOf(5), fonts.fallbacks[1])
    }

    @Test
    fun variableSystemFontAppliesWeightWithoutSyntheticBold() {
        val system = fixture("/System/Library/Fonts/SFNS.ttf")
        assumeTrue(system != null, "macOS SFNS.ttf is not installed")
        HarfBuzzTextEngine(requireNotNull(system).readBytes()).use { engine ->
            val style = TextStyle(fontSize = 20.sp, fontSynthesis = FontSynthesis.None)
            val normal = engine.layout(request("Typography", style.copy(fontWeight = FontWeight.Normal))).mask.pixels
            val bold = engine.layout(request("Typography", style.copy(fontWeight = FontWeight.Bold))).mask.pixels
            assertFalse(
                normal.contentEquals(bold),
                "variable system font did not apply its wght axis when synthetic bold was disabled",
            )
        }
    }

    @Test
    fun systemItalicFaceIsUsedInsteadOfSyntheticSlant() {
        val system = fixture("/System/Library/Fonts/SFNS.ttf")
        val italic = fixture("/System/Library/Fonts/SFNSItalic.ttf")
        assumeTrue(system != null && italic != null, "macOS SFNS faces are not installed")
        HarfBuzzTextEngine(
            requireNotNull(system).readBytes(),
            italicFont = requireNotNull(italic).readBytes(),
        ).use { engine ->
            val regular = engine.layout(request("Typography", TextStyle(fontSize = 20.sp))).mask.pixels
            val italicPixels = engine.layout(
                request(
                    "Typography",
                    TextStyle(
                        fontSize = 20.sp,
                        fontStyle = FontStyle.Italic,
                        fontSynthesis = FontSynthesis.None,
                    ),
                ),
            ).mask.pixels
            assertFalse(
                regular.contentEquals(italicPixels),
                "italic text did not select the dedicated system italic face",
            )
        }
    }

    @Test
    fun systemChineseFallbackUsesPingFang() {
        val engine = loadDesktopHarfBuzzTextEngine()
        assumeTrue(engine != null, "macOS system fonts are not available")
        requireNotNull(engine).use {
            val style = TextStyle(fontSize = 16.sp)
            val normal = it.layout(request("中文排版", style)).mask.pixels
            assertTrue(normal.any { (it ushr 24) != 0 }, "system CJK fallback produced no mask")
        }
    }

    @Test
    fun opticalSizeUsesLogicalPointsOnRetinaDensity() {
        val system = fixture("/System/Library/Fonts/SFNS.ttf")
        assumeTrue(system != null, "macOS SFNS.ttf is not installed")
        HarfBuzzTextEngine(requireNotNull(system).readBytes()).use { engine ->
            val density = Density(2f, 1f)
            val auto = engine.layout(
                request(
                    "Typography",
                    TextStyle(fontSize = 14.sp),
                    density = density,
                ),
            ).mask.pixels
            val explicit = engine.layout(
                request(
                    "Typography",
                    TextStyle(
                        fontSize = 14.sp,
                        fontVariationSettings = FontVariation.Settings(
                            FontVariation.weight(400),
                            FontVariation.opticalSize(14f),
                        ),
                    ),
                    density = density,
                ),
            ).mask.pixels
            assertContentEquals(
                explicit,
                auto,
                "variable system font optical size used device pixels instead of logical points",
            )
        }
    }

    @Test
    fun systemMonospaceFaceIsUsedForMonospaceFamily() {
        val system = fixture("/System/Library/Fonts/SFNS.ttf")
        val monospace = fixture("/System/Library/Fonts/SFNSMono.ttf")
        assumeTrue(system != null && monospace != null, "macOS SFNS faces are not installed")
        HarfBuzzTextEngine(
            requireNotNull(system).readBytes(),
            monospaceFont = requireNotNull(monospace).readBytes(),
        ).use { engine ->
            val normal = request("iiii", TextStyle(fontSize = 20.sp))
            val mono = request("iiii", TextStyle(fontSize = 20.sp, fontFamily = FontFamily.Monospace))
            val monoWide = request("WWWW", TextStyle(fontSize = 20.sp, fontFamily = FontFamily.Monospace))
            assertTrue(engine.measureAdvance(mono) > engine.measureAdvance(normal), "monospace face was not selected")
            assertEquals(engine.measureAdvance(mono), engine.measureAdvance(monoWide), 0.01f)
        }
    }

    private fun request(
        text: String,
        style: TextStyle,
        density: Density = Density(1f, 1f),
    ) = TextMeasureRequest(
        text = text,
        style = style,
        maxWidth = Int.MAX_VALUE,
        maxHeight = Int.MAX_VALUE,
        density = density,
        layoutDirection = LayoutDirection.Ltr,
    )

    private fun fixture(vararg paths: String): File? = paths.firstNotNullOfOrNull { path ->
        File(path).takeIf { it.isFile }
    }
}
