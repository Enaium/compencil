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
import cn.enaium.compencil.ui.KeyboardOptions
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.OutputTransformation
import cn.enaium.compencil.ui.TextFieldLineLimits
import cn.enaium.compencil.ui.TextFieldState
import cn.enaium.compencil.ui.rememberTextFieldState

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
) = cn.enaium.compencil.ui.BasicTextField(
    state, modifier, enabled, textStyle, lineLimits, inputTransformation, outputTransformation,
    interactionSource, cursorColor, textColor, placeholder, keyboardActionHandler, keyboardOptions,
)
