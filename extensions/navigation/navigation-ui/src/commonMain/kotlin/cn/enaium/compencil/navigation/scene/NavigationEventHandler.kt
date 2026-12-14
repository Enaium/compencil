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
