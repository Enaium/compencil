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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.*
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.CompositionEvent
import org.w3c.dom.events.CompositionEventInit
import org.w3c.dom.events.InputEvent
import org.w3c.dom.events.WheelEvent
import org.w3c.dom.events.WheelEventInit
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebInputBridgeBrowserTest {
    @Test
    fun browserWheelPreservesBothAxesAndConvertsLineAndPageUnits() = runTest {
        var distanceX = 0f
        var distanceY = 0f
        val horizontal = object : ScrollElement {
            override val isHorizontal = true
            override fun scrollBy(delta: Float) { distanceX += delta }
        }
        val vertical = object : ScrollElement {
            override fun scrollBy(delta: Float) { distanceY += delta }
        }
        val body = requireNotNull(document.body)
        val oldMargin = body.style.margin
        WebApplicationHost(WebRenderBackend.Software).run(WindowConfig("Wheel", 96, 64)) {
            Box(Modifier.fillMaxSize().then(vertical)) {
                Box(Modifier.fillMaxSize().then(horizontal)) {}
            }
        }
        val surface = requireNotNull(body.lastElementChild)
        try {
            suspendCoroutine<Unit> { ready -> window.requestAnimationFrame { ready.resume(Unit) } }
            val canvas = surface.querySelector("canvas:not([aria-hidden])") as HTMLCanvasElement
            val bounds = canvas.getBoundingClientRect()
            fun wheel(mode: Int, dx: Double, dy: Double) {
                canvas.dispatchEvent(WheelEvent("wheel", WheelEventInit(deltaMode = mode, deltaX = dx, deltaY = dy,
                    clientX = bounds.left.toInt() + 2, clientY = bounds.top.toInt() + 2)))
            }
            val scale = window.devicePixelRatio.coerceAtMost(2.0).toFloat()
            wheel(WheelEvent.DOM_DELTA_PIXEL, 3.5, 2.0)
            assertEquals(3.5f * scale, distanceX)
            assertEquals(2f * scale, distanceY)
            wheel(WheelEvent.DOM_DELTA_LINE, 1.0, -1.0)
            assertEquals(19.5f * scale, distanceX)
            assertEquals(-14f * scale, distanceY)
            wheel(WheelEvent.DOM_DELTA_PAGE, -1.0, 1.0)
            assertEquals(19.5f * scale - canvas.width, distanceX)
            assertEquals(-14f * scale + canvas.height, distanceY)
        } finally {
            surface.remove()
            body.style.margin = oldMargin
        }
    }

    @Test
    fun preeditSelectionCommitFocusActionsAndCleanup() {
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.width = 200
        canvas.height = 80
        canvas.style.width = "100px"
        canvas.style.height = "40px"
        document.body!!.appendChild(canvas)
        try {
            UiComposition().use { ui ->
                val value = mutableStateOf("a😀z")
                val showAction = mutableStateOf(true)
                val commits = mutableListOf<String>()
                ui.setContent {
                    Column {
                        BasicTextField(value.value, { value.value = it; commits.add(it) }, Modifier.size(180.dp, 40.dp), placeholder = "Name")
                        if (showAction.value) Box(Modifier.size(80.dp, 30.dp).clickable { showAction.value = false }.focusable().semantics { role = SemanticsRole.Button; label = "Remove" }) {}
                    }
                }
                ui.render(200, 80)
                WebInputBridge(canvas, ui).use { bridge ->
                    bridge.sync()
                    val layer = canvas.nextElementSibling!!
                    val edit = layer.querySelector("textarea") as HTMLTextAreaElement
                    edit.focus()
                    bridge.sync()
                    assertEquals("Name", edit.getAttribute("aria-label"))
                    assertEquals(90.0, edit.getBoundingClientRect().width)
                    ui.keyEvent(KeyEvent(Key.End, true))
                    ui.render(200, 80)
                    bridge.sync()
                    val caret = requireNotNull(ui.textInputCaretBounds)
                    assertTrue(caret.left > 0f)
                    assertEquals(caret.left * 0.5, edit.style.paddingLeft.removeSuffix("px").toDouble())
                    assertEquals(caret.height * 0.5, edit.style.lineHeight.removeSuffix("px").toDouble())
                    assertEquals(90.0, edit.getBoundingClientRect().width)
                    edit.setSelectionRange(1, 3)
                    edit.dispatchEvent(CompositionEvent("compositionstart"))
                    edit.dispatchEvent(CompositionEvent("compositionupdate", CompositionEventInit(data = "候")))
                    edit.value = "a候z"
                    edit.setSelectionRange(1, 2)
                    edit.dispatchEvent(InputEvent("input"))
                    assertEquals(TextInputState("a候z", TextRange(1, 2), TextRange(1, 2)), ui.textInputState)
                    assertTrue(commits.isEmpty())
                    edit.dispatchEvent(CompositionEvent("compositionend", CompositionEventInit(data = "候")))
                    edit.dispatchEvent(InputEvent("input"))
                    assertEquals(listOf("a候z"), commits)
                    ui.render(200, 80)
                    bridge.sync()
                    assertTrue(edit === layer.querySelector("textarea"))
                    edit.dispatchEvent(CompositionEvent("compositionstart"))
                    edit.dispatchEvent(CompositionEvent("compositionupdate", CompositionEventInit(data = "仮")))
                    val button = layer.querySelector("[role=button]") as HTMLElement
                    button.focus()
                    edit.dispatchEvent(CompositionEvent("compositionend", CompositionEventInit(data = "late")))
                    assertNull(ui.textInputState)
                    assertEquals(listOf("a候z"), commits)
                    button.click()
                    ui.render(200, 80)
                    bridge.sync()
                    assertFalse(layer.contains(button))
                    assertTrue(edit === layer.querySelector("textarea"))
                }
                assertNull(canvas.nextElementSibling)
            }
        } finally {
            canvas.parentNode?.removeChild(canvas)
        }
    }

    @Test
    fun collectionAndValidationSemanticsExposeAriaAttributes() {
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.width = 120
        canvas.height = 80
        document.body!!.appendChild(canvas)
        try {
            UiComposition().use { ui ->
                ui.setContent {
                    Column(
                        Modifier.size(120.dp, 80.dp).semantics {
                            role = SemanticsRole.Grid
                            collectionInfo(rowCount = 2, columnCount = 3, hierarchical = true)
                            error("Invalid grid")
                        },
                    ) {
                        Box(
                            Modifier.size(30.dp, 20.dp).semantics {
                                role = SemanticsRole.Cell
                                collectionItemInfo(rowIndex = 1, rowSpan = 1, columnIndex = 2, columnSpan = 1)
                            },
                        ) {}
                    }
                }
                ui.render(120, 80)
                WebInputBridge(canvas, ui).use { bridge ->
                    bridge.sync()
                    val layer = canvas.nextElementSibling!!
                    val grid = layer.querySelector("[role=grid]") as HTMLElement
                    assertEquals("2", grid.getAttribute("aria-rowcount"))
                    assertEquals("3", grid.getAttribute("aria-colcount"))
                    assertEquals("true", grid.getAttribute("aria-invalid"))
                    assertEquals("Invalid grid", grid.getAttribute("aria-description"))
                    val cell = grid.querySelector("[role=cell]") as HTMLElement
                    assertEquals("1", cell.getAttribute("aria-rowindex"))
                    assertEquals("1", cell.getAttribute("aria-rowspan"))
                    assertEquals("2", cell.getAttribute("aria-colindex"))
                    assertEquals("1", cell.getAttribute("aria-colspan"))
                }
            }
        } finally {
            canvas.parentNode?.removeChild(canvas)
        }
    }
}
