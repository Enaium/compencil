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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.DpSize
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalWindowSize

/** Material window width buckets. */
enum class WindowWidthSizeClass(val minWidthDp: Dp) {
    Compact(0.dp),
    Medium(600.dp),
    Expanded(840.dp),
    ;

    companion object {
        fun fromWidthDp(widthDp: Float): WindowWidthSizeClass = when {
            widthDp >= 840f -> Expanded
            widthDp >= 600f -> Medium
            else -> Compact
        }

        fun fromWidthDp(widthDp: Int): WindowWidthSizeClass = fromWidthDp(widthDp.toFloat())
    }
}

/** Material window height buckets. */
enum class WindowHeightSizeClass(val minHeightDp: Dp) {
    Compact(0.dp),
    Medium(480.dp),
    Expanded(900.dp),
    ;

    companion object {
        fun fromHeightDp(heightDp: Float): WindowHeightSizeClass = when {
            heightDp >= 900f -> Expanded
            heightDp >= 480f -> Medium
            else -> Compact
        }

        fun fromHeightDp(heightDp: Int): WindowHeightSizeClass = fromHeightDp(heightDp.toFloat())
    }
}

/** Width and height buckets for a window, matching Material's breakpoints. */
data class WindowSizeClass(
    val widthSizeClass: WindowWidthSizeClass,
    val heightSizeClass: WindowHeightSizeClass,
) {
    companion object {
        fun calculate(widthDp: Float, heightDp: Float): WindowSizeClass = WindowSizeClass(
            WindowWidthSizeClass.fromWidthDp(widthDp),
            WindowHeightSizeClass.fromHeightDp(heightDp),
        )

        fun calculate(width: Dp, height: Dp): WindowSizeClass =
            calculate(width.value, height.value)

        fun calculateFromSize(size: DpSize): WindowSizeClass =
            calculate(size.width, size.height)

        fun calculateFromSize(size: IntSize, density: Density): WindowSizeClass {
            if (density.density <= 0f) return calculate(0f, 0f)
            return calculate(size.width / density.density, size.height / density.density)
        }
    }
}

/** Device posture reported by adaptive window hosts. */
data class WindowPosture(
    val isTabletop: Boolean = false,
    val isBook: Boolean = false,
)

/** Combined window size and posture information. */
data class WindowAdaptiveInfo(
    val windowSizeClass: WindowSizeClass,
    val windowPosture: WindowPosture = WindowPosture(),
)

/** Resolves the current window's adaptive size class from [LocalWindowSize]. */
@Composable
fun currentWindowAdaptiveInfo(supportPosture: Boolean = true): WindowAdaptiveInfo {
    val size = LocalWindowSize.current
    val density = LocalDensity.current
    val widthDp = if (density.density > 0f) size.width / density.density else 0f
    val heightDp = if (density.density > 0f) size.height / density.density else 0f
    // Posture is only available from platform adaptive hosts; keep the
    // parameter so callers can opt in without changing the source contract.
    return WindowAdaptiveInfo(
        WindowSizeClass.calculate(widthDp, heightDp),
        WindowPosture(),
    )
}

/** Convenience wrapper for code that only needs the size class. */
@Composable
fun calculateWindowSizeClass(): WindowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
