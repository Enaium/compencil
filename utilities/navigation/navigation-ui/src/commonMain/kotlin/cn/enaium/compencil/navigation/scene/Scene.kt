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

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Immutable

/**
 * A set of entries that a [cn.enaium.compencil.navigation.ui.NavDisplay] renders
 * as one visual unit.
 */
@Immutable
interface Scene<T : Any> {

    /** Stable identity used to preserve scene-specific composition state. */
    val key: Any

    val entries: List<NavEntry<T>>

    val previousEntries: List<NavEntry<T>>

    val content: @Composable () -> Unit

    val metadata: Map<String, Any>
        get() = entries.lastOrNull()?.metadata ?: emptyMap()
}
