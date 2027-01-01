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

package cn.enaium.compencil.samples.text

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.UiComposition
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TextShowcaseRealFontTest {
    @Test
    fun realDesktopEngineRendersCjkEmojiAndDiagnostics() {
        val engine = loadDesktopTextEngine()
        assumeTrue(engine != null, "desktop HarfBuzz text engine is unavailable")
        engine!!.use { textEngine ->
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    CompositionLocalProvider(LocalTextEngine provides textEngine) {
                        TextShowcaseApp(fontWarnings = textEngine.fontDiagnostics)
                    }
                }
                repeat(2) { ui.render(720, 3000) }
                val frame = ui.render(720, 3000)
                val texts = frame.commands.filterIsInstance<DrawCommand.DrawText>()
                assertTrue(texts.isNotEmpty(), "the real-font text showcase rendered no text")

                val cjk = texts.filter { command ->
                    command.layout.lines.any { line ->
                        "中文" in line.text || "日本語" in line.text || "한국어" in line.text
                    }
                }
                assertTrue(cjk.isNotEmpty(), "the showcase did not render CJK text lines")
                assertTrue(
                    cjk.any { command -> command.layout.mask.pixels.any { (it ushr 24) != 0 } },
                    "CJK text lines produced no glyph mask",
                )
                assertFalse(
                    textEngine.fontDiagnostics.any { it.contains("No CJK", ignoreCase = true) },
                    "the desktop engine reported the CJK fallback missing: ${textEngine.fontDiagnostics}",
                )

                val emoji = texts.filter { command ->
                    command.layout.lines.any { line ->
                        "Emoji" in line.text || "🇨🇳" in line.text || "👩" in line.text || "1️⃣" in line.text
                    }
                }
                assertTrue(emoji.isNotEmpty(), "the showcase did not render emoji text lines")
                val colorMasks = emoji.mapNotNull { it.layout.colorMask }
                assumeTrue(colorMasks.isNotEmpty(), "host has no color emoji font for the showcase test")
                val colored = colorMasks.sumOf { mask ->
                    mask.pixels.count { pixel ->
                        val alpha = pixel ushr 24
                        val red = (pixel ushr 16) and 0xFF
                        val green = (pixel ushr 8) and 0xFF
                        val blue = pixel and 0xFF
                        alpha != 0 && (red != green || green != blue)
                    }
                }
                assertTrue(colored > 20, "the showcase did not paint chromatic emoji pixels")

                SoftwareRenderer(720, 3000, Color.White).use { renderer ->
                    renderer.render(frame)
                    assertTrue(
                        renderer.pixels.count { it != renderer.pixels.first() } > 1000,
                        "the real-font showcase did not paint",
                    )
                }
            }
        }
    }

    @Test
    fun displaysFontFallbackWarnings() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val warning = "Test warning: Noto Color Emoji missing"
            ui.setContent { TextShowcaseApp(fontWarnings = listOf(warning)) }
            repeat(2) { ui.render(720, 920) }
            val frame = ui.render(720, 920)
            val texts = frame.commands.filterIsInstance<DrawCommand.DrawText>()
            assertTrue(
                texts.any { command -> command.layout.lines.any { line -> warning in line.text } },
                "the showcase did not display the font fallback warning",
            )
        }
    }
}
