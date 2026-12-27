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

import cn.enaium.compencil.geometry.Dp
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
typealias KeyboardActionHandler = cn.enaium.compencil.ui.KeyboardActionHandler
typealias KeyboardOptions = cn.enaium.compencil.ui.KeyboardOptions
typealias KeyboardActions = cn.enaium.compencil.ui.KeyboardActions
typealias ImeAction = cn.enaium.compencil.ui.ImeAction
typealias KeyboardType = cn.enaium.compencil.ui.KeyboardType
typealias KeyboardCapitalization = cn.enaium.compencil.ui.KeyboardCapitalization
typealias TextFieldValue = cn.enaium.compencil.ui.TextFieldValue
typealias TextRange = cn.enaium.compencil.ui.TextRange
typealias VisualTransformation = cn.enaium.compencil.ui.VisualTransformation
typealias PasswordVisualTransformation = cn.enaium.compencil.ui.PasswordVisualTransformation
typealias TransformedText = cn.enaium.compencil.ui.TransformedText
typealias OffsetMapping = cn.enaium.compencil.ui.OffsetMapping

/** Line layout limits for state-based text fields. */
sealed interface TextFieldLineLimits {

    object SingleLine : TextFieldLineLimits {
        override fun toString(): String = "TextFieldLineLimits.SingleLine"
    }

    class MultiLine(
        val minHeightInLines: Int = 1,
        val maxHeightInLines: Int = Int.MAX_VALUE,
    ) : TextFieldLineLimits {

        init {
            require(minHeightInLines in 1..maxHeightInLines) {
                "Expected 1 <= minHeightInLines <= maxHeightInLines, were $minHeightInLines, $maxHeightInLines"
            }
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is MultiLine) return false
            return minHeightInLines == other.minHeightInLines && maxHeightInLines == other.maxHeightInLines
        }

        override fun hashCode(): Int = 31 * minHeightInLines + maxHeightInLines

        override fun toString(): String =
            "MultiLine(minHeightInLines=$minHeightInLines, maxHeightInLines=$maxHeightInLines)"
    }

    companion object {
        val Default: TextFieldLineLimits = MultiLine()
    }
}

internal fun TextFieldLineLimits.toUi(
    lineHeight: Dp = Dp(16f),
): cn.enaium.compencil.ui.TextFieldLineLimits = when (this) {
    TextFieldLineLimits.SingleLine -> cn.enaium.compencil.ui.TextFieldLineLimits.SingleLine
    is TextFieldLineLimits.MultiLine -> {
        val unit = if (lineHeight.value > 0f) lineHeight else Dp(16f)
        cn.enaium.compencil.ui.TextFieldLineLimits.MultiLine(
            minHeight = Dp(unit.value * minHeightInLines),
            maxHeight = if (maxHeightInLines == Int.MAX_VALUE) {
                Dp(Float.POSITIVE_INFINITY)
            } else {
                Dp(unit.value * maxHeightInLines)
            },
        )
    }
}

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
