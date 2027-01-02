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

import cn.enaium.compencil.runtime.Immutable
import cn.enaium.compencil.runtime.ReadOnlyComposable

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import kotlin.concurrent.Volatile

/**
 * Material 3 color roles.
 */
@Immutable
data class ColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val outline: Color,
    val outlineVariant: Color,
    val surfaceTint: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val scrim: Color,
    val isLight: Boolean,
    val surfaceContainerHighest: Color = surfaceVariant,
    val surfaceContainerLow: Color = surfaceContainer,
    val surfaceDim: Color = surface,
    val surfaceBright: Color = surface,
    val surfaceContainerLowest: Color = surface,
    val primaryFixed: Color = primaryContainer,
    val onPrimaryFixed: Color = onPrimaryContainer,
    val primaryFixedDim: Color = primaryContainer,
    val onPrimaryFixedVariant: Color = onPrimaryContainer,
    val secondaryFixed: Color = secondaryContainer,
    val onSecondaryFixed: Color = onSecondaryContainer,
    val secondaryFixedDim: Color = secondaryContainer,
    val onSecondaryFixedVariant: Color = onSecondaryContainer,
    val tertiaryFixed: Color = tertiaryContainer,
    val onTertiaryFixed: Color = onTertiaryContainer,
    val tertiaryFixedDim: Color = tertiaryContainer,
    val onTertiaryFixedVariant: Color = onTertiaryContainer,
) {
    @Volatile internal var cachedTextFieldColors: TextFieldColors? = null
    @Volatile internal var cachedOutlinedTextFieldColors: TextFieldColors? = null
    @Volatile internal var cachedCheckboxColors: CheckboxColors? = null
    @Volatile internal var cachedRadioButtonColors: RadioButtonColors? = null
    @Volatile internal var cachedSwitchColors: SwitchColors? = null
    @Volatile internal var cachedSliderColors: SliderColors? = null
    @Volatile internal var cachedSegmentedButtonColors: SegmentedButtonColors? = null
    @Volatile internal var cachedButtonColors: ButtonColors? = null
    @Volatile internal var cachedFilledTonalButtonColors: ButtonColors? = null
    @Volatile internal var cachedOutlinedButtonColors: ButtonColors? = null
    @Volatile internal var cachedTextButtonColors: ButtonColors? = null
    @Volatile internal var cachedCardColors: CardColors? = null
    @Volatile internal var cachedElevatedCardColors: CardColors? = null
    @Volatile internal var cachedOutlinedCardColors: CardColors? = null
}

fun lightColorScheme(
    primary: Color = Color.parse("#6750A4"),
    onPrimary: Color = Color.White,
    primaryContainer: Color = Color.parse("#EADDFF"),
    onPrimaryContainer: Color = Color.parse("#21005D"),
    secondary: Color = Color.parse("#625B71"),
    onSecondary: Color = Color.White,
    secondaryContainer: Color = Color.parse("#E8DEF8"),
    onSecondaryContainer: Color = Color.parse("#1D192B"),
    tertiary: Color = Color.parse("#7D5260"),
    onTertiary: Color = Color.White,
    tertiaryContainer: Color = Color.parse("#FFD8E4"),
    onTertiaryContainer: Color = Color.parse("#31111D"),
    error: Color = Color.parse("#B3261E"),
    onError: Color = Color.White,
    errorContainer: Color = Color.parse("#F9DEDC"),
    onErrorContainer: Color = Color.parse("#410E0B"),
    background: Color = Color.parse("#FEF7FF"),
    onBackground: Color = Color.parse("#1D1B20"),
    surface: Color = Color.parse("#FEF7FF"),
    onSurface: Color = Color.parse("#1D1B20"),
    surfaceVariant: Color = Color.parse("#E7E0EC"),
    onSurfaceVariant: Color = Color.parse("#49454F"),
    surfaceContainer: Color = Color.parse("#F3EDF7"),
    surfaceContainerHigh: Color = Color.parse("#ECE6F0"),
    outline: Color = Color.parse("#79747E"),
    outlineVariant: Color = Color.parse("#CAC4D0"),
    surfaceTint: Color = primary,
    inverseSurface: Color = Color.parse("#313033"),
    inverseOnSurface: Color = Color.parse("#F4EFF4"),
    inversePrimary: Color = Color.parse("#D0BCFF"),
    scrim: Color = Color.Black,
    surfaceContainerHighest: Color = Color.parse("#E6E0E9"),
    surfaceContainerLow: Color = Color.parse("#F7F2FA"),
    surfaceDim: Color = Color.parse("#DED8E1"),
    surfaceBright: Color = Color.parse("#FEF7FF"),
    surfaceContainerLowest: Color = Color.White,
    primaryFixed: Color = Color.parse("#EADDFF"),
    onPrimaryFixed: Color = Color.parse("#21005D"),
    primaryFixedDim: Color = Color.parse("#D0BCFF"),
    onPrimaryFixedVariant: Color = Color.parse("#4F378B"),
    secondaryFixed: Color = Color.parse("#E8DEF8"),
    onSecondaryFixed: Color = Color.parse("#1D192B"),
    secondaryFixedDim: Color = Color.parse("#CCC2DC"),
    onSecondaryFixedVariant: Color = Color.parse("#4A4458"),
    tertiaryFixed: Color = Color.parse("#FFD8E4"),
    onTertiaryFixed: Color = Color.parse("#31111D"),
    tertiaryFixedDim: Color = Color.parse("#EFB8C8"),
    onTertiaryFixedVariant: Color = Color.parse("#633B48"),
): ColorScheme = ColorScheme(
    primary, onPrimary, primaryContainer, onPrimaryContainer,
    secondary, onSecondary, secondaryContainer, onSecondaryContainer,
    tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
    error, onError, errorContainer, onErrorContainer,
    background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
    surfaceContainer, surfaceContainerHigh, outline, outlineVariant, surfaceTint,
    inverseSurface, inverseOnSurface, inversePrimary, scrim, true, surfaceContainerHighest,
    surfaceContainerLow, surfaceDim, surfaceBright, surfaceContainerLowest,
    primaryFixed = primaryFixed,
    onPrimaryFixed = onPrimaryFixed,
    primaryFixedDim = primaryFixedDim,
    onPrimaryFixedVariant = onPrimaryFixedVariant,
    secondaryFixed = secondaryFixed,
    onSecondaryFixed = onSecondaryFixed,
    secondaryFixedDim = secondaryFixedDim,
    onSecondaryFixedVariant = onSecondaryFixedVariant,
    tertiaryFixed = tertiaryFixed,
    onTertiaryFixed = onTertiaryFixed,
    tertiaryFixedDim = tertiaryFixedDim,
    onTertiaryFixedVariant = onTertiaryFixedVariant,
)

