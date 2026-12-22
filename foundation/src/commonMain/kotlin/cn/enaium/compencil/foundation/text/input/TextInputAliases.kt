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

package cn.enaium.compencil.foundation.text.input

import cn.enaium.compencil.ui.allCaps as uiAllCaps
import cn.enaium.compencil.ui.byValue as uiByValue
import cn.enaium.compencil.ui.maxLengthReject as uiMaxLengthReject
import cn.enaium.compencil.ui.maxLengthTrim as uiMaxLengthTrim
import cn.enaium.compencil.ui.then as uiThen

/** Foundation-package aliases for the state-based text input API. */
typealias TextFieldState = cn.enaium.compencil.ui.TextFieldState
typealias TextFieldBuffer = cn.enaium.compencil.ui.TextFieldBuffer
typealias InputTransformation = cn.enaium.compencil.ui.InputTransformation
typealias OutputTransformation = cn.enaium.compencil.ui.OutputTransformation
typealias TextFieldLineLimits = cn.enaium.compencil.ui.TextFieldLineLimits
typealias KeyboardActionHandler = cn.enaium.compencil.ui.KeyboardActionHandler
 typealias KeyboardOptions = cn.enaium.compencil.ui.KeyboardOptions
 typealias ImeAction = cn.enaium.compencil.ui.ImeAction
typealias VisualTransformation = cn.enaium.compencil.ui.VisualTransformation
typealias PasswordVisualTransformation = cn.enaium.compencil.ui.PasswordVisualTransformation
typealias TransformedText = cn.enaium.compencil.ui.TransformedText
typealias OffsetMapping = cn.enaium.compencil.ui.OffsetMapping

fun TextFieldState.setTextAndPlaceCursorAtEndCompat(text: String) = setTextAndPlaceCursorAtEnd(text)


@cn.enaium.compencil.runtime.Composable
fun rememberTextFieldState(
    initialText: String = "",
    initialSelection: cn.enaium.compencil.ui.TextRange = cn.enaium.compencil.ui.TextRange(initialText.length),
): TextFieldState = cn.enaium.compencil.ui.rememberTextFieldState(initialText, initialSelection)

fun InputTransformation.then(next: InputTransformation): InputTransformation = this.uiThen(next)

fun InputTransformation.maxLengthTrim(maxLength: Int): InputTransformation = this.uiMaxLengthTrim(maxLength)

fun InputTransformation.maxLengthReject(maxLength: Int): InputTransformation = this.uiMaxLengthReject(maxLength)

fun InputTransformation.byValue(transformation: (current: CharSequence, proposed: CharSequence) -> CharSequence): InputTransformation =
    this.uiByValue(transformation)

fun InputTransformation.allCaps(): InputTransformation = this.uiAllCaps()

fun TextFieldState.setTextAndPlaceCursorAtEnd(text: String) = this.setTextAndPlaceCursorAtEnd(text)

fun TextFieldState.setTextAndSelectAll(text: String) = this.setTextAndSelectAll(text)

fun TextFieldState.clearText() = this.clearText()

fun TextFieldState.toTextFieldBuffer(): TextFieldBuffer = this.toTextFieldBuffer()
