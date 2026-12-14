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
import cn.enaium.compencil.navigation.ui.NavDisplay
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize

/**
 * Mirrors the AndroidX `NavDisplayBenchmark`: first composition and a
 * recomposition after pushing a destination.
 */
internal class NavDisplayBenchmark {

    fun run(warmup: Int, samples: Int) {
        benchmarkEach("NavDisplay.first_compose", warmup, samples) { firstCompose() }
        benchmarkSession(
            name = "NavDisplay.toggleState_recompose",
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
        var rendered: NavKey? = null
        try {
            val start = System.nanoTime()
            ui.setContent {
                NavDisplay(
                    backStack = backStack,
                    entryProvider = { key ->
                        NavEntry(key) {
                            rendered = key
                            Box(Modifier.fillMaxSize()) {}
                        }
                    },
                )
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            check(rendered == Home) { "Expected $Home, rendered $rendered" }
            return elapsed
        } finally {
            ui.close()
        }
    }

    private class Session {
        private val backStack = NavBackStack<NavKey>(Home)
        private val ui = UiComposition()
        private var rendered: NavKey? = null
        private var nextId = 1

        init {
            ui.setContent {
                NavDisplay(
                    backStack = backStack,
                    entryProvider = { key ->
                        NavEntry(key) {
                            rendered = key
                            Box(Modifier.fillMaxSize()) {}
                        }
                    },
                )
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            check(rendered == Home) { "Initial render was $rendered" }
        }

        fun step(): Long {
            val key = Destination(nextId++)
            val start = System.nanoTime()
            backStack.add(key)
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            check(rendered == key) { "Expected $key, rendered $rendered" }
            return elapsed
        }

        fun close() = ui.close()
    }
}
