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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.BackHandler

/**
 * Connects the current [SceneState] to the window back dispatcher.
 *
 * Back is enabled while an overlay is visible or while the current scene has
 * entries underneath it. The callback performs one navigation pop.
 */
@Composable
fun <T : Any> NavigationBackHandler(
    sceneState: SceneState<T>,
    onBackCompleted: () -> Unit,
) {
    val enabled = sceneState.overlayScenes.isNotEmpty() ||
        sceneState.currentScene.previousEntries.isNotEmpty()
    BackHandler(enabled = enabled, onBack = onBackCompleted)
}
