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

/** Physical state of an in-progress navigation gesture. */
@Immutable
sealed class NavigationEventTransitionState {

    object Idle : NavigationEventTransitionState() {
        override fun toString(): String = "Idle()"
    }

    class InProgress(
        val latestEvent: NavigationEvent,
        @Direction val direction: Int,
    ) : NavigationEventTransitionState() {

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is InProgress) return false
            return direction == other.direction && latestEvent == other.latestEvent
        }

        override fun hashCode(): Int = 31 * direction + latestEvent.hashCode()

        override fun toString(): String =
            "InProgress(latestEvent=$latestEvent, direction=$direction)"
    }

    annotation class Direction

    companion object {
        internal const val TRANSITIONING_UNKNOWN: Int = 0
        const val TRANSITIONING_FORWARD: Int = 1
        const val TRANSITIONING_BACK: Int = -1
    }
}
