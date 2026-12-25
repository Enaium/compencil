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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.CompositionLocalProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ResourcesTest {

    @Test
    fun fallbackStringsAreDeterministicAndRegistryDelegates() {
        ResourceRegistry.install(null)
        try {
            var fallbackInt = ""
            var fallbackString = ""
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    fallbackInt = stringResource(42)
                    fallbackString = stringResource("greeting", "Bob")
                }
                ui.render(10, 10)
            }
            assertEquals("42", fallbackInt)
            assertEquals("greeting", fallbackString)

            ResourceRegistry.install(object : Resources {
                override fun getString(id: String, vararg formatArgs: Any?): String =
                    formatResourceString("Hello %s!", formatArgs)
            })
            var formatted = ""
            var byId = ""
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    formatted = stringResource("greeting", "Bob")
                    byId = stringResource(7)
                }
                ui.render(10, 10)
            }
            assertEquals("Hello Bob!", formatted)
            assertEquals("Hello %s!", byId)
        } finally {
            ResourceRegistry.install(null)
        }
    }

    @Test
    fun painterResourceUsesProviderAndFallsBackToEmptyPainter() {
        val provided = ColorPainter(Color.Red)
        val bitmap = ImageBitmap(2, 2)
        ResourceRegistry.install(object : Resources {
            override fun getPainter(id: Int): Painter? = if (id == 1) provided else null
            override fun getImageBitmap(id: Int): ImageBitmap? = if (id == 2) bitmap else null
        })
        try {
            var resolved: Painter? = null
            var image: ImageBitmap? = null
            var fallback: Painter? = null
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    resolved = painterResource(1)
                    image = imageResource(2)
                    fallback = painterResource(3)
                }
                ui.render(10, 10)
            }
            assertSame(provided, resolved)
            assertSame(bitmap, image)
            assertTrue(fallback != null)
            assertTrue(fallback !== provided)
        } finally {
            ResourceRegistry.install(null)
        }
    }

    @Test
    fun localResourcesCanOverrideTheGlobalRegistry() {
        var value = ""
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                CompositionLocalProvider(
                    LocalResources provides object : Resources {
                        override fun getString(id: String, vararg formatArgs: Any?): String = "local:$id"
                    },
                ) {
                    value = stringResource("key")
                }
            }
            ui.render(10, 10)
        }
        assertEquals("local:key", value)
    }
}
