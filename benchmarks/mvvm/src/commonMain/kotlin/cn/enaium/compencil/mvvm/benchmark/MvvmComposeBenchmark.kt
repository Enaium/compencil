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

package cn.enaium.compencil.mvvm.benchmark

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.initializer
import cn.enaium.compencil.lifecycle.viewmodel.viewModel
import cn.enaium.compencil.lifecycle.viewmodel.viewModelFactory
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.size

internal class MvvmComposeBenchmark {

    fun run(warmup: Int, samples: Int) {
        val factory = viewModelFactory { initializer { ComposeBenchViewModel() } }
        val lifecycleOwner = MutableLifecycleOwner(LifecycleState.RESUMED)
        UiComposition(externalLifecycleOwner = lifecycleOwner).use { ui ->
            var boundViewModel: ComposeBenchViewModel? = null
            ui.setContent {
                val viewModel = viewModel<ComposeBenchViewModel>(factory = factory)
                boundViewModel = viewModel
                val count = viewModel.count.intValue
                Box(
                    Modifier
                        .size((120 + (count and 31)).dp, (60 + (count and 15)).dp)
                        .background(Color(0xFFE8DEF8UL)),
                ) {}
            }

            val viewModel = checkNotNull(boundViewModel)
            val initial = ui.render(320, 240)
            check(initial.solidRects?.count == 1) {
                "Expected one viewport solid rect, got ${initial.solidRects?.count}"
            }

            var next = 0
            benchmarkEach("compose_viewmodel_recompose", warmup, samples) {
                var recomposed = false
                var rendered: DisplayList? = null
                val elapsed = measure {
                    next = (next + 1) and 63
                    viewModel.count.intValue = next
                    recomposed = ui.sendFrame(benchmarkNanoTime())
                    rendered = ui.render(320, 240)
                }
                check(recomposed) { "ViewModel state write did not trigger recomposition" }
                val displayList = checkNotNull(rendered)
                check(displayList.solidRects?.count == 1) {
                    "Expected one solid rect after recomposition, got ${displayList.solidRects?.count}"
                }
                benchmarkSink = displayList
                elapsed
            }
        }
    }
}
