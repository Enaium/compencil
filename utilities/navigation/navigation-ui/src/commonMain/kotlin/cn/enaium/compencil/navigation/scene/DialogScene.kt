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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.rememberLifecycleOwner
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavMetadataKey
import cn.enaium.compencil.navigation.runtime.get
import cn.enaium.compencil.navigation.runtime.metadata
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Dialog
import cn.enaium.compencil.ui.DialogProperties
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.padding

/** An [OverlayScene] that renders an [entry] within a [Dialog]. */
internal class DialogScene<T : Any>(
    override val key: Any,
    private val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val dialogProperties: DialogProperties,
    private val onBack: () -> Unit,
) : OverlayScene<T> {

    override val entries: List<NavEntry<T>> = listOf(entry)

    override val content: @Composable () -> Unit = {
        val lifecycleOwner = rememberLifecycleOwner()
        Dialog(onDismissRequest = onBack, properties = dialogProperties) {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                Box(
                    modifier = Modifier
                        .background(Color.White)
                        .padding(24.dp),
                ) {
                    entry.Content()
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as DialogScene<*>
        return key == other.key &&
            previousEntries == other.previousEntries &&
            overlaidEntries == other.overlaidEntries &&
            entry == other.entry &&
            dialogProperties == other.dialogProperties
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + overlaidEntries.hashCode()
        result = 31 * result + entry.hashCode()
        result = 31 * result + dialogProperties.hashCode()
        return result
    }

    override fun toString(): String =
        "DialogScene(key=$key, entry=$entry, previousEntries=$previousEntries, " +
            "overlaidEntries=$overlaidEntries, dialogProperties=$dialogProperties)"
}

/**
 * Displays entries with [DialogSceneStrategy.DialogKey] metadata inside a
 * [Dialog] overlay.
 */
class DialogSceneStrategy<T : Any> : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val lastEntry = entries.lastOrNull() ?: return null
        val properties = lastEntry.metadata.get(DialogKey) ?: return null
        return DialogScene(
            key = lastEntry.contentKey,
            entry = lastEntry,
            previousEntries = entries.dropLast(1),
            overlaidEntries = entries.dropLast(1),
            dialogProperties = properties,
            onBack = onBack,
        )
    }

    override fun equals(other: Any?): Boolean = other is DialogSceneStrategy<*>

    override fun hashCode(): Int = DialogSceneStrategy::class.hashCode()

    companion object {

        /** Metadata key marking an entry as a dialog. */
        object DialogKey : NavMetadataKey<DialogProperties>

        /** Builds metadata marking an entry as a dialog. */
        fun dialog(dialogProperties: DialogProperties = DialogProperties()): Map<String, Any> =
            metadata { put(DialogKey, dialogProperties) }
    }
}
