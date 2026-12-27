/*
 * Copyright © 2026 Coil Contributors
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

@file:Suppress("NOTHING_TO_INLINE")

package cn.enaium.compencil.coil.util

import kotlin.jvm.JvmInline

/** An efficient container for two integers. */
@JvmInline
value class IntPair private constructor(private val value: Long) {

    constructor(first: Int, second: Int) :
        this((first.toLong() shl 32) or (second.toLong() and 0xFFFFFFFFL))

    val first: Int get() = (value shr 32).toInt()

    val second: Int get() = (value and 0xFFFFFFFFL).toInt()
}

inline operator fun IntPair.component1(): Int = first

inline operator fun IntPair.component2(): Int = second

internal fun Int.isMinOrMax(): Boolean = this == Int.MIN_VALUE || this == Int.MAX_VALUE
