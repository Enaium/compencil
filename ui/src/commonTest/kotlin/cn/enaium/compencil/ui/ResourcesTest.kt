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

            ResourceRegistry.install(object : Resources {
                override fun getStringOrNull(id: String): String? = if (id == "present") "found" else null
            })
            var present: String? = null
            var absent: String? = "sentinel"
            UiComposition().use { ui ->
                ui.density = Density(1f, 1f)
                ui.setContent {
                    present = stringResourceOrNull("present")
                    absent = stringResourceOrNull("absent")
                }
                ui.render(10, 10)
            }
            assertEquals("found", present)
            assertEquals(null, absent)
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
    fun localizedResourcesResolveRegionThenLanguageThenFallback() {
        val bundles = mapOf(
            ResourceLocale.parse("en") to mapOf(
                "greeting" to "Hello %s",
                "only_en" to "English",
            ),
            ResourceLocale.parse("zh") to mapOf(
                "greeting" to "你好 %s",
                "only_zh" to "中文",
            ),
            ResourceLocale.parse("zh-TW") to mapOf(
                "greeting" to "你好 %s（繁體）",
            ),
        )
        val resources = localizedResources(
            locale = ResourceLocale.parse("zh-TW"),
            bundles = bundles,
        )
        assertEquals("你好 Bob（繁體）", resources.getString("greeting", "Bob"))
        assertEquals("中文", resources.getString("only_zh"))
        assertEquals("English", resources.getString("only_en"))
        assertEquals("missing", resources.getString("missing"))
        assertEquals("zh-TW", ResourceLocale.parse("zh_tw").languageTag)
        assertEquals(ResourceLocale("zh", "TW"), ResourceLocale.parse("zh_tw"))
        assertEquals(ResourceLocale("zh", "tw").hashCode(), ResourceLocale("ZH", "TW").hashCode())
        val lowerCase = localizedResources(
            locale = ResourceLocale("zh", "tw"),
            bundles = bundles,
        )
        assertEquals("你好 Bob（繁體）", lowerCase.getString("greeting", "Bob"))

        val fallback = localizedResources(
            locale = ResourceLocale("fr"),
            bundles = bundles,
            fallbackLocale = ResourceLocale("zh"),
        )
        assertEquals("你好 Ann", fallback.getString("greeting", "Ann"))
    }

    @Test
    fun localizedResourcesAreAvailableThroughComposition() {
        val resources = localizedResources(
            locale = ResourceLocale("zh", "CN"),
            bundles = mapOf(
                ResourceLocale("zh") to mapOf("title" to "标题 %d"),
                ResourceLocale("en") to mapOf("title" to "Title %d"),
            ),
        )
        var title = ""
        var missing: String? = null
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                CompositionLocalProvider(LocalResources provides resources) {
                    title = stringResource("title", 3)
                    missing = stringResourceOrNull("absent")
                }
            }
            ui.render(10, 10)
        }
        assertEquals("标题 3", title)
        assertEquals(null, missing)
    }

    @Test
    fun intResourceLookupUsesIntOrStringOverrides() {
        val byInt = object : Resources {
            override fun getStringOrNull(id: Int): String? = if (id == 42) "value %d" else null
        }
        assertEquals("value 7", byInt.getString(42, 7))
        assertEquals("43", byInt.getString(43))
        assertEquals("value %d", byInt.getStringOrNull(42))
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
