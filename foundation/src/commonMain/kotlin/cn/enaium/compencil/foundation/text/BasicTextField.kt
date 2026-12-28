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

package cn.enaium.compencil.foundation.text

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.foundation.text.input.TextFieldLineLimits
import cn.enaium.compencil.foundation.text.input.toUi
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalLayoutDirection
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.rememberTextFieldState

@Composable
fun BasicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush? = null,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
) = cn.enaium.compencil.ui.BasicTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    singleLine = singleLine,
    interactionSource = interactionSource,
    cursorColor = cursorColor,
    textColor = textColor,
    placeholder = placeholder,
    readOnly = readOnly,
    visualTransformation = visualTransformation,
    onTextLayout = onTextLayout,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    cursorBrush = cursorBrush,
    minLines = minLines,
    maxLines = maxLines,
    decorationBox = decorationBox,
)

@Composable
fun BasicTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush? = null,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
) = cn.enaium.compencil.ui.BasicTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    singleLine = singleLine,
    interactionSource = interactionSource,
    cursorColor = cursorColor,
    textColor = textColor,
    placeholder = placeholder,
    readOnly = readOnly,
    visualTransformation = visualTransformation,
    onTextLayout = onTextLayout,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    cursorBrush = cursorBrush,
    minLines = minLines,
    maxLines = maxLines,
    decorationBox = decorationBox,
)

/** Foundation text package entry point for the state-based text field. */
@Composable
fun BasicTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
    onKeyboardAction: KeyboardActionHandler? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) {
    val density = LocalDensity.current
    val engine = LocalTextEngine.current
    val layoutDirection = LocalLayoutDirection.current
    val lineHeight = remember(textStyle, density, engine, layoutDirection) {
        val lineHeightPx = TextMeasurer(engine, density, layoutDirection).measure(" ", textStyle).lineHeight
        Dp(lineHeightPx / density.density)
    }
    cn.enaium.compencil.ui.BasicTextField(
        state, modifier, enabled, textStyle, lineLimits.toUi(lineHeight), inputTransformation, outputTransformation,
        interactionSource, cursorColor, textColor, placeholder, onKeyboardAction, keyboardOptions,
        readOnly, visualTransformation, onTextLayout, keyboardActions, decorationBox,
    )
}

/**
 * Secure single-line text field that masks the visual value while keeping the
 * actual text in [state] for application logic.
 */
@Composable
fun BasicSecureTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    inputTransformation: InputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    onKeyboardAction: KeyboardActionHandler? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    readOnly: Boolean = false,
    mask: Char = '\u2022',
) = cn.enaium.compencil.ui.BasicTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    lineLimits = cn.enaium.compencil.ui.TextFieldLineLimits.SingleLine,
    interactionSource = interactionSource,
    cursorColor = cursorColor,
    textColor = textColor,
    placeholder = placeholder,
    inputTransformation = inputTransformation,
    keyboardActionHandler = onKeyboardAction,
    keyboardOptions = keyboardOptions,
    readOnly = readOnly,
    visualTransformation = PasswordVisualTransformation(mask),
    onTextLayout = onTextLayout,
)
