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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemeStateTest {

    @Test
    fun modeResolvesAgainstSystemAppearance() {
        val state = ThemeState(ThemeMode.System, SystemAppearance.Light)
        assertFalse(state.isDark)
        state.systemAppearance = SystemAppearance.Dark
        assertTrue(state.isDark)

        state.mode = ThemeMode.Light
        assertFalse(state.isDark)
        state.mode = ThemeMode.Dark
        assertTrue(state.isDark)
    }

    @Test
    fun cycleVisitsEveryMode() {
        val state = ThemeState(ThemeMode.Light)
        state.cycle()
        assertEquals(ThemeMode.Dark, state.mode)
        state.cycle()
        assertEquals(ThemeMode.System, state.mode)
        state.cycle()
        assertEquals(ThemeMode.Light, state.mode)
    }

    @Test
    fun modePolicyIgnoresSystemForExplicitModes() {
        val darkSystem = SystemAppearance.Dark
        assertFalse(ThemeMode.Light.isDark(darkSystem))
        assertTrue(ThemeMode.Dark.isDark(SystemAppearance.Light))
        assertTrue(ThemeMode.System.isDark(darkSystem))
    }
}
