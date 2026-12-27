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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.Composable

/** A scene that displays exactly one entry at a time. */
class SinglePaneScene<T : Any>(
    override val key: Any,
    val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val entries: List<NavEntry<T>>,
) : Scene<T> {

    override val content: @Composable () -> Unit = {
        entry.Content()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SinglePaneScene<*>
        return key == other.key &&
            entry == other.entry &&
            previousEntries == other.previousEntries &&
            entries == other.entries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entry.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + entries.hashCode()
        return result
    }

    override fun toString(): String =
        "SinglePaneScene(key=$key, entry=$entry, previousEntries=$previousEntries, entries=$entries)"
}

/** Displays the last entry in the back stack. */
class SinglePaneSceneStrategy<T : Any> : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T> {
        require(entries.isNotEmpty()) { "A scene requires at least one entry." }
        return SinglePaneScene(
            key = entries.last().contentKey,
            entry = entries.last(),
            previousEntries = entries.dropLast(1),
            entries = listOf(entries.last()),
        )
    }

    override fun equals(other: Any?): Boolean = other is SinglePaneSceneStrategy<*>

    override fun hashCode(): Int = SinglePaneSceneStrategy::class.hashCode()
}
