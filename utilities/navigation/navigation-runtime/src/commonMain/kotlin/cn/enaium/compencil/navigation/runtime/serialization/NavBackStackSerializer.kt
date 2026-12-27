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

package cn.enaium.compencil.navigation.runtime.serialization

import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.runtime.toMutableStateList
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.serializer

/**
 * A [KSerializer] for [NavBackStack].
 *
 * Serialization of individual elements is delegated to [elementSerializer].
 */
class NavBackStackSerializer<T : NavKey>(
    private val elementSerializer: KSerializer<T>,
) : KSerializer<NavBackStack<T>> {

    private val delegate = ListSerializer(elementSerializer)

    @OptIn(ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor =
        SerialDescriptor("cn.enaium.compencil.navigation.runtime.NavBackStack", delegate.descriptor)

    override fun serialize(encoder: Encoder, value: NavBackStack<T>) {
        encoder.encodeSerializableValue(delegate, value.toList())
    }

    override fun deserialize(decoder: Decoder): NavBackStack<T> {
        val elements = decoder.decodeSerializableValue(delegate)
        return NavBackStack(elements.toMutableStateList())
    }
}

/** Creates a serializer for a polymorphic [NavKey] back stack. */
inline fun <reified T : NavKey> NavBackStackSerializer(): NavBackStackSerializer<T> =
    NavBackStackSerializer(serializer<T>())
