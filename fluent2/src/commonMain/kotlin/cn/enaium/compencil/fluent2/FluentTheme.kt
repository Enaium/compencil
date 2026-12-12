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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle

data class FluentColorScheme(
    val brandBackground: Color,
    val brandBackgroundHover: Color,
    val brandBackgroundPressed: Color,
    val brandForeground: Color,
    val onBrand: Color,
    val neutralBackground1: Color,
    val neutralBackground2: Color,
    val neutralBackground3: Color,
    val neutralBackgroundHover: Color,
    val neutralBackgroundPressed: Color,
    val neutralBackgroundDisabled: Color,
    val neutralForeground1: Color,
    val neutralForeground2: Color,
    val neutralForeground3: Color,
    val neutralForegroundDisabled: Color,
    val neutralStroke1: Color,
    val neutralStroke2: Color,
    val strokeFocus: Color,
    val subtleBackgroundHover: Color,
    val subtleBackgroundPressed: Color,
    val statusDangerBackground: Color,
    val statusDangerForeground: Color,
    val statusSuccessBackground: Color,
    val statusSuccessForeground: Color,
    val statusWarningBackground: Color,
    val statusWarningForeground: Color,
    val shadow: Color,
    val isLight: Boolean,
    val neutralStrokeAccessible: Color = neutralForeground3,
    val neutralStrokeDisabled: Color = neutralStroke2,
    val neutralBackgroundSelected: Color = neutralBackgroundPressed,
    val statusDangerBorder: Color = statusDangerForeground,
    val statusWarningBorder: Color = statusWarningForeground,
    val statusSuccessBorder: Color = statusSuccessForeground,
    val fieldErrorBorder: Color = statusDangerForeground,
    val fieldErrorForeground: Color = statusDangerForeground,
    val compoundBrandHover: Color = brandBackgroundHover,
    val compoundBrandPressed: Color = brandBackgroundPressed,
    val neutralForegroundInverted: Color = onBrand,
)

fun lightFluentColorScheme(): FluentColorScheme = FluentColorScheme(
    brandBackground = Color.parse("#0F6CBD"),
    brandBackgroundHover = Color.parse("#115EA3"),
    brandBackgroundPressed = Color.parse("#0C3B5E"),
    brandForeground = Color.parse("#0F6CBD"),
    onBrand = Color.White,
    neutralBackground1 = Color.parse("#FFFFFF"),
    neutralBackground2 = Color.parse("#FAFAFA"),
    neutralBackground3 = Color.parse("#F5F5F5"),
    neutralBackgroundHover = Color.parse("#F5F5F5"),
    neutralBackgroundPressed = Color.parse("#EBEBEB"),
    neutralBackgroundDisabled = Color.parse("#F0F0F0"),
    neutralForeground1 = Color.parse("#242424"),
    neutralForeground2 = Color.parse("#424242"),
    neutralForeground3 = Color.parse("#616161"),
    neutralForegroundDisabled = Color.parse("#BDBDBD"),
    neutralStroke1 = Color.parse("#D1D1D1"),
    neutralStroke2 = Color.parse("#E0E0E0"),
    strokeFocus = Color.parse("#0F6CBD"),
    subtleBackgroundHover = Color.parse("#F5F5F5"),
    subtleBackgroundPressed = Color.parse("#EBEBEB"),
    statusDangerBackground = Color.parse("#FDF3F4"),
    statusDangerForeground = Color.parse("#B10E1C"),
    statusSuccessBackground = Color.parse("#F1FAF1"),
    statusSuccessForeground = Color.parse("#0E700E"),
    statusWarningBackground = Color.parse("#FFF9F5"),
    statusWarningForeground = Color.parse("#BC4B09"),
    shadow = Color(0x33000000u),
    isLight = true,
    statusDangerBorder = Color.parse("#EEACB2"),
    statusWarningBorder = Color.parse("#FDCFB4"),
    statusSuccessBorder = Color.parse("#9FD89F"),
    fieldErrorBorder = Color.parse("#D13438"),
    fieldErrorForeground = Color.parse("#BC2F32"),
    compoundBrandPressed = Color.parse("#0F548C"),
)

