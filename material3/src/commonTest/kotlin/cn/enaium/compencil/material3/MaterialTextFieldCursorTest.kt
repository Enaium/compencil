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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextFieldState
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class MaterialTextFieldCursorTest {
    @Test
    fun valueBasedFieldKeepsCursorAtEndAcrossRecomposition() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val value = mutableStateOf("")
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(
                        value = value.value,
                        onValueChange = { value.value = it },
                        modifier = Modifier.size(200.dp, 60.dp),
                    )
                }
            }
            ui.render(300, 100)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("a")
            ui.render(300, 100)
            assertEquals("a", value.value)
            assertEquals(TextRange(1), ui.textInputState?.selection)
            ui.textInput("b")
            ui.render(300, 100)
            assertEquals("ab", value.value)
            assertEquals(TextRange(2), ui.textInputState?.selection)
            ui.editText(TextEditEvent.Compose("c"))
            ui.render(300, 100)
            ui.editText(TextEditEvent.Commit("c"))
            ui.render(300, 100)
            assertEquals("abc", value.value)
            assertEquals(TextRange(3), ui.textInputState?.selection)
        }
    }

    @Test
    fun stateBasedFieldKeepsCursorWhenEditingMidString() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = TextFieldState("a")
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(state = state, modifier = Modifier.size(200.dp, 60.dp))
                }
            }
            ui.render(300, 100)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.ArrowLeft, true))
            ui.render(300, 100)
            assertEquals(TextRange(0), state.selection)
            ui.textInput("b")
            ui.render(300, 100)
            assertEquals("ba", state.text)
            assertEquals(TextRange(1), state.selection)
            assertEquals(TextRange(1), ui.textInputState?.selection)
        }
    }

    @Test
    fun stateBasedFieldReceivesImeCompositionAndCommit() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = TextFieldState()
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(state = state, modifier = Modifier.size(200.dp, 60.dp))
                }
            }
            ui.render(300, 100)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Compose("c"))
            ui.render(300, 100)
            assertEquals("c", state.text)
            assertEquals(TextRange(1), state.selection)
            ui.editText(TextEditEvent.Commit("c"))
            ui.render(300, 100)
            assertEquals("c", state.text)
            assertEquals(TextRange(1), state.selection)
        }
    }

    @Test
    fun stateBasedFieldKeepsCursorAtEndAcrossRecomposition() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = TextFieldState()
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(state = state, modifier = Modifier.size(200.dp, 60.dp))
                }
            }
            ui.render(300, 100)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("a")
            ui.render(300, 100)
            assertEquals("a", state.text)
            assertEquals(TextRange(1), state.selection)
            assertEquals(TextRange(1), ui.textInputState?.selection)
            ui.textInput("b")
            ui.render(300, 100)
            assertEquals("ab", state.text)
            assertEquals(TextRange(2), state.selection)
            assertEquals(TextRange(2), ui.textInputState?.selection)
        }
    }

    @Test
    fun valueBasedFieldKeepsCursorWhenEditingMidString() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val value = mutableStateOf("a")
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(
                        value = value.value,
                        onValueChange = { value.value = it },
                        modifier = Modifier.size(200.dp, 60.dp),
                    )
                }
            }
            ui.render(300, 100)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.ArrowLeft, true))
            ui.textInput("b")
            ui.render(300, 100)
            assertEquals("ba", value.value)
            assertEquals(TextRange(1), ui.textInputState?.selection)
        }
    }
}
