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

import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyListState
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class LazyScreenshotTest {

    @Test
    fun rendersAndScrollsLazyList() {
        val state = LazyListState()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            composition.setContent {
                MaterialTheme(lightColorScheme()) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            state = state,
                            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                        ) {
                            items(count = 1000, key = { it }) { index ->
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .background(
                                            if (index % 2 == 0) {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                        ),
                                ) {
                                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                                        Text("Lazy item $index")
                                        Text("Virtualized row with stable 56dp height")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            composition.render(480, 640)
            composition.render(480, 640)
            val first = state.layoutInfo.visibleItems
            assertTrue(first.isNotEmpty())
            assertTrue(first.first().index == 0)
            assertTrue(first.size < 20)
            writeScreenshot(composition, "lazy.png")

            composition.pointerEvent(
                PointerEvent(
                    type = PointerEventType.Scroll,
                    position = Offset(240f, 320f),
                    scrollDelta = 240f,
                ),
            )
            composition.render(480, 640)
            composition.render(480, 640)
            assertTrue(state.firstVisibleItemIndex > 0)
            val scrolled = state.layoutInfo.visibleItems
            assertTrue(scrolled.first().index >= state.firstVisibleItemIndex)
            writeScreenshot(composition, "lazy-scrolled.png")
        } finally {
            composition.close()
        }
    }

    private fun writeScreenshot(composition: UiComposition, name: String) {
        val displayList = composition.render(480, 640)
        val renderer = SoftwareRenderer(480, 640, Color.White)
        renderer.render(displayList)
        val image = BufferedImage(480, 640, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, 480, 640, renderer.pixels, 0, 480)
        val output = File("build/screenshots/$name")
        output.parentFile.mkdirs()
        ImageIO.write(image, "png", output)
        assertTrue(renderer.pixels.count { (it ushr 24) != 0 } > 10000)
    }
}
