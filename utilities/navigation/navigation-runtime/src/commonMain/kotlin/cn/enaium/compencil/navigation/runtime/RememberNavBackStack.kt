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
import cn.enaium.compencil.runtime.remember

/**
 * Remembers an observable [NavBackStack] for the current composition.
 *
 * The stack survives recomposition. Persisting arbitrary user keys across
 * process death requires an application-level serializer; this overload
 * intentionally does not guess one.
 */
@Composable
fun rememberNavBackStack(vararg elements: NavKey): NavBackStack<NavKey> {
    val keys = elements.toList()
    return remember(keys) { NavBackStack(*elements) }
}
