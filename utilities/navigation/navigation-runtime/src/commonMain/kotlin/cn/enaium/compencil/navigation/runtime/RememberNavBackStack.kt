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

import cn.enaium.compencil.lifecycle.serialization.SavedStateConfiguration
import cn.enaium.compencil.navigation.runtime.serialization.NavBackStackSerializer
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable
import kotlinx.serialization.json.Json

/**
 * Remembers an observable [NavBackStack] for the current composition.
 *
 * This overload doesn't persist across process death; use the
 * [rememberNavBackStack] overload with a [SavedStateConfiguration] when
 * process restoration is required.
 */
@Composable
fun rememberNavBackStack(vararg elements: NavKey): NavBackStack<NavKey> {
    val keys = elements.toList()
    val reflectionSerializer = reflectionNavKeySerializer()
    if (reflectionSerializer == null) {
        return remember(keys) { NavBackStack(*elements) }
    }
    val stackSerializer = NavBackStackSerializer(reflectionSerializer)
    val saver = Saver<NavBackStack<NavKey>, String>(
        save = { value -> runCatching { Json.encodeToString(stackSerializer, value) }.getOrNull() },
        restore = { encoded ->
            runCatching { Json.decodeFromString(stackSerializer, encoded) }.getOrNull()
        },
    )
    return rememberSaveable(saver = saver) { NavBackStack(*elements) }
}

/**
 * Provides a [NavBackStack] that is saved and restored across configuration
 * changes and process death.
 *
 * [configuration] must contain a `SerializersModule` registering every
 * polymorphic [NavKey] subtype used by the back stack.
 */
@Composable
fun rememberNavBackStack(
    configuration: SavedStateConfiguration,
    vararg elements: NavKey,
): NavBackStack<NavKey> {
    require(configuration.serializersModule != SavedStateConfiguration.DEFAULT.serializersModule) {
        "You must pass a SavedStateConfiguration.serializersModule configured to handle " +
            "NavKey open polymorphism. Define it with: polymorphic(NavKey::class) { ... }"
    }
    val json = configuration.json
    val serializer = NavBackStackSerializer<NavKey>()
    val saver = Saver<NavBackStack<NavKey>, String>(
        save = { value -> json.encodeToString(serializer, value) },
        restore = { encoded ->
            runCatching { json.decodeFromString(serializer, encoded) }.getOrNull()
        },
    )
    return rememberSaveable(saver = saver) {
        NavBackStack(*elements)
    }
}
