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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextFieldStateTest {

    @Test
    fun editAndUndoRestoreTextAndSelection() {
        val state = TextFieldState("hello")
        state.edit {
            insert(5, " world")
            selection = TextRange(0, 5)
        }
        assertEquals("hello world", state.text)
        assertEquals(TextRange(0, 5), state.selection)
        assertTrue(state.undoState.canUndo)
        state.undoState.undo()
        assertEquals("hello", state.text)
        assertEquals(TextRange(5), state.selection)
        state.undoState.redo()
        assertEquals("hello world", state.text)
    }

    @Test
    fun stateBasicTextFieldSyncsArrowSelectionAndMidStringEditing() {
        val state = TextFieldState("a")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    state = state,
                    modifier = Modifier.size(120.dp, 30.dp),
                )
            }
            ui.render(120, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.ArrowLeft, true))
            ui.render(120, 30)
            assertEquals(TextRange(0), state.selection)
            ui.textInput("b")
            ui.render(120, 30)
            assertEquals("ba", state.text)
            assertEquals(TextRange(1), state.selection)
        }
    }

    @Test
    fun stateBasicTextFieldKeepsCursorAtEndWhenTypingAtEnd() {
        val state = TextFieldState("abc")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    state = state,
                    modifier = Modifier.size(160.dp, 30.dp),
                )
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.render(160, 30)
            assertEquals(TextRange(3), state.selection)
            ui.textInput("d")
            ui.render(160, 30)
            assertEquals("abcd", state.text)
            assertEquals(TextRange(4), state.selection)
            ui.textInput("e")
            ui.render(160, 30)
            assertEquals("abcde", state.text)
            assertEquals(TextRange(5), state.selection)
        }
    }

    @Test
    fun keyboardActionHandlerRunsOnEnterForSingleLineFields() {
        val state = TextFieldState()
        var actions = 0
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    state = state,
                    modifier = Modifier.size(120.dp, 30.dp),
                    keyboardActionHandler = KeyboardActionHandler { actions++ },
                )
            }
            ui.render(120, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.Enter, true))
            assertEquals(1, actions)
        }
    }

    @Test
    fun outputTransformationMapsDisplayEditsBackToRawText() {
        val state = TextFieldState("123")
        val output = OutputTransformation {
            if (length > 0) {
                insert(0, "(")
                insert(length, ")")
            }
        }
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    state = state,
                    modifier = Modifier.size(160.dp, 30.dp),
                    outputTransformation = output,
                )
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("4")
            assertEquals("1234", state.text)
        }
    }

    @Test
    fun inputTransformationRunsBeforeStateCommit() {
        val state = TextFieldState()
        val transformation = InputTransformation.maxLengthTrim(3)
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    state = state,
                    modifier = Modifier.size(100.dp, 30.dp),
                    inputTransformation = transformation,
                )
            }
            ui.render(100, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("abcdef")
            assertEquals("abc", state.text)
        }
    }
}
