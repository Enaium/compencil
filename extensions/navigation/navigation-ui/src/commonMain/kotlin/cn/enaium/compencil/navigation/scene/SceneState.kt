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

package cn.enaium.compencil.navigation.scene

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState

/** Calculates the scenes currently rendered by a navigation display. */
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
): SceneState<T> = rememberSceneState(entries, listOf(sceneStrategy), emptyList(), onBack)

/** Remembers the scene calculation for a list of strategies and scene decorators. */
@Composable
fun <T : Any> rememberSceneState(
    entries: List<NavEntry<T>>,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>> = emptyList(),
    onBack: () -> Unit,
): SceneState<T> {
    val latestOnBack = rememberUpdatedState(onBack)
    val stableOnBack: () -> Unit = remember { { latestOnBack.value() } }
    return remember(entries, sceneStrategies, sceneDecoratorStrategies) {
        val scope = SceneStrategyScope<T>(stableOnBack)
        val decoratorScope = SceneDecoratorStrategyScope<T>(stableOnBack)

        var scene = provideScene(scope, decoratorScope, entries, sceneStrategies, sceneDecoratorStrategies)
        val overlays = ArrayList<OverlayScene<T>>()
        var guard = 0
        while (scene is OverlayScene<T>) {
            overlays.add(scene)
            val overlaid = scene.overlaidEntries
            require(overlaid.isNotEmpty()) { "Overlay scene ${scene.key} has no overlaid entries." }
            if (++guard > entries.size + 1) {
                error("Overlay scenes form a cycle at ${scene.key}.")
            }
            scene = provideScene(scope, decoratorScope, overlaid, sceneStrategies, sceneDecoratorStrategies)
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
                decoratorScope,
                previous.previousEntries,
                sceneStrategies,
                sceneDecoratorStrategies,
            )
            previousScenes.add(0, previous)
        }

        SceneState(entries, overlays, current, previousScenes)
    }
}

private fun <T : Any> provideScene(
    scope: SceneStrategyScope<T>,
    decoratorScope: SceneDecoratorStrategyScope<T>,
    entries: List<NavEntry<T>>,
    sceneStrategies: List<SceneStrategy<T>>,
    sceneDecoratorStrategies: List<SceneDecoratorStrategy<T>>,
): Scene<T> {
    var scene = calculateSceneWithSinglePaneFallback(sceneStrategies, scope, entries)
    if (scene !is OverlayScene<T>) {
        for (decorator in sceneDecoratorStrategies) {
            scene = with(decorator) { decoratorScope.decorateScene(scene) }
        }
    }
    return scene
}
