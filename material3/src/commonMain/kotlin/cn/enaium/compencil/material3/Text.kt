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

import cn.enaium.compencil.foundation.text.BasicText
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.GroupFreeComposable
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text as UiText

/** Material 3 text primitive applying theme typography and content color. */
@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSize: Sp = Sp.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: Sp = Sp.Unspecified,
    decoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: Sp = Sp.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    if (!fontSize.isSpecified && fontStyle == null && fontWeight == null && fontFamily == null &&
        !letterSpacing.isSpecified && decoration == null && textAlign == null && !lineHeight.isSpecified
    ) {
        UiText(
            text = text,
            modifier = modifier,
            color = color ?: if (style.color != null) LocalContentColor.current else null,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap,
            minLines = minLines,
            onTextLayout = onTextLayout,
        )
        return
    }
    val resolvedStyle = style.merge(
        color = color ?: LocalContentColor.current,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        decoration = decoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        maxLines = maxLines,
    )
    UiText(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

/** Material 3 annotated text overload. */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSize: Sp = Sp.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: Sp = Sp.Unspecified,
    decoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: Sp = Sp.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val resolvedStyle = style.merge(
        color = color ?: LocalContentColor.current,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        decoration = decoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        maxLines = maxLines,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

private fun TextStyle.merge(
    color: Color,
    fontSize: Sp,
    fontStyle: FontStyle?,
    fontWeight: FontWeight?,
    fontFamily: FontFamily?,
    letterSpacing: Sp,
    decoration: TextDecoration?,
    textAlign: TextAlign?,
    lineHeight: Sp,
    overflow: TextOverflow,
    maxLines: Int,
): TextStyle = copy(
    color = color,
    fontSize = if (fontSize.isSpecified) fontSize else this.fontSize,
    fontStyle = fontStyle ?: this.fontStyle,
    fontWeight = fontWeight ?: this.fontWeight,
    fontFamily = fontFamily ?: this.fontFamily,
    letterSpacing = if (letterSpacing.isSpecified) letterSpacing else this.letterSpacing,
    decoration = decoration ?: this.decoration,
    textAlign = textAlign ?: this.textAlign,
    lineHeight = if (lineHeight.isSpecified) lineHeight else this.lineHeight,
    overflow = overflow,
    maxLines = maxLines,
)
