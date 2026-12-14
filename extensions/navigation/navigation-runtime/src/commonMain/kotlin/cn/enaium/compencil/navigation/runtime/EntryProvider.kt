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
import kotlin.reflect.KClass

@DslMarker
annotation class EntryDsl

/** Builds a key-to-[NavEntry] resolver with a typed fallback for unknown keys. */
inline fun <T : Any> entryProvider(
    noinline fallback: (unknownScreen: T) -> NavEntry<T> = {
        throw IllegalStateException("Unknown screen $it")
    },
    builder: EntryProviderScope<T>.() -> Unit,
): (T) -> NavEntry<T> = EntryProviderScope(fallback).apply(builder).build()

@EntryDsl
class EntryProviderScope<T : Any>(
    private val fallback: (unknownScreen: T) -> NavEntry<T>,
) {

    private val providers = LinkedHashMap<Any, EntryProvider<T>>()
    private val classProviders = LinkedHashMap<KClass<out T>, EntryClassProvider<T>>()

    fun <K : T> addEntryProvider(
        key: K,
        contentKey: Any = defaultContentKey(key),
        metadata: Map<String, Any> = emptyMap(),
        content: @Composable (K) -> Unit,
    ) {
        addEntryProvider(key, contentKey, { metadata }, content)
    }

    fun <K : T> addEntryProvider(
        key: K,
        contentKey: Any = defaultContentKey(key),
        metadata: (K) -> Map<String, Any>,
        content: @Composable (K) -> Unit,
    ) {
        require(key !in providers) { "An entry with the key $key has already been added." }
        @Suppress("UNCHECKED_CAST")
        val provider = EntryProvider(contentKey, metadata, content) as EntryProvider<T>
        providers[key] = provider
    }

    fun <K : T> entry(
        key: K,
        contentKey: Any = defaultContentKey(key),
        metadata: Map<String, Any> = emptyMap(),
        content: @Composable (K) -> Unit,
    ) = addEntryProvider(key, contentKey, { metadata }, content)

    fun <K : T> entry(
        key: K,
        contentKey: Any = defaultContentKey(key),
        metadata: (K) -> Map<String, Any>,
        content: @Composable (K) -> Unit,
    ) = addEntryProvider(key, contentKey, metadata, content)

    fun <K : T> addEntryProvider(
        clazz: KClass<out K>,
        clazzContentKey: (key: K) -> Any = { defaultContentKey(it) },
        metadata: Map<String, Any> = emptyMap(),
        content: @Composable (K) -> Unit,
    ) {
        addEntryProvider(clazz, clazzContentKey, { metadata }, content)
    }

    fun <K : T> addEntryProvider(
        clazz: KClass<out K>,
        clazzContentKey: (key: K) -> Any = { defaultContentKey(it) },
        metadata: (K) -> Map<String, Any>,
        content: @Composable (K) -> Unit,
    ) {
        require(clazz !in classProviders) {
            "An entry with the class ${clazz.simpleName} has already been added."
        }
        @Suppress("UNCHECKED_CAST")
        val provider = EntryClassProvider(
            clazz as KClass<K>,
            clazzContentKey,
            metadata,
            content,
        ) as EntryClassProvider<T>
        classProviders[clazz] = provider
    }

    inline fun <reified K : T> entry(
        noinline clazzContentKey: (key: K) -> Any = { defaultContentKey(it) },
        metadata: Map<String, Any> = emptyMap(),
        noinline content: @Composable (K) -> Unit,
    ) = addEntryProvider(K::class, clazzContentKey, { metadata }, content)

    inline fun <reified K : T> entry(
        noinline clazzContentKey: (key: K) -> Any = { defaultContentKey(it) },
        noinline metadata: (K) -> Map<String, Any>,
        noinline content: @Composable (K) -> Unit,
    ) = addEntryProvider(K::class, clazzContentKey, metadata, content)

    @PublishedApi
    internal fun build(): (T) -> NavEntry<T> {
        val metadataCache = HashMap<T, Map<String, Any>>()
        return { key ->
            val provider = providers[key]
            val classProvider = classProviders[key::class]
            val resolvedMetadata = metadataCache.getOrPut(key) {
                classProvider?.metadata?.invoke(key)
                    ?: provider?.metadata?.invoke(key)
                    ?: emptyMap()
            }
            provider?.let {
                NavEntry(key, it.contentKey, resolvedMetadata, it.content)
            } ?: classProvider?.let {
                NavEntry(key, it.contentKey(key), resolvedMetadata, it.content)
            } ?: fallback(key)
        }
    }
}

private class EntryProvider<K : Any>(
    val contentKey: Any,
    val metadata: (K) -> Map<String, Any>,
    val content: @Composable (K) -> Unit,
)

private class EntryClassProvider<K : Any>(
    val clazz: KClass<K>,
    val contentKey: (K) -> Any,
    val metadata: (K) -> Map<String, Any>,
    val content: @Composable (K) -> Unit,
)
