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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextEditingTest {
    @Test
    fun pointerDragReplacesTheSelectedText() {
        UiComposition().use { ui ->
            var committed = ""
            ui.setContent { BasicTextField("😀abc", { committed = it }, Modifier.size(180.dp, 30.dp)) }
            ui.render(180, 30)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(150f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(-10f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(-10f, 10f)))
            assertEquals(TextRange(5, 0), ui.textInputState?.selection)
            ui.textInput("replaced")
            assertEquals("replaced", committed)
        }
    }

    @Test
    fun ancestorDragOutlivesRecycledClickableChild() {
        UiComposition().use { ui ->
            val visible = mutableStateOf(true)
            var clicks = 0
            val deltas = mutableListOf<Float>()
            val releases = mutableListOf<Long>()
            ui.setContent {
                Box(Modifier.size(100.dp).pointerInput { change ->
                    if (change.type == PointerEventType.Move && change.pressed) {
                        deltas.add(change.position.y - change.previousPosition.y)
                        visible.value = false
                        change.consume()
                    }
                    if (change.type == PointerEventType.Release) releases.add(change.uptimeMillis)
                }) {
                    if (visible.value) Box(Modifier.size(50.dp).clickable { clicks++ }) {}
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(5f, 5f), uptimeMillis = 0L))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(5f, 15f), uptimeMillis = 10L))
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(5f, 20f), uptimeMillis = 15L))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(5f, 20f), uptimeMillis = 21L))
            assertEquals(listOf(10f, 5f), deltas)
            assertEquals(listOf(21L), releases)
            assertEquals(0, clicks)
        }
    }

    @Test
    fun appendingCharactersFromEmptyStringKeepsTypedOrder() {
        val value = mutableStateOf("")
        UiComposition().use { ui ->
            ui.setContent {
                BasicTextField(value.value, { value.value = it }, Modifier.size(160.dp, 30.dp))
            }
            ui.render(160, 30)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.render(160, 30)
            ui.textInput("1")
            ui.render(160, 30)
            assertEquals("1", value.value)
            assertEquals(TextInputState("1", TextRange(1)), ui.textInputState)
            ui.textInput("2")
            ui.render(160, 30)
            assertEquals("12", value.value)
            ui.textInput("3")
            ui.render(160, 30)
            assertEquals("123", value.value)
        }
    }

    @Test
    fun compositionReplacesSelectedTextOnlyOnCommit() {
        UiComposition().use { ui ->
            val value = mutableStateOf("x😀yz")
            val commits = mutableListOf<String>()
            ui.setContent { BasicTextField(value.value, { value.value = it; commits.add(it) }, Modifier.size(200.dp, 40.dp)) }
            ui.render(200, 40)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Select(TextRange(4, 1)))
            ui.editText(TextEditEvent.Compose("仮"))
            ui.render(200, 40)
            assertEquals(TextInputState("x仮z", TextRange(2), TextRange(1, 2)), ui.textInputState)
            ui.editText(TextEditEvent.Compose("漢😀", TextRange(1, 3)))
            assertEquals(TextInputState("x漢😀z", TextRange(2, 4), TextRange(1, 4)), ui.textInputState)
            assertEquals(emptyList(), commits)
            ui.editText(TextEditEvent.Cancel)
            assertEquals(TextInputState("x😀yz", TextRange(4, 1)), ui.textInputState)
            ui.editText(TextEditEvent.Compose("kan"))
            ui.textInput("字")
            ui.render(200, 40)
            assertEquals(listOf("x字z"), commits)
            assertEquals(TextInputState("x字z", TextRange(2)), ui.textInputState)
        }
    }

    @Test
    fun selectionAndDeletionRespectSupplementaryCharacters() {
        UiComposition().use { ui ->
            val value = mutableStateOf("a😀b🚀c")
            ui.setContent { BasicTextField(value.value, { value.value = it }) }
            ui.render(200, 40)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Select(TextRange(2)))
            assertEquals(TextRange(1), ui.textInputState?.selection)
            ui.keyEvent(KeyEvent(Key.ArrowRight, true, isShiftPressed = true))
            assertEquals(TextRange(1, 3), ui.textInputState?.selection)
            ui.keyEvent(KeyEvent(Key.Delete, true))
            assertEquals("ab🚀c", value.value)
            ui.keyEvent(KeyEvent(Key.End, true))
            ui.keyEvent(KeyEvent(Key.ArrowLeft, true))
            ui.keyEvent(KeyEvent(Key.Backspace, true))
            assertEquals("abc", value.value)
            ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true))
            ui.textInput("界")
            assertEquals("界", value.value)
        }
    }

    @Test
    fun focusLossAndRemovalDiscardPreeditAndPreserveCommittedSelection() {
        UiComposition().use { ui ->
            val visible = mutableStateOf(true)
            ui.setContent {
                Column {
                    BasicTextField("first", { error("Unexpected commit") }, Modifier.size(100.dp, 25.dp))
                    if (visible.value) BasicTextField("second", { error("Unexpected commit") }, Modifier.size(100.dp, 25.dp))
                }
            }
            ui.render(100, 50)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            val firstId = ui.focusedSemanticsId
            ui.editText(TextEditEvent.Select(TextRange(1, 4)))
            ui.editText(TextEditEvent.Compose("仮"))
            ui.keyEvent(KeyEvent(Key.Tab, true))
            ui.editText(TextEditEvent.Compose("temp"))
            visible.value = false
            ui.render(100, 50)
            assertNull(ui.textInputState)
            assertFalse(ui.textInput("late"))
            ui.keyEvent(KeyEvent(Key.Tab, true))
            assertEquals(firstId, ui.focusedSemanticsId)
            assertEquals(TextInputState("first", TextRange(1, 4)), ui.textInputState)
        }
    }

    @Test
    fun doubleTapSelectsTheWordUnderThePointer() {
        UiComposition().use { ui ->
            ui.setContent { BasicTextField("hello world", {}, Modifier.size(200.dp, 30.dp)) }
            ui.render(200, 30)
            fun tap(time: Long) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(90f, 10f), uptimeMillis = time))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(90f, 10f), uptimeMillis = time + 20))
            }
            tap(1_000L)
            tap(1_100L)
            val state = assertNotNull(ui.textInputState)
            assertEquals("world", state.text.substring(state.selection.min, state.selection.max))
        }
    }

    private class TestClipboard(var value: String) : ClipboardManager {
        override fun getText(): AnnotatedString? = AnnotatedString(value)
        override fun setText(annotatedString: AnnotatedString) {
            value = annotatedString.text
        }
    }

    @Test
    fun selectionToolbarPastesAndKeepsTheFieldFocused() {
        val clipboard = TestClipboard("Pasted")
        val value = mutableStateOf("hello world")
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    BasicTextField(value.value, { value.value = it }, Modifier.size(200.dp, 30.dp))
                }
            }
            ui.render(200, 80)
            fun tap(time: Long) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(90f, 10f), uptimeMillis = time))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(90f, 10f), uptimeMillis = time + 20))
            }
            tap(1_000L)
            tap(1_100L)
            assertEquals("world", ui.textInputState?.let { it.text.substring(it.selection.min, it.selection.max) })
            ui.render(200, 80)
            ui.render(200, 80)
            val paste = findSemantics(assertNotNull(ui.semanticsTree())) { it.properties.label == "Paste" }
            assertNotNull(paste, "text field selection toolbar did not expose Paste")
            val center = paste.bounds.center
            ui.pointerEvent(PointerEvent(PointerEventType.Press, center, uptimeMillis = 2_000L))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, center, uptimeMillis = 2_020L))
            ui.render(200, 80)
            assertEquals("hello Pasted", value.value)
            assertTrue(ui.textInput("!"))
            assertEquals("hello Pasted!", value.value)
        }
    }

    @Test
    fun draggingTextFieldSelectionHandleShortensSelection() {
        val value = mutableStateOf("hello world")
        UiComposition().use { ui ->
            ui.setContent { BasicTextField(value.value, { value.value = it }, Modifier.size(200.dp, 30.dp)) }
            ui.render(200, 80)
            ui.keyEvent(KeyEvent(Key.Tab, true))
            val field = assertNotNull(ui.focusedNode as? BasicTextFieldNode)
            assertTrue(field.selectAllText())
            ui.render(200, 80)
            ui.render(200, 80)
            val anchor = assertNotNull(field.selectionHandlePositionInRoot(SelectionHandle.End))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(anchor.x, anchor.y + 24f), uptimeMillis = 3_000L))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(30f, 10f), uptimeMillis = 3_020L))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(30f, 10f), uptimeMillis = 3_040L))
            ui.render(200, 80)
            val state = assertNotNull(ui.textInputState)
            val selected = state.text.substring(state.selection.min, state.selection.max)
            assertTrue(selected.isNotEmpty() && selected.length < "hello world".length, "expected shortened field selection, got '$selected'")
            assertTrue("hello world".startsWith(selected))
        }
    }

    private fun findSemantics(
        node: SemanticsNode,
        predicate: (SemanticsNode) -> Boolean,
    ): SemanticsNode? {
        if (predicate(node)) return node
        for (child in node.children) findSemantics(child, predicate)?.let { return it }
        return null
    }
}
