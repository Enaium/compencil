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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class DigitCellKey(
    val style: TextStyle,
    val engine: TextEngine,
    val density: Density,
    val direction: LayoutDirection,
)

private val digitCellLock = reentrantLock()
private val digitCellCache = HashMap<DigitCellKey, Int>(8)

internal fun clearDigitCellCache() {
    digitCellLock.withLock { digitCellCache.clear() }
}

class TextNode internal constructor(composition: UiComposition) : UiNode("Text", composition), SelectableTextNode {

    var text: String = ""
        private set

    var style: TextStyle = TextStyle()
        private set

    var color: Color = Color.Black
        internal set

    internal var colorState: State<Color>? = null

    var engine: TextEngine = BitmapTextEngine
        private set

    var softWrap: Boolean = true
        private set

    var minLines: Int = 1
        private set

    var onTextLayout: ((TextLayoutResult) -> Unit)? = null
        private set

    internal var rawTextInputs: Any? = null
    internal var rawTextStyle: TextStyle = TextStyle.Default
    internal var rawTextColor: Color? = null
    internal var rawTextMaxLines: Int = Int.MIN_VALUE
    internal var rawTextOverflow: Any? = null
    internal var rawTextSoftWrap: Boolean = false
    internal var rawTextMinLines: Int = Int.MIN_VALUE
    internal var rawTextOnLayout: Any? = null
    internal var rawFontSize: Sp = Sp.Unspecified
    internal var rawFontStyle: FontStyle = FontStyle.Normal
    internal var rawFontWeight: FontWeight = FontWeight.Normal
    internal var rawFontFamily: FontFamily? = null
    internal var rawLetterSpacing: Sp = Sp.Unspecified
    internal var rawTextDecoration: TextDecoration? = null
    internal var rawTextAlign: TextAlign? = null
    internal var rawLineHeight: Sp = Sp.Unspecified

    private var reportedLayout: TextLayout? = null

    override var selectionRegistrar: SelectionRegistrar? = null

    var selectionColor: Color = SelectionHighlightColor

    private var layout: TextLayout? = null
    private var layoutEmpty: Boolean = true

    override val selectableNode: UiNode get() = this

    override fun selectableContent(): AnnotatedString = AnnotatedString(text)

    override fun selectionOffsetAt(rootPosition: cn.enaium.compencil.geometry.Offset, clamped: Boolean): Int? {
        val measured = layout ?: return null
        return plainTextOffsetAt(
            position = rootPosition,
            contentX = contentX,
            contentY = contentY,
            width = measured.width,
            height = measured.height,
            layout = measured,
            text = text,
            style = style,
            measurer = TextMeasurer(engine, density, layoutDirection),
            density = density,
            clamped = clamped,
        )
    }

    override fun selectionRects(range: TextRange): List<Rect> {
        val measured = layout ?: return emptyList()
        return plainTextSelectionRects(
            layout = measured,
            text = text,
            style = style,
            measurer = TextMeasurer(engine, density, layoutDirection),
            range = range,
        )
    }

    private var layoutKey: LayoutKey? = null
    private var layoutReportedWidth: Int = 0
    private var layoutReportedHeight: Int = 0

    private fun digitsOnly(): Boolean {
        if (text.length <= 1) return false
        for (index in 0 until text.length) {
            val c = text[index]
            if (c < '0' || c > '9') return false
        }
        return true
    }

    private fun reportedWidth(
        measured: TextLayout,
        style: TextStyle,
        engine: TextEngine,
        density: Density,
        direction: LayoutDirection,
    ): Int {
        if (!digitsOnly()) return measured.width
        val key = DigitCellKey(style, engine, density, direction)
        val cell = digitCellLock.withLock {
            digitCellCache[key] ?: run {
                val measurer = TextMeasurer(engine, density, direction)
                var widest = 0f
                for (digit in '0'..'9') {
                    val advance = measurer.measureAdvance(digit.toString(), style)
                    if (advance > widest) widest = advance
                }
                val computed = if (widest <= 0f) measured.width else ceil(widest).toInt()
                if (digitCellCache.size >= 64) digitCellCache.clear()
                digitCellCache[key] = computed
                computed
            }
        }
        return cell * text.length
    }