fun darkFluentColorScheme(): FluentColorScheme = FluentColorScheme(
    brandBackground = Color.parse("#115EA3"),
    brandBackgroundHover = Color.parse("#0F6CBD"),
    brandBackgroundPressed = Color.parse("#0C3B5E"),
    brandForeground = Color.parse("#479EF5"),
    onBrand = Color.White,
    neutralBackground1 = Color.parse("#1F1F1F"),
    neutralBackground2 = Color.parse("#141414"),
    neutralBackground3 = Color.parse("#292929"),
    neutralBackgroundHover = Color.parse("#333333"),
    neutralBackgroundPressed = Color.parse("#3D3D3D"),
    neutralBackgroundDisabled = Color.parse("#2B2B2B"),
    neutralForeground1 = Color.White,
    neutralForeground2 = Color.parse("#D6D6D6"),
    neutralForeground3 = Color.parse("#ADADAD"),
    neutralForegroundDisabled = Color.parse("#5C5C5C"),
    neutralStroke1 = Color.parse("#666666"),
    neutralStroke2 = Color.parse("#525252"),
    strokeFocus = Color.parse("#479EF5"),
    subtleBackgroundHover = Color.parse("#333333"),
    subtleBackgroundPressed = Color.parse("#3D3D3D"),
    statusDangerBackground = Color.parse("#3B0509"),
    statusDangerForeground = Color.parse("#DC626D"),
    statusSuccessBackground = Color.parse("#052505"),
    statusSuccessForeground = Color.parse("#54B054"),
    statusWarningBackground = Color.parse("#4A1E04"),
    statusWarningForeground = Color.parse("#F98845"),
    shadow = Color(0x66000000u),
    isLight = false,
    neutralStrokeDisabled = Color.parse("#424242"),
    neutralBackgroundSelected = Color.parse("#383838"),
    statusDangerBorder = Color.parse("#C50F1F"),
    statusWarningBorder = Color.parse("#F7630C"),
    statusSuccessBorder = Color.parse("#107C10"),
    fieldErrorBorder = Color.parse("#E37D80"),
    fieldErrorForeground = Color.parse("#E37D80"),
    compoundBrandHover = Color.parse("#62ABF5"),
    compoundBrandPressed = Color.parse("#2886DE"),
    neutralForegroundInverted = Color.parse("#242424"),
)

private fun fluentStyle(size: Int, lineHeight: Int, weight: FontWeight): TextStyle = TextStyle(
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

data class FluentTypography(
    val caption1: TextStyle = fluentStyle(12, 16, FontWeight.Normal),
    val body1: TextStyle = fluentStyle(14, 20, FontWeight.Normal),
    val body1Strong: TextStyle = fluentStyle(14, 20, FontWeight.SemiBold),
    val subtitle2: TextStyle = fluentStyle(16, 22, FontWeight.SemiBold),
    val subtitle1: TextStyle = fluentStyle(20, 26, FontWeight.SemiBold),
    val title3: TextStyle = fluentStyle(24, 32, FontWeight.SemiBold),
    val title2: TextStyle = fluentStyle(28, 36, FontWeight.SemiBold),
    val title1: TextStyle = fluentStyle(32, 40, FontWeight.SemiBold),
    val largeTitle: TextStyle = fluentStyle(40, 52, FontWeight.SemiBold),
    val display: TextStyle = fluentStyle(68, 92, FontWeight.SemiBold),
)

data class FluentSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val s: Dp = 8.dp,
    val m: Dp = 12.dp,
    val l: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
)

data class FluentRadii(
    val none: Dp = 0.dp,
    val small: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val large: Dp = 12.dp,
    val xlarge: Dp = 16.dp,
    val circular: Dp = 1000.dp,
)

enum class FluentDensity {
    Comfortable,
    Compact,
}

val LocalFluentColors = staticCompositionLocalOf { lightFluentColorScheme() }
val LocalFluentTypography = staticCompositionLocalOf { FluentTypography() }
val LocalFluentSpacing = staticCompositionLocalOf { FluentSpacing() }
val LocalFluentRadii = staticCompositionLocalOf { FluentRadii() }
val LocalFluentDensity = staticCompositionLocalOf { FluentDensity.Comfortable }

object FluentTheme {

    val colors: FluentColorScheme
        @Composable get() = LocalFluentColors.current

    val typography: FluentTypography
        @Composable get() = LocalFluentTypography.current

    val spacing: FluentSpacing
        @Composable get() = LocalFluentSpacing.current

    val radii: FluentRadii
        @Composable get() = LocalFluentRadii.current

    val density: FluentDensity
        @Composable get() = LocalFluentDensity.current

    @Composable
    operator fun invoke(
        colorScheme: FluentColorScheme = lightFluentColorScheme(),
        typography: FluentTypography = FluentTypography(),
        spacing: FluentSpacing = FluentSpacing(),
        radii: FluentRadii = FluentRadii(),
        density: FluentDensity = FluentDensity.Comfortable,
        content: @Composable () -> Unit,
    ) {
        CompositionLocalProvider(
            LocalFluentColors provides colorScheme,
            LocalFluentTypography provides typography,
            LocalFluentSpacing provides spacing,
            LocalFluentRadii provides radii,
            LocalFluentDensity provides density,
            LocalTextStyle provides typography.body1,
            LocalContentColor provides colorScheme.neutralForeground1,
        ) {
            content()
        }
    }
}
