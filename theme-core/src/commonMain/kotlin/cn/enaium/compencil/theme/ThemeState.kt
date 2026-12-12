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

package cn.enaium.compencil.theme

import cn.enaium.compencil.runtime.mutableStateOf

/**
 * Observable application theme policy.
 *
 * State is scoped to one composition tree, so separate windows and nested
 * providers never share a global theme. Design-system tokens are intentionally
 * not stored here; each design system owns its own token locals.
 */
class ThemeState(
    initialMode: ThemeMode = ThemeMode.System,
    initialSystemAppearance: SystemAppearance = SystemAppearance.Light,
) {

    var mode by mutableStateOf(initialMode)

    var systemAppearance by mutableStateOf(initialSystemAppearance)

    /** The resolved dark/light appearance after applying [mode]. */
    val isDark: Boolean get() = mode.isDark(systemAppearance)

    /** Advances Light -> Dark -> System -> Light. */
    fun cycle() {
        mode = mode.next()
    }

    /** Sets [mode] without changing the system appearance snapshot. */
    fun applyMode(next: ThemeMode) {
        mode = next
    }
}
