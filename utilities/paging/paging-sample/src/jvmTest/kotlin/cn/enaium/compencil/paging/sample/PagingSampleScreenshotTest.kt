/*
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.paging.sample

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class PagingSampleScreenshotTest {

    @Test
    fun rendersPagingSampleOffscreen() {
        val engine = loadDesktopTextEngine()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            if (engine != null) composition.textEngine = engine
            composition.setContent { PagingSample() }
            repeat(40) { frame ->
                composition.sendFrame(frame * 16_000_000L)
                composition.render(WIDTH, HEIGHT)
                Thread.sleep(10)
            }
            val displayList = composition.render(WIDTH, HEIGHT)
            val labels = labels(composition.semanticsTree())
            assertTrue(labels.any { it.contains("Presented 500 items") }, "paging did not load: $labels")
            assertTrue(labels.any { it.contains("Generated item 1") }, "loaded items missing: $labels")
            SoftwareRenderer(WIDTH, HEIGHT, Color.White).use { renderer ->
                renderer.render(displayList)
                val image = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB)
                image.setRGB(0, 0, WIDTH, HEIGHT, renderer.pixels, 0, WIDTH)
                val output = File("build/screenshots/paging-sample.png")
                output.parentFile.mkdirs()
                ImageIO.write(image, "png", output)
                assertTrue(renderer.pixels.count { it != renderer.pixels.first() } > 10_000)
            }
        } finally {
            composition.close()
            engine?.close()
        }
    }

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }

    private companion object {
        private const val WIDTH = 900
        private const val HEIGHT = 720
    }
}
