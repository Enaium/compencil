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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.junit.jupiter.api.Assumptions.assumeTrue

class FluentAdvancedScreenshotTest {
    @Test
    fun rendersEveryAdvancedFamily() {
        val font = loadDesktopTextEngine()
        assumeTrue(font != null, "A system TrueType font is required for the advanced screenshots")
        requireNotNull(font).use { engine ->
            UiComposition().use { ui ->
                ui.textEngine = engine
                ui.setContent { CompositionLocalProvider(LocalTextEngine provides engine) { FluentGalleryApp() } }
                fun draw() {
                    ui.sendFrame(0L)
                    ui.render(1160, 800)
                    var t = 0L
                    repeat(16) {
                        t += 20_000_000L
                        ui.sendFrame(t)
                        ui.render(1160, 800)
                    }
                }
                fun find(label: String) = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == label }
                fun click(label: String) {
                    val node = assertNotNull(find(label), "Missing action '$label'")
                    val at = Offset((node.bounds.left + node.bounds.right) / 2f, (node.bounds.top + node.bounds.bottom) / 2f)
                    ui.pointerEvent(PointerEvent(PointerEventType.Press, at))
                    ui.pointerEvent(PointerEvent(PointerEventType.Release, at))
                    draw()
                }
                fun search(value: String) {
                    assertNotNull(find("Search components")?.requestFocus).invoke()
                    ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true))
                    check(ui.textInput(value))
                    draw()
                }
                fun capture(family: FluentFamily, expected: String) {
                    search(family.apis.first().name)
                    click(family.title)
                    val frame = ui.render(1160, 800)
                    val labels = frame.commands.filterIsInstance<DrawCommand.DrawText>()
                        .flatMap { it.layout.lines }.map { it.text }
                    check(expected in labels) { "${family.title} must render '$expected'. Rendered $labels" }
                    SoftwareRenderer(1160, 800).use { renderer ->
                        renderer.render(frame)
                        val image = BufferedImage(1160, 800, BufferedImage.TYPE_INT_ARGB)
                        image.setRGB(0, 0, 1160, 800, renderer.pixels, 0, 1160)
                        val name = "fluent-${family.title.lowercase().replace(' ', '-')}.png"
                        val output = File("build/screenshots/$name")
                        output.parentFile.mkdirs()
                        ImageIO.write(image, "png", output)
                    }
                    click("Back to components")
                }
                draw()
                for ((family, text) in listOf(
                    FluentFamily.FieldSelection to "Project name",
                    FluentFamily.DropdownsAndTags to "Dropdown",
                    FluentFamily.NavigationAndDisclosure to "Shipping",
                    FluentFamily.OverlaysAndMedia to "Save",
                    FluentFamily.DataTables to "Data grid",
                    FluentFamily.AdvancedInputs to "Tag picker and select",
                    FluentFamily.Textareas to "Multiline note",
                    FluentFamily.Lists to "Project list",
                    FluentFamily.Alerts to "Info alert",
                    FluentFamily.Carousels to "Featured projects",
                    FluentFamily.MenuOptions to "Menu options",
                    FluentFamily.CardSections to "Card sections",
                    FluentFamily.Sliders to "Playback volume",
                )) capture(family, text)
            }
        }
    }
}

private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
    yield(this@tree)
    for (child in children) yieldAll(child.tree())
}
