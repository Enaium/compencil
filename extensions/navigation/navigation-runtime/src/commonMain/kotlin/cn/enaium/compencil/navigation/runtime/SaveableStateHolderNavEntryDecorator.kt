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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SaveableStateHolder
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveableStateHolder

/** Remembers the saved-state decorator used to wrap [NavEntry] content. */
@Composable
fun <T : Any> rememberSaveableStateHolderNavEntryDecorator(
    saveableStateHolder: SaveableStateHolder = rememberSaveableStateHolder(),
): SaveableStateHolderNavEntryDecorator<T> =
    remember(saveableStateHolder) { SaveableStateHolderNavEntryDecorator(saveableStateHolder) }

/**
 * Keeps `rememberSaveable` values scoped to each entry's content key and
 * discards them when the entry is popped.
 */
class SaveableStateHolderNavEntryDecorator<T : Any>(
    saveableStateHolder: SaveableStateHolder,
) : NavEntryDecorator<T>(
    onPop = { contentKey -> saveableStateHolder.removeState(contentKey) },
    decorate = { entry ->
        saveableStateHolder.SaveableStateProvider(entry.contentKey) {
            entry.Content()
        }
    },
)
