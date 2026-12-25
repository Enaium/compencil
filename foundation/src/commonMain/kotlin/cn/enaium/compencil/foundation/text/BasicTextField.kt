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
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.InputTransformation
import cn.enaium.compencil.ui.KeyboardActionHandler
import cn.enaium.compencil.ui.KeyboardActions
import cn.enaium.compencil.ui.KeyboardOptions
import cn.enaium.compencil.ui.KeyboardType
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.OutputTransformation
import cn.enaium.compencil.ui.PasswordVisualTransformation
import cn.enaium.compencil.ui.TextFieldLineLimits
import cn.enaium.compencil.ui.TextFieldState
import cn.enaium.compencil.ui.VisualTransformation
import cn.enaium.compencil.ui.rememberTextFieldState
import cn.enaium.compencil.graphics.text.TextLayoutResult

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
    keyboardActionHandler: KeyboardActionHandler? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) = cn.enaium.compencil.ui.BasicTextField(
    state, modifier, enabled, textStyle, lineLimits, inputTransformation, outputTransformation,
    interactionSource, cursorColor, textColor, placeholder, keyboardActionHandler, keyboardOptions,
    readOnly, visualTransformation, onTextLayout, keyboardActions, decorationBox,
)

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
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    keyboardActionHandler: KeyboardActionHandler? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    readOnly: Boolean = false,
    mask: Char = '\u2022',
) = cn.enaium.compencil.ui.BasicTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    lineLimits = TextFieldLineLimits.SingleLine,
    interactionSource = interactionSource,
    cursorColor = cursorColor,
    textColor = textColor,
    placeholder = placeholder,
    keyboardActionHandler = keyboardActionHandler,
    keyboardOptions = keyboardOptions,
    readOnly = readOnly,
    visualTransformation = PasswordVisualTransformation(mask),
    onTextLayout = onTextLayout,
)
