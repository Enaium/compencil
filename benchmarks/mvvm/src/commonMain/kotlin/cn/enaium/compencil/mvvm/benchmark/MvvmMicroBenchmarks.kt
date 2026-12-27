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

import cn.enaium.compencil.lifecycle.LifecycleEventObserver
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelProvider
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwnerImpl
import cn.enaium.compencil.lifecycle.viewmodel.initializer
import cn.enaium.compencil.lifecycle.viewmodel.viewModelFactory
import cn.enaium.compencil.runtime.mutableIntStateOf

internal class BenchViewModel : ViewModel() {
    val count = mutableIntStateOf(0)
    var clearCount = 0

    override fun onCleared() {
        clearCount++
    }
}

internal class ComposeBenchViewModel : ViewModel() {
    val count = mutableIntStateOf(0)
}

internal class MvvmMicroBenchmarks {

    private val factory = viewModelFactory { initializer { BenchViewModel() } }

    fun run(warmup: Int, samples: Int) {
        viewModelCachedLookup(warmup, samples)
        viewModelCreateAndClear(warmup, samples)
        savedStateGetSet(warmup, samples)
        savedStateFlowWrite(warmup, samples)
        savedStateSaveRestore(warmup, samples)
        lifecycleObserverTransitions(warmup, samples)
    }

    private fun viewModelCachedLookup(warmup: Int, samples: Int) {
        val owner = ViewModelStoreOwnerImpl()
        val provider = ViewModelProvider.create(owner, factory)
        val expected = provider[BenchViewModel::class]
        try {
            benchmarkEach("viewmodel_cached_lookup", warmup, samples) {
                var resolved: BenchViewModel? = null
                val elapsed = measureOperations(1_024) {
                    resolved = provider[BenchViewModel::class]
                }
                check(resolved === expected)
                benchmarkSink = resolved
                elapsed
            }
        } finally {
            owner.clear()
        }
    }

    private fun viewModelCreateAndClear(warmup: Int, samples: Int) {
        val owner = ViewModelStoreOwnerImpl()
        val provider = ViewModelProvider.create(owner, factory)
        try {
            benchmarkEach("viewmodel_create_and_clear", warmup, samples) {
                var created: BenchViewModel? = null
                val elapsed = measureOperations(128) {
                    created = provider[BenchViewModel::class]
                    owner.clear()
                }
                val viewModel = checkNotNull(created)
                check(viewModel.clearCount == 1) { "ViewModel was not cleared once" }
                check(owner.viewModelStore.keys().isEmpty()) { "ViewModelStore was not emptied" }
                benchmarkSink = viewModel
                elapsed
            }
        } finally {
            owner.clear()
        }
    }

    private fun savedStateGetSet(warmup: Int, samples: Int) {
        val handle = SavedStateHandle()
        var value = 0
        val operations = 1_024
        benchmarkEach("saved_state_get_set", warmup, samples) {
            val startValue = value
            var observed = 0L
            val elapsed = measureOperations(operations) {
                value++
                handle["counter"] = value
                observed += handle.get<Int>("counter") ?: error("missing saved-state value")
            }
            val expected = operations.toLong() * (2L * startValue + operations + 1) / 2
            check(observed == expected) { "Expected saved-state sum $expected, got $observed" }
            benchmarkSink = observed
            elapsed
        }
    }

    private fun savedStateFlowWrite(warmup: Int, samples: Int) {
        val handle = SavedStateHandle()
        val flow = handle.getMutableStateFlow("counter", 0)
        var value = 0
        benchmarkEach("saved_state_flow_write", warmup, samples) {
            val elapsed = measureOperations(1_024) {
                flow.value = ++value
            }
            check(handle.get<Int>("counter") == value)
            benchmarkSink = flow
            elapsed
        }
    }

    private fun savedStateSaveRestore(warmup: Int, samples: Int) {
        val handle = SavedStateHandle()
        repeat(64) { index -> handle["key_$index"] = index }
        handle.getMutableStateFlow("counter", 0).value = 42
        handle.setSavedStateProvider("nested") { mapOf("value" to 42) }

        benchmarkEach("saved_state_save_restore_64_keys", warmup, samples) {
            var restored: SavedStateHandle? = null
            val elapsed = measureOperations(16) {
                val saved = handle.savedStateProvider().saveState()
                restored = SavedStateHandle.createHandle(saved)
            }
            val result = checkNotNull(restored)
            check(result.get<Int>("key_63") == 63)
            check(result.get<Int>("counter") == 42)
            check(result.get<Map<String, Any?>>("nested") == mapOf("value" to 42))
            benchmarkSink = result
            elapsed
        }
    }

    private fun lifecycleObserverTransitions(warmup: Int, samples: Int) {
        val owner = MutableLifecycleOwner(LifecycleState.INITIALIZED)
        val observerCount = 64
        var calls = 0
        repeat(observerCount) {
            owner.lifecycle.addObserver(
                LifecycleEventObserver { _, _ ->
                    calls++
                },
            )
        }
        owner.setCurrentState(LifecycleState.RESUMED)
        var expectedCalls = observerCount * 3
        check(calls == expectedCalls)
        var next = LifecycleState.RESUMED

        val operations = 64
        benchmarkEach("lifecycle_observer_transition_64", warmup, samples) {
            val elapsed = measureOperations(operations) {
                next = if (next == LifecycleState.STARTED) {
                    LifecycleState.RESUMED
                } else {
                    LifecycleState.STARTED
                }
                owner.setCurrentState(next)
            }
            expectedCalls += observerCount * operations
            check(calls == expectedCalls)
            check(owner.lifecycle.currentStateFlow.value == next)
            benchmarkSink = calls
            elapsed
        }
    }
}
