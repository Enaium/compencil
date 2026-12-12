/*
 * MIT License
 *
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

import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.fluent2.lightFluentColorScheme
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue

class FluentCompositeRenderTest {
    @Test
    fun rendersLiveCompositeExamplesInBothThemes() {
        val font = loadDesktopTextEngine()
        assumeTrue(font != null, "A system TrueType font is required for the gallery specimen")
        requireNotNull(font).use { engine ->
            for ((name, colors) in listOf("light" to lightFluentColorScheme(), "dark" to darkFluentColorScheme())) {
                UiComposition().use { ui ->
                    ui.setContent {
                        CompositionLocalProvider(LocalTextEngine provides engine) {
                            FluentTheme(colorScheme = colors) {
                                Row(Modifier.fillMaxSize().background(colors.neutralBackground1).padding(20.dp),
                                    horizontalArrangement = HorizontalArrangement.spacedBy(24.dp), verticalAlignment = Alignment.TopStart) {
                                    Column(Modifier.weight(1f)) {
                                        FluentFamily.CompoundButtons.example()
                                        FluentFamily.Checkboxes.example()
                                        FluentFamily.TextFields.example()
                                        FluentFamily.SplitButtons.example()
                                    }
                                    Column(Modifier.weight(1f)) { FluentFamily.MessageBars.example() }
                                }
                            }
                        }
                    }
                    val width = 800
                    val height = 620
                    val display = ui.render(width, height)
                    val labels = display.commands.filterIsInstance<DrawCommand.DrawText>().flatMap { run ->
                        run.layout.lines.map { it.text }
                    }
                    assertTrue("New meeting notes" in labels && "The attachment exceeds the size limit." in labels)
                    val renderer = SoftwareRenderer(width, height)
                    renderer.render(display)
                    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
                    image.setRGB(0, 0, width, height, renderer.pixels, 0, width)
                    val output = File("build/screenshots/fluent-composites-$name.png")
                    output.parentFile.mkdirs()
                    ImageIO.write(image, "png", output)
                }
            }
        }
    }
}
