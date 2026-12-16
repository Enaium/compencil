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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.ui.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ModalDialogTest {
    @Composable
    private fun Action(label: String, click: () -> Unit) {
        Box(Modifier.size(100.dp, 30.dp).clickable(onClick = click).focusable().semantics { this.label = label }) {}
    }

    @Test
    fun dialogBackgroundBlurMixesThePageBehindIt() {
        val renderer = SoftwareRenderer(40, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.size(20.dp, 20.dp).background(Color.Red)) {}
                    Box(Modifier.size(20.dp, 20.dp).offset(x = 20.dp).background(Color.Blue)) {}
                    Dialog({}, DialogProperties(backgroundBlurRadius = 4.dp)) {
                        Box(Modifier.size(1.dp)) {}
                    }
                }
            }
            renderer.render(ui.render(40, 20))
            val mixed = Color.fromArgb(renderer.pixels[10 * 40 + 20])
            assertTrue(mixed.red in 1..254 && mixed.blue in 1..254, "dialog backdrop was not blurred: $mixed")
        }
        renderer.close()
    }

    @Test
    fun dialogPropertiesCanDisableBackAndOutsideDismissal() {
        UiComposition().use { ui ->
            var dismissed = 0
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    Dialog(
                        onDismissRequest = { dismissed++ },
                        properties = DialogProperties(
                            dismissOnBackPress = false,
                            dismissOnClickOutside = false,
                        ),
                    ) {
                        Box(Modifier.size(20.dp)) {}
                    }
                }
            }
            ui.render(200, 200)
            assertFalse(ui.dispatchBack())
            assertEquals(0, dismissed)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(5f, 5f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(5f, 5f)))
            assertEquals(0, dismissed)
        }
    }

    @Test
    fun nestedDialogsTrapInputAndRestoreTheirInvokingControls() {
        UiComposition().use { ui ->
            val level = mutableStateOf(0)
            var clicks = 0
            ui.setContent {
                Box(Modifier.fillMaxSize()) {
                    Action("page") { clicks++; level.value = 1 }
                    if (level.value >= 1) Dialog({ level.value = 0 }) {
                        Column {
                            Action("first") { clicks++ }
                            Action("open inner") { level.value = 2 }
                        }
                        if (level.value == 2) Dialog({ level.value = 1 }) { Action("inner") { clicks++ } }
                    }
                }
            }
            fun key(key: Key, shift: Boolean = false) = ui.keyEvent(KeyEvent(key, true, isShiftPressed = shift))
            fun click(x: Float, y: Float) {
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(x, y)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(x, y)))
            }
            ui.render(400, 240)
            key(Key.Tab)
            val page = assertNotNull(ui.focusedNode)
            val pageSemantics = assertNotNull(ui.semanticsTree()?.children?.single()?.children?.single())
            key(Key.Enter)
            ui.render(400, 240)
            val first = ui.focusedNode
            assertEquals(SemanticsRole.Dialog, ui.semanticsTree()?.properties?.role)
            pageSemantics.properties.onClick?.invoke()
            ui.requestFocus(page)
            assertEquals(first, ui.focusedNode)
            assertEquals(1, clicks)
            key(Key.Tab, shift = true)
            val opener = ui.focusedNode
            key(Key.Tab)
            assertEquals(first, ui.focusedNode)
            key(Key.Tab)
            key(Key.Enter)
            ui.render(400, 240)
            val inner = ui.focusedNode
            key(Key.Tab)
            assertEquals(inner, ui.focusedNode)
            key(Key.Escape)
            ui.render(400, 240)
            assertEquals(opener, ui.focusedNode)
            click(185f, 105f)
            assertEquals(2, clicks)
            click(5f, 5f)
            ui.render(400, 240)
            assertEquals(2, clicks)
            assertEquals(page, ui.focusedNode)
        }
    }
}
