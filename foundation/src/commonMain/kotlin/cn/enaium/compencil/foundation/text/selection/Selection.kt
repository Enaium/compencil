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

package cn.enaium.compencil.foundation.text.selection

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.LocalSelectionRegistrar
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SelectionRegistrar
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.LocalSelectionColors as UiLocalSelectionColors
import cn.enaium.compencil.ui.rememberSelectionRegistrar
import cn.enaium.compencil.ui.SelectionColors as UiSelectionColors
import cn.enaium.compencil.ui.SelectionContainer as UiSelectionContainer

/** Colors used for text selection highlights and handles. */
data class TextSelectionColors(
    val handleColor: Color,
    val backgroundColor: Color,
)

/** Selection colors provided to text containers and selection handles. */
val LocalTextSelectionColors = compositionLocalOf {
    TextSelectionColors(
        handleColor = Color(0xFF6750A4u),
        backgroundColor = Color(0x5533B5E5u),
    )
}

/** Programmatic state for a [SelectionContainer] subtree. */
class SelectionState {

    internal var registrar: SelectionRegistrar? = null
    internal var pendingRange: TextRange? = null

    private var revision by mutableStateOf(0)

    /** All selectable texts currently registered in the container. */
    val selectableTexts: List<AnnotatedString>
        get() {
            revision
            registrar?.selectionVersion
            return registrar?.selectableTexts.orEmpty()
        }

    /** Annotated texts for the active selection range. */
    val selectedTexts: List<AnnotatedString>
        get() {
            revision
            registrar?.selectionVersion
            return listOfNotNull(registrar?.getSelectedText())
        }

    /** Clears the active selection. */
    fun clear() {
        registrar?.clearSelection()
        revision++
    }

    /** Selects all text in the first selectable node. */
    fun selectAll() {
        registrar?.selectAll()
        revision++
    }

    /** Selects [range] in the first selectable node. */
    fun select(range: TextRange) {
        registrar?.select(range)
        revision++
    }

    /** Extends the current selection by one word. */
    fun extendSelectionByWord() {
        registrar?.extendSelectionByWord()
        revision++
    }

    /** Refreshes observable selection properties after an external selection change. */
    fun refresh() {
        revision++
    }

    companion object {
        val Saver: Saver<SelectionState, Any> = Saver(
            save = { state ->
                state.registrar?.selectedRange?.let { listOf(it.start, it.end) } ?: emptyList<Int>()
            },
            restore = { saved ->
                SelectionState().also { state ->
                    val values = saved as? List<*>
                    val start = (values?.getOrNull(0) as? Number)?.toInt()
                    val end = (values?.getOrNull(1) as? Number)?.toInt()
                    if (start != null && end != null) state.pendingRange = TextRange(start, end)
                }
            },
        )
    }
}

/** Remembers a saveable [SelectionState]. */
@Composable
fun rememberSelectionState(): SelectionState =
    rememberSaveable(saver = SelectionState.Saver) { SelectionState() }

/** Hosts selectable text and exposes programmatic selection through [state]. */
@Composable
fun SelectionContainer(
    state: SelectionState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val registrar = rememberSelectionRegistrar()
    state.registrar = registrar
    DisposableEffect(state, registrar) {
        onDispose {
            if (state.registrar === registrar) state.registrar = null
        }
    }
    SideEffect {
        state.pendingRange?.let { range ->
            state.pendingRange = null
            registrar.select(range)
        }
    }
    val colors = LocalTextSelectionColors.current
    CompositionLocalProvider(
        UiLocalSelectionColors provides UiSelectionColors(colors.handleColor, colors.backgroundColor),
    ) {
        UiSelectionContainer(modifier = modifier, registrar = registrar, content = content)
    }
}

/** Hosts selectable text content. */
@Composable
fun SelectionContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    UiSelectionContainer(modifier = modifier, content = content)
}

/** Prevents text inside [content] from participating in an enclosing selection. */
@Composable
fun DisableSelection(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSelectionRegistrar provides null) {
        content()
    }
}