    internal fun update(
        text: String,
        style: TextStyle,
        color: Color,
        engine: TextEngine,
        softWrap: Boolean = true,
        minLines: Int = 1,
        onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    ) {
        val layoutStyle = if (style.color == null) style else style.copy(color = null)
        val nextMinLines = minLines.coerceAtLeast(1)
        val previousLayout = layout
        val previousKey = layoutKey
        if (this.text != text || this.style != layoutStyle || this.engine !== engine ||
            this.softWrap != softWrap || this.minLines != nextMinLines
        ) {
            val layoutReportedWidthBefore = layoutReportedWidth
            this.text = text
            this.style = layoutStyle
            this.engine = engine
            this.softWrap = softWrap
            this.minLines = nextMinLines
            val canPreview = previousLayout != null && previousKey != null &&
                onTextLayout == null && this.onTextLayout == null &&
                previousKey.engine === engine && previousKey.softWrap == softWrap &&
                previousKey.minLines == nextMinLines && previousKey.style == layoutStyle &&
                previousKey.density == density && previousKey.direction == layoutDirection
            if (canPreview) {
                val maxWidth = if (softWrap) previousKey.maxWidth else Int.MAX_VALUE
                val measured = TextMeasurer(engine, previousKey.density, previousKey.direction)
                    .measure(text, layoutStyle, maxWidth, previousKey.maxHeight)
                val nextKey = LayoutKey(
                    text, layoutStyle, maxWidth, previousKey.maxHeight, previousKey.density,
                    previousKey.direction, engine, softWrap, nextMinLines,
                )
                val previousHeight = maxOf(previousLayout.height, previousLayout.lineHeight * previousKey.minLines)
                val nextHeight = maxOf(measured.height, measured.lineHeight * nextMinLines)
                val nextWidth = reportedWidth(measured, layoutStyle, engine, previousKey.density, previousKey.direction)
                layout = measured
                layoutEmpty = measured.isEmpty
                layoutKey = nextKey
                reportedLayout = measured
                layoutReportedWidth = nextWidth
                layoutReportedHeight = nextHeight
                if (nextWidth != layoutReportedWidthBefore || nextHeight != previousHeight) invalidateMeasure()
            } else {
                layout = null
                layoutEmpty = true
                layoutKey = null
                reportedLayout = null
                invalidateMeasure()
            }
        }
        this.color = color
        this.onTextLayout = onTextLayout
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val measureMaxWidth = if (softWrap) constraints.maxWidth else Int.MAX_VALUE
        val key = LayoutKey(
            text,
            style,
            measureMaxWidth,
            constraints.maxHeight,
            scope.density,
            scope.layoutDirection,
            engine,
            softWrap,
            minLines,
        )
        val previousLayout = layout
        val previousKey = layoutKey
        val measured = if (previousLayout == null || previousKey == null) {
            TextMeasurer(engine, scope.density, scope.layoutDirection)
                .measure(text, style, measureMaxWidth, constraints.maxHeight)
                .also {
                    layout = it
                    layoutEmpty = it.isEmpty
                    layoutKey = key
                }
        } else if (previousKey == key) {
            previousLayout
        } else if (previousKey.sameContent(key) &&
            !previousLayout.didOverflowWidth && !previousLayout.didOverflowHeight &&
            previousLayout.width <= measureMaxWidth && previousLayout.height <= constraints.maxHeight &&
            previousLayout.lines.size == previousKey.text.count { it == '\n' } + 1
        ) {
            layoutKey = key
            previousLayout
        } else {
            TextMeasurer(engine, scope.density, scope.layoutDirection)
                .measure(text, style, measureMaxWidth, constraints.maxHeight)
                .also {
                    layout = it
                    layoutEmpty = it.isEmpty
                    layoutKey = key
                }
        }
        if (reportedLayout !== measured) {
            reportedLayout = measured
            onTextLayout?.invoke(measured.asTextLayoutResult())
        }
        val minHeight = measured.lineHeight * minLines.coerceAtLeast(1)
        val reportedWidth = reportedWidth(measured, style, engine, scope.density, scope.layoutDirection)
        val reportedHeight = maxOf(measured.height, minHeight)
        layoutReportedWidth = reportedWidth
        layoutReportedHeight = reportedHeight
        return scope.layout(
            constraints.constrainWidth(reportedWidth),
            constraints.constrainHeight(reportedHeight),
        )
    }

    override fun drawContent(scope: DrawScope) {
        val measured = layout ?: return
        selectionRegistrar?.let { registrar ->
            val selected = registrar.selection
            if (selected != null && selected.selectableId == semanticsId && !selected.isCollapsed) {
                selectionRects(TextRange(selected.start, selected.end)).forEach { rect ->
                    scope.drawRect(rect, selectionColor)
                }
            }
        }
        if (!layoutEmpty) {
            val drawColor = colorState?.value ?: color
            val available = scope.size.width
            val dx = when (style.textAlign) {
                cn.enaium.compencil.graphics.text.TextAlign.Start ->
                    if (layoutDirection.isRtl) (available - measured.width).coerceAtLeast(0f) else 0f
                cn.enaium.compencil.graphics.text.TextAlign.End ->
                    if (layoutDirection.isRtl) 0f else (available - measured.width).coerceAtLeast(0f)
                cn.enaium.compencil.graphics.text.TextAlign.Center ->
                    ((available - measured.width) * 0.5f).coerceAtLeast(0f)
                cn.enaium.compencil.graphics.text.TextAlign.Justify -> 0f
            }
            if (dx > 0f) scope.drawText(measured, Offset(dx, 0f), drawColor)
            else scope.drawText(measured, drawColor)
        }
    }

    /** Draws directly into [builder] without allocating a [DrawScope] for the common unselected case. */
    internal fun drawContentFast(builder: DisplayListBuilder, bounds: Rect): Boolean {
        val registrar = selectionRegistrar
        if (registrar != null) {
            val selected = registrar.selection
            if (selected != null && selected.selectableId == semanticsId && !selected.isCollapsed) {
                return false
            }
        }
        if (layoutEmpty) return true
        val measured = layout ?: return true
        val drawColor = colorState?.value ?: color
        val available = bounds.width
        val dx = when (style.textAlign) {
            cn.enaium.compencil.graphics.text.TextAlign.Start ->
                if (layoutDirection.isRtl) (available - measured.width).coerceAtLeast(0f) else 0f
            cn.enaium.compencil.graphics.text.TextAlign.End ->
                if (layoutDirection.isRtl) 0f else (available - measured.width).coerceAtLeast(0f)
            cn.enaium.compencil.graphics.text.TextAlign.Center ->
                ((available - measured.width) * 0.5f).coerceAtLeast(0f)
            cn.enaium.compencil.graphics.text.TextAlign.Justify -> 0f
        }
        val x = bounds.left + dx
        val y = bounds.top
        measured.colorMask?.let { colorLayer ->
            builder.drawImage(
                colorLayer,
                Rect(x, y, x + colorLayer.width, y + colorLayer.height),
            )
        }
        builder.drawText(Offset(x, y), measured, drawColor)
        return true
    }

