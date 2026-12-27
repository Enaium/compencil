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

import cn.enaium.compencil.navigation.runtime.NavKey
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.serialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.serializer

/** Reflection-based [NavKey] serializer for Android and JVM Android hosts. */
@OptIn(InternalSerializationApi::class)
open class NavKeySerializer<T : NavKey> : KSerializer<T> {

    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor(serialName = "cn.enaium.compencil.navigation.runtime.NavKey") {
            element(elementName = "type", descriptor = serialDescriptor<String>())
            element(
                elementName = "value",
                descriptor = buildClassSerialDescriptor(serialName = "Any"),
            )
        }

    @Suppress("UNCHECKED_CAST")
    override fun deserialize(decoder: Decoder): T =
        decoder.decodeStructure(descriptor) {
            val className = decodeStringElement(descriptor, decodeElementIndex(descriptor))
            val serializer = Class.forName(className).kotlin.serializer()
            decodeSerializableElement(descriptor, decodeElementIndex(descriptor), serializer) as T
        }

    @Suppress("UNCHECKED_CAST")
    override fun serialize(encoder: Encoder, value: T) {
        encoder.encodeStructure(descriptor) {
            val className = value::class.java.name
            encodeStringElement(descriptor, index = 0, className)
            val serializer = value::class.serializer() as KSerializer<T>
            encodeSerializableElement(descriptor, index = 1, serializer, value)
        }
    }
}
