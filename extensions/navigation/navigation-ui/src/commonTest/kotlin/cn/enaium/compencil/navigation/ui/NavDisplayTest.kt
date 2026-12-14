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

package cn.enaium.compencil.navigation.ui

import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.scene.DialogSceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavDisplayTest {

    private data object Home : NavKey
    private data class Detail(val id: Int) : NavKey
    private data object Dialog : NavKey

    @Test
    fun pushesAndPopsVisibleEntries() {
        val stack = NavBackStack<NavKey>(Home)
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) { Text("Home") }
                            is Detail -> NavEntry(key) { Text("Detail ${key.id}") }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }

            ui.render(320, 240)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))

            stack.add(Detail(7))
            ui.render(320, 240)
            assertEquals(listOf("Detail 7"), labels(ui.semanticsTree()))

            assertTrue(ui.dispatchBack())
            ui.render(320, 240)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
            assertFalse(ui.dispatchBack())
        }
    }

    @Test
    fun dialogOverlayPopsBeforeTheUnderlyingEntry() {
        val stack = NavBackStack<NavKey>(Home, Dialog)
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) { Text("Home") }
                            Dialog -> NavEntry(
                                key,
                                metadata = DialogSceneStrategy.dialog(),
                            ) { Text("Dialog") }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }

            ui.render(320, 240)
            assertTrue(labels(ui.semanticsTree()).contains("Dialog"))

            assertTrue(ui.dispatchBack())
            ui.render(320, 240)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
            assertEquals(1, stack.size)
        }
    }

    @Test
    fun saveableStateSurvivesAStackedScreenAndClearsAfterPop() {
        val stack = NavBackStack<NavKey>(Home)
        var homeState: MutableState<Int>? = null
        var detailState: MutableState<Int>? = null
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) {
                                val state = rememberSaveable { mutableStateOf(0) }
                                homeState = state
                                Text("Home ${state.value}")
                            }
                            is Detail -> NavEntry(key) {
                                val state = rememberSaveable { mutableStateOf(0) }
                                detailState = state
                                Text("Detail ${key.id} ${state.value}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }

            ui.render(320, 240)
            homeState!!.value = 4
            ui.render(320, 240)
            assertEquals(listOf("Home 4"), labels(ui.semanticsTree()))

            stack.add(Detail(1))
            ui.render(320, 240)
            detailState!!.value = 9
            ui.render(320, 240)
            assertEquals(listOf("Detail 1 9"), labels(ui.semanticsTree()))

            assertTrue(ui.dispatchBack())
            ui.render(320, 240)
            assertEquals(listOf("Home 4"), labels(ui.semanticsTree()))

            stack.add(Detail(1))
            ui.render(320, 240)
            assertEquals(listOf("Detail 1 0"), labels(ui.semanticsTree()))
        }
    }

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }
}
