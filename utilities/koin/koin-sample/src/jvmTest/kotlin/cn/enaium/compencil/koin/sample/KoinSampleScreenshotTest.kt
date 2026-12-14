/*
 * Copyright © 2017-Present the original author or authors.
 * Copyright © 2026 Enaium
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

package cn.enaium.compencil.koin.sample

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.UiComposition
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class KoinSampleScreenshotTest {

    @Test
    fun rendersKoinSampleOffscreen() {
        val engine = loadDesktopTextEngine()
        val composition = UiComposition()
        try {
            composition.density = Density(1f, 1f)
            if (engine != null) composition.textEngine = engine
            composition.setContent { KoinSample() }
            repeat(2) { composition.render(WIDTH, HEIGHT) }
            writeScreenshot(composition)
        } finally {
            composition.close()
            engine?.close()
        }
    }

    private fun writeScreenshot(composition: UiComposition) {
        val displayList = composition.render(WIDTH, HEIGHT)
        SoftwareRenderer(WIDTH, HEIGHT, Color.White).use { renderer ->
            renderer.render(displayList)
            val image = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB)
            image.setRGB(0, 0, WIDTH, HEIGHT, renderer.pixels, 0, WIDTH)
            val output = File("build/screenshots/koin-sample.png")
            output.parentFile.mkdirs()
            ImageIO.write(image, "png", output)
            assertTrue(renderer.pixels.count { it != renderer.pixels.first() } > 10_000)
        }
    }

    private companion object {
        private const val WIDTH = 900
        private const val HEIGHT = 700
    }
}
