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
