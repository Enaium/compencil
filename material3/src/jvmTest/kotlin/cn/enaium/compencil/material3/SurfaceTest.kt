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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.padding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SurfaceTest {

    @Test
    fun outlinedCaptionCutsThroughTheStrokeOnBothLayoutDirections() {
        val scheme = lightColorScheme()
        val backdrop = Color.parse("#304060")
        for (direction in LayoutDirection.entries) UiComposition().use { ui ->
            ui.layoutDirection = direction
            ui.setContent {
                MaterialTheme(scheme) {
                    Box(Modifier.fillMaxSize().background(backdrop)) {
                        OutlinedTextField("Station", {}, label = "Stop", isError = true)
                    }
                }
            }
            val width = 220
            val height = 100
            val frame = ui.render(width, height)
            val caption = frame.commands.filterIsInstance<DrawCommand.DrawText>().single { it.layout.lines.first().text == "Stop" }
            val border = frame.commands.filterIsInstance<DrawCommand.DrawPath>()
                .maxBy { it.path.bounds().width * it.path.bounds().height }
            var borderOffsetY = 0f
            var currentOffsetY = 0f
            val transforms = ArrayList<Float>()
            for (command in frame.commands) {
                when (command) {
                    is DrawCommand.PushTransform -> {
                        transforms.add(currentOffsetY)
                        currentOffsetY += command.matrix.ty
                    }
                    DrawCommand.PopTransform -> {
                        if (transforms.isNotEmpty()) currentOffsetY = transforms.removeAt(transforms.lastIndex)
                    }
                    is DrawCommand.DrawPath -> if (command === border) borderOffsetY = currentOffsetY
                    else -> Unit
                }
            }
            val top = (border.path.bounds().top + borderOffsetY).toInt()
            SoftwareRenderer(width, height, backdrop).use { renderer ->
                renderer.render(frame)
                fun pixel(x: Int, y: Int) = renderer.pixels[y * width + x]
                val beforeCaption = caption.origin.x.toInt() - 2
                val afterCaption = caption.origin.x.toInt() + caption.layout.width + 2
                assertEquals(backdrop.toArgb(), pixel(beforeCaption, top))
                assertEquals(backdrop.toArgb(), pixel(afterCaption, top))
                assertEquals(scheme.error.toArgb(), pixel(width / 2, top))
                assertEquals(backdrop.toArgb(), pixel(width / 2, top + 2))
            }
        }
    }

    @Test
    fun alertDialogRendersScrimAndSurface() {
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                MaterialTheme(lightColorScheme()) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        AlertDialog(
                            onDismissRequest = {},
                            confirmButton = { TextButton(onClick = {}) { Text("OK") } },
                            title = { Text("Title") },
                            text = { Text("Body") },
                        )
                    }
                }
            }
            val renderer = SoftwareRenderer(480, 360, Color.White)
            composition.render(480, 360)
            composition.sendFrame(0L)
            composition.sendFrame(200_000_000L)
            renderer.render(composition.render(480, 360))
            var scrim = 0
            var surface = 0
            for (pixel in renderer.pixels) {
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                if (r in 150..195 && g in 150..195 && b in 150..195) scrim++
                if (r in 220..250 && g in 215..245 && b in 225..255) surface++
            }
            assertTrue(scrim > 1000, "expected a dialog scrim")
            assertTrue(surface > 1000, "expected the dialog surface")
        } finally {
            composition.close()
        }
    }

    @Test
    fun surfaceScaffoldListAndSnackbarRender() {
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                MaterialTheme(lightColorScheme()) {
                    Scaffold(
                        topBar = {
                            Text("Scaffold")
                        },
                        content = {
                            Column(Modifier.padding(16.dp)) {
                                Surface(color = MaterialTheme.colorScheme.primary) {
                                    Text("Surface")
                                }
                                ListItem(
                                    headlineContent = { Text("Headline") },
                                    supportingContent = { Text("Supporting text") },
                                )
                                Snackbar(
                                    data = SnackbarData("Saved", actionLabel = "Undo"),
                                    onAction = {},
                                )
                            }
                        },
                    )
                }
            }
            val renderer = SoftwareRenderer(420, 320, Color.White)
            renderer.render(composition.render(420, 320))
            var dark = 0
            var colored = 0
            for (pixel in renderer.pixels) {
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                if (r + g + b < 260) dark++
                if ((pixel ushr 24) != 0 && (r < 240 || g < 240 || b < 240)) colored++
            }
            assertTrue(colored > 1000, "expected Surface/List content")
            assertTrue(dark > 100, "expected inverse-surface Snackbar pixels")
        } finally {
            composition.close()
        }
    }
}
