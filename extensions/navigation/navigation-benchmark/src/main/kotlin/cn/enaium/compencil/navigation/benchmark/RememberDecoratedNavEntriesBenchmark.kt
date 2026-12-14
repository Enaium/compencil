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
import cn.enaium.compencil.ui.UiComposition

/**
 * Mirrors the AndroidX `RememberDecoratedNavEntriesBenchmark`: first
 * composition and back-stack-driven recomposition of entry decoration.
 */
internal class RememberDecoratedNavEntriesBenchmark {

    fun run(warmup: Int, samples: Int) {
        benchmarkEach(
            "RememberDecoratedNavEntries.first_compose",
            warmup,
            samples,
        ) { firstCompose() }
        benchmarkSession(
            name = "RememberDecoratedNavEntries.toggleState_recompose",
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
        var entryCount = -1
        try {
            val start = System.nanoTime()
            ui.setContent {
                entryCount = rememberDecoratedNavEntries(backStack = backStack) { key ->
                    NavEntry(key) {}
                }.size
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            check(entryCount == 1) { "Expected one entry, got $entryCount" }
            return elapsed
        } finally {
            ui.close()
        }
    }

    private class Session {
        private val backStack = NavBackStack<NavKey>(Home)
        private val ui = UiComposition()
        private var entryCount = -1
        private var nextId = 1

        init {
            ui.setContent {
                entryCount = rememberDecoratedNavEntries(backStack = backStack) { key ->
                    NavEntry(key) {}
                }.size
            }
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            check(entryCount == 1) { "Initial entry count was $entryCount" }
        }

        fun step(): Long {
            val key = Destination(nextId++)
            val start = System.nanoTime()
            backStack.add(key)
            ui.render(BENCHMARK_WIDTH, BENCHMARK_HEIGHT)
            val elapsed = System.nanoTime() - start
            check(entryCount == backStack.size) {
                "Expected ${backStack.size} entries, got $entryCount"
            }
            return elapsed
        }

        fun close() = ui.close()
    }
}
