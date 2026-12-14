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

package cn.enaium.compencil.navigation.benchmark

import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.runtime.rememberDecoratedNavEntries
import cn.enaium.compencil.navigation.scene.SceneState
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.scene.rememberSceneState
import cn.enaium.compencil.ui.UiComposition

/**
 * Mirrors the AndroidX `RememberSceneStateBenchmark`: first composition and
 * scene calculation after a back-stack push.
 */
internal class RememberSceneStateBenchmark {

    fun run(warmup: Int, samples: Int) {
        benchmarkEach(
            "RememberSceneState.first_compose",
            warmup,
            samples,
        ) { firstCompose() }
        benchmarkSession(
            name = "RememberSceneState.toggleState_recompose",
            warmup = warmup,
            samples = samples,
            setup = { Session() },
            step = { it.step() },
            teardown = { it.close() },
        )
    }

    private fun firstCompose(): Long {
        val backStack = NavBackStack<NavKey>(Home)
        val ui = UiComposition()
        var scene: SceneState<NavKey>? = null
        try {
            val start = System.nanoTime()
            ui.setContent {
                val entries = rememberDecoratedNavEntries(backStack = backStack) { key ->
                    NavEntry(key) {}
                }
                scene = rememberSceneState(
                    entries = entries,
                    sceneStrategies = listOf(SinglePaneSceneStrategy()),
                    onBack = {},
                )
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            check(scene?.currentScene?.entries?.size == 1) {
                "Expected one visible scene entry, got ${scene?.currentScene?.entries}"
            }
            return elapsed
        } finally {
            ui.close()
        }
    }

    private class Session {
        private val backStack = NavBackStack<NavKey>(Home)
        private val ui = UiComposition()
        private var scene: SceneState<NavKey>? = null
        private var nextId = 1

        init {
            ui.setContent {
                val entries = rememberDecoratedNavEntries(backStack = backStack) { key ->
                    NavEntry(key) {}
                }
                scene = rememberSceneState(
                    entries = entries,
                    sceneStrategies = listOf(SinglePaneSceneStrategy()),
                    onBack = {},
                )
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            check(scene?.currentScene?.entries?.size == 1) {
                "Initial scene entries were ${scene?.currentScene?.entries}"
            }
        }

        fun step(): Long {
            val key = Destination(nextId++)
            val start = System.nanoTime()
            backStack.add(key)
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            val current = checkNotNull(scene).currentScene
            check(current.entries.size == backStack.size) {
                "Expected ${backStack.size} scene entries, got ${current.entries}"
            }
            check(current.previousEntries.size == backStack.size - 1) {
                "Unexpected previous entries: ${current.previousEntries}"
            }
            return elapsed
        }

        fun close() = ui.close()
    }
}
