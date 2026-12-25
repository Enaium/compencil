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
import kotlin.test.assertNull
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
        var layout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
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
    fun equalLengthMaskWithIdentityMappingPreservesOriginalTextAcrossImeEdits() {
        val masked = VisualTransformation { input ->
            TransformedText(
                AnnotatedString(input.text.map { if (it == '\n' || it == '\r') it else '•' }.joinToString("")),
                OffsetMapping.Identity,
            )
        }
        assertEquals(
            "12345",
            mapDisplayEditToOriginal("1234", "••••", "••••5", OffsetMapping.Identity),
        )
        assertEquals(
            "12534",
            mapDisplayEditToOriginal("1234", "••••", "••5••", OffsetMapping.Identity),
        )

        val value = mutableStateOf("1234")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    modifier = Modifier.size(160.dp, 30.dp),
                    singleLine = true,
                    selection = TextRange(value.value.length),
                    visualTransformation = masked,
                )
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.textInput("5")
            assertEquals("12345", value.value)
            ui.render(160, 30)
            ui.textInput("6")
            assertEquals("123456", value.value)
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
    fun metaShortcutsSupportClipboardUndoRedo() {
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
            assertTrue(ui.keyEvent(KeyEvent(Key.A, true, isMetaPressed = true)))
            assertTrue(ui.keyEvent(KeyEvent(Key.C, true, isMetaPressed = true)))
            assertEquals("hello", clipboard.getText()?.text)
            clipboard.stored = AnnotatedString("world")
            assertTrue(ui.keyEvent(KeyEvent(Key.V, true, isMetaPressed = true)))
            assertEquals("world", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.A, true, isMetaPressed = true)))
            assertTrue(ui.keyEvent(KeyEvent(Key.X, true, isMetaPressed = true)))
            assertEquals("", value.value)
            assertEquals("world", clipboard.getText()?.text)
            assertTrue(ui.keyEvent(KeyEvent(Key.Z, true, isMetaPressed = true)))
            assertEquals("world", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.Z, true, isMetaPressed = true)))
            assertEquals("hello", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.Z, true, isMetaPressed = true, isShiftPressed = true)))
            assertEquals("world", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.Z, true, isMetaPressed = true)))
            assertEquals("hello", value.value)
            assertTrue(ui.keyEvent(KeyEvent(Key.Y, true, isMetaPressed = true)))
            assertEquals("world", value.value)
        }
    }

    @Test
    fun wordNavigationAndWordDeletionShortcutsWork() {
        val value = mutableStateOf("hello world")
        UiComposition().use { ui ->
            ui.setContent { BasicTextField(value.value, { value.value = it }, Modifier.size(200.dp, 30.dp)) }
            ui.render(200, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            assertTrue(ui.keyEvent(KeyEvent(Key.A, true, isMetaPressed = true)))
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowRight, true)))
            assertEquals(TextRange(11), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowLeft, true, isAltPressed = true)))
            assertEquals(TextRange(6), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowLeft, true, isAltPressed = true, isShiftPressed = true)))
            assertEquals(TextRange(6, 0), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowRight, true)))
            assertEquals(TextRange(6), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.Backspace, true, isAltPressed = true)))
            assertEquals("world", value.value)
            value.value = "hello world"
            ui.render(200, 30)
            ui.editText(TextEditEvent.Select(TextRange(0)))
            assertTrue(ui.keyEvent(KeyEvent(Key.Delete, true, isAltPressed = true)))
            assertEquals(" world", value.value)
        }
    }

    @Test
    fun horizontalLineShortcutsRespectMultilineLayout() {
        val value = mutableStateOf("ab\ncd")
        UiComposition().use { ui ->
            ui.setContent { BasicTextField(value.value, { value.value = it }, Modifier.size(160.dp, 60.dp)) }
            ui.render(160, 60)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Select(TextRange(5)))
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowLeft, true, isMetaPressed = true)))
            assertEquals(TextRange(3), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowRight, true, isMetaPressed = true)))
            assertEquals(TextRange(5), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.Home, true)))
            assertEquals(TextRange(3), ui.textInputState?.selection)
            assertTrue(ui.keyEvent(KeyEvent(Key.End, true)))
            assertEquals(TextRange(5), ui.textInputState?.selection)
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
    fun defaultImeActionsDoNotFallBackToOnDone() {
        var done = 0
        val actions = KeyboardActions(onDone = { done++ })
        assertNull(actions.forAction(ImeAction.Default))
        assertNull(actions.forAction(ImeAction.None))
        assertNotNull(actions.forAction(ImeAction.Done)).invoke()
        assertEquals(1, done)
    }

    @Test
    fun multilineEnterInsertsNewlineWithoutImeActionAndSingleLineDefaultDoesNothing() {
        var done = 0
        var handler = 0
        val value = mutableStateOf("a")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    modifier = Modifier.size(160.dp, 50.dp),
                    singleLine = false,
                    keyboardActionHandler = { handler++ },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { done++ }),
                )
            }
            ui.render(160, 50)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.End, true))
            ui.keyEvent(KeyEvent(Key.Enter, true))
            assertEquals("a\n", value.value)
            assertEquals(0, done)
            assertEquals(0, handler)
        }

        var singleDone = 0
        val single = mutableStateOf("abc")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = single.value,
                    onValueChange = { single.value = it },
                    modifier = Modifier.size(160.dp, 30.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    keyboardActions = KeyboardActions(onDone = { singleDone++ }),
                )
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.keyEvent(KeyEvent(Key.Enter, true))
            assertEquals("abc", single.value)
            assertEquals(0, singleDone)
        }
    }

    @Test
    fun textFieldValueCallbacksReceiveComposeAndCancelUpdates() {
        val events = mutableListOf<TextFieldValue>()
        val field = mutableStateOf(TextFieldValue("x😀yz", TextRange(4, 1)))
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(
                    value = field.value,
                    onValueChange = {
                        events.add(it)
                        field.value = it
                    },
                    modifier = Modifier.size(200.dp, 40.dp),
                )
            }
            ui.render(200, 40)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Compose("仮"))
            assertEquals(1, events.size)
            assertEquals(TextFieldValue("x仮z", TextRange(2), TextRange(1, 2)), events.last())
            ui.render(200, 40)
            assertEquals(TextRange(1, 2), ui.textInputState?.composing)
            assertEquals("x仮z", field.value.text)

            ui.editText(TextEditEvent.Compose("漢😀", TextRange(1, 3)))
            assertEquals(2, events.size)
            assertEquals(TextFieldValue("x漢😀z", TextRange(2, 4), TextRange(1, 4)), events.last())
            ui.render(200, 40)
            assertEquals(TextFieldValue("x漢😀z", TextRange(2, 4), TextRange(1, 4)), field.value)

            ui.editText(TextEditEvent.Cancel)
            assertEquals(3, events.size)
            assertEquals(TextFieldValue("x😀yz", TextRange(4, 1), null), events.last())
            ui.render(200, 40)
            assertEquals(TextFieldValue("x😀yz", TextRange(4, 1), null), field.value)
            assertNull(ui.textInputState?.composing)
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
                        singleLine = true,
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
