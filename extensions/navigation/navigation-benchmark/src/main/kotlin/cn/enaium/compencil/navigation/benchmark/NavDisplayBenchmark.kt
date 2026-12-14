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
