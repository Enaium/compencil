/*
 * Copyright © 2025 The Android Open Source Project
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

    @Test
    fun overlaySceneProducedByDecoratorSkipsRemainingDecorators() {
        val entries = listOf(
            NavEntry("home", contentKey = "home") {},
            NavEntry("dialog", contentKey = "dialog") {},
        )
        var firstCalls = 0
        val secondCalls = mutableListOf<Int>()
        val listStrategy = object : SceneStrategy<String> {
            override fun SceneStrategyScope<String>.calculateScene(entries: List<NavEntry<String>>): Scene<String> =
                CapturingScene(entries, onBack)
        }
        val first = SceneDecoratorStrategy<String> { scene ->
            firstCalls++
            if (scene.entries.size == 2) {
                object : OverlayScene<String> {
                    override val key: Any = "overlay"
                    override val entries: List<NavEntry<String>> = scene.entries
                    override val previousEntries: List<NavEntry<String>> = emptyList()
                    override val overlaidEntries: List<NavEntry<String>> = scene.entries.drop(1)
                    override val content: @Composable () -> Unit = scene.content
                }
            } else {
                scene
            }
        }
        val second = SceneDecoratorStrategy<String> { scene ->
            secondCalls += scene.entries.size
            scene
        }
        var state: SceneState<String>? = null
        UiComposition().use { ui ->
            ui.setContent {
                state = rememberSceneState(
                    entries = entries,
                    sceneStrategies = listOf(listStrategy),
                    sceneDecoratorStrategies = listOf(first, second),
                ) {}
            }
            ui.render(100, 100)
        }

        assertEquals(2, firstCalls)
        assertEquals(listOf(1), secondCalls)
        assertEquals(1, state?.overlayScenes?.size)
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