    private data class LayoutKey(
        val text: String,
        val style: TextStyle,
        val maxWidth: Int,
        val maxHeight: Int,
        val density: Density,
        val direction: LayoutDirection,
        val engine: TextEngine,
        val softWrap: Boolean,
        val minLines: Int,
    ) {
        fun sameContent(other: LayoutKey): Boolean =
            text == other.text && style == other.style && density == other.density &&
                direction == other.direction && engine === other.engine &&
                softWrap == other.softWrap && minLines == other.minLines
    }
}

class CanvasNode internal constructor(composition: UiComposition) : UiNode("Canvas", composition) {

    var onDraw: ((DrawScope) -> Unit)? = null

    internal var drawBlock: (DrawScope.() -> Unit)? = null

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult =
        scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(constraints.minHeight),
        )

    override fun drawContent(scope: DrawScope) {
        drawBlock?.invoke(scope) ?: onDraw?.invoke(scope)
    }
}

enum class ContentScale {
    Fit,
    Crop,
    FillBounds,
    Inside,
    FillWidth,
    FillHeight,
    None,
}

class ImageNode internal constructor(composition: UiComposition) : UiNode("Image", composition) {

    var painter: Painter? = null
        private set

    var contentScale: ContentScale = ContentScale.Fit
        private set

    var alignment: Alignment = Alignment.Center
        private set

    var alpha: Float = 1f
        private set

    var filterQuality: FilterQuality = FilterQuality.Low
        private set

    var colorFilter: ColorFilter? = null
        private set

    var contentDescription: String? = null
        private set

    var clipToBounds: Boolean = true
        private set

    internal fun update(
        painter: Painter,
        contentScale: ContentScale,
        alignment: Alignment,
        alpha: Float,
        filterQuality: FilterQuality,
        colorFilter: ColorFilter?,
        contentDescription: String?,
        clipToBounds: Boolean,
    ) {
        val previousPainter = this.painter
        val painterChanged = previousPainter !== painter
        this.painter = painter
        this.contentScale = contentScale
        this.alignment = alignment
        this.alpha = alpha.coerceIn(0f, 1f)
        this.filterQuality = filterQuality
        this.colorFilter = colorFilter
        this.contentDescription = contentDescription
        this.clipToBounds = clipToBounds
        if (painterChanged) {
            val previousSize = previousPainter?.intrinsicSize(density)
            val nextSize = painter.intrinsicSize(density)
            if (previousSize != nextSize) invalidateMeasure()
        }
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val intrinsic = painter?.intrinsicSize(scope.density) ?: Size.Zero
        val width = intrinsic.width.roundToInt().coerceAtLeast(0)
        val height = intrinsic.height.roundToInt().coerceAtLeast(0)
        return scope.layout(
            constraints.constrainWidth(width),
            constraints.constrainHeight(height),
        )
    }

    override fun drawContent(scope: DrawScope) {
        val current = painter ?: return
        if (alpha <= 0f) return
        val intrinsic = current.intrinsicSize(scope.density)
        val destination = destinationRect(
            intrinsic = intrinsic,
            width = scope.size.width.toInt(),
            height = scope.size.height.toInt(),
            contentScale = contentScale,
            alignment = alignment,
            layoutDirection = scope.layoutDirection,
        )
        if (destination.width <= 0f || destination.height <= 0f) return
        if (clipToBounds) {
            val boundedPainter = current is BitmapPainter || current is ColorPainter || current is BrushPainter
            val needsClip = !boundedPainter || destination.left < 0f || destination.top < 0f ||
                destination.right > scope.size.width || destination.bottom > scope.size.height
            if (needsClip) {
                scope.clipRect(Rect(0f, 0f, scope.size.width, scope.size.height)) {
                    current.draw(this, destination, alpha, colorFilter, filterQuality)
                }
            } else {
                current.draw(scope, destination, alpha, colorFilter, filterQuality)
            }
        } else {
            current.draw(scope, destination, alpha, colorFilter, filterQuality)
        }
    }
}

internal fun destinationRect(
    intrinsic: Size,
    width: Int,
    height: Int,
    contentScale: ContentScale,
    alignment: Alignment = Alignment.Center,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): Rect {
    if (width <= 0 || height <= 0) return Rect.Zero
    if (intrinsic.width <= 0f || intrinsic.height <= 0f) {
        // An unspecified intrinsic size means the painter is defined in the
        // layout bounds. Color and brush painters are typical examples.
        return Rect(0f, 0f, width.toFloat(), height.toFloat())
    }
    val target = Size(width.toFloat(), height.toFloat())
    val scaled = when (contentScale) {
        ContentScale.FillBounds -> target
        ContentScale.None -> intrinsic
        ContentScale.Fit -> {
            val scale = min(width / intrinsic.width, height / intrinsic.height)
            Size(intrinsic.width * scale, intrinsic.height * scale)
        }
        ContentScale.Crop -> {
            val scale = max(width / intrinsic.width, height / intrinsic.height)
            Size(intrinsic.width * scale, intrinsic.height * scale)
        }
        ContentScale.Inside -> {
            val scale = min(1f, min(width / intrinsic.width, height / intrinsic.height))
            Size(intrinsic.width * scale, intrinsic.height * scale)
        }
        ContentScale.FillWidth -> {
            val scale = width / intrinsic.width
            Size(intrinsic.width * scale, intrinsic.height * scale)
        }
        ContentScale.FillHeight -> {
            val scale = height / intrinsic.height
            Size(intrinsic.width * scale, intrinsic.height * scale)
        }
    }
    val offset = alignment.align(scaled, target, layoutDirection)
    return Rect(
        offset.x,
        offset.y,
        offset.x + scaled.width,
        offset.y + scaled.height,
    )
}

