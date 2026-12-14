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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavMetadataKey
import cn.enaium.compencil.navigation.runtime.get
import cn.enaium.compencil.navigation.runtime.metadata
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.padding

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.withAlpha(dialogProperties.scrimAlpha.coerceIn(0f, 1f)))
                .modal {
                    if (dialogProperties.dismissOnBackPress) onBack()
                },
            contentAlignment = Alignment.Center,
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
