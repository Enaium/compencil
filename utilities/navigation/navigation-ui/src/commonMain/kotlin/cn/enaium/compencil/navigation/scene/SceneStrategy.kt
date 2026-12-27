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

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.Immutable

/** Context supplied to a [SceneStrategy]. */
@Immutable
open class SceneStrategyScope<T : Any>(
    val onBack: () -> Unit = {},
)

/** Chooses a [Scene] for a list of entries, or returns null to try the next strategy. */
@Immutable
fun interface SceneStrategy<T : Any> {

    fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>?

    @Deprecated(
        message = "Use a List<SceneStrategy> instead of chaining with then.",
        replaceWith = ReplaceWith("listOf(this, sceneStrategy)"),
    )
    infix fun then(sceneStrategy: SceneStrategy<T>): SceneStrategy<T> {
        val first = this
        return SceneStrategy { entries ->
            with(first) { calculateScene(entries) }
                ?: with(sceneStrategy) { calculateScene(entries) }
        }
    }
}

/** Chooses a [Scene] using the first matching strategy, then a single-pane fallback. */
internal fun <T : Any> calculateSceneWithSinglePaneFallback(
    sceneStrategies: List<SceneStrategy<T>>,
    scope: SceneStrategyScope<T>,
    entries: List<NavEntry<T>>,
): Scene<T> {
    for (strategy in sceneStrategies) {
        val scene = with(strategy) { scope.calculateScene(entries) }
        if (scene != null) return scene
    }
    return with(SinglePaneSceneStrategy<T>()) { scope.calculateScene(entries) }
}
