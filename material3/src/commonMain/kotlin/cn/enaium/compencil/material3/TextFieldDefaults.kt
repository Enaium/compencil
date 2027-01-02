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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember

/**
 * All color roles used by filled and outlined Material text fields.
 *
 * Use [TextFieldDefaults.colors] for filled fields and
 * [OutlinedTextFieldDefaults.colors] for outlined fields, then pass the result
 * through `copy` to override individual roles.
 */
data class TextFieldColors(
    val focusedTextColor: Color,
    val unfocusedTextColor: Color,
    val disabledTextColor: Color,
    val errorTextColor: Color,
    val focusedContainerColor: Color,
    val unfocusedContainerColor: Color,
    val disabledContainerColor: Color,
    val errorContainerColor: Color,
    val cursorColor: Color,
    val errorCursorColor: Color,
    val focusedIndicatorColor: Color,
    val unfocusedIndicatorColor: Color,
    val disabledIndicatorColor: Color,
    val errorIndicatorColor: Color,
    val focusedLabelColor: Color,
    val unfocusedLabelColor: Color,
    val disabledLabelColor: Color,
    val errorLabelColor: Color,
    val focusedPlaceholderColor: Color,
    val unfocusedPlaceholderColor: Color,
    val disabledPlaceholderColor: Color,
    val errorPlaceholderColor: Color,
    val focusedPrefixColor: Color,
    val unfocusedPrefixColor: Color,
    val disabledPrefixColor: Color,
    val errorPrefixColor: Color,
    val focusedSuffixColor: Color,
    val unfocusedSuffixColor: Color,
    val disabledSuffixColor: Color,
    val errorSuffixColor: Color,
    val focusedLeadingIconColor: Color,
    val unfocusedLeadingIconColor: Color,
    val disabledLeadingIconColor: Color,
    val errorLeadingIconColor: Color,
    val focusedTrailingIconColor: Color,
    val unfocusedTrailingIconColor: Color,
    val disabledTrailingIconColor: Color,
    val errorTrailingIconColor: Color,
    val focusedSupportingTextColor: Color,
    val unfocusedSupportingTextColor: Color,
    val disabledSupportingTextColor: Color,
    val errorSupportingTextColor: Color,
)

internal val ColorScheme.resolvedTextFieldColors: TextFieldColors
    get() = cachedTextFieldColors ?: buildTextFieldColors(this).also { cachedTextFieldColors = it }

internal val ColorScheme.resolvedOutlinedTextFieldColors: TextFieldColors
    get() = cachedOutlinedTextFieldColors ?: buildOutlinedTextFieldColors(this).also {
        cachedOutlinedTextFieldColors = it
    }

internal fun buildTextFieldColors(scheme: ColorScheme): TextFieldColors = TextFieldColors(
    focusedTextColor = scheme.onSurface,
    unfocusedTextColor = scheme.onSurface,
    disabledTextColor = scheme.onSurface.withAlpha(0.38f),
    errorTextColor = scheme.onSurface,
    focusedContainerColor = scheme.surfaceContainerHighest,
    unfocusedContainerColor = scheme.surfaceContainerHighest,
    disabledContainerColor = scheme.onSurface.withAlpha(0.04f),
    errorContainerColor = scheme.surfaceContainerHighest,
    cursorColor = scheme.primary,
    errorCursorColor = scheme.error,
    focusedIndicatorColor = scheme.primary,
    unfocusedIndicatorColor = scheme.onSurfaceVariant,
    disabledIndicatorColor = scheme.onSurface.withAlpha(0.38f),
    errorIndicatorColor = scheme.error,
    focusedLabelColor = scheme.primary,
    unfocusedLabelColor = scheme.onSurfaceVariant,
    disabledLabelColor = scheme.onSurface.withAlpha(0.38f),
    errorLabelColor = scheme.error,
    focusedPlaceholderColor = scheme.onSurfaceVariant,
    unfocusedPlaceholderColor = scheme.onSurfaceVariant,
    disabledPlaceholderColor = scheme.onSurface.withAlpha(0.38f),
    errorPlaceholderColor = scheme.onSurfaceVariant,
    focusedPrefixColor = scheme.onSurfaceVariant,
    unfocusedPrefixColor = scheme.onSurfaceVariant,
    disabledPrefixColor = scheme.onSurface.withAlpha(0.38f),
    errorPrefixColor = scheme.onSurfaceVariant,
    focusedSuffixColor = scheme.onSurfaceVariant,
    unfocusedSuffixColor = scheme.onSurfaceVariant,
    disabledSuffixColor = scheme.onSurface.withAlpha(0.38f),
    errorSuffixColor = scheme.onSurfaceVariant,
    focusedLeadingIconColor = scheme.onSurfaceVariant,
    unfocusedLeadingIconColor = scheme.onSurfaceVariant,
    disabledLeadingIconColor = scheme.onSurface.withAlpha(0.38f),
    errorLeadingIconColor = scheme.onSurfaceVariant,
    focusedTrailingIconColor = scheme.onSurfaceVariant,
    unfocusedTrailingIconColor = scheme.onSurfaceVariant,
    disabledTrailingIconColor = scheme.onSurface.withAlpha(0.38f),
    errorTrailingIconColor = scheme.error,
    focusedSupportingTextColor = scheme.onSurfaceVariant,
    unfocusedSupportingTextColor = scheme.onSurfaceVariant,
    disabledSupportingTextColor = scheme.onSurface.withAlpha(0.38f),
    errorSupportingTextColor = scheme.error,
)

