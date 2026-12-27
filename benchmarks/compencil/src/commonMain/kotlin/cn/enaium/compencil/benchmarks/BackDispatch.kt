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

package cn.enaium.compencil.benchmarks

import cn.enaium.compencil.ui.BackDispatcher
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.BackHandlerEntry
import cn.enaium.compencil.ui.BackResult
import cn.enaium.compencil.ui.DisposableHandle
import cn.enaium.compencil.ui.UiComposition

private fun registerPassThrough(dispatcher: BackDispatcher, count: Int): List<DisposableHandle> {
    val registrations = ArrayList<DisposableHandle>(count)
    repeat(count) {
        registrations += dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult = BackResult.NotConsumed
        })
    }
    return registrations
}

private fun benchmark(label: String, iterations: Int, block: () -> Unit) {
    repeat(10_000) { block() }
    val start = benchmarkNanoTime()
    repeat(iterations) { block() }
    val elapsed = benchmarkNanoTime() - start
    println("$label: ${elapsed.toDouble() / iterations} ns/op ($iterations iterations)")
}

internal fun runBackDispatchBenchmark() {
    UiComposition().use { ui ->
        val dispatcher = ui.backDispatcher
        val registrations = registerPassThrough(dispatcher, 1000)
        val event = BackEvent()
        benchmark("1000 handlers, no consumer", 100_000) {
            check(dispatcher.dispatchBack(event) == BackResult.NotConsumed)
        }

        val consumer = dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult = BackResult.Consumed
        })
        benchmark("1000 handlers, top consumer", 1_000_000) {
            check(dispatcher.dispatchBack(event) == BackResult.Consumed)
        }

        consumer.dispose()
        registrations.forEach { it.dispose() }
    }
}
