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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.SpanStyle
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.buildAnnotatedString
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.graphics.text.withStyle
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SelectionTest {

    private class TestClipboard : ClipboardManager {
        var stored: AnnotatedString? = null
        override fun getText(): AnnotatedString? = stored
        override fun setText(annotatedString: AnnotatedString) {
            stored = annotatedString
        }
    }

    @Test
    fun dragSelectsTextAndCtrlCCopiesIt() {
        val clipboard = TestClipboard()
        var registrar: SelectionRegistrar? = null
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    SelectionContainer {
                        registrar = LocalSelectionRegistrar.current
                        Text("hello", style = TextStyle(fontSize = 20.sp))
                    }
                }
            }
            ui.render(200, 80)
            val current = assertNotNull(registrar)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(1f, 6f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(195f, 6f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(195f, 6f)))
            assertEquals("hello", current.getSelectedText()?.text)
            assertTrue(current.hasSelection)
            assertTrue(ui.keyEvent(KeyEvent(Key.C, true, isCtrlPressed = true)))
            assertEquals("hello", clipboard.getText()?.text)
        }
    }

    @Test
    fun programmaticSelectAllAndClearWorkWithRichTextSpans() {
        val clipboard = TestClipboard()
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Red)) { append("rich") }
            append(" text")
        }
        var registrar: SelectionRegistrar? = null
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    SelectionContainer {
                        registrar = LocalSelectionRegistrar.current
                        Text(annotated, style = TextStyle(fontSize = 16.sp))
                    }
                }
            }
            ui.render(220, 60)
            val current = assertNotNull(registrar)
            assertFalse(current.hasSelection)
            current.selectAll()
            val selected = assertNotNull(current.getSelectedText())
            assertEquals("rich text", selected.text)
            assertEquals(Color.Red, selected.spanStyles.single().item.color)
            assertTrue(current.copySelection())
            assertEquals("rich text", clipboard.getText()?.text)
            current.clearSelection()
            assertFalse(current.hasSelection)
            current.selectAll()
            ui.render(220, 60)
        }
    }

    @Test
    fun removedTextNodeIsPrunedAndClearsSelection() {
        var registrar: SelectionRegistrar? = null
        UiComposition().use { ui ->
            val visible = mutableStateOf(true)
            ui.setContent {
                SelectionContainer {
                    registrar = LocalSelectionRegistrar.current
                    if (visible.value) {
                        Text("hello", style = TextStyle(fontSize = 20.sp))
                    }
                }
            }
            ui.render(200, 80)
            val current = assertNotNull(registrar)
            current.selectAll()
            assertEquals("hello", current.getSelectedText()?.text)
            assertTrue(current.hasSelection)
            visible.value = false
            ui.render(200, 80)
            assertNull(current.getSelectedText())
            assertNull(current.selection)
            assertFalse(current.hasSelection)
        }
    }

    @Test
    fun activeSelectionDrawsHighlightBehindText() {
        var registrar: SelectionRegistrar? = null
        val renderer = SoftwareRenderer(100, 40, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                SelectionContainer {
                    registrar = LocalSelectionRegistrar.current
                    Text("i", style = TextStyle(fontSize = 20.sp))
                }
            }
            renderer.render(ui.render(100, 40))
            val before = renderer.pixels.count { it != Color.White.toArgb() }
            assertNotNull(registrar).selectAll()
            renderer.render(ui.render(100, 40))
            val after = renderer.pixels.count { it != Color.White.toArgb() }
            assertTrue(after > before, "selection highlight did not draw: before=$before after=$after")
        }
        renderer.close()
    }

    @Test
    fun doubleTapSelectsWordAndToolbarCopyUsesTheSelection() {
        val clipboard = TestClipboard()
        var registrar: SelectionRegistrar? = null
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                    SelectionContainer {
                        registrar = LocalSelectionRegistrar.current
                        Text("hello world", style = TextStyle(fontSize = 20.sp))
                    }
                }
            }
            ui.render(200, 80)
            val current = assertNotNull(registrar)
            fun tap(time: Long) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(90f, 6f), uptimeMillis = time))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(90f, 6f), uptimeMillis = time + 20))
            }
            tap(1_000L)
            tap(1_100L)
            assertEquals("world", current.getSelectedText()?.text)
            ui.render(200, 80)
            ui.render(200, 80)
            val copy = findSemantics(assertNotNull(ui.semanticsTree())) {
                it.properties.label == "Copy" && it.properties.onClick != null
            }
            assertNotNull(copy, "selection toolbar did not expose a Copy action")
            val center = copy.bounds.center
            ui.pointerEvent(PointerEvent(PointerEventType.Press, center, uptimeMillis = 2_000L))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, center, uptimeMillis = 2_020L))
            assertEquals("world", clipboard.stored?.text)
            assertNull(current.selection)
        }
    }

    @Test
    fun draggingSelectionHandleReplacesTheRange() {
        var registrar: SelectionRegistrar? = null
        UiComposition().use { ui ->
            ui.setContent {
                SelectionContainer {
                    registrar = LocalSelectionRegistrar.current
                    Text("hello world", style = TextStyle(fontSize = 20.sp))
                }
            }
            ui.render(200, 80)
            val current = assertNotNull(registrar) as SelectionRegistrarImpl
            current.selectAll()
            ui.render(200, 80)
            ui.render(200, 80)
            val anchor = assertNotNull(current.handlePositionInRoot(SelectionHandle.End))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(anchor.x, anchor.y + 24f), uptimeMillis = 3_000L))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(24f, 6f), uptimeMillis = 3_020L))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(24f, 6f), uptimeMillis = 3_040L))
            val selected = assertNotNull(current.getSelectedText()).text
            assertTrue(selected.isNotEmpty() && selected.length < "hello world".length, "expected shortened selection, got '$selected'")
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
