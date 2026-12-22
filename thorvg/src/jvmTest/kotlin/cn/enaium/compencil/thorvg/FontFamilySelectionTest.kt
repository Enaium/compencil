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
import cn.enaium.compencil.graphics.text.Font
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontResources
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.thorvg.ThorVG
import cn.enaium.thorvg.TvgTextWrap
import cn.enaium.thorvg.require
import java.io.File
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FontFamilySelectionTest {

    @AfterEach
    fun cleanup() {
        ThorVgFontRegistry.clear()
        FontResources.install(null)
    }

    @Test
    fun thorVgEngineResolvesRegisteredFamilyAndFallsBackGracefully() = withFixtures { proportional, mono ->
        ThorVgFontRegistry.registerFontData("proportional", proportional.readBytes(), family = "sans-serif")
        ThorVgFontRegistry.registerFontData("monospace", mono.readBytes(), family = "monospace")
        ThorVgTextEngine(proportional.readBytes(), "test-primary").use { engine ->
            val normal = engine.measureAdvance(request("iiii"))
            val familyMono = engine.measureAdvance(request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Monospace)))
            val customMono = engine.measureAdvance(
                request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("monospace"))))),
            )
            val inlineMono = engine.measureAdvance(
                request(
                    "iiii",
                    TextStyle(fontSize = 24.sp, fontFamily = FontFamily(listOf(Font("inline", data = mono.readBytes())))),
                ),
            )
            assertTrue(normal < familyMono, "registered monospace face did not change advances: normal=$normal mono=$familyMono")
            assertEquals(familyMono, customMono, 0.02f)
            assertEquals(familyMono, inlineMono, 0.02f)
            val fallback = engine.measureAdvance(
                request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("missing-face"))))),
            )
            assertEquals(normal, fallback, 0.02f)
        }
    }

    @Test
    fun customFamilyTriesLaterCandidatesWhenFirstIsUnresolved() = withFixtures { proportional, mono ->
        ThorVgTextEngine(proportional.readBytes(), "test-primary").use { engine ->
            val normal = engine.measureAdvance(request("iiii"))
            val fallback = engine.measureAdvance(
                request(
                    "iiii",
                    TextStyle(
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Custom(
                            listOf(Font("missing-face"), Font("inline-mono", data = mono.readBytes())),
                        ),
                    ),
                ),
            )
            val direct = engine.measureAdvance(
                request(
                    "iiii",
                    TextStyle(
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Custom(listOf(Font("inline-mono", data = mono.readBytes()))),
                    ),
                ),
            )
            assertTrue(fallback > normal, "fallback candidate was not loaded: normal=$normal fallback=$fallback")
            assertEquals(direct, fallback, 0.02f)
        }
    }

    @Test
    fun reRegisteringFaceInvalidatesEngineCaches() = withFixtures { proportional, mono ->
        val proportionalBytes = proportional.readBytes()
        val monoBytes = mono.readBytes()
        ThorVgFontRegistry.registerFontData("swappable", proportionalBytes, family = "swappable")
        ThorVgTextEngine(proportionalBytes, "test-primary").use { engine ->
            val first = engine.measureAdvance(request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("swappable"))))))
            ThorVgFontRegistry.registerFontData("swappable", monoBytes, family = "swappable")
            val second = engine.measureAdvance(request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("swappable"))))))
            assertTrue(second > first, "ThorVG engine reused stale font data: first=$first second=$second")
        }
        ThorVgFontRegistry.registerFontData("swappable", proportionalBytes, family = "swappable")
        HarfBuzzTextEngine(proportionalBytes).use { engine ->
            val style = TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("swappable"))))
            val firstRequest = request("iiii", style)
            val first = engine.measureAdvance(firstRequest)
            val firstLayout = engine.layout(firstRequest)
            ThorVgFontRegistry.registerFontData("swappable", monoBytes, family = "swappable")
            val second = engine.measureAdvance(firstRequest)
            val secondLayout = engine.layout(firstRequest)
            assertTrue(second > first, "HarfBuzz engine reused stale registry face: first=$first second=$second")
            assertTrue(
                secondLayout.mask.pixels.contentHashCode() != firstLayout.mask.pixels.contentHashCode(),
                "HarfBuzz engine reused cached layout after registry change",
            )
        }
    }

    @Test
    fun harfBuzzEngineResolvesRegisteredFamilyAndFallsBackGracefully() = withFixtures { proportional, mono ->
        ThorVgFontRegistry.registerFontData("proportional", proportional.readBytes(), family = "sans-serif")
        ThorVgFontRegistry.registerFontData("monospace", mono.readBytes(), family = "monospace")
        HarfBuzzTextEngine(proportional.readBytes()).use { engine ->
            val normal = engine.measureAdvance(request("iiii"))
            val familyMono = engine.measureAdvance(request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Monospace)))
            val customMono = engine.measureAdvance(
                request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("monospace"))))),
            )
            assertTrue(normal < familyMono, "registered monospace face did not change advances: normal=$normal mono=$familyMono")
            assertEquals(familyMono, customMono, 0.02f)
            val fallback = engine.measureAdvance(
                request("iiii", TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(Font("missing-face"))))),
            )
            assertEquals(normal, fallback, 0.02f)
        }
    }


    @Test
    fun resourceBackedFontResolvesLazilyThroughFontResources() = withFixtures { proportional, mono ->
        val monoBytes = mono.readBytes()
        val lazyFont = Font.resource("mono")
        assertTrue(lazyFont.data == null, "resource font captured bytes before a loader was installed")
        FontResources.install { resource -> if (resource == "mono") monoBytes else null }
        try {
            ThorVgTextEngine(proportional.readBytes(), "test-primary").use { engine ->
                val normal = engine.measureAdvance(request("iiii"))
                val direct = engine.measureAdvance(
                    request(
                        "iiii",
                        TextStyle(
                            fontSize = 24.sp,
                            fontFamily = FontFamily.Custom(listOf(Font("direct-mono", data = monoBytes))),
                        ),
                    ),
                )
                val resource = engine.measureAdvance(
                    request(
                        "iiii",
                        TextStyle(fontSize = 24.sp, fontFamily = FontFamily.Custom(listOf(lazyFont))),
                    ),
                )
                assertTrue(resource > normal, "resource font did not change advances: normal=$normal resource=$resource")
                assertEquals(direct, resource, 0.02f)
            }
            val eager = Font.resource("mono")
            assertTrue(eager.data?.contentEquals(monoBytes) == true)
        } finally {
            FontResources.install(null)
        }
    }

    @Test
    fun nativeTextWrapperMeasuresAndRendersWithGradientAndOutline() = withFixtures { proportional, _ ->
        val bytes = proportional.readBytes()
        ThorVG.use {
            ThorVG.loadFontData("wrapper-font", bytes, "ttf").require("load wrapper font")
            val style = ThorVgTextStyle(
                fontFamily = "wrapper-font",
                fontSizePx = 24f,
                letterSpacingPx = 2f,
                outlineWidthPx = 1f,
            )
            val metrics = ThorVgText.measure("Hello", style)
            assertTrue(metrics.advance > 0f)
            assertTrue(metrics.lineCount >= 1)
            val bitmap = ThorVgText.render(
                text = "Hello",
                style = style.copy(
                    bold = false,
                    gradient = listOf(0f to cn.enaium.compencil.geometry.Color.Red, 1f to cn.enaium.compencil.geometry.Color.Blue),
                    wrapMode = TvgTextWrap.NONE,
                ),
                width = 160,
                height = 60,
            )
            assertTrue(bitmap.pixels.any { it ushr 24 != 0 }, "native text render produced an empty image")
            assertEquals(160, bitmap.width)
        }
    }

    private fun request(text: String, style: TextStyle = TextStyle(fontSize = 24.sp)) = TextMeasureRequest(
        text = text,
        style = style,
        maxWidth = Int.MAX_VALUE,
        maxHeight = Int.MAX_VALUE,
        density = Density.Default,
        layoutDirection = LayoutDirection.Ltr,
    )

    private fun withFixtures(test: (proportional: File, mono: File) -> Unit) {
        val proportional = fixture(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/arial.ttf",
        )
        val mono = fixture(
            "/System/Library/Fonts/Supplemental/Courier New.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
            "C:/Windows/Fonts/cour.ttf",
        )
        test(proportional, mono)
    }

    private fun fixture(vararg paths: String): File {
        val file = paths.map(::File).firstOrNull { it.isFile }
        assumeTrue(file != null, "Install one of the test fonts: ${paths.joinToString()}")
        return requireNotNull(file)
    }
}
