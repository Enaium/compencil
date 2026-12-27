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

import cn.enaium.compencil.navigation.event.NavigationEvent
import cn.enaium.compencil.navigation.event.NavigationEventInfo
import cn.enaium.compencil.navigation.event.NavigationEventTransitionState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.BackEdge
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.BackResult
import cn.enaium.compencil.ui.LocalBackDispatcher
import cn.enaium.compencil.ui.PredictiveBackHandler

/** Registers a [NavigationEventState] handler for back/forward navigation events. */
@Composable
fun NavigationEventHandler(
    state: NavigationEventState<out NavigationEventInfo>,
    isForwardEnabled: Boolean = true,
    onForwardCancelled: () -> Unit = {},
    onForwardCompleted: () -> Unit = {},
    isBackEnabled: Boolean = true,
    onBackCancelled: () -> Unit = {},
    onBackCompleted: () -> Unit = {},
) {
    val dispatcher = LocalBackDispatcher.current
    val latestBackEnabled = rememberUpdatedState(isBackEnabled)
    val latestBackCancelled = rememberUpdatedState(onBackCancelled)
    val latestBackCompleted = rememberUpdatedState(onBackCompleted)

    @Suppress("UNCHECKED_CAST")
    val typedState = state as NavigationEventState<NavigationEventInfo>
    val entry = remember(typedState) {
        object : PredictiveBackHandler {
            override val enabled: Boolean get() = latestBackEnabled.value

            override fun onBack(event: BackEvent): BackResult {
                if (!enabled) return BackResult.NotConsumed
                typedState.transitionState = NavigationEventTransitionState.Idle
                latestBackCompleted.value()
                return BackResult.Consumed
            }

            override fun onBackStarted(event: BackEvent) {
                typedState.transitionState = NavigationEventTransitionState.InProgress(
                    latestEvent = event.toNavigationEvent(),
                    direction = NavigationEventTransitionState.TRANSITIONING_BACK,
                )
            }

            override fun onBackProgressed(event: BackEvent) {
                typedState.transitionState = NavigationEventTransitionState.InProgress(
                    latestEvent = event.toNavigationEvent(),
                    direction = NavigationEventTransitionState.TRANSITIONING_BACK,
                )
            }

            override fun onBackCancelled() {
                typedState.transitionState = NavigationEventTransitionState.Idle
                latestBackCancelled.value()
            }

            override fun onBackCommitted() {
                typedState.transitionState = NavigationEventTransitionState.Idle
                latestBackCompleted.value()
            }
        }
    }

    if (dispatcher == null) return
    DisposableEffect(dispatcher, typedState, entry) {
        require(typedState.sourceHandler == null) {
            "NavigationEventState is already registered with a NavigationEventHandler."
        }
        typedState.sourceHandler = entry
        val registration = dispatcher.register(entry)
        onDispose {
            registration.dispose()
            if (typedState.sourceHandler === entry) typedState.sourceHandler = null
        }
    }
}

private fun BackEvent.toNavigationEvent(): NavigationEvent = NavigationEvent(
    swipeEdge = when (edge) {
        BackEdge.Left -> NavigationEvent.EDGE_LEFT
        BackEdge.Right -> NavigationEvent.EDGE_RIGHT
        BackEdge.Unknown -> NavigationEvent.EDGE_NONE
    },
    progress = progress.coerceIn(0f, 1f),
    touchX = touchX,
    touchY = touchY,
)

/** Convenience handler for back navigation events. */
@Composable
fun NavigationBackHandler(
    state: NavigationEventState<out NavigationEventInfo>,
    isBackEnabled: Boolean = true,
    onBackCancelled: () -> Unit = {},
    onBackCompleted: () -> Unit,
) {
    NavigationEventHandler(
        state = state,
        isForwardEnabled = false,
        isBackEnabled = isBackEnabled,
        onBackCancelled = onBackCancelled,
        onBackCompleted = onBackCompleted,
    )
}

/** Convenience handler for forward navigation events. */
@Composable
fun NavigationForwardHandler(
    state: NavigationEventState<out NavigationEventInfo>,
    isForwardEnabled: Boolean = true,
    onForwardCancelled: () -> Unit = {},
    onForwardCompleted: () -> Unit,
) {
    NavigationEventHandler(
        state = state,
        isForwardEnabled = isForwardEnabled,
        onForwardCancelled = onForwardCancelled,
        onForwardCompleted = onForwardCompleted,
        isBackEnabled = false,
    )
}