internal fun buildOutlinedTextFieldColors(scheme: ColorScheme): TextFieldColors =
    buildTextFieldColors(scheme).copy(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        errorContainerColor = Color.Transparent,
        unfocusedIndicatorColor = scheme.outline,
        disabledIndicatorColor = scheme.onSurface.withAlpha(0.12f),
    )

/** Defaults for filled Material 3 text fields. */
object TextFieldDefaults {

    val shape: Shape
        @Composable get() = MaterialTheme.shapes.extraSmall

    @Composable
    fun colors(
        focusedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorTextColor: Color = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
        unfocusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
        disabledContainerColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.04f),
        errorContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
        cursorColor: Color = MaterialTheme.colorScheme.primary,
        errorCursorColor: Color = MaterialTheme.colorScheme.error,
        focusedIndicatorColor: Color = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledIndicatorColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorIndicatorColor: Color = MaterialTheme.colorScheme.error,
        focusedLabelColor: Color = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorLabelColor: Color = MaterialTheme.colorScheme.error,
        focusedPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledPlaceholderColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledPrefixColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledSuffixColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLeadingIconColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTrailingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedTrailingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledTrailingIconColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorTrailingIconColor: Color = MaterialTheme.colorScheme.error,
        focusedSupportingTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedSupportingTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledSupportingTextColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorSupportingTextColor: Color = MaterialTheme.colorScheme.error,
    ): TextFieldColors = TextFieldColors(
        focusedTextColor = focusedTextColor,
        unfocusedTextColor = unfocusedTextColor,
        disabledTextColor = disabledTextColor,
        errorTextColor = errorTextColor,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        errorContainerColor = errorContainerColor,
        cursorColor = cursorColor,
        errorCursorColor = errorCursorColor,
        focusedIndicatorColor = focusedIndicatorColor,
        unfocusedIndicatorColor = unfocusedIndicatorColor,
        disabledIndicatorColor = disabledIndicatorColor,
        errorIndicatorColor = errorIndicatorColor,
        focusedLabelColor = focusedLabelColor,
        unfocusedLabelColor = unfocusedLabelColor,
        disabledLabelColor = disabledLabelColor,
        errorLabelColor = errorLabelColor,
        focusedPlaceholderColor = focusedPlaceholderColor,
        unfocusedPlaceholderColor = unfocusedPlaceholderColor,
        disabledPlaceholderColor = disabledPlaceholderColor,
        errorPlaceholderColor = errorPlaceholderColor,
        focusedPrefixColor = focusedPrefixColor,
        unfocusedPrefixColor = unfocusedPrefixColor,
        disabledPrefixColor = disabledPrefixColor,
        errorPrefixColor = errorPrefixColor,
        focusedSuffixColor = focusedSuffixColor,
        unfocusedSuffixColor = unfocusedSuffixColor,
        disabledSuffixColor = disabledSuffixColor,
        errorSuffixColor = errorSuffixColor,
        focusedLeadingIconColor = focusedLeadingIconColor,
        unfocusedLeadingIconColor = unfocusedLeadingIconColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        errorLeadingIconColor = errorLeadingIconColor,
        focusedTrailingIconColor = focusedTrailingIconColor,
        unfocusedTrailingIconColor = unfocusedTrailingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        errorTrailingIconColor = errorTrailingIconColor,
        focusedSupportingTextColor = focusedSupportingTextColor,
        unfocusedSupportingTextColor = unfocusedSupportingTextColor,
        disabledSupportingTextColor = disabledSupportingTextColor,
        errorSupportingTextColor = errorSupportingTextColor,
    )
}

