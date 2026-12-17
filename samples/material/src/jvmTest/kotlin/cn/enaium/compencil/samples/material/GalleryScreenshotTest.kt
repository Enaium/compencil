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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.LocalTextEngine
import java.io.File
import cn.enaium.compencil.ui.UiComposition
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertTrue

class GalleryScreenshotTest {

    @Test
    fun rendersGalleryOffscreen() {
        render("material.png") { MaterialGalleryApp() }
        render("material-dark.png") { MaterialGalleryApp(initialDark = true) }
    }

    @Test
    fun rendersGalleryWithThorVgText() {
        val font = loadDesktopTextEngine()
        assumeTrue(font != null, "The real-font screenshot needs a supported desktop TrueType font")
        requireNotNull(font).use { engine ->
            render("material-text.png") {
                CompositionLocalProvider(LocalTextEngine provides engine) {
                    MaterialGalleryApp()
                }
            }
        }
    }

    @Test
    fun rendersVectorImagePage() {
        loadDesktopTextEngine().use { font ->
            UiComposition().use { composition ->
                if (font != null) composition.textEngine = font
                val screen = GalleryNavigationTest.Screen(composition, 1100)
                screen.click("Foundation")
                screen.search("Images and icons")
                screen.click("Images and icons")
                writeFrame(composition, "material-images-and-icons.png", "Vector · clipped scene")
                assertTrue(screen.hasAction("Next symbol"))
            }
        }
    }

    @Test
    fun rendersCompositeDetailPages() {
        loadDesktopTextEngine().use { font ->
            UiComposition().use { composition ->
                if (font != null) composition.textEngine = font
                val screen = GalleryNavigationTest.Screen(composition, 1100)
                var frameTime = 0L
                fun settle() {
                    composition.sendFrame(frameTime)
                    frameTime += 200_000_000L
                    composition.sendFrame(frameTime)
                    frameTime += 200_000_000L
                    composition.render(1100, 760)
                }
                for ((family, visibleText) in listOf(
                    "List items" to "Market square", "Navigation bars" to "Explore",
                    "Navigation rails" to "Profile", "Chips" to "Suggest a place", "Text fields" to "Place name",
                    "Navigation drawers" to "Selected: Inbox", "Bottom sheets" to "Modal sheet",
                    "Bottom app bars" to "Bottom app bar", "Tooltips" to "Plain tooltip",
                    "Search bars" to "Search bar", "Selects" to "Selected: Comfortable",
                    "Segmented buttons" to "Single choice", "Date pickers" to "Date pickers",
                    "Time pickers" to "Clock dial", "Carousels" to "Slide 1",
                    "Button groups" to "Spaced group", "Swipe to dismiss" to "Swipe this notification",
                    "Pull to refresh" to "Refreshes: 0", "Expressive actions" to "Split button",
                    "Button variants" to "Elevated", "Theme" to "Color roles",
                    "Sliders" to "Reading size",
                )) {
                    screen.search(family)
                    screen.click(family)
                    composition.sendFrame(frameTime)
                    frameTime += 200_000_000L
                    composition.sendFrame(frameTime)
                    writeFrame(composition, "material-${family.lowercase().replace(' ', '-')}.png", visibleText)
                    if (family == "Text fields") {
                        screen.focusEditor("Short description")
                        check(composition.textInput("Follow the riverside path to the old station entrance."))
                        writeFrame(composition, "material-fields-error.png", "Short description")
                    }
                    screen.click("Back to catalog")
                }
                screen.search("AlertDialog")
                screen.click("Dialogs")
                screen.click("Clear route")
                settle()
                writeFrame(composition, "material-alert-dialog.png", "Clear route?")
                screen.click("Keep")
                screen.search("DropdownMenu")
                screen.click("Menus")
                screen.click("Open route menu")
                settle()
                writeFrame(composition, "material-menu.png", "All routes")
                screen.click("Coastal paths")
                settle()
                assertTrue(screen.node("Showing Coastal paths") != null)
            }
        }
    }

    private fun render(name: String, content: @cn.enaium.compencil.runtime.Composable () -> Unit) {
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent(content)
            // The first measurement establishes the viewport and the lazy grid's visible cells.
            repeat(2) { composition.render(1100, 760) }
            writeFrame(composition, name)
        } finally {
            composition.close()
        }
    }

    private fun writeFrame(composition: UiComposition, name: String, expectedText: String? = null) {
        val frame = composition.render(1100, 760)
        SoftwareRenderer(1100, 760, cn.enaium.compencil.geometry.Color.White).use { renderer ->
            renderer.render(frame)
            val image = BufferedImage(1100, 760, BufferedImage.TYPE_INT_ARGB)
            image.setRGB(0, 0, 1100, 760, renderer.pixels, 0, 1100)
            val output = File("build/screenshots/$name")
            output.parentFile.mkdirs()
            ImageIO.write(image, "png", output)
            if (expectedText != null) {
                fun List<DrawCommand>.textLines(): List<String> = flatMap { command ->
                    when (command) {
                        is DrawCommand.DrawText -> command.layout.lines.map { it.text }
                        is DrawCommand.DrawLayer -> command.content.commands.textLines()
                        else -> emptyList()
                    }
                }
                val text = frame.commands.textLines()
                assertTrue(expectedText in text, "$name must render $expectedText. Rendered $text")
            }
            assertTrue(renderer.pixels.count { it != renderer.pixels.first() } > 1000, "$name must show the gallery")
        }
    }
}
