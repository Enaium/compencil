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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.navigation.event.compose.NavigationBackHandler
import cn.enaium.compencil.navigation.event.compose.NavigationEventState
import cn.enaium.compencil.runtime.Composable

/** Handles back navigation gestures for [sceneState] driven by [state]. */
@Composable
fun <T : Any> NavigationBackHandler(
    sceneState: SceneState<T>,
    state: NavigationEventState<SceneInfo<T>> = rememberNavigationEventState(sceneState),
    onBackCancelled: () -> Unit = {},
    onBackCompleted: () -> Unit,
) {
    NavigationBackHandler(
        state = state,
        isBackEnabled = sceneState.overlayScenes.isNotEmpty() ||
            sceneState.currentScene.previousEntries.isNotEmpty(),
        onBackCancelled = onBackCancelled,
        onBackCompleted = {
            val overlay = sceneState.overlayScenes.firstOrNull()
            if (overlay != null) {
                repeat(overlay.entries.size.coerceAtLeast(1)) {
                    onBackCompleted()
                }
            } else {
                repeat(sceneState.entries.size - sceneState.currentScene.previousEntries.size) {
                    onBackCompleted()
                }
            }
        },
    )
}

/** Compatibility overload using the scene state to remember its event state. */
@Composable
fun <T : Any> NavigationBackHandler(
    sceneState: SceneState<T>,
    onBackCompleted: () -> Unit,
) {
    NavigationBackHandler(
        sceneState = sceneState,
        state = rememberNavigationEventState(sceneState),
        onBackCompleted = onBackCompleted,
    )
}