/** Defaults for outlined Material 3 text fields. */
object OutlinedTextFieldDefaults {

    val shape: Shape
        @Composable get() = MaterialTheme.shapes.extraSmall

    @Composable
    fun colors(
        focusedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor: Color = MaterialTheme.colorScheme.onSurface,
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorTextColor: Color = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor: Color = Color.Transparent,
        unfocusedContainerColor: Color = Color.Transparent,
        disabledContainerColor: Color = Color.Transparent,
        errorContainerColor: Color = Color.Transparent,
        cursorColor: Color = MaterialTheme.colorScheme.primary,
        errorCursorColor: Color = MaterialTheme.colorScheme.error,
        focusedIndicatorColor: Color = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor: Color = MaterialTheme.colorScheme.outline,
        disabledIndicatorColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.12f),
        errorIndicatorColor: Color = MaterialTheme.colorScheme.error,
        focusedLabelColor: Color = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorLabelColor: Color = MaterialTheme.colorScheme.error,
        focusedPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledPlaceholderColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorPlaceholderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledPrefixColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorPrefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledSuffixColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorSuffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLeadingIconColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorLeadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTrailingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedTrailingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledTrailingIconColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorTrailingIconColor: Color = MaterialTheme.colorScheme.error,
        focusedSupportingTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedSupportingTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledSupportingTextColor: Color = MaterialTheme.colorScheme.onSurface.withAlpha(0.38f),
        errorSupportingTextColor: Color = MaterialTheme.colorScheme.error,
    ): TextFieldColors = TextFieldDefaults.colors(
        focusedTextColor = focusedTextColor,
        unfocusedTextColor = unfocusedTextColor,
        disabledTextColor = disabledTextColor,
        errorTextColor = errorTextColor,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        errorContainerColor = errorContainerColor,
        cursorColor = cursorColor,
        errorCursorColor = errorCursorColor,
        focusedIndicatorColor = focusedIndicatorColor,
        unfocusedIndicatorColor = unfocusedIndicatorColor,
        disabledIndicatorColor = disabledIndicatorColor,
        errorIndicatorColor = errorIndicatorColor,
        focusedLabelColor = focusedLabelColor,
        unfocusedLabelColor = unfocusedLabelColor,
        disabledLabelColor = disabledLabelColor,
        errorLabelColor = errorLabelColor,
        focusedPlaceholderColor = focusedPlaceholderColor,
        unfocusedPlaceholderColor = unfocusedPlaceholderColor,
        disabledPlaceholderColor = disabledPlaceholderColor,
        errorPlaceholderColor = errorPlaceholderColor,
        focusedPrefixColor = focusedPrefixColor,
        unfocusedPrefixColor = unfocusedPrefixColor,
        disabledPrefixColor = disabledPrefixColor,
        errorPrefixColor = errorPrefixColor,
        focusedSuffixColor = focusedSuffixColor,
        unfocusedSuffixColor = unfocusedSuffixColor,
        disabledSuffixColor = disabledSuffixColor,
        errorSuffixColor = errorSuffixColor,
        focusedLeadingIconColor = focusedLeadingIconColor,
        unfocusedLeadingIconColor = unfocusedLeadingIconColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        errorLeadingIconColor = errorLeadingIconColor,
        focusedTrailingIconColor = focusedTrailingIconColor,
        unfocusedTrailingIconColor = unfocusedTrailingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
        errorTrailingIconColor = errorTrailingIconColor,
        focusedSupportingTextColor = focusedSupportingTextColor,
        unfocusedSupportingTextColor = unfocusedSupportingTextColor,
        disabledSupportingTextColor = disabledSupportingTextColor,
        errorSupportingTextColor = errorSupportingTextColor,
    )
}
