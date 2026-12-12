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

import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ThemeProviderTest {

    @Test
    fun nestedProvidersRestoreTheOuterState() {
        val recomposer = Recomposer()
        try {
            val outer = ThemeState(ThemeMode.Dark)
            val inner = ThemeState(ThemeMode.Light)
            var outerState: ThemeState? = null
            var outerMode: ThemeMode? = null
            var innerState: ThemeState? = null
            var restored: ThemeState? = null
            val scope = recomposer.createScope {
                ThemeProvider(outer) {
                    outerState = LocalThemeState.current
                    outerMode = LocalThemeMode.current
                    ThemeProvider(inner) {
                        innerState = LocalThemeState.current
                    }
                    restored = LocalThemeState.current
                }
            }
            scope.recomposeNow()
            assertSame(outer, outerState)
            assertEquals(ThemeMode.Dark, outerMode)
            assertSame(inner, innerState)
            assertSame(outer, restored)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun rememberedStateFollowsSystemAppearance() {
        val recomposer = Recomposer()
        try {
            val appearance = mutableStateOf(SystemAppearance.Light)
            var state: ThemeState? = null
            val scope = recomposer.createScope {
                CompositionLocalProvider(LocalSystemAppearance provides appearance.value) {
                    state = rememberThemeState(ThemeMode.System)
                }
            }
            scope.recomposeNow()
            assertFalse(requireNotNull(state).isDark)

            appearance.value = SystemAppearance.Dark
            assertTrue(recomposer.performRecompose())
            assertTrue(requireNotNull(state).isDark)

            appearance.value = SystemAppearance.Light
            recomposer.performRecompose()
            assertFalse(requireNotNull(state).isDark)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }
}
