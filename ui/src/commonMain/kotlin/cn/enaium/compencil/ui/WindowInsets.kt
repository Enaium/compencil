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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/**
 * Platform window insets in surface-local physical pixels.
 *
 * The host keeps the surface at its full size and publishes these values to the
 * composition. System-bar padding consumed by the host is already excluded.
 * UI code can therefore move a keyboard-aware composer without resizing the
 * native window or recreating its swapchain.
 */
data class WindowInsets(
    val systemBars: InsetsPx = InsetsPx.Zero,
    val ime: InsetsPx = InsetsPx.Zero,
    val displayCutout: InsetsPx = InsetsPx.Zero,
) {
    /** The drawing area after status bars, navigation bars, notches and the IME. */
    fun safeDrawing(): InsetsPx = InsetsPx(
        maxOf(systemBars.left, ime.left, displayCutout.left),
        maxOf(systemBars.top, ime.top, displayCutout.top),
        maxOf(systemBars.right, ime.right, displayCutout.right),
        maxOf(systemBars.bottom, ime.bottom, displayCutout.bottom),
    )
}

/** The window insets most recently published by the platform host. */
val LocalWindowInsets = staticCompositionLocalOf { WindowInsets() }

/** The current surface size in physical pixels, updated before each recomposition. */
val LocalWindowSize = staticCompositionLocalOf { IntSize.Zero }

/**
 * Moves a bottom-anchored component just above the software keyboard.
 *
 * This is a local composer policy; it never changes the root constraints or
 * translates the whole screen. Screens with a bottom navigation bar should
 * hide that bar while the IME is visible (the keyboard covers it anyway) and
 * apply this modifier to the composer only.
 */
@Composable
fun Modifier.imeAnchored(): Modifier {
    val bottom = LocalWindowInsets.current.ime.bottom
    if (bottom <= 0f) return this
    val density = LocalDensity.current
    return offset(y = with(density) { (-bottom).toDp() })
}
