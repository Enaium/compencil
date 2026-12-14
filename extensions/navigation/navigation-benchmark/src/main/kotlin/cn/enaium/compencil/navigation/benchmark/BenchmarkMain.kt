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

/**
 * JVM benchmark suite for the Navigation extension.
 *
 * The scenarios follow AndroidX Navigation's `NavDisplayBenchmark`,
 * `RememberSceneStateBenchmark`, and
 * `RememberDecoratedNavEntriesBenchmark`: first composition plus a back-stack
 * push. Timings include recomposition, layout, and display-list construction.
 */
fun main(args: Array<String>) {
    require(args.size <= 2) { "Expected optional warmup and sample counts" }
    val warmup = args.getOrNull(0)?.toIntOrNull() ?: 20
    val samples = args.getOrNull(1)?.toIntOrNull() ?: 100
    require(warmup >= 0) { "warmup must be >= 0" }
    require(samples > 0) { "samples must be > 0" }

    println("Navigation benchmark warmup=$warmup samples=$samples")
    NavDisplayBenchmark().run(warmup, samples)
    RememberSceneStateBenchmark().run(warmup, samples)
    RememberDecoratedNavEntriesBenchmark().run(warmup, samples)
}
