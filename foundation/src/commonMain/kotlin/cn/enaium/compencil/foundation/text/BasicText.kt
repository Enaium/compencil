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
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.GroupFreeComposable
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BoxWithConstraints
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalLayoutDirection
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Placeholder as UiPlaceholder
import cn.enaium.compencil.ui.PlaceholderVerticalAlign as UiPlaceholderVerticalAlign
import cn.enaium.compencil.ui.InlineTextContent as UiInlineTextContent
import cn.enaium.compencil.ui.Text as UiText

/** Foundation inline composable content type. */
typealias InlineTextContent = UiInlineTextContent

/** Foundation placeholder type used by [InlineTextContent]. */
typealias Placeholder = UiPlaceholder

/** Foundation placeholder vertical alignment. */
typealias PlaceholderVerticalAlign = UiPlaceholderVerticalAlign

/** Automatic font-size selection policy for [BasicText]. */
sealed interface TextAutoSize {

    fun resolve(
        measurer: TextMeasurer,
        text: String,
        style: TextStyle,
        maxWidth: Int,
        maxHeight: Int,
        softWrap: Boolean = true,
        minLines: Int = 1,
    ): Sp

    companion object {
        /** Chooses the largest font size in [minFontSize]..[maxFontSize] that fits. */
        fun StepBased(
            minFontSize: Sp = TextAutoSizeDefaults.MinFontSize,
            maxFontSize: Sp = TextAutoSizeDefaults.MaxFontSize,
            stepSize: Sp = TextAutoSizeDefaults.StepSize,
        ): TextAutoSize = StepBasedTextAutoSize(minFontSize, maxFontSize, stepSize)
    }
}

/** Default limits for [TextAutoSize.StepBased]. */
object TextAutoSizeDefaults {
    val MinFontSize: Sp = 12.sp
    val MaxFontSize: Sp = 112.sp
    val StepSize: Sp = 1.sp
}

private data class StepBasedTextAutoSize(
    private val minFontSize: Sp,
    private val maxFontSize: Sp,
    private val stepSize: Sp,
) : TextAutoSize {

    init {
        require(minFontSize.isSpecified && maxFontSize.isSpecified && stepSize.isSpecified) {
            "TextAutoSize sizes must be specified"
        }
        require(minFontSize.value >= 0f) { "minFontSize must be non-negative: $minFontSize" }
        require(maxFontSize.value >= minFontSize.value) {
            "maxFontSize must be >= minFontSize: $maxFontSize < $minFontSize"
        }
        require(stepSize.value > 0f) { "stepSize must be positive: $stepSize" }
    }

    override fun resolve(
        measurer: TextMeasurer,
        text: String,
        style: TextStyle,
        maxWidth: Int,
        maxHeight: Int,
        softWrap: Boolean,
        minLines: Int,
    ): Sp {
        val widthLimit = if (maxWidth >= Constraints.Infinity) Int.MAX_VALUE else maxWidth
        val heightLimit = if (maxHeight >= Constraints.Infinity) Int.MAX_VALUE else maxHeight
        val measureWidth = if (softWrap) widthLimit else Int.MAX_VALUE
        var candidate = maxFontSize.value
        while (true) {
            val result = measurer.measureResult(
                text = text,
                style = style.copy(fontSize = Sp(candidate)),
                maxWidth = measureWidth,
                maxHeight = heightLimit,
            )
            val fitsWidth = widthLimit == Int.MAX_VALUE ||
                (result.width <= widthLimit && !result.didOverflowWidth)
            val minimumHeight = maxOf(result.height, result.layout.lineHeight * minLines.coerceAtLeast(1))
            val fitsHeight = (heightLimit == Int.MAX_VALUE || minimumHeight <= heightLimit) &&
                !result.didOverflowHeight
            if (fitsWidth && fitsHeight) return Sp(candidate)
            if (candidate <= minFontSize.value) break
            candidate = maxOf(minFontSize.value, candidate - stepSize.value)
        }
        return minFontSize
    }
}

/** Foundation basic text component with optional auto-sizing. */
@GroupFreeComposable
@NonRestartableComposable
@Composable
fun BasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = cn.enaium.compencil.ui.LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: Color? = null,
    autoSize: TextAutoSize? = null,
) {
    if (autoSize != null) {
        AutoSizeBasicText(
            text = text,
            modifier = modifier,
            style = style,
            onTextLayout = onTextLayout,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            color = color,
            autoSize = autoSize,
        )
        return
    }
    UiText(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
        minLines = minLines,
        onTextLayout = onTextLayout,
    )
}

/** Foundation rich-text basic component with inline content and optional auto-sizing. */
@Composable
fun BasicText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = cn.enaium.compencil.ui.LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    color: Color? = null,
    autoSize: TextAutoSize? = null,
) {
    if (autoSize != null) {
        AutoSizeBasicText(
            text = text,
            modifier = modifier,
            style = style,
            onTextLayout = onTextLayout,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            inlineContent = inlineContent,
            color = color,
            autoSize = autoSize,
        )
        return
    }
    UiText(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
        minLines = minLines,
        onTextLayout = onTextLayout,
        inlineContent = inlineContent,
    )
}

@Composable
private fun AutoSizeBasicText(
    text: String,
    modifier: Modifier,
    style: TextStyle,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    overflow: TextOverflow,
    softWrap: Boolean,
    maxLines: Int,
    minLines: Int,
    color: Color?,
    autoSize: TextAutoSize,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        val engine = LocalTextEngine.current
        val measurer = remember(engine, density, direction) {
            TextMeasurer(engine, density, direction)
        }
        val maxWidth = constraints.maxWidth
        val maxHeight = constraints.maxHeight
        val measurementStyle = style.copy(maxLines = maxLines, overflow = overflow)
        val fontSize = remember(
            text,
            measurementStyle,
            maxWidth,
            maxHeight,
            softWrap,
            minLines,
            autoSize,
            measurer,
        ) {
            autoSize.resolve(measurer, text, measurementStyle, maxWidth, maxHeight, softWrap, minLines)
        }
        UiText(
            text = text,
            color = color,
            style = style.copy(fontSize = fontSize),
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap,
            minLines = minLines,
            onTextLayout = onTextLayout,
        )
    }
}

@Composable
private fun AutoSizeBasicText(
    text: AnnotatedString,
    modifier: Modifier,
    style: TextStyle,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    overflow: TextOverflow,
    softWrap: Boolean,
    maxLines: Int,
    minLines: Int,
    inlineContent: Map<String, InlineTextContent>,
    color: Color?,
    autoSize: TextAutoSize,
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        val engine = LocalTextEngine.current
        val measurer = remember(engine, density, direction) {
            TextMeasurer(engine, density, direction)
        }
        val maxWidth = constraints.maxWidth
        val maxHeight = constraints.maxHeight
        val measurementStyle = style.copy(maxLines = maxLines, overflow = overflow)
        val fontSize = remember(
            text,
            measurementStyle,
            maxWidth,
            maxHeight,
            softWrap,
            minLines,
            autoSize,
            measurer,
        ) {
            autoSize.resolve(measurer, text.text, measurementStyle, maxWidth, maxHeight, softWrap, minLines)
        }
        UiText(
            text = text,
            color = color,
            style = style.copy(fontSize = fontSize),
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap,
            minLines = minLines,
            onTextLayout = onTextLayout,
            inlineContent = inlineContent,
        )
    }
}
