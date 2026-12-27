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

package cn.enaium.compencil.navigation.event.compose

import cn.enaium.compencil.navigation.event.NavigationEventInfo
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.remember

/** Remembers a [NavigationEventState] and keeps its info partitions in sync. */
@Composable
fun <T : NavigationEventInfo> rememberNavigationEventState(
    currentInfo: T,
    backInfo: List<T> = emptyList(),
    forwardInfo: List<T> = emptyList(),
): NavigationEventState<T> {
    val state = remember { NavigationEventState(currentInfo, backInfo, forwardInfo) }
    SideEffect {
        state.currentInfo = currentInfo
        state.backInfo = backInfo
        state.forwardInfo = forwardInfo
    }
    return state
}
