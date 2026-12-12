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

import cn.enaium.compencil.fluent2.AnimatedFluentTheme
import cn.enaium.compencil.fluent2.FluentColorScheme
import cn.enaium.compencil.fluent2.FluentDensity
import cn.enaium.compencil.fluent2.FluentRadii
import cn.enaium.compencil.fluent2.FluentSpacing
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.FluentThemeDefaults
import cn.enaium.compencil.fluent2.FluentTypography
import cn.enaium.compencil.material3.AnimatedTheme
import cn.enaium.compencil.material3.ColorScheme
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.MaterialThemeDefaults
import cn.enaium.compencil.material3.Shapes
import cn.enaium.compencil.material3.Typography
import cn.enaium.compencil.material3.dynamicDarkColorScheme
import cn.enaium.compencil.material3.dynamicLightColorScheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.theme.ThemeMode
import cn.enaium.compencil.theme.ThemeProvider
import cn.enaium.compencil.theme.ThemeState
import cn.enaium.compencil.theme.rememberThemeState

/**
 * Application theme root for a design-system-aware Compencil application.
 *
 * [themeState] is intentionally external so callers can drive Light/Dark/System
 * switching and nest a second theme with an independent state. Material 3 and
 * Fluent 2 tokens are never shared; selecting a design system chooses the
 * corresponding component tree as well as its token provider.
 */
@Composable
fun AppTheme(
    designSystem: DesignSystem = DesignSystem.Material3,
    themeState: ThemeState,
    dynamicColor: Boolean = false,
    materialColorScheme: ColorScheme? = null,
    materialTypography: Typography? = null,
    materialShapes: Shapes? = null,
    fluentColorScheme: FluentColorScheme? = null,
    fluentTypography: FluentTypography? = null,
    fluentSpacing: FluentSpacing? = null,
    fluentRadii: FluentRadii? = null,
    fluentDensity: FluentDensity = FluentDensity.Comfortable,
    animateThemeChanges: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = themeState.isDark
    val typography = materialTypography ?: remember { MaterialThemeDefaults.typography() }
    val shapes = materialShapes ?: remember { MaterialThemeDefaults.shapes() }
    val colors = materialColorScheme ?: remember(dark, dynamicColor) {
        if (dynamicColor) {
            if (dark) dynamicDarkColorScheme() else dynamicLightColorScheme()
        } else {
            MaterialThemeDefaults.colorScheme(dark)
        }
    }
    val fluentColors = fluentColorScheme ?: remember(dark) { FluentThemeDefaults.colors(dark) }
    val fluentType = fluentTypography ?: remember { FluentThemeDefaults.typography() }
    val fluentSpace = fluentSpacing ?: remember { FluentThemeDefaults.spacing() }
    val fluentRadius = fluentRadii ?: remember { FluentThemeDefaults.radii() }

    CompositionLocalProvider(LocalDesignSystem provides designSystem) {
        ThemeProvider(themeState) {
            when (designSystem) {
                DesignSystem.Material3 -> if (animateThemeChanges) {
                    AnimatedTheme(colors, typography, shapes, content = content)
                } else {
                    MaterialTheme(colors, typography, shapes, content)
                }

                DesignSystem.Fluent2 -> if (animateThemeChanges) {
                    AnimatedFluentTheme(
                        targetColorScheme = fluentColors,
                        typography = fluentType,
                        spacing = fluentSpace,
                        radii = fluentRadius,
                        density = fluentDensity,
                        content = content,
                    )
                } else {
                    FluentTheme(
                        fluentColors,
                        fluentType,
                        fluentSpace,
                        fluentRadius,
                        fluentDensity,
                        content,
                    )
                }
            }
        }
    }
}

/**
 * Convenience overload that creates and remembers a theme state for [mode].
 *
 * Use the overload taking a [ThemeState] when the application needs to drive
 * mode changes from its own UI.
 */
@Composable
fun AppTheme(
    designSystem: DesignSystem = DesignSystem.Material3,
    mode: ThemeMode = ThemeMode.System,
    animateThemeChanges: Boolean = true,
    content: @Composable () -> Unit,
) {
    val state = rememberThemeState(mode)
    SideEffect {
        if (state.mode != mode) state.mode = mode
    }
    AppTheme(
        designSystem = designSystem,
        themeState = state,
        animateThemeChanges = animateThemeChanges,
        content = content,
    )
}
