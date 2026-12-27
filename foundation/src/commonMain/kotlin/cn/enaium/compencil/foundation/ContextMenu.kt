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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.rememberPopupPositionProvider

/** One entry in a context menu built by [ContextMenuArea]. */
data class ContextMenuItem(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** Visibility and anchoring state for a context menu. */
class ContextMenuState {

    var isOpen: Boolean by mutableStateOf(false)
        private set

    internal var anchor: Rect by mutableStateOf(Rect.Empty)

    fun open() {
        isOpen = true
    }

    fun close() {
        isOpen = false
    }
}

/** Remembers a [ContextMenuState]. */
@Composable
fun rememberContextMenuState(): ContextMenuState = remember { ContextMenuState() }

/** Opens [contextMenu] when secondary-clicking [content]. */
@Composable
fun ContextMenuArea(
    contextMenu: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberContextMenuState()
    ContextMenuArea(state, contextMenu, content)
}

/** Opens a list-driven context menu when secondary-clicking [content]. */
@Composable
fun ContextMenuArea(
    items: () -> List<ContextMenuItem>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberContextMenuState()
    ContextMenuArea(
        state = state,
        contextMenu = {
            val entries = items()
            Column(Modifier.padding(4.dp)) {
                for (item in entries) {
                    Text(
                        text = item.label,
                        modifier = Modifier
                            .clickable(enabled = item.enabled) {
                                item.onClick()
                                state.close()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        },
        modifier = modifier,
        content = content,
    )
}

/** Opens [contextMenu] using [state]'s visibility and anchor. */
@Composable
fun ContextMenuArea(
    state: ContextMenuState,
    contextMenu: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    ContextMenuArea(state, contextMenu, Modifier, content)
}

@Composable
private fun ContextMenuArea(
    state: ContextMenuState,
    contextMenu: @Composable () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .onPlaced { state.anchor = it.boundsInRoot() }
            .pointerInput(state) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.button == PointerButton.Secondary) {
                            state.open()
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            },
    ) {
        content()
    }
    if (state.isOpen) {
        Popup(
            popupPositionProvider = rememberPopupPositionProvider(state.anchor, gap = 2.dp),
            onDismissRequest = { state.close() },
            properties = PopupProperties(focusable = true, dismissOnClickOutside = true),
        ) {
            contextMenu()
        }
    }
}
