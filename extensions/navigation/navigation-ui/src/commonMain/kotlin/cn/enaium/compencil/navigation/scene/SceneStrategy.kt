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

/** Context supplied to a [SceneStrategy]. */
open class SceneStrategyScope<T : Any>(
    val onBack: () -> Unit = {},
)

/** Chooses a [Scene] for a list of entries, or returns null to try the next strategy. */
fun interface SceneStrategy<T : Any> {

    fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>?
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
