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

import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.movableContentOf
import cn.enaium.compencil.runtime.remember

@Composable
internal fun <T : Any> rememberSceneSetupNavEntryDecorator(): SceneSetupNavEntryDecorator<T> =
    remember { SceneSetupNavEntryDecorator() }

internal class SceneSetupNavEntryDecorator<T : Any>(
    private val movableContentMap: MutableMap<Any, @Composable (@Composable () -> Unit) -> Unit> =
        HashMap(),
) : NavEntryDecorator<T>(
    onPop = { contentKey -> movableContentMap.remove(contentKey) },
    decorate = { entry ->
        val contentKey = entry.contentKey
        val entriesToExclude = LocalEntriesToExcludeFromCurrentScene.current
        if (contentKey !in entriesToExclude) {
            key(contentKey) {
                val fresh = movableContentOf<@Composable () -> Unit> { content -> content() }
                val stored = movableContentMap.getOrPut(contentKey) { fresh }
                val current: @Composable () -> Unit = { entry.Content() }
                stored(current)
            }
        }
    },
)

internal val LocalEntriesToExcludeFromCurrentScene: ProvidableCompositionLocal<Set<Any>> =
    compositionLocalOf { emptySet() }
