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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.INLINE_CONTENT_TAG
import cn.enaium.compencil.graphics.text.ParagraphStyle
import cn.enaium.compencil.graphics.text.StringAnnotation
import cn.enaium.compencil.graphics.text.SpanStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.merge
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import kotlin.math.max
import kotlin.math.roundToInt

/** Draws styled [AnnotatedString] spans with span-aware colors, sizes, weights and decorations. */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color? = null,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
) {
    if (inlineContent.isNotEmpty() && text.annotations.any {
            it.item is StringAnnotation && (it.item as StringAnnotation).tag == INLINE_CONTENT_TAG
        }
    ) {
        InlineContentRow(
            text,
            modifier,
            color,
            style,
            maxLines,
            overflow,
            softWrap,
            minLines,
            inlineContent,
        )
        return
    }
    val engine = LocalTextEngine.current
    val resolvedColor = color ?: style.color ?: LocalContentColor.current
    val resolvedStyle = style.copy(maxLines = maxLines, overflow = overflow)
    val registrar = LocalSelectionRegistrar.current
    val node = currentUiScope.obtain("RichText") { RichTextNode(currentUiScope.composition) }
    node.update(text, resolvedStyle, resolvedColor, engine, softWrap, minLines, onTextLayout, registrar)
    node.selectionColor = LocalSelectionColors.current.backgroundColor
    node.modifier = modifier
    DisposableEffect(node, registrar) {
        onDispose {
            if (node.selectionRegistrar === registrar) {
                (registrar as? SelectionRegistry)?.unregister(node)
            }
        }
    }
}