fun darkColorScheme(
    primary: Color = Color.parse("#D0BCFF"),
    onPrimary: Color = Color.parse("#381E72"),
    primaryContainer: Color = Color.parse("#4F378B"),
    onPrimaryContainer: Color = Color.parse("#EADDFF"),
    secondary: Color = Color.parse("#CCC2DC"),
    onSecondary: Color = Color.parse("#332D41"),
    secondaryContainer: Color = Color.parse("#4A4458"),
    onSecondaryContainer: Color = Color.parse("#E8DEF8"),
    tertiary: Color = Color.parse("#EFB8C8"),
    onTertiary: Color = Color.parse("#492532"),
    tertiaryContainer: Color = Color.parse("#633B48"),
    onTertiaryContainer: Color = Color.parse("#FFD8E4"),
    error: Color = Color.parse("#F2B8B5"),
    onError: Color = Color.parse("#601410"),
    errorContainer: Color = Color.parse("#8C1D18"),
    onErrorContainer: Color = Color.parse("#F9DEDC"),
    background: Color = Color.parse("#141218"),
    onBackground: Color = Color.parse("#E6E0E9"),
    surface: Color = Color.parse("#141218"),
    onSurface: Color = Color.parse("#E6E0E9"),
    surfaceVariant: Color = Color.parse("#49454F"),
    onSurfaceVariant: Color = Color.parse("#CAC4D0"),
    surfaceContainer: Color = Color.parse("#211F26"),
    surfaceContainerHigh: Color = Color.parse("#2B2930"),
    outline: Color = Color.parse("#938F99"),
    outlineVariant: Color = Color.parse("#49454F"),
    surfaceTint: Color = primary,
    inverseSurface: Color = Color.parse("#E6E0E9"),
    inverseOnSurface: Color = Color.parse("#313033"),
    inversePrimary: Color = Color.parse("#6750A4"),
    scrim: Color = Color.Black,
    surfaceContainerHighest: Color = Color.parse("#36343B"),
    surfaceContainerLow: Color = Color.parse("#1D1B20"),
    surfaceDim: Color = Color.parse("#141218"),
    surfaceBright: Color = Color.parse("#3B383E"),
    surfaceContainerLowest: Color = Color.parse("#0F0D13"),
    primaryFixed: Color = Color.parse("#EADDFF"),
    onPrimaryFixed: Color = Color.parse("#21005D"),
    primaryFixedDim: Color = Color.parse("#D0BCFF"),
    onPrimaryFixedVariant: Color = Color.parse("#4F378B"),
    secondaryFixed: Color = Color.parse("#E8DEF8"),
    onSecondaryFixed: Color = Color.parse("#1D192B"),
    secondaryFixedDim: Color = Color.parse("#CCC2DC"),
    onSecondaryFixedVariant: Color = Color.parse("#4A4458"),
    tertiaryFixed: Color = Color.parse("#FFD8E4"),
    onTertiaryFixed: Color = Color.parse("#31111D"),
    tertiaryFixedDim: Color = Color.parse("#EFB8C8"),
    onTertiaryFixedVariant: Color = Color.parse("#633B48"),
): ColorScheme = ColorScheme(
    primary, onPrimary, primaryContainer, onPrimaryContainer,
    secondary, onSecondary, secondaryContainer, onSecondaryContainer,
    tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
    error, onError, errorContainer, onErrorContainer,
    background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant,
    surfaceContainer, surfaceContainerHigh, outline, outlineVariant, surfaceTint,
    inverseSurface, inverseOnSurface, inversePrimary, scrim, false, surfaceContainerHighest,
    surfaceContainerLow, surfaceDim, surfaceBright, surfaceContainerLowest,
    primaryFixed = primaryFixed,
    onPrimaryFixed = onPrimaryFixed,
    primaryFixedDim = primaryFixedDim,
    onPrimaryFixedVariant = onPrimaryFixedVariant,
    secondaryFixed = secondaryFixed,
    onSecondaryFixed = onSecondaryFixed,
    secondaryFixedDim = secondaryFixedDim,
    onSecondaryFixedVariant = onSecondaryFixedVariant,
    tertiaryFixed = tertiaryFixed,
    onTertiaryFixed = onTertiaryFixed,
    tertiaryFixedDim = tertiaryFixedDim,
    onTertiaryFixedVariant = onTertiaryFixedVariant,
)

