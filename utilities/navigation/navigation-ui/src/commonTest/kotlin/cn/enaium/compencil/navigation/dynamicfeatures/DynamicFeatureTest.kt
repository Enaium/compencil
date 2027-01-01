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

package cn.enaium.compencil.navigation.dynamicfeatures

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DynamicFeatureTest {

    @Test
    fun moduleDestinationShowsLoadingUntilInstalledThenShowsContent() {
        val log = ArrayList<String>()
        val module = DynamicFeatureModule(
            initialKey = "detail",
            moduleName = "detail-module",
            entryProvider = DynamicFeatureModuleEntryProvider { entry("detail") { log += "content" } },
            loadingContent = { state -> log += "loading:${state::class.simpleName}" },
        )
        var state: DynamicFeatureInstallState = DynamicFeatureInstallState.Installing(0.5f)
        val resolver = DynamicFeatureEntryResolver(listOf(module), stateFor = { state })
        UiComposition().use { ui ->
            val loadingEntry = resolver.resolve("detail")
            ui.setContent { loadingEntry.Content() }
            ui.render(100, 100)
            assertTrue(log.isNotEmpty() && log.all { it == "loading:Installing" }, "log=$log")

            log.clear()
            state = DynamicFeatureInstallState.Installed
            val installedEntry = resolver.resolve("detail")
            ui.setContent { installedEntry.Content() }
            ui.render(100, 100)
            assertTrue(log.isNotEmpty() && log.all { it == "content" }, "log=$log")
        }
    }

    @Test
    fun fallbackHandlesKeysOutsideAllModules() {
        val module = DynamicFeatureModule(
            initialKey = "detail",
            moduleName = "detail-module",
            entryProvider = DynamicFeatureModuleEntryProvider { entry("detail") { Text("detail") } },
        )
        var fallbackRendered: String? = null
        val resolver = DynamicFeatureEntryResolver(
            modules = listOf(module),
            stateFor = { DynamicFeatureInstallState.Installed },
            fallback = { key -> NavEntry(key) { fallbackRendered = key as String } },
        )
        UiComposition().use { ui ->
            val entry = resolver.resolve("home")
            ui.setContent { entry.Content() }
            ui.render(100, 100)
        }
        assertEquals("home", fallbackRendered)
        assertFailsWith<IllegalStateException> {
            DynamicFeatureEntryResolver(
                modules = listOf(module),
                stateFor = { DynamicFeatureInstallState.Installed },
            ).resolve("missing")
        }
    }

    @Test
    fun installedStateUsesTheBaseEntryWithoutLoadingWrapper() {
        var contentCalls = 0
        var loadingCalls = 0
        val module = DynamicFeatureModule(
            initialKey = "detail",
            moduleName = "detail-module",
            entryProvider = DynamicFeatureModuleEntryProvider { entry("detail") { contentCalls++ } },
            loadingContent = { loadingCalls++ },
        )
        val resolver = DynamicFeatureEntryResolver(
            modules = listOf(module),
            stateFor = { DynamicFeatureInstallState.Installed },
        )
        val entry = resolver.resolve("detail")
        UiComposition().use { ui ->
            ui.setContent { entry.Content() }
            ui.render(100, 100)
        }
        assertTrue(contentCalls > 0)
        assertEquals(0, loadingCalls)
    }
}
