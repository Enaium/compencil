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

/**
 * The requested appearance policy.
 *
 * [System] follows the platform appearance supplied through
 * [LocalSystemAppearance][cn.enaium.compencil.theme.LocalSystemAppearance].
 */
enum class ThemeMode(val label: String) {
    Light("Light"),
    Dark("Dark"),
    System("System");

    /** Returns the next mode in the Light -> Dark -> System cycle. */
    fun next(): ThemeMode = when (this) {
        Light -> Dark
        Dark -> System
        System -> Light
    }

    /** Resolves this policy against the current system appearance. */
    fun isDark(systemAppearance: SystemAppearance): Boolean = when (this) {
        Light -> false
        Dark -> true
        System -> systemAppearance.isDark
    }
}
