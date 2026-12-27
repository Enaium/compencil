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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.animation.SharedTransitionScope
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.rememberDecoratedNavEntries
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Immutable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState

/** Calculates the scenes currently rendered by a navigation display. */
@Immutable
class SceneState<T : Any> internal constructor(
    val entries: List<NavEntry<T>>,
    val overlayScenes: List<OverlayScene<T>>,
    val currentScene: Scene<T>,
    val previousScenes: List<Scene<T>>,
) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SceneState<*>
        return entries == other.entries &&
            overlayScenes == other.overlayScenes &&
            currentScene == other.currentScene &&
            previousScenes == other.previousScenes
    }

    override fun hashCode(): Int {
        var result = entries.hashCode()
        result = 31 * result + overlayScenes.hashCode()
        result = 31 * result + currentScene.hashCode()
        result = 31 * result + previousScenes.hashCode()
        return result
    }

    override fun toString(): String =
        "SceneState(entries=$entries, overlayScenes=$overlayScenes, " +
            "currentScene=$currentScene, previousScenes=$previousScenes)"
}

/** Remembers the scene calculation for a single scene strategy. */
@Composable
fun <T : Any> rememberSceneState(
    entries: List<NavEntry<T>>,
    sceneStrategy: SceneStrategy<T>,
    onBack: () -> Unit,
): SceneState<T> = rememberSceneState(
    entries = entries,
    sceneStrategies = listOf(sceneStrategy),
    onBack = onBack,
)

/** Remembers the scene calculation for strategies, decorators, and shared transitions. */
@Composable
fun <T : Any> rememberSceneState(
    entries: List<NavEntry<T>>,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    sharedTransitionScope: SharedTransitionScope? = null,
    onBack: () -> Unit,
): SceneState<T> {
    val latestOnBack = rememberUpdatedState(onBack)
    val stableOnBack: () -> Unit = remember { { latestOnBack.value() } }
    val sharedElementDecorator = sharedTransitionScope?.let {
        rememberSharedEntryInSceneNavEntryDecorator<T>(it)
    }
    val decoratedEntries = rememberDecoratedNavEntries(
        entries = entries,
        entryDecorators = listOfNotNull(
            sharedElementDecorator,
            rememberSceneSetupNavEntryDecorator(),
            rememberBackStackAwareLifecycleNavEntryDecorator(entries),
        ),
    )
    return remember(
        entries,
        sceneStrategies.toList(),
        sceneDecoratorStrategies.toList(),
        sharedTransitionScope,
    ) {
        val scope = SceneDecoratorStrategyScope<T>(stableOnBack)
        var scene = provideScene(
            scope,
            decoratedEntries,
            sceneStrategies,
            sceneDecoratorStrategies,
        )
        val overlays = ArrayList<OverlayScene<T>>()
        var guard = 0
        while (scene is OverlayScene<T>) {
            overlays.add(scene)
            val overlaid = scene.overlaidEntries
            require(overlaid.isNotEmpty()) { "Overlay scene ${scene.key} has no overlaid entries." }
            if (++guard > entries.size + 1) {
                error("Overlay scenes form a cycle at ${scene.key}.")
            }
            scene = provideScene(
                scope,
                overlaid,
                sceneStrategies,
                sceneDecoratorStrategies,
            )
        }

        val current = scene
        val previousScenes = ArrayList<Scene<T>>()
        var previous = current
        guard = 0
        while (previous.previousEntries.isNotEmpty()) {
            if (++guard > entries.size + 1) {
                error("Previous entries form a cycle at ${previous.key}.")
            }
            previous = provideScene(
                scope,
                previous.previousEntries,
                sceneStrategies,
                sceneDecoratorStrategies,
            )
            previousScenes.add(0, previous)
        }

        SceneState(decoratedEntries, overlays, current, previousScenes)
    }
}

private fun <T : Any> provideScene(
    scope: SceneDecoratorStrategyScope<T>,
    entries: List<NavEntry<T>>,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>>,
): Scene<T> {
    var scene = calculateSceneWithSinglePaneFallback(sceneStrategies, scope, entries)
    for (decorator in sceneDecoratorStrategies) {
        if (scene is OverlayScene<*>) break
        scene = with(decorator) { scope.decorateScene(scene) }
    }
    return scene
}
