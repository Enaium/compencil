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
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavMetadataKey
import cn.enaium.compencil.navigation.runtime.get
import cn.enaium.compencil.navigation.runtime.metadata
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.padding

private val CenteredDialogPositionProvider = PopupPositionProvider { _, window, _, popup ->
    IntOffset(
        (window.width - popup.width) / 2,
        (window.height - popup.height) / 2,
    )
}

/** Visual and input properties of a dialog scene. */
data class DialogProperties(
    val dismissOnBackPress: Boolean = true,
    val scrimAlpha: Float = 0.32f,
    val containerColor: Color = Color.White,
)

/** A dialog rendered above the entries underneath it. */
class DialogScene<T : Any>(
    override val key: Any,
    val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    val dialogProperties: DialogProperties = DialogProperties(),
    onBack: () -> Unit,
) : OverlayScene<T> {

    override val entries: List<NavEntry<T>> = listOf(entry)

    override val content: @Composable () -> Unit = {
        Popup(
            popupPositionProvider = CenteredDialogPositionProvider,
            onDismissRequest = { if (dialogProperties.dismissOnBackPress) onBack() },
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = dialogProperties.dismissOnBackPress,
                dismissOnClickOutside = true,
                scrimAlpha = dialogProperties.scrimAlpha.coerceIn(0f, 1f),
                scrimColor = Color.Black,
            ),
        ) {
            Box(
                modifier = Modifier
                    .background(dialogProperties.containerColor)
                    .padding(24.dp),
            ) {
                entry.Content()
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as DialogScene<*>
        return key == other.key &&
            entry == other.entry &&
            previousEntries == other.previousEntries &&
            overlaidEntries == other.overlaidEntries &&
            dialogProperties == other.dialogProperties
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entry.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + overlaidEntries.hashCode()
        result = 31 * result + dialogProperties.hashCode()
        return result
    }

    override fun toString(): String =
        "DialogScene(key=$key, entry=$entry, previousEntries=$previousEntries, " +
            "overlaidEntries=$overlaidEntries, dialogProperties=$dialogProperties)"
}

/** Displays entries marked with [DialogSceneStrategy.DialogKey] in a dialog overlay. */
class DialogSceneStrategy<T : Any> : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val last = entries.lastOrNull() ?: return null
        val properties: DialogProperties =
            last.metadata.get<DialogProperties>(DialogKey) ?: return null
        return DialogScene(
            key = last.contentKey,
            entry = last,
            previousEntries = entries.dropLast(1),
            overlaidEntries = entries.dropLast(1),
            dialogProperties = properties,
            onBack = onBack,
        )
    }

    companion object {

        /** Metadata key that marks an entry as a dialog. */
        object DialogKey : NavMetadataKey<DialogProperties>

        /** Builds the metadata for a dialog entry. */
        fun dialog(dialogProperties: DialogProperties = DialogProperties()): Map<String, Any> =
            metadata { put(DialogKey, dialogProperties) }
    }
}
