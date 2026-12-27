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

/**
 * Multiplatform benchmark suite for the MVVM surface.
 *
 * Measures cached ViewModel lookups, ViewModel creation/clear, SavedStateHandle
 * reads/writes/flows/save-restore, Lifecycle observer transitions, and
 * ViewModel-backed Compose recomposition.
 */
fun main(args: Array<String>) {
    require(args.size <= 2) { "Expected optional warmup and sample counts" }
    val warmup = args.getOrNull(0)?.toIntOrNull() ?: DEFAULT_WARMUP
    val samples = args.getOrNull(1)?.toIntOrNull() ?: DEFAULT_SAMPLES
    require(warmup >= 0) { "warmup must be >= 0" }
    require(samples > 0) { "samples must be > 0" }

    println("MVVM benchmark warmup=$warmup samples=$samples")
    MvvmMicroBenchmarks().run(warmup, samples)
    MvvmComposeBenchmark().run(warmup, samples)
}
