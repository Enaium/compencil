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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.animateValueAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.runtime.Composable

private val DefaultTypography = FluentTypography()
private val DefaultSpacing = FluentSpacing()
private val DefaultRadii = FluentRadii()

/** Animates every Fluent color token to [targetValue] on a single timeline. */
@Composable
fun animatedFluentColorScheme(
    targetValue: FluentColorScheme,
    animationSpec: AnimationSpec = tween(350),
): FluentColorScheme =
    animateValueAsState(targetValue, animationSpec, ::lerpFluentColorScheme).value

/** A [FluentTheme] whose colors follow [targetColorScheme] with animation. */
@Composable
fun AnimatedFluentTheme(
    targetColorScheme: FluentColorScheme,
    typography: FluentTypography = DefaultTypography,
    spacing: FluentSpacing = DefaultSpacing,
    radii: FluentRadii = DefaultRadii,
    density: FluentDensity = FluentDensity.Comfortable,
    animationSpec: AnimationSpec = tween(350),
    content: @Composable () -> Unit,
) {
    val colors = animatedFluentColorScheme(targetColorScheme, animationSpec)
    FluentTheme(
        colorScheme = colors,
        typography = typography,
        spacing = spacing,
        radii = radii,
        density = density,
        content = content,
    )
}

/** Interpolates all color tokens in `[start]..[stop]`. */
fun lerpFluentColorScheme(
    start: FluentColorScheme,
    stop: FluentColorScheme,
    fraction: Float,
): FluentColorScheme {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop
    return FluentColorScheme(
        brandBackground = lerp(start.brandBackground, stop.brandBackground, fraction),
        brandBackgroundHover = lerp(start.brandBackgroundHover, stop.brandBackgroundHover, fraction),
        brandBackgroundPressed = lerp(start.brandBackgroundPressed, stop.brandBackgroundPressed, fraction),
        brandForeground = lerp(start.brandForeground, stop.brandForeground, fraction),
        onBrand = lerp(start.onBrand, stop.onBrand, fraction),
        neutralBackground1 = lerp(start.neutralBackground1, stop.neutralBackground1, fraction),
        neutralBackground2 = lerp(start.neutralBackground2, stop.neutralBackground2, fraction),
        neutralBackground3 = lerp(start.neutralBackground3, stop.neutralBackground3, fraction),
        neutralBackgroundHover = lerp(start.neutralBackgroundHover, stop.neutralBackgroundHover, fraction),
        neutralBackgroundPressed = lerp(start.neutralBackgroundPressed, stop.neutralBackgroundPressed, fraction),
        neutralBackgroundDisabled = lerp(start.neutralBackgroundDisabled, stop.neutralBackgroundDisabled, fraction),
        neutralForeground1 = lerp(start.neutralForeground1, stop.neutralForeground1, fraction),
        neutralForeground2 = lerp(start.neutralForeground2, stop.neutralForeground2, fraction),
        neutralForeground3 = lerp(start.neutralForeground3, stop.neutralForeground3, fraction),
        neutralForegroundDisabled = lerp(start.neutralForegroundDisabled, stop.neutralForegroundDisabled, fraction),
        neutralStroke1 = lerp(start.neutralStroke1, stop.neutralStroke1, fraction),
        neutralStroke2 = lerp(start.neutralStroke2, stop.neutralStroke2, fraction),
        strokeFocus = lerp(start.strokeFocus, stop.strokeFocus, fraction),
        subtleBackgroundHover = lerp(start.subtleBackgroundHover, stop.subtleBackgroundHover, fraction),
        subtleBackgroundPressed = lerp(start.subtleBackgroundPressed, stop.subtleBackgroundPressed, fraction),
        statusDangerBackground = lerp(start.statusDangerBackground, stop.statusDangerBackground, fraction),
        statusDangerForeground = lerp(start.statusDangerForeground, stop.statusDangerForeground, fraction),
        statusSuccessBackground = lerp(start.statusSuccessBackground, stop.statusSuccessBackground, fraction),
        statusSuccessForeground = lerp(start.statusSuccessForeground, stop.statusSuccessForeground, fraction),
        statusWarningBackground = lerp(start.statusWarningBackground, stop.statusWarningBackground, fraction),
        statusWarningForeground = lerp(start.statusWarningForeground, stop.statusWarningForeground, fraction),
        shadow = lerp(start.shadow, stop.shadow, fraction),
        isLight = if (fraction < 0.5f) start.isLight else stop.isLight,
        neutralStrokeAccessible = lerp(start.neutralStrokeAccessible, stop.neutralStrokeAccessible, fraction),
        neutralStrokeDisabled = lerp(start.neutralStrokeDisabled, stop.neutralStrokeDisabled, fraction),
        neutralBackgroundSelected = lerp(start.neutralBackgroundSelected, stop.neutralBackgroundSelected, fraction),
        statusDangerBorder = lerp(start.statusDangerBorder, stop.statusDangerBorder, fraction),
        statusWarningBorder = lerp(start.statusWarningBorder, stop.statusWarningBorder, fraction),
        statusSuccessBorder = lerp(start.statusSuccessBorder, stop.statusSuccessBorder, fraction),
        fieldErrorBorder = lerp(start.fieldErrorBorder, stop.fieldErrorBorder, fraction),
        fieldErrorForeground = lerp(start.fieldErrorForeground, stop.fieldErrorForeground, fraction),
        compoundBrandHover = lerp(start.compoundBrandHover, stop.compoundBrandHover, fraction),
        compoundBrandPressed = lerp(start.compoundBrandPressed, stop.compoundBrandPressed, fraction),
        neutralForegroundInverted = lerp(
            start.neutralForegroundInverted,
            stop.neutralForegroundInverted,
            fraction,
        ),
    )
}
