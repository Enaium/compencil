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

import cn.enaium.compencil.animation.SharedTransitionScope
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.navigation.ui.LocalNavAnimatedContentScope
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier

@Composable
internal fun <T : Any> rememberSharedEntryInSceneNavEntryDecorator(
    sharedTransitionScope: SharedTransitionScope,
): SharedEntryInSceneNavEntryDecorator<T> =
    remember(sharedTransitionScope) { SharedEntryInSceneNavEntryDecorator(sharedTransitionScope) }

internal class SharedEntryInSceneNavEntryDecorator<T : Any>(
    private val sharedTransitionScope: SharedTransitionScope,
) : NavEntryDecorator<T>(
    decorate = { entry ->
        val currentScene = LocalCurrentScene.current
        if (currentScene != null && currentScene !is OverlayScene<*>) {
            with(sharedTransitionScope) {
                Box(
                    modifier = Modifier.sharedElement(
                        sharedContentState = rememberSharedContentState(entry.contentKey),
                        animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                    ),
                ) {
                    entry.Content()
                }
            }
        } else {
            entry.Content()
        }
    },
)

internal val LocalCurrentScene: ProvidableCompositionLocal<Scene<*>?> =
    compositionLocalOf { null }
