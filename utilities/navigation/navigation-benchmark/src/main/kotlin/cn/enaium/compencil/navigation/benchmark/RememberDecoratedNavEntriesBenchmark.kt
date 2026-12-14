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
