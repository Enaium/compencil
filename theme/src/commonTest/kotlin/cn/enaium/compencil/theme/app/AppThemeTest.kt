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

package cn.enaium.compencil.theme.app

import cn.enaium.compencil.fluent2.FluentColorScheme
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.fluent2.lightFluentColorScheme
import cn.enaium.compencil.material3.ColorScheme
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.darkColorScheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.theme.LocalSystemAppearance
import cn.enaium.compencil.theme.SystemAppearance
import cn.enaium.compencil.theme.ThemeMode
import cn.enaium.compencil.theme.ThemeState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class AppThemeTest {

    @Test
    fun materialDesignSystemFollowsThemeState() {
        val recomposer = Recomposer()
        try {
            val state = ThemeState(ThemeMode.Light)
            var design: DesignSystem? = null
            var scheme: ColorScheme? = null
            val scope = recomposer.createScope {
                AppTheme(DesignSystem.Material3, state, animateThemeChanges = false) {
                    design = LocalDesignSystem.current
                    scheme = MaterialTheme.colorScheme
                }
            }
            scope.recomposeNow()
            assertEquals(DesignSystem.Material3, design)
            assertEquals(lightColorScheme().primary, requireNotNull(scheme).primary)

            state.mode = ThemeMode.Dark
            recomposer.performRecompose()
            assertEquals(darkColorScheme().primary, requireNotNull(scheme).primary)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun fluentDesignSystemUsesIndependentTokens() {
        val recomposer = Recomposer()
        try {
            val state = ThemeState(ThemeMode.Light)
            var design: DesignSystem? = null
            var colors: FluentColorScheme? = null
            val scope = recomposer.createScope {
                AppTheme(DesignSystem.Fluent2, state, animateThemeChanges = false) {
                    design = LocalDesignSystem.current
                    colors = FluentTheme.colors
                }
            }
            scope.recomposeNow()
            assertEquals(DesignSystem.Fluent2, design)
            assertEquals(lightFluentColorScheme().brandBackground, requireNotNull(colors).brandBackground)

            state.mode = ThemeMode.Dark
            recomposer.performRecompose()
            assertEquals(darkFluentColorScheme().brandBackground, requireNotNull(colors).brandBackground)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun convenienceRootFollowsPlatformAppearanceInSystemMode() {
        val recomposer = Recomposer()
        try {
            var scheme: ColorScheme? = null
            val scope = recomposer.createScope {
                CompositionLocalProvider(
                    LocalSystemAppearance provides SystemAppearance.Dark,
                ) {
                    AppTheme(
                        designSystem = DesignSystem.Material3,
                        mode = ThemeMode.System,
                        animateThemeChanges = false,
                    ) {
                        scheme = MaterialTheme.colorScheme
                    }
                }
            }
            scope.recomposeNow()
            assertEquals(darkColorScheme().primary, requireNotNull(scheme).primary)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun convenienceRootAppliesModeChanges() {
        val recomposer = Recomposer()
        try {
            val mode = mutableStateOf(ThemeMode.Light)
            var scheme: ColorScheme? = null
            val scope = recomposer.createScope {
                AppTheme(
                    designSystem = DesignSystem.Material3,
                    mode = mode.value,
                    animateThemeChanges = false,
                ) {
                    scheme = MaterialTheme.colorScheme
                }
            }
            scope.recomposeNow()
            assertEquals(lightColorScheme().primary, requireNotNull(scheme).primary)

            mode.value = ThemeMode.Dark
            recomposer.performRecompose()
            assertEquals(darkColorScheme().primary, requireNotNull(scheme).primary)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun customSchemeIsNotReplacedByModeChanges() {
        val recomposer = Recomposer()
        try {
            val state = ThemeState(ThemeMode.Light)
            val custom = lightColorScheme(primary = cn.enaium.compencil.geometry.Color.Red)
            var seen: ColorScheme? = null
            val scope = recomposer.createScope {
                AppTheme(
                    designSystem = DesignSystem.Material3,
                    themeState = state,
                    materialColorScheme = custom,
                    animateThemeChanges = false,
                ) {
                    seen = MaterialTheme.colorScheme
                }
            }
            scope.recomposeNow()
            assertSame(custom, seen)
            state.mode = ThemeMode.Dark
            recomposer.performRecompose()
            assertSame(custom, seen)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }
}
