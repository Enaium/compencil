/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.navigation.ui

import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LifecycleResumeEffect
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.LocalSavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.createSavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.viewModel
import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.scene.DialogSceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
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
    fun entryLifecyclesAreCappedByDialogOverlay() {
        val stack = NavBackStack<NavKey>(Home)
        var homeLifecycle: Lifecycle? = null
        var dialogLifecycle: Lifecycle? = null
        var homeResumes = 0
        var homePauses = 0
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) {
                                homeLifecycle = LocalLifecycleOwner.current.lifecycle
                                LifecycleResumeEffect("home") {
                                    homeResumes++
                                    onPauseOrDispose { homePauses++ }
                                }
                                Text("Home")
                            }
                            Dialog -> NavEntry(
                                key,
                                metadata = DialogSceneStrategy.dialog(),
                            ) {
                                dialogLifecycle = LocalLifecycleOwner.current.lifecycle
                                Text("Dialog")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }
            ui.render(320, 240)
            val home = requireNotNull(homeLifecycle)
            assertNotSame(ui.lifecycleOwner.lifecycle, home)
            assertEquals(LifecycleState.RESUMED, home.currentState)
            assertEquals(1, homeResumes)

            stack.add(Dialog)
            ui.render(320, 240)
            assertEquals(LifecycleState.STARTED, home.currentState)
            assertEquals(1, homePauses)
            val dialog = requireNotNull(dialogLifecycle)
            assertNotSame(home, dialog)
            assertEquals(LifecycleState.RESUMED, dialog.currentState)

            stack.removeLastOrNull()
            ui.render(320, 240)
            assertEquals(LifecycleState.RESUMED, home.currentState)
            assertEquals(2, homeResumes)
            assertEquals(LifecycleState.DESTROYED, dialog.currentState)
        }
    }

    @Test
    fun stackedEntryLifecyclesMoveToCreatedAndDestroyOnPop() {
        val stack = NavBackStack<NavKey>(Home)
        var homeLifecycle: Lifecycle? = null
        var detailLifecycle: Lifecycle? = null
        var detailSavedStateLifecycle: Lifecycle? = null
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) {
                                homeLifecycle = LocalLifecycleOwner.current.lifecycle
                                Text("Home")
                            }
                            is Detail -> NavEntry(key) {
                                detailLifecycle = LocalLifecycleOwner.current.lifecycle
                                detailSavedStateLifecycle =
                                    LocalSavedStateRegistryOwner.current?.lifecycle
                                Text("Detail ${key.id}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }
            ui.render(320, 240)
            val home = requireNotNull(homeLifecycle)
            assertEquals(LifecycleState.RESUMED, home.currentState)

            stack.add(Detail(1))
            ui.render(320, 240)
            val detail = requireNotNull(detailLifecycle)
            assertEquals(LifecycleState.CREATED, home.currentState)
            assertEquals(LifecycleState.RESUMED, detail.currentState)
            assertSame(detail, detailSavedStateLifecycle)

            stack.removeLastOrNull()
            ui.render(320, 240)
            assertEquals(LifecycleState.RESUMED, home.currentState)
            assertEquals(LifecycleState.DESTROYED, detail.currentState)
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

    @Test
    fun viewModelsAreScopedPerBackStackEntryAndClearedOnPop() {
        val stack = NavBackStack<NavKey>(Home)
        var homeViewModel: NavViewModel? = null
        var detailViewModel: NavViewModel? = null
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) {
                                homeViewModel = viewModel<NavViewModel> { NavViewModel() }
                                Text("Home")
                            }
                            is Detail -> NavEntry(key) {
                                detailViewModel = viewModel<NavViewModel> { NavViewModel() }
                                Text("Detail ${key.id}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }

            ui.render(320, 240)
            val home = requireNotNull(homeViewModel)
            stack.add(Detail(7))
            ui.render(320, 240)
            val detail = requireNotNull(detailViewModel)
            assertNotSame(home, detail)

            assertTrue(ui.dispatchBack())
            ui.render(320, 240)
            assertTrue(detail.cleared)
            assertFalse(home.cleared)
            assertSame(home, homeViewModel)
        }
    }

    @Test
    fun savedStateHandlesArePerEntryAndRestoreAcrossComposition() {
        val stack = NavBackStack<NavKey>(Home)
        var home: SavedStateHandle? = null
        var detail: SavedStateHandle? = null
        var saved: SavedState? = null
        UiComposition().use { ui ->
            ui.setContent {
                HandleNavDisplay(stack, onHome = { home = it }, onDetail = { detail = it })
            }
            ui.render(320, 240)
            val homeHandle = requireNotNull(home)
            homeHandle.set("home", 1)
            stack.add(Detail(7))
            ui.render(320, 240)
            val detailHandle = requireNotNull(detail)
            detailHandle.set("detail", 2)
            assertFalse(homeHandle.contains("detail"))
            assertFalse(detailHandle.contains("home"))

            stack.removeLastOrNull()
            ui.render(320, 240)
            saved = ui.saveSavedState()
        }

        var restoredHome: SavedStateHandle? = null
        UiComposition(initialSavedState = saved).use { ui ->
            ui.setContent {
                HandleNavDisplay(stack, onHome = { restoredHome = it }, onDetail = {})
            }
            ui.render(320, 240)
            assertEquals(1, restoredHome!!.get<Int>("home"))
            assertFalse(restoredHome!!.contains("detail"))
        }
    }

    @Composable
    private fun HandleNavDisplay(
        stack: NavBackStack<NavKey>,
        onHome: (SavedStateHandle) -> Unit,
        onDetail: (SavedStateHandle) -> Unit,
    ) {
        NavDisplay(
            backStack = stack,
            onBack = { stack.removeLastOrNull() },
            entryProvider = { key ->
                when (key) {
                    Home -> NavEntry(key) {
                        onHome(viewModel<HandleViewModel> { HandleViewModel(createSavedStateHandle()) }.handle)
                        Text("Home")
                    }
                    is Detail -> NavEntry(key) {
                        onDetail(viewModel<HandleViewModel> { HandleViewModel(createSavedStateHandle()) }.handle)
                        Text("Detail ${key.id}")
                    }
                    else -> NavEntry(key) { Text("Unknown") }
                }
            },
        )
    }

    private class HandleViewModel(val handle: SavedStateHandle) : ViewModel()

    private class NavViewModel : ViewModel() {
        var cleared = false

        override fun onCleared() {
            cleared = true
        }
    }

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }
}
