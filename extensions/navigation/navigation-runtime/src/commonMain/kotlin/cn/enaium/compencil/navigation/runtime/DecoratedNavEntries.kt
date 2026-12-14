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
    return rememberDecoratedNavEntries(entries, entryDecorators)
}

/**
 * Decorates [entries] while keeping every entry's content under its own
 * content-key group.
 */
@Composable
fun <T : Any> rememberDecoratedNavEntries(
    entries: List<NavEntry<T>>,
    entryDecorators: List<NavEntryDecorator<T>> = emptyList(),
): List<NavEntry<T>> {
    val lifetime = remember { EntryLifetime() }
    val latestDecorators = rememberUpdatedState(entryDecorators)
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
                    lifetime.notifyPop(contentKey, latestDecorators())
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

    /** Runs decorator cleanup once for a key that has left the back stack. */
    fun notifyPop(key: Any, decorators: List<NavEntryDecorator<*>>) {
        if (key in active || !popped.add(key)) return
        decorators.asReversed().forEach { it.onPop(key) }
    }
}
