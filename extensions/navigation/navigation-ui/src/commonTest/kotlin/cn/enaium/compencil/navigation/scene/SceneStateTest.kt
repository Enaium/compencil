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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals

class SceneStateTest {

    @Test
    fun rememberedSceneKeepsTheLatestBackCallback() {
        val calls = mutableListOf<String>()
        val entries = listOf(NavEntry("home", contentKey = "home") {})
        val strategy = CapturingSceneStrategy()
        lateinit var state: SceneState<String>

        val label = mutableStateOf("first")
        UiComposition().use { ui ->
            ui.setContent {
                val currentLabel = label.value
                state = rememberSceneState(entries, listOf(strategy)) { calls.add(currentLabel) }
            }
            ui.render(100, 100)
            (state.currentScene as CapturingScene).onBack()
            label.value = "second"
            ui.render(100, 100)
            (state.currentScene as CapturingScene).onBack()
        }

        assertEquals(listOf("first", "second"), calls)
    }

    private class CapturingSceneStrategy : SceneStrategy<String> {
        override fun SceneStrategyScope<String>.calculateScene(entries: List<NavEntry<String>>): Scene<String> =
            CapturingScene(entries, onBack)
    }

    private class CapturingScene(
        override val entries: List<NavEntry<String>>,
        val onBack: () -> Unit,
    ) : Scene<String> {
        override val key: Any = "captured"
        override val previousEntries: List<NavEntry<String>> = emptyList()
        override val content: @Composable () -> Unit = {}
    }
}
