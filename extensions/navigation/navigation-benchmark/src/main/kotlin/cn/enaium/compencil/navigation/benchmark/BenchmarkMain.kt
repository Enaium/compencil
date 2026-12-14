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
