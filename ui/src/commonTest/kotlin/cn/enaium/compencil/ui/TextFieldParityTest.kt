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
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TextFieldParityTest {

    private class TestClipboard : ClipboardManager {
        var stored: AnnotatedString? = null
        override fun getText(): AnnotatedString? = stored
        override fun setText(annotatedString: AnnotatedString) {
            stored = annotatedString
        }
    }

    private val groupedTransformation = VisualTransformation { input ->
        val raw = input.text
        val display = if (raw.length > 3) raw.substring(0, 3) + "-" + raw.substring(3) else raw
        TransformedText(
            AnnotatedString(display),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = if (offset <= 3) offset else offset + 1
                override fun transformedToOriginal(offset: Int): Int = if (offset <= 3) offset else offset - 1
            },
        )
    }

    @Test
    fun visualTransformationDisplaysMappedTextAndMapsEditsBack() {
        val value = mutableStateOf("1234")
        var layout: TextLayout? = null
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    modifier = Modifier.size(160.dp, 30.dp),
                    singleLine = true,
                    selection = TextRange(value.value.length),
                    visualTransformation = groupedTransformation,
                    onTextLayout = { layout = it },
                )
            }
            ui.render(160, 30)
            assertEquals("123-4", assertNotNull(layout).lines.first().text)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("5")
            assertEquals("12345", value.value)
            ui.render(160, 30)
            assertEquals("123-45", assertNotNull(layout).lines.first().text)
        }
    }

    @Test
    fun clipboardShortcutsCopyCutAndPasteThroughCompositionLocal() {
        val clipboard = TestClipboard()
        val value = mutableStateOf("hello")
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    BasicTextField(value.value, { value.value = it }, Modifier.size(160.dp, 30.dp))
                }
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            assertTrue(ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true)))
            assertTrue(ui.keyEvent(KeyEvent(Key.C, true, isCtrlPressed = true)))
            assertEquals("hello", clipboard.getText()?.text)
            clipboard.stored = AnnotatedString("world")
            assertTrue(ui.keyEvent(KeyEvent(Key.V, true, isCtrlPressed = true)))
            assertEquals("world", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true)))
            assertTrue(ui.keyEvent(KeyEvent(Key.X, true, isCtrlPressed = true)))
            assertEquals("", value.value)
            assertEquals("world", clipboard.getText()?.text)
        }
    }

    @Test
    fun readOnlyKeepsFocusButRejectsEditsAndComposition() {
        val value = mutableStateOf("locked")
        var commits = 0
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = value.value,
                    onValueChange = { commits++; value.value = it },
                    modifier = Modifier.size(140.dp, 30.dp),
                    readOnly = true,
                )
            }
            ui.render(140, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            assertNotNull(ui.textInputState)
            assertFalse(ui.textInput("x"))
            assertFalse(ui.editText(TextEditEvent.Compose("y")))
            ui.keyEvent(KeyEvent(Key.Backspace, true))
            ui.keyEvent(KeyEvent(Key.Delete, true))
            ui.keyEvent(KeyEvent(Key.Enter, true))
            assertEquals("locked", value.value)
            assertFalse(ui.editText(TextEditEvent.Compose("y")))
            assertEquals(0, commits)
            assertNotNull(ui.textInputState)
        }
    }

    @Test
    fun keyboardActionsRouteByImeActionAndTextFieldValueTracksSelection() {
        var done = 0
        val clipboard = TestClipboard()
        val field = mutableStateOf(TextFieldValue("abc", TextRange(1)))
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    BasicTextField(
                        value = field.value,
                        onValueChange = { field.value = it },
                        modifier = Modifier.size(160.dp, 30.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { done++ }),
                    )
                }
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("X")
            assertEquals("aXbc", field.value.text)
            assertEquals(TextRange(2), field.value.selection)
            ui.keyEvent(KeyEvent(Key.ArrowLeft, true))
            assertEquals(TextRange(1), field.value.selection)
            ui.keyEvent(KeyEvent(Key.Enter, true))
            assertEquals(1, done)
        }
    }
}
