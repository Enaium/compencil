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

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SemanticsFocusInsetsParityTest {

    @Test
    fun localFocusManagerPerformsDirectionalFocusAndOnFocusChangedReportsIt() {
        UiComposition().use { ui ->
            val a = FocusRequester()
            val b = FocusRequester()
            val c = FocusRequester()
            val d = FocusRequester()
            val states = mutableListOf<FocusState>()
            lateinit var manager: FocusManager
            ui.setContent {
                manager = LocalFocusManager.current
                Column {
                    Row(Modifier.width(100.dp)) {
                        Box(Modifier.size(50.dp).focusRequester(a).onFocusChanged { states.add(it) }.focusable()) {}
                        Box(Modifier.size(50.dp).focusRequester(b).focusable()) {}
                    }
                    Row(Modifier.width(100.dp)) {
                        Box(Modifier.size(50.dp).focusRequester(c).focusable()) {}
                        Box(Modifier.size(50.dp).focusRequester(d).focusable()) {}
                    }
                }
            }
            ui.render(100, 100)
            val nodeA = assertNotNull(a.node)
            val nodeB = assertNotNull(b.node)
            val nodeC = assertNotNull(c.node)
            val nodeD = assertNotNull(d.node)
            assertTrue(states.any { !it.isFocused && !it.hasFocus })
            a.requestFocus()
            assertEquals(nodeA, ui.focusedNode)
            assertTrue(states.last().isFocused)
            assertTrue(states.last().hasFocus)
            assertTrue(manager.moveFocus(FocusDirection.Right))
            assertEquals(nodeB, ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Down))
            assertEquals(nodeD, ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Left))
            assertEquals(nodeC, ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Up))
            assertEquals(nodeA, ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Next))
            assertEquals(nodeB, ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Previous))
            assertEquals(nodeA, ui.focusedNode)
            manager.clearFocus()
            assertNull(ui.focusedNode)
            assertFalse(states.last().isFocused)
        }
    }

    @Test
    fun focusGroupExitMovesFocusOutsideTheGroup() {
        UiComposition().use { ui ->
            val first = FocusRequester()
            val second = FocusRequester()
            val outside = FocusRequester()
            lateinit var manager: FocusManager
            ui.setContent {
                manager = LocalFocusManager.current
                Column {
                    Box(Modifier.focusGroup()) {
                        Box(Modifier.size(50.dp, 30.dp).focusRequester(first).focusable()) {}
                        Box(Modifier.size(50.dp, 30.dp).focusRequester(second).focusable()) {}
                    }
                    Box(Modifier.size(50.dp, 30.dp).focusRequester(outside).focusable()) {}
                }
            }
            ui.render(50, 60)
            first.requestFocus()
            assertEquals(assertNotNull(first.node), ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Exit))
            assertEquals(assertNotNull(outside.node), ui.focusedNode)
            assertTrue(manager.moveFocus(FocusDirection.Enter))
            assertEquals(assertNotNull(first.node), ui.focusedNode)
        }
    }

    @Test
    fun focusPropertiesCanFocusAndFocusRequesterCaptureControlFocus() {
        UiComposition().use { ui ->
            val blocked = FocusRequester()
            val allowed = FocusRequester()
            val states = mutableListOf<FocusState>()
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 30.dp).focusRequester(blocked)
                            .focusProperties { canFocus = false }
                            .focusable(),
                    ) {}
                    Box(
                        Modifier.size(100.dp, 30.dp).focusRequester(allowed)
                            .onFocusChanged { states.add(it) }
                            .focusable(),
                    ) {}
                }
            }
            ui.render(100, 60)
            blocked.requestFocus()
            assertNull(ui.focusedNode)
            assertTrue(allowed.captureFocus())
            assertTrue(states.last().isCaptured)
            assertTrue(allowed.freeFocus())
            assertFalse(states.last().isCaptured)
            assertTrue(allowed.saveFocus())
            assertEquals(assertNotNull(allowed.node), ui.focusedNode)
            assertTrue(ui.focusedNode?.bounds == Rect(0f, 30f, 100f, 60f))
        }
    }

    @Test
    fun semanticsMergeDescendantsClearAndSetAndCustomActions() {
        UiComposition().use { ui ->
            var clicks = 0
            var liked = 0
            val hidden = mutableStateOf(false)
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 20.dp).semantics(mergeDescendants = true) {
                            role = SemanticsRole.Card
                            testTag = "card"
                        },
                    ) {
                        Text("Hello", Modifier.size(40.dp, 20.dp))
                        Text("World", Modifier.size(40.dp, 20.dp))
                    }
                    Box(
                        Modifier.size(100.dp, 20.dp).clearAndSetSemantics {
                            testTag = "clear"
                            label = "Only"
                            heading()
                            customAction("Like") { liked++; true }
                        },
                    ) {
                        Text("Hidden child", Modifier.size(40.dp, 20.dp))
                    }
                    Box(
                        Modifier.size(100.dp, 20.dp).semantics(mergeDescendants = true) {
                            testTag = "merged-button"
                        },
                    ) {
                        Box(Modifier.size(40.dp, 20.dp).clickable { clicks++ }.semantics { label = "Tap" }) {}
                    }
                    if (hidden.value) {
                        Box(Modifier.size(40.dp, 20.dp).invisibleToUser().semantics { testTag = "hidden" }) {}
                    }
                    Box(
                        Modifier.size(40.dp, 20.dp).hideFromAccessibility().semantics { testTag = "hidden-a11y" },
                    ) {}
                    Box(
                        Modifier.size(40.dp, 20.dp).semantics { testTag = "visible" },
                    ) {}
                }
            }
            ui.render(100, 100)
            val tree = assertNotNull(ui.semanticsTree())
            fun nodes() = tree.descendants()
            val card = nodes().first { it.properties.testTag == "card" }
            assertEquals(SemanticsRole.Card, card.properties.role)
            assertEquals("Hello World", card.properties.label)
            assertTrue(card.children.isEmpty())
            val clear = nodes().first { it.properties.testTag == "clear" }
            assertEquals("Only", clear.properties.label)
            assertTrue(clear.properties.heading)
            assertTrue(clear.children.isEmpty())
            assertFalse(nodes().any { it.properties.label == "Hidden child" })
            val like = assertNotNull(clear.properties.customActions["Like"])
            assertTrue(like())
            assertEquals(1, liked)
            val merged = nodes().first { it.properties.testTag == "merged-button" }
            assertEquals("Tap", merged.properties.label)
            assertNotNull(merged.properties.onClick).invoke()
            assertEquals(1, clicks)
            assertFalse(nodes().any { it.properties.testTag == "hidden" })
            assertFalse(nodes().any { it.properties.testTag == "hidden-a11y" })
            assertTrue(nodes().any { it.properties.testTag == "visible" })
            hidden.value = true
            ui.render(100, 100)
            val updated = assertNotNull(ui.semanticsTree())
            assertFalse(updated.descendants().any { it.properties.testTag == "hidden" })
        }
    }

    @Test
    fun windowInsetsModifiersPadConsumeAndPublishImeVisibility() {
        UiComposition().use { ui ->
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(top = 20f), ime = InsetsPx(bottom = 30f))
            var placed = Rect.Empty
            var imeVisible = false
            var localInfo = WindowInfo()
            ui.setContent {
                localInfo = LocalWindowInfo.current
                imeVisible = LocalWindowInfo.current.isImeVisible
                Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                    Box(Modifier.fillMaxSize().onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 100)
            assertEquals(Rect(0f, 20f, 100f, 70f), placed)
            assertTrue(imeVisible)
            assertTrue(localInfo.isImeVisible)
            assertTrue(localInfo.isWindowFocused)
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(top = 20f))
            ui.render(100, 100)
            assertEquals(Rect(0f, 20f, 100f, 100f), placed)
            assertFalse(imeVisible)
        }
    }

    @Test
    fun consumedWindowInsetsAndWindowInsetsOperations() {
        UiComposition().use { ui ->
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(top = 20f))
            var placed = Rect.Empty
            ui.setContent {
                Box(
                    Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.systemBars)
                        .systemBarsPadding(),
                ) {
                    Box(Modifier.fillMaxSize().systemBarsPadding().onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 100)
            assertEquals(Rect(0f, 0f, 100f, 100f), placed)
        }
        val a = WindowInsets(systemBars = InsetsPx(top = 10f, left = 4f))
        val b = WindowInsets(ime = InsetsPx(bottom = 20f), systemBars = InsetsPx(top = 5f))
        val union = a.union(b)
        assertEquals(10f, union.systemBars.top)
        assertEquals(20f, union.ime.bottom)
        assertEquals(4f, union.systemBars.left)
        assertEquals(15f, union.add(b).systemBars.top)
        assertEquals(20f, union.safeDrawing().bottom)
        assertEquals(10, union.only(WindowInsetsType.SystemBars).systemBars.top.toInt())
    }

    @Test
    fun focusCaptureIgnoresOtherFocusChangesUntilForcedOrFreed() {
        UiComposition().use { ui ->
            val a = FocusRequester()
            val b = FocusRequester()
            val c = FocusRequester()
            lateinit var manager: FocusManager
            ui.setContent {
                manager = LocalFocusManager.current
                Column {
                    Box(Modifier.size(50.dp, 30.dp).focusRequester(a).focusable()) {}
                    Box(Modifier.size(50.dp, 30.dp).focusRequester(b).focusable()) {}
                    Box(Modifier.size(50.dp, 30.dp).focusRequester(c).focusable()) {}
                }
            }
            ui.render(100, 90)
            val nodeA = assertNotNull(a.node)
            val nodeB = assertNotNull(b.node)
            val nodeC = assertNotNull(c.node)
            a.requestFocus()
            assertEquals(nodeA, ui.focusedNode)
            assertTrue(a.captureFocus())
            b.requestFocus()
            assertEquals(nodeA, ui.focusedNode)
            ui.requestFocus(nodeC)
            assertEquals(nodeA, ui.focusedNode)
            manager.clearFocus()
            assertEquals(nodeA, ui.focusedNode)
            ui.clearFocus()
            assertEquals(nodeA, ui.focusedNode)
            manager.clearFocus(force = true)
            assertNull(ui.focusedNode)

            b.requestFocus()
            assertEquals(nodeB, ui.focusedNode)
            assertTrue(c.captureFocus())
            a.requestFocus()
            assertEquals(nodeB, ui.focusedNode)
            assertTrue(c.freeFocus())
            a.requestFocus()
            assertEquals(nodeA, ui.focusedNode)
        }
    }

    @Test
    fun nestedWindowInsetsPaddingConsumesCumulativeInsets() {
        UiComposition().use { ui ->
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(bottom = 20f), ime = InsetsPx(bottom = 30f))
            var placed = Rect.Empty
            ui.setContent {
                Box(Modifier.fillMaxSize().systemBarsPadding().imePadding().imePadding()) {
                    Box(Modifier.fillMaxSize().onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 100)
            assertEquals(Rect(0f, 0f, 100f, 70f), placed)
        }
    }

    @Test
    fun windowInsetsPaddingContributesToIntrinsicHeight() {
        UiComposition().use { ui ->
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(top = 20f, bottom = 20f))
            var placed = Rect.Empty
            ui.setContent {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(Modifier.width(10.dp).systemBarsPadding().onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 100)
            assertEquals(40f, placed.height)
        }
    }
}

private fun SemanticsNode.descendants(): List<SemanticsNode> =
    children + children.flatMap { it.descendants() }