private fun textStyle(size: Int, lineHeight: Int, weight: FontWeight): TextStyle = TextStyle(
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

data class Typography(
    val displayLarge: TextStyle = textStyle(57, 64, FontWeight.Normal),
    val displayMedium: TextStyle = textStyle(45, 52, FontWeight.Normal),
    val displaySmall: TextStyle = textStyle(36, 44, FontWeight.Normal),
    val headlineLarge: TextStyle = textStyle(32, 40, FontWeight.Normal),
    val headlineMedium: TextStyle = textStyle(28, 36, FontWeight.Normal),
    val headlineSmall: TextStyle = textStyle(24, 32, FontWeight.Normal),
    val titleLarge: TextStyle = textStyle(22, 28, FontWeight.Normal),
    val titleMedium: TextStyle = textStyle(16, 24, FontWeight.Medium),
    val titleSmall: TextStyle = textStyle(14, 20, FontWeight.Medium),
    val bodyLarge: TextStyle = textStyle(16, 24, FontWeight.Normal),
    val bodyMedium: TextStyle = textStyle(14, 20, FontWeight.Normal),
    val bodySmall: TextStyle = textStyle(12, 16, FontWeight.Normal),
    val labelLarge: TextStyle = textStyle(14, 20, FontWeight.Medium),
    val labelMedium: TextStyle = textStyle(12, 16, FontWeight.Medium),
    val labelSmall: TextStyle = textStyle(11, 16, FontWeight.Medium),
)

data class Shapes(
    val extraSmall: Shape = RoundedCornerShape(4.dp),
    val small: Shape = RoundedCornerShape(8.dp),
    val medium: Shape = RoundedCornerShape(12.dp),
    val large: Shape = RoundedCornerShape(16.dp),
    val extraLarge: Shape = RoundedCornerShape(28.dp),
)

val LocalColorScheme = staticCompositionLocalOf { lightColorScheme() }
val LocalTypography = staticCompositionLocalOf { Typography() }
val LocalShapes = staticCompositionLocalOf { Shapes() }

object MaterialTheme {

    val colorScheme: ColorScheme
        @ReadOnlyComposable @Composable inline get() = LocalColorScheme.current

    val typography: Typography
        @ReadOnlyComposable @Composable inline get() = LocalTypography.current

    val shapes: Shapes
        @ReadOnlyComposable @Composable inline get() = LocalShapes.current

    val motionScheme: MotionScheme
        @ReadOnlyComposable @Composable inline get() = LocalMotionScheme.current

    val contentColor: Color
        @ReadOnlyComposable @Composable inline get() = LocalContentColor.current

    /** Applies the provided tokens, or inherits the tokens already in scope. */
    @Composable
    operator fun invoke(
        colorScheme: ColorScheme = MaterialTheme.colorScheme,
        typography: Typography = MaterialTheme.typography,
        shapes: Shapes = MaterialTheme.shapes,
        content: @Composable () -> Unit,
    ) {
        materialThemeTokens(colorScheme, typography, shapes, LocalMotionScheme.current, content)
    }
}

/** Shares the theme token locals, including the optional motion scheme. */
@Composable
internal fun materialThemeTokens(
    colorScheme: ColorScheme,
    typography: Typography,
    shapes: Shapes,
    motionScheme: MotionScheme,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalColorScheme provides colorScheme,
        LocalTypography provides typography,
        LocalShapes provides shapes,
        LocalMotionScheme provides motionScheme,
        LocalTextStyle provides typography.bodyLarge,
        LocalContentColor provides colorScheme.onBackground,
    ) {
        content()
    }
}
