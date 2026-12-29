/*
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

import cn.enaium.compencil.animation.SharedTransitionLayout
import cn.enaium.compencil.animation.fadeIn
import cn.enaium.compencil.animation.fadeOut
import cn.enaium.compencil.animation.togetherWith
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleRegistry
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.navigation.event.NavigationEvent
import cn.enaium.compencil.navigation.event.NavigationEventTransitionState
import cn.enaium.compencil.navigation.event.compose.NavigationEventState
import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.scene.DialogSceneStrategy
import cn.enaium.compencil.navigation.scene.NavigationBackHandler
import cn.enaium.compencil.navigation.scene.Scene
import cn.enaium.compencil.navigation.scene.SceneInfo
import cn.enaium.compencil.navigation.scene.SceneState
import cn.enaium.compencil.navigation.scene.SceneStrategy
import cn.enaium.compencil.navigation.scene.SceneStrategyScope
import cn.enaium.compencil.navigation.scene.SinglePaneScene
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.scene.rememberNavigationEventState
import cn.enaium.compencil.navigation.scene.rememberSceneState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BackEdge
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NavigationParityTest {

    private data object Home : NavKey
    private data class Detail(val id: Int) : NavKey

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }

    @Test
    fun predictiveBackTracksGestureStateAndInvokesSpec() {
        val stack = NavBackStack<NavKey>(Home, Detail(1))
        var eventState: NavigationEventState<SceneInfo<NavKey>>? = null
        var predictiveSpecCalls = 0
        var cancelled = 0
        var completed = 0
        UiComposition().use { ui ->
            ui.setContent {
                val entries: List<NavEntry<NavKey>> = remember(stack.toList()) {
                    stack.toList().map { key ->
                        when (key) {
                            Home -> NavEntry(key) { Text("Home") }
                            is Detail -> NavEntry(
                                key = key,
                                metadata = NavDisplay.predictivePopTransitionSpec {
                                    predictiveSpecCalls++
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                },
                            ) {
                                Text("Detail ${key.id}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    }
                }
                val sceneState = rememberSceneState(
                    entries = entries,
                    sceneStrategies = listOf(SinglePaneSceneStrategy()),
                    onBack = {},
                )
                val navigationEventState = rememberNavigationEventState(sceneState)
                eventState = navigationEventState
                NavigationBackHandler(
                    sceneState = sceneState,
                    state = navigationEventState,
                    onBackCancelled = { cancelled++ },
                    onBackCompleted = { completed++ },
                )
                NavDisplay(
                    sceneState = sceneState,
                    navigationEventState = navigationEventState,
                )
            }
            ui.render(320, 240)
            assertEquals(listOf("Detail 1"), labels(ui.semanticsTree()))

            assertTrue(ui.backDispatcher.dispatchBackStarted(BackEvent(progress = 0.25f, edge = BackEdge.Right)))
            ui.render(320, 240)
            val inProgress = eventState!!.transitionState as? NavigationEventTransitionState.InProgress
            assertNotNull(inProgress)
            assertEquals(0.25f, inProgress.latestEvent.progress)
            assertEquals(NavigationEvent.EDGE_RIGHT, inProgress.latestEvent.swipeEdge)
            assertTrue(predictiveSpecCalls > 0)
            assertTrue(labels(ui.semanticsTree()).contains("Home"))

            ui.backDispatcher.dispatchBackProgressed(BackEvent(progress = 0.6f, edge = BackEdge.Right))
            ui.render(320, 240)
            assertEquals(
                0.6f,
                (eventState!!.transitionState as NavigationEventTransitionState.InProgress)
                    .latestEvent.progress,
            )

            ui.backDispatcher.dispatchBackCancelled()
            ui.render(320, 240)
            assertEquals(NavigationEventTransitionState.Idle, eventState!!.transitionState)
            assertEquals(1, cancelled)
            assertEquals(0, completed)
            assertEquals(listOf("Detail 1"), labels(ui.semanticsTree()))

            assertTrue(ui.backDispatcher.dispatchBackStarted(BackEvent(progress = 0.2f)))
            ui.render(320, 240)
            ui.backDispatcher.dispatchBackCommitted()
            ui.render(320, 240)
            assertEquals(1, completed)
        }
    }

    private data class EntryKey(val value: String) : NavKey

    @Test
    fun multiEntrySceneBackCompletesForEachRemovedEntry() {
        val first = NavEntry<NavKey>(EntryKey("a")) { Text("A") }
        val second = NavEntry<NavKey>(EntryKey("b")) { Text("B") }
        val third = NavEntry<NavKey>(EntryKey("c")) { Text("C") }
        val scene = SinglePaneScene(
            key = "multi",
            entry = third,
            previousEntries = listOf(first),
            entries = listOf(first, second, third),
        )
        val sceneState = SceneState(
            entries = listOf(first, second, third),
            overlayScenes = emptyList(),
            currentScene = scene,
            previousScenes = emptyList(),
        )
        var calls = 0
        UiComposition().use { ui ->
            ui.setContent {
                NavigationBackHandler(
                    sceneState = sceneState,
                    onBackCompleted = { calls++ },
                )
            }
            ui.render(100, 100)
            assertTrue(ui.dispatchBack())
            assertEquals(2, calls)
        }
    }

    @Test
    fun predictiveBackDismissesDialogOverStackedEntriesOnce() {
        val stack = NavBackStack<NavKey>(Home, Detail(42), Detail(43), DialogKey)
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) { Text("Home") }
                            is Detail -> NavEntry(key) { Text("Detail ${key.id}") }
                            DialogKey -> NavEntry(
                                key = key,
                                metadata = DialogSceneStrategy.dialog(),
                            ) {
                                Text("Dialog")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }
            ui.render(320, 240)
            assertTrue(labels(ui.semanticsTree()).contains("Dialog"))

            assertTrue(ui.backDispatcher.dispatchBackStarted(BackEvent(progress = 0.25f)))
            ui.render(320, 240)
            ui.backDispatcher.dispatchBackCommitted()
            ui.render(320, 240)
            assertEquals(3, stack.size)
            assertTrue(labels(ui.semanticsTree()).contains("Detail 43"))
            assertFalse(labels(ui.semanticsTree()).contains("Dialog"))
        }
    }

    @Test
    fun transitionAndPopMetadataAreApplied() {
        val stack = NavBackStack<NavKey>(Home)
        var forwardCalls = 0
        var popCalls = 0
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) { Text("Home") }
                            is Detail -> NavEntry(
                                key = key,
                                metadata = NavDisplay.transitionSpec {
                                    forwardCalls++
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } + NavDisplay.popTransitionSpec {
                                    popCalls++
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                },
                            ) {
                                Text("Detail ${key.id}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }
            ui.render(320, 240)
            stack.add(Detail(2))
            ui.render(320, 240)
            ui.sendFrame(0)
            ui.render(320, 240)
            assertTrue(forwardCalls > 0)
            assertEquals(listOf("Detail 2"), labels(ui.semanticsTree()))

            stack.removeLastOrNull()
            ui.render(320, 240)
            ui.sendFrame(1_000_000)
            ui.render(320, 240)
            assertTrue(popCalls > 0)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
        }
    }

    @Test
    fun explicitTransitionsAnimateThenSettle() {
        val stack = NavBackStack<NavKey>(Home)
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    transitionSpec = {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    },
                    popTransitionSpec = {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    },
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
            stack.add(Detail(3))
            ui.render(320, 240)
            ui.sendFrame(0)
            ui.sendFrame(50_000_000)
            ui.render(320, 240)
            assertTrue(labels(ui.semanticsTree()).contains("Home"))
            assertTrue(labels(ui.semanticsTree()).contains("Detail 3"))
            ui.sendFrame(150_000_000)
            ui.render(320, 240)
            assertEquals(listOf("Detail 3"), labels(ui.semanticsTree()))

            stack.removeLastOrNull()
            ui.render(320, 240)
            ui.sendFrame(0)
            ui.sendFrame(50_000_000)
            ui.render(320, 240)
            assertTrue(labels(ui.semanticsTree()).contains("Home"))
            assertTrue(labels(ui.semanticsTree()).contains("Detail 3"))
            ui.sendFrame(150_000_000)
            ui.render(320, 240)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
        }
    }

    @Test
    fun sharedTransitionScopeParticipatesInEntryDecoration() {
        val stack = NavBackStack<NavKey>(Home)
        var animatedScopeAvailable = false
        UiComposition().use { ui ->
            ui.setContent {
                SharedTransitionLayout {
                    NavDisplay(
                        backStack = stack,
                        sharedTransitionScope = this,
                        onBack = { stack.removeLastOrNull() },
                        entryProvider = { key ->
                            when (key) {
                                Home -> NavEntry(key) {
                                    animatedScopeAvailable = LocalNavAnimatedContentScope.current != null
                                    Text("Home")
                                }
                                is Detail -> NavEntry(key) { Text("Detail ${key.id}") }
                                else -> NavEntry(key) { Text("Unknown") }
                            }
                        },
                    )
                }
            }
            ui.render(320, 240)
            assertTrue(animatedScopeAvailable)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
            stack.add(Detail(5))
            ui.render(320, 240)
            assertEquals(listOf("Detail 5"), labels(ui.semanticsTree()))
        }
    }

    private class Marker

    @Test
    fun movableEntryContentRetainsRememberedStateAcrossSceneRelocation() {
        var lastMarker: Marker? = null
        val home = NavEntry<NavKey>(EntryKey("home"), contentKey = "home") {
            val marker = remember { Marker() }
            lastMarker = marker
            Text("Home")
        }
        val other = NavEntry<NavKey>(EntryKey("other"), contentKey = "other") { Text("Other") }
        val entriesState = mutableStateOf(listOf(home))
        val strategy = object : SceneStrategy<NavKey> {
            override fun SceneStrategyScope<NavKey>.calculateScene(
                entries: List<NavEntry<NavKey>>,
            ): Scene<NavKey> {
                val key = if (entries.size > 1) "two" else "one"
                return SinglePaneScene(
                    key = key,
                    entry = entries.last(),
                    previousEntries = emptyList(),
                    entries = entries,
                )
            }
        }
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    entries = entriesState.value,
                    sceneStrategies = listOf(strategy),
                    onBack = {},
                )
            }
            ui.render(320, 240)
            val first = requireNotNull(lastMarker)
            entriesState.value = listOf(home, other)
            ui.render(320, 240)
            assertSame(first, lastMarker)
        }
    }

    @Test
    fun sceneDecoratorWrapsCurrentSceneContent() {
        var decorated = 0
        val stack = NavBackStack<NavKey>(Home)
        val decorator = object : cn.enaium.compencil.navigation.scene.SceneDecoratorStrategy<NavKey> {
            override fun cn.enaium.compencil.navigation.scene.SceneDecoratorStrategyScope<NavKey>.decorateScene(
                scene: Scene<NavKey>,
            ): Scene<NavKey> {
                decorated++
                val key = scene.key
                val entries = scene.entries
                val previousEntries = scene.previousEntries
                val inner = scene
                return object : Scene<NavKey> {
                    override val key: Any = key
                    override val entries: List<NavEntry<NavKey>> = entries
                    override val previousEntries: List<NavEntry<NavKey>> = previousEntries
                    override val content: @Composable () -> Unit = {
                        Box { inner.content() }
                    }
                }
            }
        }
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = {},
                    sceneDecoratorStrategies = listOf(decorator),
                    entryProvider = { key -> NavEntry(key) { Text("Home") } },
                )
            }
            ui.render(320, 240)
            assertTrue(decorated > 0)
            assertEquals(listOf("Home"), labels(ui.semanticsTree()))
        }
    }

    private data object DialogKey : NavKey

    @Test
    fun rapidPopAndPushWithExplicitTransition() {
        val stack = NavBackStack<NavKey>(Home, Detail(1))
        UiComposition().use { ui ->
            ui.setContent {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeLastOrNull() },
                    transitionSpec = {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    },
                    popTransitionSpec = {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    },
                    entryProvider = { key ->
                        when (key) {
                            Home -> NavEntry(key) {
                                val state = remember { mutableStateOf(0) }
                                Text("Home ${state.value}")
                            }
                            is Detail -> NavEntry(key) {
                                val state = remember { mutableStateOf(0) }
                                Text("Detail ${key.id} ${state.value}")
                            }
                            else -> NavEntry(key) { Text("Unknown") }
                        }
                    },
                )
            }
            ui.render(320, 240)
            ui.sendFrame(0)
            ui.sendFrame(150_000_000)
            ui.render(320, 240)
            assertEquals(listOf("Detail 1 0"), labels(ui.semanticsTree()))

            stack.removeLastOrNull()
            ui.render(320, 240)
            stack.add(Detail(1))
            ui.render(320, 240)
            ui.sendFrame(200_000_000)
            ui.sendFrame(350_000_000)
            ui.render(320, 240)
            assertEquals(listOf("Detail 1 0"), labels(ui.semanticsTree()))
        }
    }

    @Test
    fun entryLifecyclesFollowParentLifecycle() {
        val hostOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        hostOwner.registry.currentState = LifecycleState.RESUMED
        var entryLifecycle: Lifecycle? = null
        UiComposition().use { ui ->
            ui.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides hostOwner) {
                    NavDisplay(
                        backStack = remember { NavBackStack<NavKey>(Home) },
                        entryProvider = { key ->
                            NavEntry(key) {
                                entryLifecycle = LocalLifecycleOwner.current.lifecycle
                                Text("Home")
                            }
                        },
                    )
                }
            }
            ui.render(320, 240)
            assertEquals(LifecycleState.RESUMED, entryLifecycle?.currentState)

            hostOwner.registry.currentState = LifecycleState.STARTED
            assertEquals(LifecycleState.STARTED, entryLifecycle?.currentState)

            hostOwner.registry.currentState = LifecycleState.CREATED
            assertEquals(LifecycleState.CREATED, entryLifecycle?.currentState)

            hostOwner.registry.currentState = LifecycleState.RESUMED
            assertEquals(LifecycleState.RESUMED, entryLifecycle?.currentState)
        }
    }

    @Test
    fun directSceneStateCapsLifecyclesByOverlay() {
        var homeLifecycle: Lifecycle? = null
        var dialogLifecycle: Lifecycle? = null
        var overlayScopeAvailable = false
        val entriesState = mutableStateOf(
            listOf<NavEntry<NavKey>>(
                NavEntry(Home) {
                    homeLifecycle = LocalLifecycleOwner.current.lifecycle
                    Text("Home")
                },
            ),
        )
        UiComposition().use { ui ->
            ui.setContent {
                val sceneState = rememberSceneState(
                    entries = entriesState.value,
                    sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
                    onBack = {},
                )
                val eventState = rememberNavigationEventState(sceneState)
                NavDisplay(
                    sceneState = sceneState,
                    navigationEventState = eventState,
                )
            }
            ui.render(320, 240)
            assertEquals(LifecycleState.RESUMED, homeLifecycle?.currentState)

            entriesState.value = entriesState.value + NavEntry(
                key = DialogKey,
                metadata = DialogSceneStrategy.dialog(),
            ) {
                dialogLifecycle = LocalLifecycleOwner.current.lifecycle
                overlayScopeAvailable = LocalNavAnimatedContentScope.current != null
                Text("Dialog")
            }
            ui.render(320, 240)
            assertEquals(LifecycleState.STARTED, homeLifecycle?.currentState)
            assertEquals(LifecycleState.RESUMED, dialogLifecycle?.currentState)
            assertTrue(overlayScopeAvailable)

            entriesState.value = entriesState.value.dropLast(1)
            ui.render(320, 240)
            assertEquals(LifecycleState.RESUMED, homeLifecycle?.currentState)
            assertEquals(LifecycleState.DESTROYED, dialogLifecycle?.currentState)
        }
    }

    @Test
    fun rememberedNavigationEventStateUpdatesHistoryInfo() {
        val info = NavigationEventInfoState("home")
        var state: NavigationEventState<NavigationEventInfoState>? = null
        val back = mutableStateOf(listOf(NavigationEventInfoState("root")))
        val current = mutableStateOf(NavigationEventInfoState("home"))
        UiComposition().use { ui ->
            ui.setContent {
                state = cn.enaium.compencil.navigation.event.compose.rememberNavigationEventState(
                    currentInfo = current.value,
                    backInfo = back.value,
                )
            }
            ui.render(100, 100)
            assertEquals(current.value, state!!.currentInfo)
            assertEquals(back.value, state!!.backInfo)
            assertEquals(NavigationEventTransitionState.Idle, state!!.transitionState)

            current.value = NavigationEventInfoState("detail")
            back.value = listOf(NavigationEventInfoState("home"))
            ui.render(100, 100)
            assertEquals(NavigationEventInfoState("detail"), state!!.currentInfo)
            assertEquals(listOf(NavigationEventInfoState("home")), state!!.backInfo)
        }
    }

    private data class NavigationEventInfoState(val name: String) :
        cn.enaium.compencil.navigation.event.NavigationEventInfo()
}
