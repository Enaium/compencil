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

import cn.enaium.compencil.animation.LinearEasing
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class MaterialThemeTest {

    @Test
    fun nestedThemeRestoresColorTypographyAndContent() {
        val recomposer = Recomposer()
        try {
            val light = lightColorScheme()
            val dark = darkColorScheme()
            val typography = Typography()
            var outerColors: ColorScheme? = null
            var outerText: TextStyle? = null
            var innerColors: ColorScheme? = null
            var restoredColors: ColorScheme? = null
            var restoredText: TextStyle? = null
            val scope = recomposer.createScope {
                MaterialTheme(light, typography) {
                    outerColors = MaterialTheme.colorScheme
                    outerText = LocalTextStyle.current
                    MaterialTheme(dark) {
                        innerColors = MaterialTheme.colorScheme
                    }
                    restoredColors = MaterialTheme.colorScheme
                    restoredText = LocalTextStyle.current
                }
            }
            scope.recomposeNow()
            assertSame(light, outerColors)
            assertEquals(typography.bodyLarge, outerText)
            assertSame(dark, innerColors)
            assertSame(light, restoredColors)
            assertEquals(typography.bodyLarge, restoredText)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun changingSchemeRecomposesThemeReaders() {
        val recomposer = Recomposer()
        try {
            val darkMode = mutableStateOf(false)
            var background: cn.enaium.compencil.geometry.Color? = null
            val scope = recomposer.createScope {
                val scheme = if (darkMode.value) darkColorScheme() else lightColorScheme()
                MaterialTheme(scheme) {
                    background = MaterialTheme.colorScheme.background
                }
            }
            scope.recomposeNow()
            assertEquals(lightColorScheme().background, background)

            darkMode.value = true
            recomposer.performRecompose()
            assertEquals(darkColorScheme().background, background)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun unthemedFallbackIsPlainWhiteAndBlack() {
        val recomposer = Recomposer()
        try {
            var scheme: ColorScheme? = null
            var themed: ColorScheme? = null
            var textColor: Color? = null
            val scope = recomposer.createScope {
                scheme = MaterialTheme.colorScheme
                textColor = cn.enaium.compencil.ui.LocalContentColor.current
                MaterialTheme {
                    themed = MaterialTheme.colorScheme
                }
            }
            scope.recomposeNow()
            val fallback = requireNotNull(scheme)
            assertEquals(Color.White, fallback.background)
            assertEquals(Color.White, fallback.surface)
            assertEquals(Color.White, fallback.surfaceContainer)
            assertEquals(Color.Black, fallback.onBackground)
            assertEquals(Color.Black, fallback.onSurface)
            assertNotEquals(lightColorScheme(), fallback)
            assertEquals(Color.Black, textColor)
            assertEquals(fallback, themed)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun materialThemeDefaultsInheritCurrentTokens() {
        val recomposer = Recomposer()
        try {
            val dark = darkColorScheme()
            val typography = Typography()
            val shapes = Shapes()
            var innerScheme: ColorScheme? = null
            var innerTypography: Typography? = null
            var innerShapes: Shapes? = null
            var innerTextStyle: TextStyle? = null
            var innerContentColor: Color? = null
            val scope = recomposer.createScope {
                MaterialTheme(dark, typography, shapes) {
                    MaterialTheme {
                        innerScheme = MaterialTheme.colorScheme
                        innerTypography = MaterialTheme.typography
                        innerShapes = MaterialTheme.shapes
                        innerTextStyle = LocalTextStyle.current
                        innerContentColor = cn.enaium.compencil.ui.LocalContentColor.current
                    }
                }
            }
            scope.recomposeNow()
            assertSame(dark, innerScheme)
            assertSame(typography, innerTypography)
            assertSame(shapes, innerShapes)
            assertEquals(typography.bodyLarge, innerTextStyle)
            assertEquals(dark.onBackground, innerContentColor)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }

    @Test
    fun colorSchemeInterpolationKeepsEndpointsExact() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        assertSame(light, lerpColorScheme(light, dark, 0f))
        assertSame(dark, lerpColorScheme(light, dark, 1f))
        val middle = lerpColorScheme(light, dark, 0.5f)
        assertNotEquals(light.primary, middle.primary)
        assertNotEquals(dark.primary, middle.primary)
    }

    @Test
    fun themeDefaultsTrackRequestedAppearance() {
        assertEquals(lightColorScheme().primary, MaterialThemeDefaults.colorScheme(darkTheme = false).primary)
        assertEquals(darkColorScheme().primary, MaterialThemeDefaults.colorScheme(darkTheme = true).primary)
    }

    @Test
    fun animatedSchemeInterpolatesAndSettlesOnTheTarget() {
        val dark = mutableStateOf(false)
        val light = lightColorScheme()
        val darkScheme = darkColorScheme()
        var scheme: ColorScheme? = null
        UiComposition().use { ui ->
            ui.setContent {
                scheme = animatedColorScheme(
                    targetValue = if (dark.value) darkScheme else light,
                    animationSpec = tween(100, LinearEasing),
                )
            }
            ui.render(1, 1)
            assertEquals(light.primary, requireNotNull(scheme).primary)

            dark.value = true
            ui.render(1, 1)
            ui.sendFrame(0)
            ui.sendFrame(50_000_000L)
            ui.render(1, 1)
            val middle = requireNotNull(scheme).primary
            assertNotEquals(light.primary, middle)
            assertNotEquals(darkScheme.primary, middle)

            ui.sendFrame(120_000_000L)
            ui.render(1, 1)
            assertEquals(darkScheme.primary, requireNotNull(scheme).primary)
        }
    }
}
