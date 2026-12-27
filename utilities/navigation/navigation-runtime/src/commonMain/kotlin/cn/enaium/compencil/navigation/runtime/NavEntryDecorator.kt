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
import cn.enaium.compencil.runtime.Immutable

/**
 * Wraps the content of a [NavEntry] with cross-cutting behavior such as saved
 * state or composition locals.
 *
 * [onPop] runs when the last rendered entry with a content key leaves the
 * composition after being removed from the back stack.
 */
@Immutable
open class NavEntryDecorator<T : Any>(
    internal val onPop: (key: Any) -> Unit = {},
    internal val decorate: @Composable (entry: NavEntry<T>) -> Unit,
)
