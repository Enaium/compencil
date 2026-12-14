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

@DslMarker
annotation class MetadataDsl

/** Builds the metadata map attached to a [NavEntry]. */
inline fun metadata(builder: MetadataScope.() -> Unit): Map<String, Any> =
    MetadataScope().apply(builder).build()

@MetadataDsl
class MetadataScope {

    private val values = LinkedHashMap<String, Any>()

    fun <K : NavMetadataKey<T>, T : Any> put(key: K, value: T) {
        values[key.toString()] = value
    }

    @PublishedApi
    internal fun build(): Map<String, Any> = values.toMap()
}

@Suppress("UNCHECKED_CAST")
operator fun <T : Any> Map<String, Any>.get(key: NavMetadataKey<T>): T? =
    get(key.toString()) as? T

operator fun <T : Any> Map<String, Any>.contains(key: NavMetadataKey<T>): Boolean =
    containsKey(key.toString())
