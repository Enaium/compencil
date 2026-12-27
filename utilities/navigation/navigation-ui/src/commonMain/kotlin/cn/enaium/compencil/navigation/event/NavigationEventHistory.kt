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

package cn.enaium.compencil.navigation.event

import cn.enaium.compencil.runtime.Immutable

/** Immutable snapshot of navigation history partitions and the active index. */
@Immutable
class NavigationEventHistory private constructor(
    private val currentInfo: NavigationEventInfo? = null,
    private val backInfo: List<NavigationEventInfo> = emptyList(),
    private val forwardInfo: List<NavigationEventInfo> = emptyList(),
    val currentIndex: Int,
) {

    internal constructor() : this(currentIndex = -1)

    internal constructor(
        currentInfo: NavigationEventInfo,
        backInfo: List<NavigationEventInfo> = emptyList(),
        forwardInfo: List<NavigationEventInfo> = emptyList(),
    ) : this(
        currentInfo = currentInfo,
        backInfo = backInfo,
        forwardInfo = forwardInfo,
        currentIndex = backInfo.size,
    )

    private val _mergedHistory: List<NavigationEventInfo> by lazy {
        buildList {
            addAll(backInfo)
            currentInfo?.let { add(it) }
            addAll(forwardInfo)
        }
    }

    val mergedHistory: List<NavigationEventInfo> get() = _mergedHistory

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NavigationEventHistory) return false
        return currentIndex == other.currentIndex && mergedHistory == other.mergedHistory
    }

    override fun hashCode(): Int = 31 * currentIndex + mergedHistory.hashCode()

    override fun toString(): String =
        "NavigationEventHistory(currentIndex=$currentIndex, mergedHistory=$mergedHistory)"
}
