/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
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
