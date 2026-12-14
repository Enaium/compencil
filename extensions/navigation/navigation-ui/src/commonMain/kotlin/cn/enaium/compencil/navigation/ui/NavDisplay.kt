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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.NavEntryDecorator
import cn.enaium.compencil.navigation.runtime.rememberDecoratedNavEntries
import cn.enaium.compencil.navigation.runtime.rememberSaveableStateHolderNavEntryDecorator
import cn.enaium.compencil.navigation.scene.NavigationBackHandler
import cn.enaium.compencil.navigation.scene.SceneDecoratorStrategy
import cn.enaium.compencil.navigation.scene.SceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.scene.rememberSceneState
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier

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
    entryDecorators: List<NavEntryDecorator<T>> =
        listOf(rememberSaveableStateHolderNavEntryDecorator()),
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
    entryDecorators: List<NavEntryDecorator<T>> =
        listOf(rememberSaveableStateHolderNavEntryDecorator()),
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

    Box(modifier = modifier, contentAlignment = contentAlignment) {
        val currentScene = sceneState.currentScene
        key(currentScene.key, currentScene::class) {
            currentScene.content()
        }
        for (index in sceneState.overlayScenes.indices.reversed()) {
            val overlay = sceneState.overlayScenes[index]
            key(overlay.key, overlay::class) {
                overlay.content()
            }
        }
    }
}
