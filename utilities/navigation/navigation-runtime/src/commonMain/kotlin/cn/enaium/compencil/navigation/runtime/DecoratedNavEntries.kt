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
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState

/**
 * Resolves back-stack keys to entries and decorates the visible ones.
 */
@Composable
fun <T : Any> rememberDecoratedNavEntries(
    backStack: List<T>,
    entryDecorators: List<NavEntryDecorator<T>> = emptyList(),
    entryProvider: (key: T) -> NavEntry<T>,
): List<NavEntry<T>> {
    val keys = backStack.toList()
    val entries = remember(keys) { keys.map(entryProvider) }
    return rememberDecoratedNavEntries(entries, entryDecorators) {
        backStack.map { entryProvider(it).contentKey }
    }
}

/**
 * Decorates [entries] while keeping every entry's content under its own
 * content-key group.
 */
@Composable
fun <T : Any> rememberDecoratedNavEntries(
    entries: List<NavEntry<T>>,
    entryDecorators: List<NavEntryDecorator<T>> = emptyList(),
): List<NavEntry<T>> = rememberDecoratedNavEntries(entries, entryDecorators) {
    entries.map { it.contentKey }
}

@Composable
internal fun <T : Any> rememberDecoratedNavEntries(
    entries: List<NavEntry<T>>,
    entryDecorators: List<NavEntryDecorator<T>>,
    latestContentKeys: () -> List<Any>,
): List<NavEntry<T>> {
    val lifetime = remember { EntryLifetime() }
    val latestDecorators = rememberUpdatedState(entryDecorators)
    val latestKeys = rememberUpdatedState(latestContentKeys)
    val removed = lifetime.activate(entries.map { it.contentKey })
    if (removed.isNotEmpty()) {
        SideEffect {
            for (key in removed) {
                if (key !in lifetime.active && key !in lifetime.composed) {
                    lifetime.notifyPop(key, latestDecorators.value)
                }
            }
        }
    }

    val decorated = ArrayList<NavEntry<T>>(entries.size)
    for (entry in entries) {
        decorated.add(
            decorateEntry(
                entry,
                entryDecorators,
                entry.contentKey,
                lifetime,
                latestDecorators::value,
                { latestKeys.value() },
            ),
        )
    }
    return decorated
}

private fun <T : Any> decorateEntry(
    entry: NavEntry<T>,
    decorators: List<NavEntryDecorator<T>>,
    contentKey: Any,
    lifetime: EntryLifetime,
    latestDecorators: () -> List<NavEntryDecorator<T>>,
    latestContentKeys: () -> List<Any>,
): NavEntry<T> {
    var decorated = entry
    for (index in decorators.indices.reversed()) {
        val child = decorated
        val decorator = decorators[index]
        decorated = NavEntry(navEntry = child) { decorator.decorate(child) }
    }
    val content = decorated
    return NavEntry(navEntry = entry) {
        key(contentKey) {
            DisposableEffect(contentKey) {
                lifetime.composed.add(contentKey)
                onDispose {
                    lifetime.composed.remove(contentKey)
                    lifetime.notifyPop(contentKey, latestDecorators(), latestContentKeys)
                }
            }
            content.Content()
        }
    }
}

/** Tracks entry content keys across composition and back-stack removal. */
private class EntryLifetime {

    val active = mutableSetOf<Any>()

    val composed = mutableSetOf<Any>()

    private val popped = mutableSetOf<Any>()

    /** Updates the active key set and returns keys that just left the back stack. */
    fun activate(keys: List<Any>): Set<Any> {
        val previous = active.toSet()
        active.clear()
        for (key in keys) {
            active.add(key)
            popped.remove(key)
        }
        return previous - active
    }

    /**
     * Runs decorator cleanup once for a key that has left the back stack.
     *
     * [latestContentKeys] is evaluated at disposal time so a pop and owner
     * removal in the same frame are observable even when no recomposition
     * updates [active] first.
     */
    fun notifyPop(
        key: Any,
        decorators: List<NavEntryDecorator<*>>,
        latestContentKeys: (() -> List<Any>)? = null,
    ) {
        if (latestContentKeys != null) {
            if (key in latestContentKeys()) return
        } else if (key in active) {
            return
        }
        if (!popped.add(key)) return
        decorators.asReversed().forEach { it.onPop(key) }
    }
}
