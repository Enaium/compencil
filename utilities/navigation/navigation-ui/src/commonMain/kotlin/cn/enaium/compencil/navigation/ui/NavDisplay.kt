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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.navigation.runtime.rememberDecoratedNavEntries
import cn.enaium.compencil.navigation.runtime.rememberSaveableStateHolderNavEntryDecorator
import cn.enaium.compencil.navigation.runtime.rememberViewModelStoreNavEntryDecorator
import cn.enaium.compencil.navigation.scene.NavigationBackHandler
import cn.enaium.compencil.navigation.scene.OverlayScene
import cn.enaium.compencil.navigation.scene.SceneDecoratorStrategy
import cn.enaium.compencil.navigation.scene.SceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.scene.rememberSceneState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LocalInlineLayoutContent
import cn.enaium.compencil.ui.Modifier
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

private val DefaultSinglePaneSceneStrategy: SceneStrategy<Any> = SinglePaneSceneStrategy()

@Suppress("UNCHECKED_CAST")
private fun <T : Any> defaultSinglePaneSceneStrategy(): SceneStrategy<T> =
    DefaultSinglePaneSceneStrategy as SceneStrategy<T>

/**
 * Renders [backStack] using a single scene strategy and the saveable-state
 * entry decorator by default.
 *
 * [onBack] defaults to popping one key when the stack is mutable. Back is only
 * registered while there is an entry underneath the current one.
 */
@Composable
fun <T : Any> NavDisplay(
    backStack: List<T>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    onBack: () -> Unit = {
        if (backStack is MutableList<T>) backStack.removeLastOrNull()
    },
    entryDecorators: List<NavEntryDecorator<T>> = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    ),
    sceneStrategy: SceneStrategy<T> = defaultSinglePaneSceneStrategy(),
    entryProvider: (key: T) -> NavEntry<T>,
) {
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        contentAlignment = contentAlignment,
        onBack = onBack,
        entryDecorators = entryDecorators,
        sceneStrategies = listOf(sceneStrategy),
        sceneDecoratorStrategies = emptyList(),
        entryProvider = entryProvider,
    )
}

/** Renders [backStack] with an ordered list of scene strategies. */
@Composable
fun <T : Any> NavDisplay(
    backStack: List<T>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    onBack: () -> Unit = {
        if (backStack is MutableList<T>) backStack.removeLastOrNull()
    },
    entryDecorators: List<NavEntryDecorator<T>> = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    ),
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    entryProvider: (key: T) -> NavEntry<T>,
) {
    require(backStack.isNotEmpty()) { "NavDisplay backStack cannot be empty." }
    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = entryDecorators,
        entryProvider = entryProvider,
    )
    RenderNavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sceneStrategies = sceneStrategies,
        sceneDecoratorStrategies = sceneDecoratorStrategies,
        onBack = onBack,
    )
}

/** Renders already resolved entries with a single scene strategy. */
@Composable
fun <T : Any> NavDisplay(
    entries: List<NavEntry<T>>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    sceneStrategy: SceneStrategy<T> = defaultSinglePaneSceneStrategy(),
    onBack: () -> Unit,
) {
    NavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sceneStrategies = listOf(sceneStrategy),
        sceneDecoratorStrategies = emptyList(),
        onBack = onBack,
    )
}

/** Renders already resolved entries with an ordered list of scene strategies. */
@Composable
fun <T : Any> NavDisplay(
    entries: List<NavEntry<T>>,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    onBack: () -> Unit,
) {
    require(entries.isNotEmpty()) { "NavDisplay entries cannot be empty." }
    RenderNavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = contentAlignment,
        sceneStrategies = sceneStrategies,
        sceneDecoratorStrategies = sceneDecoratorStrategies,
        onBack = onBack,
    )
}

@Composable
private fun <T : Any> RenderNavDisplay(
    entries: List<NavEntry<T>>,
    modifier: Modifier,
    contentAlignment: Alignment,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>>,
    onBack: () -> Unit,
) {
    val sceneState = rememberSceneState(
        entries = entries,
        sceneStrategies = sceneStrategies,
        sceneDecoratorStrategies = sceneDecoratorStrategies,
        onBack = onBack,
    )
    NavigationBackHandler(sceneState = sceneState, onBackCompleted = onBack)
    val scope = rememberCoroutineScope()
    val overlays = remember { mutableStateOf(sceneState.overlayScenes) }
    val removing = remember { mutableStateOf(emptySet<Any>()) }

    SideEffect {
        val current = sceneState.overlayScenes
        val currentKeys = current.mapTo(HashSet(current.size)) { it.key }
        val removed = overlays.value.filter { it.key !in currentKeys && it.key !in removing.value }
        val next = ArrayList<OverlayScene<T>>(current.size + removed.size)
        next.addAll(current)
        next.addAll(removed)
        if (next != overlays.value) overlays.value = next
        for (overlay in removed) {
            removing.value = removing.value + overlay.key
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    overlay.onRemove()
                } finally {
                    overlays.value = overlays.value.filterNot { it.key == overlay.key }
                    removing.value = removing.value - overlay.key
                }
            }
        }
    }

    CompositionLocalProvider(LocalInlineLayoutContent provides false) {
        Box(modifier = modifier, contentAlignment = contentAlignment) {
            val currentScene = sceneState.currentScene
            key(currentScene.key, currentScene::class) {
                currentScene.content()
            }
            for (index in overlays.value.indices.reversed()) {
                val overlay = overlays.value[index]
                key(overlay.key, overlay::class) {
                    overlay.content()
                }
            }
        }
    }
}