/** Minimal rich-text overload of [BasicText]. */
@Composable
fun BasicText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
) {
    Text(
        text = text,
        modifier = modifier,
        color = style.color,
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
private fun InlineContentRow(
    text: AnnotatedString,
    modifier: Modifier,
    color: Color?,
    style: TextStyle,
    maxLines: Int,
    overflow: TextOverflow,
    softWrap: Boolean,
    minLines: Int,
    inlineContent: Map<String, InlineTextContent>,
) {
    val density = LocalDensity.current
    val ranges = text.annotations
        .filter { it.item is StringAnnotation && (it.item as StringAnnotation).tag == INLINE_CONTENT_TAG }
        .sortedBy { it.start }
    Row(
        modifier = modifier,
        verticalAlignment = CenterVertically,
    ) {
        var cursor = 0
        for (range in ranges) {
            val start = range.start.coerceIn(cursor, text.length)
            val end = range.end.coerceIn(start, text.length)
            if (start > cursor) {
                Text(
                    text.subSequence(cursor, start),
                    color = color,
                    style = style,
                    maxLines = maxLines,
                    overflow = overflow,
                    softWrap = softWrap,
                    minLines = minLines,
                )
            }
            val id = (range.item as StringAnnotation).value
            val inline = inlineContent[id]
            if (inline != null) {
                val width = with(density) { inline.placeholder.width.toPx().toDp() }
                val height = with(density) { inline.placeholder.height.toPx().toDp() }
                val alignment = when (inline.placeholder.placeholderVerticalAlign) {
                    PlaceholderVerticalAlign.TextTop, PlaceholderVerticalAlign.AboveBaseline ->
                        cn.enaium.compencil.geometry.Alignment.TopCenter
                    PlaceholderVerticalAlign.TextBottom, PlaceholderVerticalAlign.Bottom ->
                        cn.enaium.compencil.geometry.Alignment.BottomCenter
                    PlaceholderVerticalAlign.TextCenter, PlaceholderVerticalAlign.AboveBottom ->
                        cn.enaium.compencil.geometry.Alignment.Center
                }
                Box(Modifier.size(width, height), contentAlignment = alignment) {
                    inline.children(id)
                }
            } else if (end > start) {
                Text(
                    text.subSequence(start, end),
                    color = color,
                    style = style,
                    maxLines = maxLines,
                    overflow = overflow,
                    softWrap = softWrap,
                    minLines = minLines,
                )
            }
            cursor = end
        }
        if (cursor < text.length) {
            Text(
                text.subSequence(cursor, text.length),
                color = color,
                style = style,
                maxLines = maxLines,
                overflow = overflow,
                softWrap = softWrap,
                minLines = minLines,
            )
        }
    }
}

/** Node backing the [AnnotatedString] text overloads. */
internal class RichTextNode internal constructor(composition: UiComposition) :
    UiNode("RichText", composition), SelectableTextNode {

    var text: AnnotatedString = AnnotatedString("")
        private set

    var style: TextStyle = TextStyle()
        private set

    var color: Color = Color.Black
        private set

    var engine: TextEngine = cn.enaium.compencil.graphics.text.BitmapTextEngine
        private set

    var softWrap: Boolean = true
        private set

    var minLines: Int = 1
        private set

    var onTextLayout: ((TextLayoutResult) -> Unit)? = null
        private set

    override var selectionRegistrar: SelectionRegistrar? = null

    var selectionColor: Color = SelectionHighlightColor

    private var rendered: RichTextLayout? = null
    private var layoutKey: LayoutKey? = null
    private var reportedLayout: TextLayout? = null

    override val selectableNode: UiNode get() = this

    internal fun update(
        text: AnnotatedString,
        style: TextStyle,
        color: Color,
        engine: TextEngine,
        softWrap: Boolean,
        minLines: Int,
        onTextLayout: ((TextLayoutResult) -> Unit)?,
        registrar: SelectionRegistrar?,
    ) {
        if (this.text != text || this.style != style || this.color != color ||
            this.engine !== engine || this.softWrap != softWrap || this.minLines != minLines
        ) {
            this.text = text
            this.style = style
            this.color = color
            this.engine = engine
            this.softWrap = softWrap
            this.minLines = minLines.coerceAtLeast(1)
            rendered = null
            layoutKey = null
            reportedLayout = null
        } else {
            this.text = text
            this.style = style
            this.color = color
            this.engine = engine
            this.softWrap = softWrap
            this.minLines = minLines.coerceAtLeast(1)
        }
        this.onTextLayout = onTextLayout
        updateSelectionRegistrar(registrar)
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val key = LayoutKey(
            text = text,
            style = style,
            color = color,
            engine = engine,
            maxWidth = constraints.maxWidth,
            maxHeight = constraints.maxHeight,
            density = scope.density,
            direction = scope.layoutDirection,
            softWrap = softWrap,
        )
        val layout = if (rendered == null || layoutKey != key) {
            buildRichTextLayout(
                text = text,
                style = style,
                baseColor = color,
                engine = engine,
                maxWidth = constraints.maxWidth,
                maxHeight = constraints.maxHeight,
                density = scope.density,
                direction = scope.layoutDirection,
                softWrap = softWrap,
            ).also {
                rendered = it
                layoutKey = key
            }
        } else {
            rendered!!
        }
        val publicLayout = layout.layout
        if (reportedLayout !== publicLayout) {
            reportedLayout = publicLayout
            onTextLayout?.invoke(publicLayout.asTextLayoutResult())
        }
        val minHeight = publicLayout.lineHeight * minLines.coerceAtLeast(1)
        return scope.layout(
            constraints.constrainWidth(publicLayout.width),
            constraints.constrainHeight(maxOf(publicLayout.height, minHeight)),
        )
    }

    override fun drawContent(scope: DrawScope) {
        val layout = rendered ?: return
        if (layout.width <= 0 || layout.height <= 0) return
        val width = scope.size.width
        val height = scope.size.height
        if (width <= 0f || height <= 0f) return
        scope.clipRect(Rect(0f, 0f, width, height)) {
            for (line in layout.lines) {
                for (run in line.runs) {
                    val background = run.background ?: continue
                    drawRect(
                        Rect(run.x, line.top.toFloat(), run.x + run.width, (line.top + line.height).toFloat()),
                        background,
                    )
                }
            }
            selectionRegistrar?.let { registrar ->
                val selected = registrar.selection
                if (selected != null && selected.selectableId == semanticsId && !selected.isCollapsed) {
                    val range = TextRange(selected.start, selected.end)
                    selectionRects(range).forEach { drawRect(it, selectionColor) }
                }
            }
            for (line in layout.lines) {
                for (run in line.runs) {
                    run.colorMask?.let { image ->
                        drawImage(
                            image,
                            destination = Rect(run.x, run.y, run.x + image.width, run.y + image.height),
                            filterQuality = FilterQuality.Low,
                        )
                    }
                    val tinted = run.tinted
                        ?: tintedMask(run.layout.mask, run.color).also { run.tinted = it }
                    drawImage(
                        tinted,
                        destination = Rect(run.x, run.y, run.x + tinted.width, run.y + tinted.height),
                        filterQuality = FilterQuality.Low,
                    )
                    if (run.decoration != TextDecoration.None) {
                        val thickness = max(1f, run.lineHeight / 14f)
                        val baseline = run.y + run.layout.baseline
                        val y = when (run.decoration) {
                            TextDecoration.Underline -> baseline + 2f
                            TextDecoration.LineThrough -> baseline - run.lineHeight / 3f
                            TextDecoration.None -> 0f
                        }
                        drawRect(Rect(run.x, y, run.x + run.width, y + thickness), run.color)
                    }
                }
            }
        }
    }

    override fun selectableContent(): AnnotatedString = text

    override fun selectionOffsetAt(rootPosition: Offset, clamped: Boolean): Int? =
        offsetAtLocalPosition(Offset(rootPosition.x - contentX, rootPosition.y - contentY), clamped)

    internal fun textOffsetAt(localPosition: Offset): Int? =
        offsetAtLocalPosition(localPosition, clamped = true)

    private fun offsetAtLocalPosition(position: Offset, clamped: Boolean): Int? {
        val layout = rendered ?: return null
        val localX = position.x
        val localY = position.y
        if (!clamped) {
            if (localX < 0f || localX > layout.width.toFloat()) return null
            if (localY < 0f || localY > layout.height.toFloat()) return null
        }
        if (layout.lines.isEmpty()) return if (clamped) 0 else null
        var line = layout.lines.firstOrNull { localY >= it.top && localY < it.top + it.height }
        if (line == null) {
            line = if (localY < layout.lines.first().top) layout.lines.first() else layout.lines.last()
        }
        if (line.runs.isEmpty()) return line.sourceStart
        val measured = TextMeasurer(engine, density, layoutDirection)
        var candidate: RichRun? = null
        for (run in line.runs) {
            if (localX < run.x) {
                return if (candidate != null) candidate.sourceEnd else run.sourceStart
            }
            candidate = run
            if (localX <= run.x + run.width) break
        }
        val run = candidate ?: return line.sourceStart
        if (localX >= run.x + run.width) return run.sourceEnd
        val x = localX - run.x
        val text = run.text
        fun advance(index: Int): Float = when (index) {
            0 -> 0f
            text.length -> run.width
            else -> measured.measureAdvance(text.substring(0, index), run.measureStyle)
        }
        var low = 0
        var high = text.length
        while (low < high) {
            val middle = text.boundary(low + (high - low) / 2).coerceAtLeast(low)
            val next = text.nextBoundary(middle).coerceAtMost(high)
            if (x < (advance(middle) + advance(next)) / 2f) high = middle else low = next
        }
        return run.sourceStart + text.boundary(low)
    }

    override fun selectionRects(range: TextRange): List<Rect> {
        val layout = rendered ?: return emptyList()
        if (range.collapsed) return emptyList()
        val result = ArrayList<Rect>(2)
        val measured = TextMeasurer(engine, density, layoutDirection)
        for (line in layout.lines) {
            for (run in line.runs) {
                val from = maxOf(range.min, run.sourceStart)
                val to = minOf(range.max, run.sourceEnd)
                if (from >= to) continue
                fun x(index: Int): Float = when (index) {
                    run.sourceStart -> run.x
                    run.sourceEnd -> run.x + run.width
                    else -> {
                        val local = index - run.sourceStart
                        run.x + measured.measureAdvance(run.text.substring(0, local), run.measureStyle)
                    }
                }
                val left = x(from)
                val right = x(to)
                result.add(Rect(left, line.top.toFloat(), right, (line.top + line.height).toFloat()))
            }
        }
        return result
    }

    private data class LayoutKey(
        val text: AnnotatedString,
        val style: TextStyle,
        val color: Color,
        val engine: TextEngine,
        val maxWidth: Int,
        val maxHeight: Int,
        val density: Density,
        val direction: LayoutDirection,
        val softWrap: Boolean,
    )
}

private class RichRun(
    val text: String,
    val sourceStart: Int,
    val sourceEnd: Int,
    val style: TextStyle,
    val measureStyle: TextStyle,
    val color: Color,
    val background: Color?,
    val decoration: TextDecoration,
    val layout: TextLayout,
    val lineHeight: Int,
    val width: Float,
    val x: Float,
    val y: Float,
) {
    var tinted: ImageBitmap? = null
    val colorMask: ImageBitmap? get() = layout.colorMask
}

private class RichLine(
    val top: Int,
    val height: Int,
    val baseline: Int,
    val left: Float,
    val width: Float,
    val sourceStart: Int,
    val sourceEnd: Int,
    val runs: List<RichRun>,
    val text: String,
)

private class RichTextLayout(
    val width: Int,
    val height: Int,
    val lines: List<RichLine>,
    val layout: TextLayout,
)

private class RunSpec(
    val text: String,
    val sourceStart: Int,
    val sourceEnd: Int,
    val style: TextStyle,
    val measureStyle: TextStyle,
    val color: Color,
    val background: Color?,
    val decoration: TextDecoration,
    var width: Float,
)

private class LineSpec(
    val align: TextAlign,
    val lineHeightPx: Float?,
    val paragraphStart: Int,
    val runs: MutableList<RunSpec> = ArrayList(),
)

private data class ParagraphSpec(
    val start: Int,
    val end: Int,
    val align: TextAlign,
    val lineHeightPx: Float?,
)

private fun buildRichTextLayout(
    text: AnnotatedString,
    style: TextStyle,
    baseColor: Color,
    engine: TextEngine,
    maxWidth: Int,
    maxHeight: Int,
    density: Density,
    direction: LayoutDirection,
    softWrap: Boolean,
): RichTextLayout {
    val measurer = TextMeasurer(engine, density, direction)
    val baseMeasureStyle = style.copy(
        maxLines = Int.MAX_VALUE,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.Start,
        color = null,
    )
    val baseLineHeight = measurer.measure(" ", baseMeasureStyle).lineHeight.coerceAtLeast(1)
    val paragraphs = splitParagraphs(text, style, density)
    val wrapped = ArrayList<LineSpec>()
    val lineLimit = if (maxWidth == Int.MAX_VALUE) Float.MAX_VALUE else maxWidth.toFloat()
    for (paragraph in paragraphs) {
        val pieces = buildPieces(text, paragraph, style, baseColor, measurer).toMutableList()
        if (pieces.isEmpty()) {
            wrapped.add(LineSpec(paragraph.align, paragraph.lineHeightPx, paragraph.start))
            continue
        }
        if (!softWrap || lineLimit == Float.MAX_VALUE) {
            val line = LineSpec(paragraph.align, paragraph.lineHeightPx, paragraph.start)
            line.runs.addAll(pieces)
            wrapped.add(line)
            continue
        }
        var current = LineSpec(paragraph.align, paragraph.lineHeightPx, paragraph.start)
        var index = 0
        while (index < pieces.size) {
            val piece = pieces[index]
            if (current.runs.isEmpty() && piece.text.isBlank()) {
                index++
                continue
            }
            val lineWidth = current.runs.sumOf { it.width.toDouble() }.toFloat()
            if (lineWidth + piece.width <= lineLimit || current.runs.isEmpty() && piece.width <= lineLimit) {
                current.runs.add(piece)
                index++
                continue
            }
            if (current.runs.isNotEmpty()) {
                if (piece.text.isBlank()) {
                    // Discard break-adjacent whitespace that does not fit on the previous line.
                    wrapped.add(current)
                    current = LineSpec(paragraph.align, paragraph.lineHeightPx, piece.sourceStart)
                    index++
                    continue
                }
                wrapped.add(current)
                current = LineSpec(paragraph.align, paragraph.lineHeightPx, piece.sourceStart)
                continue
            }
            // An empty line and a piece wider than the available width: split by scalar clusters.
            val split = splitOversized(piece, lineLimit, measurer)
            if (split.size <= 1) {
                current.runs.add(piece)
                wrapped.add(current)
                current = LineSpec(paragraph.align, paragraph.lineHeightPx, piece.sourceEnd)
                index++
            } else {
                current.runs.add(split.first())
                wrapped.add(current)
                current = LineSpec(paragraph.align, paragraph.lineHeightPx, split[1].sourceStart)
                pieces[index] = split[1]
                // Re-process the remainder; if it is still too wide it splits again.
                if (split.size > 2) {
                    pieces.addAll(index + 1, split.drop(2))
                } else {
                    // The remainder replaces this piece in place.
                }
            }
        }
        if (current.runs.isNotEmpty()) wrapped.add(current)
    }
    if (wrapped.isEmpty()) {
        wrapped.add(LineSpec(style.textAlign, null, 0))
    }

    val maxLines = style.maxLines.coerceAtLeast(1)
    val visible = ArrayList<LineSpec>(minOf(wrapped.size, maxLines))
    for (i in 0 until minOf(wrapped.size, maxLines)) visible.add(wrapped[i])
    if (wrapped.size > maxLines && style.overflow == TextOverflow.Ellipsis && visible.isNotEmpty()) {
        ellipsizeLine(visible.last(), style, baseColor, baseMeasureStyle, lineLimit, measurer)
    }

    fun lineWidthOf(line: LineSpec): Float = line.runs.sumOf { it.width.toDouble() }.toFloat()
    val maxLineWidth = visible.maxOfOrNull { lineWidthOf(it) } ?: 0f
    val alignmentBox = direction == LayoutDirection.Rtl || style.textAlign != TextAlign.Start ||
        visible.any { it.align != TextAlign.Start }
    val layoutWidth = when {
        maxWidth == 0 -> 0
        alignmentBox && maxWidth != Int.MAX_VALUE -> maxWidth
        else -> maxLineWidth.roundToInt().coerceAtLeast(1)
    }

    val lines = ArrayList<RichLine>(visible.size)
    val publicLines = ArrayList<TextLine>(visible.size)
    var y = 0
    for (spec in visible) {
        val measuredRuns = spec.runs.mapNotNull { run ->
            if (run.text.isEmpty()) return@mapNotNull null
            val runLayout = measurer.measure(run.text, run.measureStyle, Int.MAX_VALUE, Int.MAX_VALUE)
            run to runLayout
        }
        val maxRunHeight = measuredRuns.maxOfOrNull { it.second.lineHeight } ?: baseLineHeight
        val maxRunBaseline = measuredRuns.maxOfOrNull { it.second.baseline } ?: baseLineHeight
        val explicit = spec.lineHeightPx
        val lineHeight = max(explicit?.roundToInt()?.coerceAtLeast(1) ?: maxRunHeight, 1)
        val maxBaseline = maxRunBaseline
        val contentHeight = maxRunHeight
        val centerOffset = ((lineHeight - contentHeight) * 0.5f).coerceAtLeast(0f)
        val width = lineWidthOf(spec)
        val left = when (spec.align) {
            TextAlign.Center -> ((layoutWidth - width) * 0.5f).coerceAtLeast(0f)
            TextAlign.End -> if (direction == LayoutDirection.Rtl) 0f else (layoutWidth - width).coerceAtLeast(0f)
            TextAlign.Start, TextAlign.Justify -> if (direction == LayoutDirection.Rtl) (layoutWidth - width).coerceAtLeast(0f) else 0f
        }
        val runs = ArrayList<RichRun>(measuredRuns.size)
        var pen = left
        val lineText = StringBuilder()
        for ((run, runLayout) in measuredRuns) {
            val runWidth = runLayout.width.toFloat()
            val runTop = y + centerOffset + (maxBaseline - runLayout.baseline)
            runs.add(
                RichRun(
                    text = run.text,
                    sourceStart = run.sourceStart,
                    sourceEnd = run.sourceEnd,
                    style = run.style,
                    measureStyle = run.measureStyle,
                    color = run.color,
                    background = run.background,
                    decoration = run.decoration,
                    layout = runLayout,
                    lineHeight = lineHeight,
                    width = runWidth,
                    x = pen,
                    y = runTop,
                ),
            )
            lineText.append(run.text)
            pen += runWidth
        }
        val baseline = (y + centerOffset + maxBaseline).roundToInt()
        val sourceStart = spec.runs.firstOrNull { it.sourceEnd > it.sourceStart }?.sourceStart ?: spec.paragraphStart
        val sourceEnd = spec.runs.lastOrNull()?.sourceEnd ?: spec.paragraphStart
        lines.add(
            RichLine(
                top = y,
                height = lineHeight,
                baseline = baseline,
                left = left,
                width = width,
                sourceStart = sourceStart,
                sourceEnd = sourceEnd,
                runs = runs,
                text = lineText.toString(),
            ),
        )
        publicLines.add(
            TextLine(
                text = lineText.toString(),
                left = left.roundToInt(),
                top = y,
                baseline = baseline,
                width = width.roundToInt(),
                sourceStart = sourceStart,
                sourceEnd = sourceEnd,
            ),
        )
        y += lineHeight
    }
    val layoutHeight = y.coerceAtLeast(1)
    val maskWidth = maxOf(1, layoutWidth)
    val maskArray = IntArray(maskWidth * layoutHeight)
    var colorArray: IntArray? = null
    for (line in lines) {
        for (run in line.runs) {
            blitMask(run.layout.mask, run.x.roundToInt(), run.y.roundToInt(), maskWidth, layoutHeight, maskArray)
            val colorMask = run.layout.colorMask
            if (colorMask != null) {
                val target = colorArray ?: IntArray(maskWidth * layoutHeight).also { colorArray = it }
                blitColorMask(colorMask, run.x.roundToInt(), run.y.roundToInt(), maskWidth, layoutHeight, target)
            }
        }
    }
    val mask = if (layoutWidth == 0) ImageBitmap.transparent(1, layoutHeight) else ImageBitmap(maskWidth, layoutHeight, maskArray)
    val colorMask = colorArray?.let { ImageBitmap(maskWidth, layoutHeight, it) }
    val publicLayout = TextLayout(
        width = layoutWidth,
        height = layoutHeight,
        lines = publicLines,
        mask = mask,
        lineHeight = lines.firstOrNull()?.height ?: baseLineHeight,
        decoration = style.decoration,
        maxLineWidth = maxLineWidth.roundToInt(),
        colorMask = colorMask,
    )
    return RichTextLayout(layoutWidth, layoutHeight, lines, publicLayout)
}

private fun splitParagraphs(text: AnnotatedString, style: TextStyle, density: Density): List<ParagraphSpec> {
    val result = ArrayList<ParagraphSpec>()
    val source = text.text
    fun paragraphStyleAt(position: Int): ParagraphStyle {
        var merged = ParagraphStyle()
        for (range in text.paragraphStyles) {
            if (position >= range.start && position < range.end) merged = merged.merge(range.item)
        }
        return merged
    }
    fun spec(start: Int, end: Int): ParagraphSpec {
        val probe = if (start < source.length) start else max(0, end - 1)
        val paragraph = if (probe < source.length) paragraphStyleAt(probe) else ParagraphStyle()
        val lineHeight = if (paragraph.lineHeight.isSpecified) {
            with(density) { paragraph.lineHeight.toPx() }
        } else if (style.lineHeight.isSpecified) {
            with(density) { style.lineHeight.toPx() }
        } else {
            null
        }
        return ParagraphSpec(start, end, paragraph.textAlign ?: style.textAlign, lineHeight)
    }
    var start = 0
    var index = 0
    while (index < source.length) {
        val ch = source[index]
        if (ch == '\n' || ch == '\r') {
            val breakLength = if (ch == '\r' && source.getOrNull(index + 1) == '\n') 2 else 1
            result.add(spec(start, index))
            index += breakLength
            start = index
        } else {
            index++
        }
    }
    result.add(spec(start, source.length))
    return result
}

private fun buildPieces(
    text: AnnotatedString,
    paragraph: ParagraphSpec,
    baseStyle: TextStyle,
    baseColor: Color,
    measurer: TextMeasurer,
): List<RunSpec> {
    if (paragraph.start >= paragraph.end) return emptyList()
    val source = text.text
    val boundaries = ArrayList<Int>()
    boundaries.add(paragraph.start)
    boundaries.add(paragraph.end)
    for (range in text.spanStyles) {
        if (range.start in paragraph.start..paragraph.end) boundaries.add(range.start)
        if (range.end in paragraph.start..paragraph.end) boundaries.add(range.end)
    }
    for (range in text.paragraphStyles) {
        if (range.start in paragraph.start..paragraph.end) boundaries.add(range.start)
        if (range.end in paragraph.start..paragraph.end) boundaries.add(range.end)
    }
    val points = boundaries.filter { it in paragraph.start..paragraph.end }.distinct().sorted()
    val pieces = ArrayList<RunSpec>()
    for (i in 0 until points.size - 1) {
        val start = points[i]
        val end = points[i + 1]
        if (start >= end) continue
        var span = SpanStyle()
        for (range in text.spanStyles) {
            if (start >= range.start && start < range.end) span = span.merge(range.item)
        }
        val paragraphBase = baseStyle.copy(color = null, textAlign = paragraph.align)
        val runStyle = paragraphBase.merge(span)
        val resolvedColor = span.color ?: runStyle.color ?: baseColor
        val background = span.background
        val decoration = span.textDecoration ?: baseStyle.decoration
        val measureStyle = runStyle.copy(
            maxLines = Int.MAX_VALUE,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Start,
            lineHeight = cn.enaium.compencil.geometry.Sp.Unspecified,
            color = null,
        )
        // Split the segment into break-friendly pieces: words carry trailing whitespace as a unit.
        var pieceStart = start
        var index = start
        fun flushPiece(endIndex: Int) {
            if (endIndex <= pieceStart) return
            val value = source.substring(pieceStart, endIndex)
            pieces.add(
                RunSpec(
                    text = value,
                    sourceStart = pieceStart,
                    sourceEnd = endIndex,
                    style = runStyle,
                    measureStyle = measureStyle,
                    color = resolvedColor,
                    background = background,
                    decoration = decoration,
                    width = measurer.measureAdvance(value, measureStyle),
                ),
            )
            pieceStart = endIndex
        }
        while (index < end) {
            val next = source.nextScalar(index).coerceAtMost(end)
            val scalar = source[index]
            index = next
            if (scalar == ' ' || scalar == '\t') {
                flushPiece(index)
            }
        }
        flushPiece(end)
    }
    // Split CJK clusters into per-scalar break units so long CJK text wraps.
    val expanded = ArrayList<RunSpec>(pieces.size)
    for (piece in pieces) {
        if (piece.text.any { isCjkChar(it) } && piece.text.length > 1) {
            var start = piece.sourceStart
            var index = 0
            val value = piece.text
            while (index < value.length) {
                val next = value.nextScalar(index)
                val part = value.substring(index, next)
                expanded.add(
                    RunSpec(
                        part,
                        start,
                        start + part.length,
                        piece.style,
                        piece.measureStyle,
                        piece.color,
                        piece.background,
                        piece.decoration,
                        measurer.measureAdvance(part, piece.measureStyle),
                    ),
                )
                index = next
                start += part.length
            }
        } else {
            expanded.add(piece)
        }
    }
    return expanded
}

private fun splitOversized(run: RunSpec, limit: Float, measurer: TextMeasurer): List<RunSpec> {
    if (run.width <= limit || run.text.length <= 1) return listOf(run)
    val result = ArrayList<RunSpec>()
    val value = run.text
    var index = 0
    var currentStart = 0
    var currentEnd = 0
    while (index < value.length) {
        val next = value.nextScalar(index).coerceAtMost(value.length)
        val candidate = value.substring(currentStart, next)
        val candidateWidth = measurer.measureAdvance(candidate, run.measureStyle)
        if (currentEnd > currentStart && candidateWidth > limit) {
            val part = value.substring(currentStart, currentEnd)
            result.add(
                RunSpec(
                    part,
                    run.sourceStart + currentStart,
                    run.sourceStart + currentEnd,
                    run.style,
                    run.measureStyle,
                    run.color,
                    run.background,
                    run.decoration,
                    measurer.measureAdvance(part, run.measureStyle),
                ),
            )
            currentStart = currentEnd
            currentEnd = next
        } else {
            currentEnd = next
        }
        index = next
    }
    if (currentEnd > currentStart) {
        val part = value.substring(currentStart, currentEnd)
        result.add(
            RunSpec(
                part,
                run.sourceStart + currentStart,
                run.sourceStart + currentEnd,
                run.style,
                run.measureStyle,
                run.color,
                run.background,
                run.decoration,
                measurer.measureAdvance(part, run.measureStyle),
            ),
        )
    }
    if (result.isEmpty()) result.add(run)
    return result
}

private fun ellipsizeLine(
    line: LineSpec,
    style: TextStyle,
    baseColor: Color,
    baseMeasureStyle: TextStyle,
    limit: Float,
    measurer: TextMeasurer,
) {
    fun width(): Float = line.runs.sumOf { it.width.toDouble() }.toFloat()
    val ellipsisStyle = baseMeasureStyle
    val ellipsisWidth = measurer.measureAdvance("…", ellipsisStyle)
    while (line.runs.isNotEmpty() && limit != Float.MAX_VALUE && width() + ellipsisWidth > limit) {
        val last = line.runs.last()
        if (last.text.length <= 1) {
            line.runs.removeAt(line.runs.lastIndex)
        } else {
            var cut = last.text.length - 1
            if (cut > 0 && last.text[cut].isLowSurrogate() && last.text[cut - 1].isHighSurrogate()) cut--
            val value = last.text.substring(0, cut)
            line.runs[line.runs.lastIndex] = RunSpec(
                value,
                last.sourceStart,
                last.sourceStart + value.length,
                last.style,
                last.measureStyle,
                last.color,
                last.background,
                last.decoration,
                measurer.measureAdvance(value, last.measureStyle),
            )
        }
    }
    if (limit == Float.MAX_VALUE || width() + ellipsisWidth <= limit) {
        val end = line.runs.lastOrNull()?.sourceEnd ?: line.paragraphStart
        val decoration = line.runs.lastOrNull()?.decoration ?: style.decoration
        val color = line.runs.lastOrNull()?.color ?: baseColor
        line.runs.add(
            RunSpec(
                "…",
                end,
                end,
                style,
                ellipsisStyle,
                color,
                null,
                decoration,
                ellipsisWidth,
            ),
        )
    }
}

private fun isCjkChar(ch: Char): Boolean {
    val code = ch.code
    return code in 0x2E80..0x9FFF || code in 0xAC00..0xD7AF || code in 0xF900..0xFAFF ||
        code in 0xFF00..0xFFEF
}

private fun tintedMask(mask: ImageBitmap, color: Color): ImageBitmap {
    val source = mask.pixels
    val output = IntArray(source.size)
    val rgb = (color.red shl 16) or (color.green shl 8) or color.blue
    val alpha = color.alpha
    for (i in source.indices) {
        val maskAlpha = source[i] ushr 24
        if (maskAlpha == 0) continue
        val a = if (alpha == 255) maskAlpha else (maskAlpha * alpha + 127) / 255
        output[i] = (a shl 24) or rgb
    }
    return ImageBitmap(mask.width, mask.height, output)
}

private fun blitMask(
    mask: ImageBitmap,
    left: Int,
    top: Int,
    targetWidth: Int,
    targetHeight: Int,
    target: IntArray,
) {
    for (y in 0 until mask.height) {
        val ty = top + y
        if (ty !in 0 until targetHeight) continue
        for (x in 0 until mask.width) {
            val tx = left + x
            if (tx !in 0 until targetWidth) continue
            val a = mask.pixels[y * mask.width + x] ushr 24
            if (a == 0) continue
            val index = ty * targetWidth + tx
            val previous = target[index] ushr 24
            if (a > previous) target[index] = (a shl 24) or 0x00FFFFFF
        }
    }
}

private fun blitColorMask(
    mask: ImageBitmap,
    left: Int,
    top: Int,
    targetWidth: Int,
    targetHeight: Int,
    target: IntArray,
) {
    for (y in 0 until mask.height) {
        val ty = top + y
        if (ty !in 0 until targetHeight) continue
        for (x in 0 until mask.width) {
            val tx = left + x
            if (tx !in 0 until targetWidth) continue
            val pixel = mask.pixels[y * mask.width + x]
            if ((pixel ushr 24) != 0) target[ty * targetWidth + tx] = pixel
        }
    }
}

internal fun String.nextScalar(index: Int): Int =
    if (this[index].isHighSurrogate() && getOrNull(index + 1)?.isLowSurrogate() == true) index + 2 else index + 1