/**
 * An editable text node with a committed value, directed selection and provisional IME text.
 */
class BasicTextFieldNode internal constructor(composition: UiComposition) :
    UiNode("BasicTextField", composition) {

    var value: String = ""
        private set

    var onValueChange: (String) -> Unit = {}
        private set

    var textStyle: TextStyle = TextStyle()
        private set

    var enabled: Boolean = true
        private set

    var singleLine: Boolean = false
        private set

    var interactionSource: MutableInteractionSource = MutableInteractionSource()
        private set

    var cursorColor: Color = Color.Black
        private set

    var cursorVisible: Boolean = true
        private set

    var textColor: Color = Color.Black
        private set

    var engine: TextEngine = BitmapTextEngine
        private set

    var placeholder: String? = null
        private set

    var keyboardActionHandler: (() -> Unit)? = null
        private set

    var readOnly: Boolean = false
        private set

    var onTextLayout: ((TextLayoutResult) -> Unit)? = null
        private set

    var keyboardOptions: KeyboardOptions = KeyboardOptions()
        private set

    var keyboardActions: KeyboardActions = KeyboardActions.Default
        private set

    var cursorBrush: Brush? = null
        private set

    var minLines: Int = 1
        private set

    var maxLines: Int = Int.MAX_VALUE
        private set

    var clipboard: ClipboardManager? = null
        private set

    var onTextFieldValueChange: ((TextFieldValue) -> Unit)? = null
        private set

    private var reportedLayout: TextLayout? = null

    private var inputStateValue = TextInputState("", TextRange(0))
    internal val selectionState = mutableStateOf(TextRange(0))

    var inputState: TextInputState
        get() = inputStateValue
        private set(value) {
            inputStateValue = value
            selectionState.value = value.selection
        }

    val cursorIndex: Int get() = inputState.selection.end
    private var originalSelection: TextRange? = null
    private var originalText: String? = null
    private val undoHistory = ArrayList<HistoryEntry>()
    private val redoHistory = ArrayList<HistoryEntry>()
    private var handleDrag: SelectionHandle? = null
    private var handleAnchor: Int = 0

    private data class HistoryEntry(val text: String, val selection: TextRange)

    internal val focusState = mutableStateOf(false)
    internal var isFocused: Boolean
        get() = focusState.value
        set(value) {
            focusState.value = value
        }

    private var layout: TextLayout? = null

    private var layoutKey: LayoutKey? = null

    private var caret = Rect.Zero

    /** Measured caret in composition-root pixels, available after the focused selection is laid out. */
    val caretBoundsInRoot: Rect?
        get() = if (isFocused && decoratedLayout === layout && decoratedState == inputState && !caret.isEmpty) {
            caret.translate(contentX.toFloat(), contentY.toFloat())
        } else null
    private val highlights = ArrayList<Rect>()
    private val underlines = ArrayList<Rect>()
    private var decoratedState: TextInputState? = null
    private var decoratedLayout: TextLayout? = null
    private var hintKey: LayoutKey? = null
    private var hintLayout: TextLayout? = null

    val semanticsProperties: SemanticsProperties
        get() = SemanticsProperties(
            role = SemanticsRole.TextField,
            label = placeholder,
            disabled = !enabled,
        )

    internal fun update(
        value: String,
        onValueChange: (String) -> Unit,
        textStyle: TextStyle,
        enabled: Boolean,
        singleLine: Boolean,
        interactionSource: MutableInteractionSource,
        cursorColor: Color,
        textColor: Color,
        placeholder: String?,
        engine: TextEngine,
        cursorVisible: Boolean = true,
        selection: TextRange? = null,
        keyboardActionHandler: (() -> Unit)? = null,
        readOnly: Boolean = false,
        visualTransformation: VisualTransformation = VisualTransformation.None,
        onTextLayout: ((TextLayoutResult) -> Unit)? = null,
        keyboardOptions: KeyboardOptions = KeyboardOptions(),
        keyboardActions: KeyboardActions = KeyboardActions.Default,
        cursorBrush: Brush? = null,
        minLines: Int = 1,
        maxLines: Int = Int.MAX_VALUE,
        clipboard: ClipboardManager? = null,
        onTextFieldValueChange: ((TextFieldValue) -> Unit)? = null,
        controlledComposition: TextRange? = null,
        applyComposition: Boolean = false,
    ) {
        val previousValue = this.value
        val previousTextStyle = this.textStyle
        val previousSingleLine = this.singleLine
        val previousPlaceholder = this.placeholder
        val previousEngine = this.engine
        val previousMinLines = this.minLines
        val previousMaxLines = this.maxLines
        val previousLayout = layout
        val previousLayoutKey = layoutKey
        if (this.value != value) {
            undoHistory.clear()
            redoHistory.clear()
            val keptSelection = if (applyComposition) originalSelection else null
            val keptText = if (applyComposition) originalText else null
            val keptComposition = if (applyComposition) inputState.composing else null
            inputState = TextInputState(
                value,
                (keptSelection ?: inputState.selection).inText(value),
                keptComposition?.inText(value),
            )
            originalSelection = keptSelection
            originalText = keptText
        }
        this.value = value
        this.onValueChange = onValueChange
        val lineLimit = if (singleLine) 1 else maxLines.coerceAtLeast(1)
        this.textStyle = textStyle.copy(maxLines = minOf(textStyle.maxLines, lineLimit))
        this.enabled = enabled
        this.singleLine = singleLine
        this.interactionSource = interactionSource
        this.cursorColor = cursorColor
        this.cursorVisible = cursorVisible
        this.textColor = textColor
        this.placeholder = placeholder
        this.engine = engine
        this.keyboardActionHandler = keyboardActionHandler
        this.readOnly = readOnly
        this.onTextLayout = onTextLayout
        this.keyboardOptions = keyboardOptions
        this.keyboardActions = keyboardActions
        this.cursorBrush = cursorBrush
        this.minLines = minLines.coerceAtLeast(1)
        this.maxLines = lineLimit
        this.clipboard = clipboard
        this.onTextFieldValueChange = onTextFieldValueChange
        var visualChanged = false
        if (selection != null && selection != inputState.selection) {
            inputState = inputState.copy(selection = selection.inText(inputState.text))
            visualChanged = true
        }
        if (applyComposition) {
            val target = controlledComposition?.inText(inputState.text)
            if (inputState.composing != target) {
                inputState = inputState.copy(composing = target)
                visualChanged = true
            }
            if (target == null) {
                originalSelection = null
                originalText = null
            }
        }
        val contentChanged = previousValue != this.value ||
            previousTextStyle != this.textStyle ||
            previousSingleLine != this.singleLine ||
            previousPlaceholder != this.placeholder ||
            previousEngine !== this.engine ||
            previousMinLines != this.minLines ||
            previousMaxLines != this.maxLines
        if (contentChanged) {
            val canPreview = this.singleLine && previousSingleLine && previousValue != this.value &&
                previousPlaceholder == this.placeholder &&
                previousTextStyle == this.textStyle && previousEngine === this.engine &&
                previousMinLines == this.minLines && previousMaxLines == this.maxLines &&
                !visualChanged && onTextLayout == null &&
                previousLayout != null && previousLayoutKey != null &&
                previousLayoutKey.density == density && previousLayoutKey.direction == layoutDirection &&
                previousLayoutKey.engine === this.engine &&
                previousLayoutKey.style == this.textStyle
            if (canPreview) {
                val oldKey = previousLayoutKey!!
                val oldLayout = previousLayout!!
                val measured = TextMeasurer(engine, oldKey.density, oldKey.direction).measure(
                    if (inputState.text.isEmpty()) " " else inputState.text,
                    this.textStyle,
                    Int.MAX_VALUE,
                )
                val nextKey = LayoutKey(
                    inputState.text,
                    this.textStyle,
                    Int.MAX_VALUE,
                    oldKey.density,
                    oldKey.direction,
                    engine,
                )
                val previousHeight = maxOf(
                    oldLayout.height,
                    if (previousMinLines > 1) oldLayout.lineHeight.coerceAtLeast(1) * previousMinLines else 1,
                    1,
                )
                val nextHeight = maxOf(
                    measured.height,
                    if (this.minLines > 1) measured.lineHeight.coerceAtLeast(1) * this.minLines else 1,
                    1,
                )
                layout = measured
                layoutKey = nextKey
                reportedLayout = measured
                if (measured.width != oldLayout.width || nextHeight != previousHeight) {
                    invalidateMeasure()
                }
            } else {
                layout = null
                layoutKey = null
                reportedLayout = null
                invalidateMeasure()
            }
        } else if (visualChanged) {
            invalidateMeasure()
        }
        if (!enabled && isFocused) composition.inputDispatcher.invalidateFocus(this)
    }

    internal fun applyFocus(focused: Boolean) {
        if (!focused) cancelComposition()
        val changed = isFocused != focused
        isFocused = focused
        interactionSource.setFocused(focused)
        if (changed) invalidateMeasure()
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val value = inputState.text
        val key = LayoutKey(
            value,
            textStyle,
            if (singleLine) Int.MAX_VALUE else constraints.maxWidth,
            scope.density,
            scope.layoutDirection,
            engine,
        )
        val measured = if (layout == null || layoutKey != key) {
            TextMeasurer(engine, scope.density, scope.layoutDirection).measure(
                if (value.isEmpty()) " " else value,
                textStyle,
                if (singleLine) Int.MAX_VALUE else constraints.maxWidth,
            ).also {
                layout = it
                layoutKey = key
            }
        } else {
            layout!!
        }
        val hint = placeholder?.takeIf { value.isEmpty() }
        if (hint == null) {
            hintKey = null
            hintLayout = null
        } else {
            val hintStyle = textStyle.copy(fontWeight = cn.enaium.compencil.graphics.text.FontWeight.Normal)
            val newKey = key.copy(value = hint, style = hintStyle)
            if (hintKey != newKey) {
                hintLayout = TextMeasurer(engine, scope.density, scope.layoutDirection).measure(hint, hintStyle, newKey.maxWidth)
                hintKey = newKey
            }
        }
        if (isFocused && (decoratedLayout !== measured || decoratedState != inputState)) {
            measureDecorations(measured, value, scope)
            decoratedLayout = measured
            decoratedState = inputState
        }
        if (reportedLayout !== measured) {
            reportedLayout = measured
            onTextLayout?.invoke(measured.asTextLayoutResult())
        }
        val minimumHeight = if (minLines > 1) measured.lineHeight.coerceAtLeast(1) * minLines else 1
        return scope.layout(
            constraints.constrainWidth(max(measured.width, 1)),
            constraints.constrainHeight(maxOf(measured.height, minimumHeight, 1)),
        )
    }

    override fun drawContent(scope: DrawScope) {
        val measured = layout ?: return
        val value = inputState.text
        if (isFocused) highlights.forEach { scope.drawRect(it, cursorColor.withAlpha(0.25f)) }
        if (value.isEmpty()) {
            hintLayout?.let { scope.drawText(it, textColor.withAlpha(0.5f)) }
        } else {
            scope.drawText(measured, textColor)
        }
        if (isFocused && enabled) {
            underlines.forEach { scope.drawRect(it, cursorColor) }
            if (cursorVisible) {
                val brush = cursorBrush
                if (brush != null) scope.drawRect(caret, brush) else scope.drawRect(caret, cursorColor)
            }
        }
    }

    private fun measureDecorations(measured: TextLayout, text: String, scope: MeasureScope) {
        highlights.clear()
        underlines.clear()
        var offset = 0
        val measurer = TextMeasurer(engine, scope.density, scope.layoutDirection)
        for (line in measured.lines) {
            val start = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
                else text.indexOf(line.text, offset).takeIf { it >= 0 } ?: offset
            val end = (if (line.sourceEnd >= 0) line.sourceEnd else start + line.text.length).coerceIn(start, text.length)
            fun x(index: Int): Float = line.left + when (index) {
                start -> 0f
                end -> line.width.toFloat()
                else -> measurer.measureAdvance(text.substring(start, index), textStyle)
            }
            val top = line.top.toFloat()
            val bottom = top + measured.lineHeight
            if (cursorIndex in start..end) {
                val left = x(cursorIndex)
                caret = Rect(left, top, left + 1, bottom)
            }
            fun mark(range: TextRange, list: MutableList<Rect>, y: Float) {
                val from = maxOf(range.min, start)
                val to = minOf(range.max, end)
                if (from < to) list.add(Rect(x(from), y, x(to), bottom))
            }
            mark(inputState.selection, highlights, top)
            inputState.composing?.let { mark(it, underlines, bottom - 1) }
            offset = end
            if (text.getOrNull(offset) == '\n') offset++
        }
    }

    internal fun selectAt(position: cn.enaium.compencil.geometry.Offset, extend: Boolean) {
        if (!enabled || !isFocused) return
        if (originalSelection != null) {
            cancelComposition()
            return
        }
        val offset = offsetAt(position) ?: return
        edit(TextEditEvent.Select(TextRange(if (extend) inputState.selection.start else offset, offset)))
    }

    internal fun selectWordAt(position: cn.enaium.compencil.geometry.Offset): Boolean {
        if (!enabled || !isFocused) return false
        if (originalSelection != null) {
            cancelComposition()
            return false
        }
        val offset = offsetAt(position) ?: return false
        val range = wordRangeAt(inputState.text, offset) ?: return false
        return edit(TextEditEvent.Select(range))
    }

    internal fun selectionHandlePositionInRoot(handle: SelectionHandle): Offset? {
        val selection = inputState.selection
        if (selection.collapsed) return null
        val measured = decoratedLayout ?: layout ?: return null
        val offset = if (handle == SelectionHandle.Start) selection.min else selection.max
        val local = offsetPosition(measured, inputState.text, offset) ?: return null
        return Offset(local.x + contentX, local.y + contentY)
    }

    internal fun selectionBoundsInRoot(): Rect? {
        if (highlights.isEmpty()) return null
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        for (rect in highlights) {
            left = minOf(left, rect.left + contentX)
            top = minOf(top, rect.top + contentY)
            right = maxOf(right, rect.right + contentX)
            bottom = maxOf(bottom, rect.bottom + contentY)
        }
        return if (left <= right && top <= bottom) Rect(left, top, right, bottom) else null
    }

    private fun offsetPosition(measured: TextLayout, text: String, offset: Int): Offset? {
        if (measured.lines.isEmpty()) return null
        val target = offset.coerceIn(0, text.length)
        val measurer = TextMeasurer(engine, density, layoutDirection)
        var lineOffset = 0
        for (line in measured.lines) {
            val start = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
            else text.indexOf(line.text, lineOffset).takeIf { it >= 0 } ?: lineOffset
            val end = (if (line.sourceEnd >= 0) line.sourceEnd else start + line.text.length)
                .coerceIn(start, text.length)
            if (target in start..end) {
                val x = line.left + when (target) {
                    start -> 0f
                    end -> line.width.toFloat()
                    else -> measurer.measureAdvance(text.substring(start, target), textStyle)
                }
                return Offset(x, (line.top + measured.lineHeight).toFloat())
            }
            lineOffset = end
            if (text.getOrNull(lineOffset) == '\n') lineOffset++
        }
        val last = measured.lines.last()
        return Offset((last.left + last.width).toFloat(), (last.top + measured.lineHeight).toFloat())
    }

    internal fun beginHandleDrag(handle: SelectionHandle): Boolean {
        val selection = inputState.selection
        if (selection.collapsed) return false
        handleDrag = handle
        handleAnchor = if (handle == SelectionHandle.Start) selection.max else selection.min
        return true
    }

    internal fun dragSelectionHandle(position: Offset) {
        handleDrag ?: return
        val offset = offsetAt(position) ?: return
        edit(TextEditEvent.Select(TextRange(handleAnchor, offset)))
    }

    internal fun endHandleDrag() {
        handleDrag = null
    }

    internal fun collapseSelection() {
        val selection = inputState.selection
        if (!selection.collapsed) edit(TextEditEvent.Select(TextRange(selection.max)))
    }

    internal fun selectAllText(): Boolean = edit(TextEditEvent.Select(TextRange(0, value.length)))

    internal fun cutSelection(): Boolean {
        if (readOnly || !copySelection()) return false
        return edit(TextEditEvent.Commit(""))
    }

    internal fun pasteFromClipboard(): Boolean {
        if (readOnly) return false
        val pasted = clipboard?.getText()?.text ?: return false
        return edit(TextEditEvent.Commit(pasted))
    }

    private fun offsetAt(position: cn.enaium.compencil.geometry.Offset): Int? {
        val measured = layout ?: return null
        if (measured.lines.isEmpty()) return null
        val text = inputState.text
        val lineIndex = ((position.y.toInt() - contentY) / measured.lineHeight.coerceAtLeast(1)).coerceIn(measured.lines.indices)
        var start = 0
        for (i in 0..lineIndex) {
            val line = measured.lines[i]
            start = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
                else text.indexOf(line.text, start).takeIf { it >= 0 } ?: start
            val end = (if (line.sourceEnd >= 0) line.sourceEnd else start + line.text.length).coerceIn(start, text.length)
            if (i == lineIndex) {
                val x = position.x - contentX - line.left
                val measurer = TextMeasurer(engine, density, layoutDirection)
                fun advance(index: Int): Float = when (index) {
                    start -> 0f
                    end -> line.width.toFloat()
                    else -> measurer.measureAdvance(text.substring(start, index), textStyle)
                }
                var low = start
                var high = end
                while (low < high) {
                    val middle = text.boundary(low + (high - low) / 2).coerceAtLeast(low)
                    val next = text.nextBoundary(middle).coerceAtMost(high)
                    if (x < (advance(middle) + advance(next)) / 2f) high = middle else low = next
                }
                return text.boundary(low)
            }
            start = end
            if (text.getOrNull(start) == '\n') start++
        }
        return null
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!enabled || !isFocused || !event.isPressed) return false
        if (originalSelection != null) {
            if (event.key == Key.Escape) cancelComposition()
            return event.key in listOf(Key.Escape, Key.Enter, Key.Backspace, Key.Delete, Key.ArrowLeft, Key.ArrowRight)
        }
        val selection = inputState.selection
        val primary = event.isCtrlPressed || event.isMetaPressed
        val wordModifier = event.isAltPressed || event.isCtrlPressed
        when (event.key) {
            Key.C -> if (primary) {
                copySelection()
                return true
            }
            Key.X -> if (primary) {
                if (!readOnly) {
                    copySelection()
                    edit(TextEditEvent.Commit(""))
                }
                return true
            }
            Key.V -> if (primary) {
                if (!readOnly) {
                    val pasted = clipboard?.getText()?.text
                    if (pasted != null) edit(TextEditEvent.Commit(pasted))
                }
                return true
            }
            Key.Z -> if (primary) {
                if (!readOnly) {
                    if (event.isShiftPressed) redo() else undo()
                }
                return true
            }
            Key.Y -> if (primary) {
                if (!readOnly) redo()
                return true
            }
            else -> Unit
        }
        val edge = selection.end
        val previous = value.boundary(edge - 1)
        val next = value.nextBoundary(edge)
        val line = lineBounds(value, edge)
        val destination = when (event.key) {
            Key.ArrowLeft -> when {
                !event.isShiftPressed && !selection.collapsed -> selection.min
                event.isMetaPressed -> line.first
                wordModifier -> previousWordBoundary(value, edge)
                else -> previous
            }
            Key.ArrowRight -> when {
                !event.isShiftPressed && !selection.collapsed -> selection.max
                event.isMetaPressed -> line.last
                wordModifier -> nextWordBoundary(value, edge)
                else -> next
            }
            Key.Home -> line.first
            Key.End -> line.last
            Key.A -> {
                if (!primary) return false
                return edit(TextEditEvent.Select(TextRange(0, value.length)))
            }
            Key.Backspace, Key.Delete -> {
                if (readOnly) return true
                val before = inputState.selection
                if (selection.collapsed) {
                    val target = when {
                        event.key == Key.Backspace && event.isMetaPressed -> line.first
                        event.key == Key.Delete && event.isMetaPressed -> line.last
                        event.key == Key.Backspace && wordModifier -> previousWordBoundary(value, edge)
                        event.key == Key.Delete && wordModifier -> nextWordBoundary(value, edge)
                        event.key == Key.Backspace -> previous
                        else -> next
                    }
                    if (target == edge) return true
                    inputState = inputState.copy(selection = TextRange(edge, target))
                }
                return edit(TextEditEvent.Commit(""), before)
            }
            Key.Enter -> {
                if (singleLine) {
                    invokeKeyboardAction()
                } else if (!readOnly) {
                    edit(TextEditEvent.Commit("\n"))
                }
                return true
            }
            else -> return false
        }
        return edit(TextEditEvent.Select(TextRange(if (event.isShiftPressed) selection.start else destination, destination)))
    }

    private fun lineBounds(text: String, offset: Int): IntRange {
        val measured = layout ?: return 0..text.length
        if (measured.lines.isEmpty()) return 0..text.length
        var start = 0
        for (line in measured.lines) {
            val lineStart = if (line.sourceStart >= 0) line.sourceStart.coerceAtMost(text.length)
                else text.indexOf(line.text, start).takeIf { it >= 0 } ?: start
            val lineEnd = (if (line.sourceEnd >= 0) line.sourceEnd else lineStart + line.text.length)
                .coerceIn(lineStart, text.length)
            if (offset <= lineEnd || line === measured.lines.last()) return lineStart..lineEnd
            start = lineEnd
            if (text.getOrNull(start) == '\n') start++
        }
        return 0..text.length
    }

    private fun previousWordBoundary(text: String, offset: Int): Int {
        var index = offset.coerceIn(0, text.length)
        while (index > 0 && text[index - 1].isWhitespace()) index--
        while (index > 0 && !text[index - 1].isWhitespace()) index--
        return text.boundary(index)
    }

    private fun nextWordBoundary(text: String, offset: Int): Int {
        var index = offset.coerceIn(0, text.length)
        while (index < text.length && text[index].isWhitespace()) index++
        while (index < text.length && !text[index].isWhitespace()) index++
        return text.boundary(index)
    }

    private fun undo() {
        val entry = undoHistory.removeLastOrNull() ?: return
        redoHistory.add(HistoryEntry(inputState.text, inputState.selection))
        applyHistory(entry)
    }

    private fun redo() {
        val entry = redoHistory.removeLastOrNull() ?: return
        undoHistory.add(HistoryEntry(inputState.text, inputState.selection))
        applyHistory(entry)
    }

    private fun applyHistory(entry: HistoryEntry) {
        originalSelection = null
        originalText = null
        inputState = TextInputState(entry.text, entry.selection.inText(entry.text))
        if (entry.text != value) {
            value = entry.text
            onValueChange(entry.text)
        }
        notifyTextFieldValue()
        invalidateMeasure()
    }

    override fun onTextInput(text: String): Boolean {
        if (readOnly) return false
        return edit(TextEditEvent.Commit(text))
    }

    private fun invokeKeyboardAction() {
        keyboardActionHandler?.invoke()
        keyboardActions.forAction(keyboardOptions.imeAction)?.invoke()
    }

    internal fun copySelection(): Boolean {
        val selection = inputState.selection
        if (selection.collapsed) return false
        val manager = clipboard ?: return false
        val text = inputState.text
        val start = selection.min.coerceIn(0, text.length)
        val end = selection.max.coerceIn(start, text.length)
        if (start == end) return false
        manager.setText(AnnotatedString(text.substring(start, end)))
        return true
    }

    private fun notifyTextFieldValue() {
        onTextFieldValueChange?.invoke(
            TextFieldValue(inputState.text, inputState.selection, inputState.composing),
        )
    }

    internal fun edit(event: TextEditEvent, historySelection: TextRange? = null): Boolean {
        if (!enabled || !isFocused) return false
        if (readOnly && (event is TextEditEvent.Commit || event is TextEditEvent.Compose)) return false
        val state = inputState
        val range = state.composing ?: state.selection
        when (event) {
            TextEditEvent.Cancel -> cancelComposition()
            is TextEditEvent.Select -> {
                inputState = state.copy(selection = event.range.inText(state.text))
                notifyTextFieldValue()
            }
            is TextEditEvent.Compose -> {
                if (originalSelection == null) {
                    originalSelection = state.selection
                    originalText = state.text
                }
                val replacement = filterInput(event.text)
                val text = state.text.replaceRange(range.min, range.max, replacement)
                val selection = event.selection.inText(event.text)
                fun offset(i: Int) = range.min + if (replacement.length == event.text.length) i else filterInput(event.text.take(i)).length
                inputState = TextInputState(text, TextRange(offset(selection.start), offset(selection.end)), TextRange(range.min, range.min + replacement.length))
                notifyTextFieldValue()
            }
            is TextEditEvent.Commit -> {
                val replacement = filterInput(event.text)
                val text = state.text.replaceRange(range.min, range.max, replacement)
                if (text != state.text) {
                    undoHistory.add(HistoryEntry(state.text, historySelection ?: state.selection))
                    if (undoHistory.size > 200) undoHistory.removeAt(0)
                    redoHistory.clear()
                }
                originalSelection = null
                originalText = null
                inputState = TextInputState(text, TextRange(range.min + replacement.length).inText(text))
                if (text != value) {
                    value = text
                    onValueChange(text)
                }
                notifyTextFieldValue()
            }
        }
        invalidateMeasure()
        return true
    }

    private fun filterInput(text: String) = if (singleLine) text.replace("\n", "").replace("\r", "") else text

    private fun cancelComposition() {
        val selection = originalSelection ?: return
        val text = originalText ?: value
        inputState = TextInputState(text, selection.inText(text))
        originalSelection = null
        originalText = null
        notifyTextFieldValue()
        invalidateMeasure()
    }

    private data class LayoutKey(
        val value: String,
        val style: TextStyle,
        val maxWidth: Int,
        val density: Density,
        val direction: LayoutDirection,
        val engine: TextEngine,
    )
}

@Composable
fun rememberInteractionSource(): MutableInteractionSource =
    cn.enaium.compencil.runtime.remember { MutableInteractionSource() }
