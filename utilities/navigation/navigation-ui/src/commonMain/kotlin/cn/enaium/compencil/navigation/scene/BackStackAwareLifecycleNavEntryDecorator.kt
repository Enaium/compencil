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

import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.rememberLifecycleOwner
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState

@Composable
internal fun <T : Any> rememberBackStackAwareLifecycleNavEntryDecorator(
    entries: List<NavEntry<T>>,
): NavEntryDecorator<T> {
    val updatedEntries = rememberUpdatedState(entries)
    return remember {
        NavEntryDecorator { entry ->
            val isInBackStack = updatedEntries.value.any { it.contentKey == entry.contentKey }
            val maxLifecycle = if (isInBackStack) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
            val owner = rememberLifecycleOwner(maxLifecycle = maxLifecycle)
            CompositionLocalProvider(LocalLifecycleOwner provides owner) { entry.Content() }
        }
    }
}
