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

class FluentMenuDialogScreenshotTest {
    @Test
    fun rendersMenuAndDialog() {
        val font = loadDesktopTextEngine()
        assumeTrue(font != null, "A system TrueType font is required for the menu and dialog screenshots")
        requireNotNull(font).use { engine ->
            UiComposition().use { ui ->
                ui.textEngine = engine
                ui.setContent { CompositionLocalProvider(LocalTextEngine provides engine) { FluentGalleryApp() } }
                var frameTime = 0L
                fun draw() {
                    repeat(4) {
                        ui.sendFrame(frameTime)
                        frameTime += 300_000_000L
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
                draw()
                search("Menu")
                click("Menus")
                click("View")
                writeScreenshot(ui, "fluent-menu.png", "All files")
                click("Recent files")
                assertNotNull(find("Showing: Recent files"))
                click("Back to components")
                search("Dialog")
                click("Dialogs")
                click("Open dialog")
                writeScreenshot(ui, "fluent-dialog.png", "Delete workspace?")
                click("Cancel")
                assertNotNull(find("Deletion is permanent"))
            }
        }
    }

    private fun writeScreenshot(ui: UiComposition, name: String, expectedText: String) {
        val frame = ui.render(1160, 800)
        SoftwareRenderer(1160, 800).use { renderer ->
            renderer.render(frame)
            val image = BufferedImage(1160, 800, BufferedImage.TYPE_INT_ARGB)
            image.setRGB(0, 0, 1160, 800, renderer.pixels, 0, 1160)
            val output = File("build/screenshots/$name")
            output.parentFile.mkdirs()
            ImageIO.write(image, "png", output)
            val text = frame.commands.filterIsInstance<cn.enaium.compencil.graphics.DrawCommand.DrawText>()
                .flatMap { it.layout.lines }.map { it.text }
            check(expectedText in text) { "$name must render $expectedText. Rendered $text" }
        }
    }
}

private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
    yield(this@tree)
    for (child in children) yieldAll(child.tree())
}
