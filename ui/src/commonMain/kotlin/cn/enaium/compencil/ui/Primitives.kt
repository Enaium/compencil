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

import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.GroupFreeComposable
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.currentCompositionLocalContext
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import kotlinx.coroutines.delay
import kotlin.math.max

private var localContentColorReadCount = 0

/** The color used by text and icons that do not specify an explicit color. */
val LocalContentColor = compositionLocalOf({ Color.Black }) { localContentColorReadCount++ }

/**
 * Optional draw-time content color state. Primitives such as [Text] resolve
 * this state during drawing so selection-driven content colors can change
 * without recomposing the content subtree.
 */
val LocalContentColorState = compositionLocalOf<State<Color>?> { null }

/** The default text style used by text and text fields. */
val LocalTextStyle = compositionLocalOf { TextStyle() }

data class BorderStroke(val width: Dp, val color: Color)

/**
 * Receiver scope for [Box] content. Besides [align], children can opt into
 * matching the box's resolved size through [matchParentSize].
 */
interface BoxScope {

    /** Aligns this child inside the enclosing box. */
    fun Modifier.align(alignment: Alignment): Modifier = then(AlignElement(alignment))

    /**
     * Matches this child's size to the enclosing box. The child does not
     * influence the box's measured size and is measured with fixed bounds.
     */
    fun Modifier.matchParentSize(): Modifier = then(MatchParentSizeElement())
}

/** Receiver scope for [Row] content. */
interface RowScope {

    /** Distributes the row's remaining main-axis space to this child by [weight]. */
    fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier =
        then(WeightElement(weight, fill))

    /** Aligns this child on the row's cross axis. */
    fun Modifier.align(alignment: Alignment): Modifier = then(AlignElement(alignment))

    /** Aligns this child against its siblings using a shared vertical anchor line. */
    fun Modifier.alignBy(alignment: Alignment): Modifier = then(AlignByElement(alignment))

    /** Aligns this child against its siblings using their bottom anchor line. */
    fun Modifier.alignByBaseline(): Modifier = then(AlignByElement(Alignment.BottomStart))
}

/** Receiver scope for [Column] content. */
interface ColumnScope {

    /** Distributes the column's remaining main-axis space to this child by [weight]. */
    fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier =
        then(WeightElement(weight, fill))

    /** Aligns this child on the column's cross axis. */
    fun Modifier.align(alignment: Alignment): Modifier = then(AlignElement(alignment))

    /** Aligns this child against its siblings using a shared horizontal anchor line. */
    fun Modifier.alignBy(alignment: Alignment): Modifier = then(AlignByElement(alignment))

    /** Aligns this child against its siblings using their end anchor line. */
    fun Modifier.alignByBaseline(): Modifier = then(AlignByElement(Alignment.BottomStart))
}

private object BoxScopeInstance : BoxScope

private object RowScopeInstance : RowScope

private object ColumnScopeInstance : ColumnScope

@NonRestartableComposable
@Composable
fun Box(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = currentUiScope
    val node = scope.obtainLayout("Box", boxPolicy(scope.composition, contentAlignment, propagateMinConstraints))
    node.modifier = modifier
    node.composeInlineChildren(BoxScopeInstance, content)
}

@NonRestartableComposable
@Composable
fun Row(
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalAlignment: Alignment = CenterVertically,
    content: @Composable RowScope.() -> Unit,
) {
    val scope = currentUiScope
    val node = scope.obtainLayout("Row", rowPolicy(scope.composition, horizontalArrangement, verticalAlignment))
    node.modifier = modifier
    node.composeInlineChildren(RowScopeInstance, content)
}

@NonRestartableComposable
@Composable
fun Column(
    modifier: Modifier = Modifier,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalAlignment: Alignment = Alignment.CenterStart,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = currentUiScope
    val node = scope.obtainLayout("Column", columnPolicy(scope.composition, verticalArrangement, horizontalAlignment))
    node.modifier = modifier
    node.composeInlineChildren(ColumnScopeInstance, content)
}

@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Spacer(modifier: Modifier) {
    val node = currentUiScope.obtainLayout("Spacer", SpacerPolicy)
    node.modifier = modifier
}

@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    fontSize: Sp = style.fontSize,
    fontStyle: FontStyle = style.fontStyle,
    fontWeight: FontWeight = style.fontWeight,
    fontFamily: FontFamily? = style.fontFamily,
    letterSpacing: Sp = style.letterSpacing,
    textDecoration: TextDecoration = style.decoration,
    textAlign: TextAlign = style.textAlign,
    lineHeight: Sp = style.lineHeight,
) {
    val locals = currentCompositionLocalContext
    val node = currentUiScope.obtainText()
    if (node.colorState == null &&
        node.selectionRegistrar == null &&
        node.text == text &&
        (node.rawTextStyle === style || node.rawTextStyle == style) &&
        node.rawTextColor == color &&
        node.rawTextMaxLines == maxLines &&
        node.rawTextOverflow == overflow &&
        node.rawTextSoftWrap == softWrap &&
        node.rawTextMinLines == minLines &&
        node.rawTextOnLayout === onTextLayout &&
        node.rawFontSize == fontSize &&
        node.rawFontStyle == fontStyle &&
        node.rawFontWeight == fontWeight &&
        node.rawFontFamily == fontFamily &&
        node.rawLetterSpacing == letterSpacing &&
        node.rawTextDecoration == textDecoration &&
        node.rawTextAlign == textAlign &&
        node.rawLineHeight == lineHeight &&
        node.modifier === modifier
    ) {
        if (locals === node.rawTextInputs) return
        val engine = LocalTextEngine.read(locals)
        if (engine === node.engine && LocalSelectionRegistrar.read(locals) == null) {
            val resolvedColor = color ?: style.color ?: LocalContentColor.read(locals)
            if (node.color != resolvedColor) node.color = resolvedColor
            node.rawTextInputs = locals
            return
        }
    }
    val engine = LocalTextEngine.read(locals)
    val dynamicColor = if (color == null && style.color == null) LocalContentColorState.read(locals) else null
    val resolvedColor = if (dynamicColor != null) {
        Color.Black
    } else {
        color ?: style.color ?: LocalContentColor.read(locals)
    }
    val resolvedStyle = if (
        fontSize == style.fontSize && fontWeight == style.fontWeight && fontStyle == style.fontStyle &&
        fontFamily == style.fontFamily && letterSpacing == style.letterSpacing &&
        textDecoration == style.decoration && textAlign == style.textAlign &&
        lineHeight == style.lineHeight && maxLines == style.maxLines && overflow == style.overflow
    ) {
        style
    } else {
        style.copy(
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            decoration = textDecoration,
            textAlign = textAlign,
            lineHeight = lineHeight,
            maxLines = maxLines,
            overflow = overflow,
        )
    }
    val registrar = LocalSelectionRegistrar.read(locals)
    node.update(text, resolvedStyle, resolvedColor, engine, softWrap, minLines, onTextLayout)
    node.updateSelectionRegistrar(registrar)
    if (registrar != null) {
        node.selectionColor = LocalSelectionColors.read(locals).backgroundColor
    }
    node.modifier = modifier
    node.colorState = dynamicColor
    node.rawTextInputs = locals
    node.rawTextStyle = style
    node.rawTextColor = color
    node.rawTextMaxLines = maxLines
    node.rawTextOverflow = overflow
    node.rawTextSoftWrap = softWrap
    node.rawTextMinLines = minLines
    node.rawTextOnLayout = onTextLayout
    node.rawFontSize = fontSize
    node.rawFontStyle = fontStyle
    node.rawFontWeight = fontWeight
    node.rawFontFamily = fontFamily
    node.rawLetterSpacing = letterSpacing
    node.rawTextDecoration = textDecoration
    node.rawTextAlign = textAlign
    node.rawLineHeight = lineHeight
}

/**
 * Draws text whose color is resolved from [colorState] during the draw pass,
 * so selection-driven color changes do not recompose the text.
 */
@NonRestartableComposable
@Composable
fun DynamicColorText(
    text: String,
    colorState: State<Color>,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val locals = currentCompositionLocalContext
    val engine = LocalTextEngine.read(locals)
    val layoutStyle = if (style.color == null) style else style.copy(color = null)
    val registrar = LocalSelectionRegistrar.read(locals)
    val node = currentUiScope.obtainText()
    node.update(text, layoutStyle, Color.Black, engine, softWrap = true, minLines = 1)
    node.updateSelectionRegistrar(registrar)
    if (registrar != null) {
        node.selectionColor = LocalSelectionColors.read(locals).backgroundColor
    }
    node.modifier = modifier
    node.colorState = colorState
    node.rawTextInputs = null
}

/**
 * Provides [initialColor] to composition-time content readers while exposing
 * [colorState] to primitives that resolve the color during drawing. If content
 * reads [LocalContentColor] directly while composing, [onCompositionRead] runs
 * so the caller can subscribe to the underlying state.
 */
@NonRestartableComposable
@Composable
fun DynamicContentColor(
    colorState: State<Color>,
    initialColor: Color,
    content: @Composable () -> Unit,
    onCompositionRead: () -> Unit = {},
) {
    val before = localContentColorReadCount
    CompositionLocalProvider(
        LocalContentColor provides initialColor,
        LocalContentColorState provides colorState,
        content = content,
    )
    if (localContentColorReadCount != before) onCompositionRead()
}

@GroupFreeComposable
@NonRestartableComposable
@Composable
fun BasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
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
    )
}

@NonRestartableComposable
@Composable
fun Canvas(
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit,
) {
    val node = currentUiScope.obtainCanvas()
    node.drawBlock = onDraw
    node.modifier = modifier
}

@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Image(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    val node = currentUiScope.obtainImage()
    node.update(
        painter,
        contentScale,
        alignment,
        alpha,
        filterQuality,
        colorFilter,
        contentDescription,
        clipToBounds,
    )
    node.modifier = if (contentDescription != null) {
        modifier.semantics {
            role = SemanticsRole.Image
            this.contentDescription = contentDescription
            label = contentDescription
        }
    } else {
        modifier
    }
}

@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Image(
    image: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    val painter = BitmapPainter(image)
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

@Composable
fun Surface(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    contentColor: Color = Color.Black,
    shape: Shape = RectangleShape,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val composed = modifier
        .background(color, shape)
        .clip(shape)
        .let { base ->
            if (border != null) base.border(border.width, border.color, shape) else base
        }
    cn.enaium.compencil.runtime.CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(composed) {
            content()
        }
    }
}

@Composable
fun Divider(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFE0E0E0u),
    thickness: Dp = 1.dp,
) {
    Box(modifier.fillMaxWidth().height(thickness).background(color)) {}
}

@Composable
fun Layout(
    modifier: Modifier = Modifier,
    measurePolicy: MeasurePolicy,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Layout", measurePolicy)
    node.modifier = modifier
    node.measurePolicy = measurePolicy
    node.composeChildren(content)
}

@Composable
fun BasicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    singleLine: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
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
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) {
    val inner: @Composable () -> Unit = {
        BasicTextFieldCore(
            value = value,
            onValueChange = onValueChange,
            onTextFieldValueChange = null,
            modifier = modifier,
            enabled = enabled,
            textStyle = textStyle,
            singleLine = singleLine,
            interactionSource = interactionSource,
            cursorColor = cursorColor,
            textColor = textColor,
            placeholder = placeholder,
            selection = selection,
            keyboardActionHandler = keyboardActionHandler,
            readOnly = readOnly,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = cursorBrush,
            minLines = minLines,
            maxLines = maxLines,
        )
    }
    decorationBox(inner)
}

/** Text-field overload driven by a [TextFieldValue] with selection and composition. */
@Composable
fun BasicTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    singleLine: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    cursorColor: Color? = null,
    textColor: Color? = null,
    placeholder: String? = null,
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorBrush: Brush? = null,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) {
    val inner: @Composable () -> Unit = {
        BasicTextFieldCore(
            value = value.text,
            onValueChange = {},
            onTextFieldValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            textStyle = textStyle,
            singleLine = singleLine,
            interactionSource = interactionSource,
            cursorColor = cursorColor,
            textColor = textColor,
            placeholder = placeholder,
            selection = value.selection,
            keyboardActionHandler = null,
            readOnly = readOnly,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = cursorBrush,
            minLines = minLines,
            maxLines = maxLines,
            controlledComposition = value.composition,
            applyControlledComposition = true,
        )
    }
    decorationBox(inner)
}

@NonRestartableComposable
@Composable
private fun BasicTextFieldCore(
    value: String,
    onValueChange: (String) -> Unit,
    onTextFieldValueChange: ((TextFieldValue) -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    textStyle: TextStyle,
    singleLine: Boolean,
    interactionSource: MutableInteractionSource?,
    cursorColor: Color?,
    textColor: Color?,
    placeholder: String?,
    selection: TextRange?,
    keyboardActionHandler: (() -> Unit)?,
    readOnly: Boolean,
    visualTransformation: VisualTransformation,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    cursorBrush: Brush?,
    minLines: Int,
    maxLines: Int,
    controlledComposition: TextRange? = null,
    applyControlledComposition: Boolean = false,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val engine = LocalTextEngine.current
    val clipboard = LocalClipboardManager.current
    val resolvedTextColor = textColor ?: LocalContentColor.current
    val transformed = if (visualTransformation === VisualTransformation.None) {
        null
    } else {
        remember(value, visualTransformation) { visualTransformation.filter(AnnotatedString(value)) }
    }
    val displayValue = transformed?.text?.text ?: value
    val mapping = transformed?.offsetMapping ?: OffsetMapping.Identity
    val displaySelection = selection?.let { range ->
        if (transformed == null) range else TextRange(
            mapping.originalToTransformed(range.start).coerceIn(0, displayValue.length),
            mapping.originalToTransformed(range.end).coerceIn(0, displayValue.length),
        )
    }
    val displayComposition = controlledComposition?.let { range ->
        if (transformed == null) range else TextRange(
            mapping.originalToTransformed(range.start).coerceIn(0, displayValue.length),
            mapping.originalToTransformed(range.end).coerceIn(0, displayValue.length),
        )
    }
    val handleDisplayChange: (String) -> Unit = { proposed ->
        if (transformed == null) {
            onValueChange(proposed)
        } else {
            onValueChange(mapDisplayEditToOriginal(value, displayValue, proposed, mapping))
        }
    }
    val handleValueChange: ((TextFieldValue) -> Unit)? = onTextFieldValueChange?.let { callback ->
        { updated ->
            if (transformed == null) {
                callback(updated)
            } else {
                val rawText = mapDisplayEditToOriginal(value, displayValue, updated.text, mapping)
                val start = mapping.transformedToOriginal(updated.selection.start).coerceIn(0, rawText.length)
                val end = mapping.transformedToOriginal(updated.selection.end).coerceIn(0, rawText.length)
                val composition = updated.composition?.let { range ->
                    val from = mapping.transformedToOriginal(range.start).coerceIn(0, rawText.length)
                    val to = mapping.transformedToOriginal(range.end).coerceIn(from, rawText.length)
                    TextRange(from, to)
                }
                callback(TextFieldValue(rawText, TextRange(start, end), composition))
            }
        }
    }
    val focused = source.isFocused.value
    val cursorVisible = remember { mutableStateOf(true) }
    LaunchedEffect(focused, value) {
        cursorVisible.value = focused
        while (focused) {
            delay(500)
            cursorVisible.value = !cursorVisible.value
        }
    }
    val node = currentUiScope.obtainBasicTextField()
    node.update(
        value = displayValue,
        onValueChange = handleDisplayChange,
        textStyle = textStyle,
        enabled = enabled,
        singleLine = singleLine,
        interactionSource = source,
        cursorColor = cursorColor ?: resolvedTextColor,
        textColor = resolvedTextColor,
        placeholder = placeholder,
        engine = engine,
        cursorVisible = cursorVisible.value,
        selection = displaySelection,
        keyboardActionHandler = keyboardActionHandler,
        readOnly = readOnly,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = cursorBrush,
        minLines = minLines,
        maxLines = maxLines,
        clipboard = clipboard,
        onTextFieldValueChange = handleValueChange,
        controlledComposition = displayComposition,
        applyComposition = applyControlledComposition,
    )
    node.modifier = modifier.then(FocusableElement(enabled, source))
    FieldSelectionOverlay(node)
}

private fun createBoxPolicy(
    contentAlignment: Alignment,
    propagateMinConstraints: Boolean,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val childConstraints = if (propagateMinConstraints) {
        constraints
    } else {
        constraints.copy(minWidth = 0, minHeight = 0)
    }
    val count = measurables.size
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(constraints.minHeight),
        )
    }
    if (count == 1) {
        val measurable = measurables[0]
        val node = (measurable as? ChildMeasurable)?.node
        if (node?.matchParentSize == true) {
            val width = constraints.constrainWidth(constraints.minWidth)
            val height = constraints.constrainHeight(constraints.minHeight)
            val placeable = measurable.measure(Constraints.fixed(width, height))
            return@MeasurePolicy scope.layout(width, height) { originX, originY ->
                placeable.place(originX, originY)
            }
        }
        val placeable = measurable.measure(childConstraints)
        val width = constraints.constrainWidth(placeable.width)
        val height = constraints.constrainHeight(placeable.height)
        val alignment = node?.alignmentValue ?: contentAlignment
        return@MeasurePolicy scope.layout(width, height) { originX, originY ->
            val offsetX = alignment.alignX(placeable.width, width, scope.layoutDirection)
            val offsetY = alignment.alignY(placeable.height, height)
            placeable.place(originX + offsetX, originY + offsetY)
        }
    }
    val placeables = arrayOfNulls<Placeable>(count)
    var width = constraints.minWidth
    var height = constraints.minHeight
    var hasMatchParent = false
    for (index in 0 until count) {
        val node = (measurables[index] as? ChildMeasurable)?.node
        if (node?.matchParentSize == true) {
            hasMatchParent = true
            continue
        }
        val placeable = measurables[index].measure(childConstraints)
        placeables[index] = placeable
        if (placeable.width > width) width = placeable.width
        if (placeable.height > height) height = placeable.height
    }
    width = constraints.constrainWidth(width)
    height = constraints.constrainHeight(height)
    // Match-parent children are measured against the resolved box size so
    // they never influence how large the box itself becomes.
    if (hasMatchParent) {
        val fixed = Constraints.fixed(width, height)
        for (index in 0 until count) {
            val node = (measurables[index] as? ChildMeasurable)?.node
            if (node?.matchParentSize == true) placeables[index] = measurables[index].measure(fixed)
        }
    }
    scope.layout(width, height) { originX, originY ->
        for (index in 0 until count) {
            val placeable = placeables[index] ?: continue
            val node = (measurables[index] as? ChildMeasurable)?.node
            if (node?.matchParentSize == true) {
                placeable.place(originX, originY)
                continue
            }
            val alignment = node?.alignmentValue ?: contentAlignment
            val offsetX = alignment.alignX(placeable.width, width, scope.layoutDirection)
            val offsetY = alignment.alignY(placeable.height, height)
            placeable.place(originX + offsetX, originY + offsetY)
        }
    }
}

private val DefaultBoxPolicy = createBoxPolicy(Alignment.TopStart, false)

private fun boxPolicy(
    composition: UiComposition,
    contentAlignment: Alignment,
    propagateMinConstraints: Boolean = false,
): MeasurePolicy {
    if (contentAlignment == Alignment.TopStart && !propagateMinConstraints) return DefaultBoxPolicy
    val last = composition.lastBoxPolicy
    if (last != null &&
        contentAlignment == composition.lastBoxAlignment &&
        propagateMinConstraints == composition.lastBoxPropagate
    ) return last
    val key = contentAlignment to propagateMinConstraints
    val cache = composition.boxPolicyCache
    cache[key]?.let {
        composition.lastBoxAlignment = contentAlignment
        composition.lastBoxPropagate = propagateMinConstraints
        composition.lastBoxPolicy = it
        return it
    }
    if (cache.size >= 64) cache.clear()
    return createBoxPolicy(contentAlignment, propagateMinConstraints).also {
        cache[key] = it
        composition.lastBoxAlignment = contentAlignment
        composition.lastBoxPropagate = propagateMinConstraints
        composition.lastBoxPolicy = it
    }
}

private fun createRowPolicy(
    arrangement: HorizontalArrangement,
    verticalAlignment: Alignment,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val count = measurables.size
    val maxWidth = constraints.maxWidth
    val boundedWidth = constraints.hasBoundedWidth
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(0),
            constraints.constrainHeight(constraints.minHeight),
        ) { _, _ -> }
    }
    val fastGap = arrangement.fastSpacing()
    if (fastGap != null) {
        var special = false
        for (index in 0 until count) {
            val node = (measurables[index] as? ChildMeasurable)?.node
            if (node?.weightElement != null || node?.alignByElement != null) {
                special = true
                break
            }
        }
        if (!special) {
            val gap = if (fastGap == Dp.Zero) 0 else with(scope.density) { fastGap.roundToPx() }
            if (count == 1) {
                val placeable = measurables[0].measure(
                    Constraints(0, maxWidth, 0, constraints.maxHeight),
                )
                val width = constraints.constrainWidth(placeable.width)
                val height = constraints.constrainHeight(maxOf(constraints.minHeight, placeable.height))
                val node = (measurables[0] as? ChildMeasurable)?.node
                val alignment = node?.alignmentValue ?: verticalAlignment
                return@MeasurePolicy scope.layout(width, height) { originX, originY ->
                    val offsetY = alignment.alignY(placeable.height, height)
                    placeable.place(originX, originY + offsetY)
                }
            }
            val placeables = arrayOfNulls<Placeable>(count)
            var usedWidth = gap * (count - 1)
            for (index in 0 until count) {
                val available = if (boundedWidth) (maxWidth - usedWidth).coerceAtLeast(0) else maxWidth
                val placeable = measurables[index].measure(
                    Constraints(0, available, 0, constraints.maxHeight),
                )
                placeables[index] = placeable
                usedWidth += placeable.width
            }
            val width = constraints.constrainWidth(usedWidth)
            var maxHeight = constraints.minHeight
            for (index in 0 until count) {
                val placeable = placeables[index] ?: continue
                if (placeable.height > maxHeight) maxHeight = placeable.height
            }
            val height = constraints.constrainHeight(maxHeight)
            val rtl = scope.layoutDirection.isRtl
            return@MeasurePolicy scope.layout(width, height) { originX, originY ->
                var cursor = 0
                for (index in 0 until count) {
                    val placeable = placeables[index] ?: continue
                    val node = (measurables[index] as? ChildMeasurable)?.node
                    val alignment = node?.alignmentValue ?: verticalAlignment
                    val offsetY = alignment.alignY(placeable.height, height)
                    val x = if (rtl) width - cursor - placeable.width else cursor
                    placeable.place(originX + x, originY + offsetY)
                    cursor += placeable.width + gap
                }
            }
        }
    }
    val nodes = arrayOfNulls<UiNode>(count)
    val hasWeight = BooleanArray(count)
    val weights = FloatArray(count)
    var totalWeight = 0f
    for (index in 0 until count) {
        val node = (measurables[index] as? ChildMeasurable)?.node
        nodes[index] = node
        val weight = node?.weightElement
        if (weight != null) {
            hasWeight[index] = true
            val value = weight.weight.coerceAtLeast(0f)
            weights[index] = value
            totalWeight += value
        }
    }
    val gap = with(scope.density) { arrangement.spacing.roundToPx() }
    val gaps = gap * (count - 1).coerceAtLeast(0)
    val placeables = arrayOfNulls<Placeable>(count)
    // Non-weighted children are measured first with the remaining main-axis
    // space, matching Compose's sequential first pass.
    var usedWidth = gaps
    for (index in 0 until count) {
        if (hasWeight[index]) continue
        val available = if (boundedWidth) (maxWidth - usedWidth).coerceAtLeast(0) else maxWidth
        val placeable = measurables[index].measure(Constraints(0, available, 0, constraints.maxHeight))
        placeables[index] = placeable
        usedWidth += placeable.width
    }
    if (totalWeight > 0f) {
        if (boundedWidth) {
            val remaining = (maxWidth - usedWidth).coerceAtLeast(0)
            for (index in 0 until count) {
                if (!hasWeight[index]) continue
                val share = (remaining * weights[index] / totalWeight).roundToIntCompat()
                val fill = nodes[index]?.weightElement?.fill ?: true
                placeables[index] = if (fill) {
                    measurables[index].measure(Constraints(share, share, 0, constraints.maxHeight))
                } else {
                    measurables[index].measure(Constraints(0, share, 0, constraints.maxHeight))
                }
            }
            // Space left by non-filling weighted children is redistributed to
            // the filling weighted siblings proportionally.
            var leftover = remaining
            for (index in 0 until count) {
                if (hasWeight[index]) leftover -= placeables[index]!!.width
            }
            if (leftover > 0) {
                var fillWeight = 0f
                for (index in 0 until count) {
                    if (hasWeight[index] && (nodes[index]?.weightElement?.fill ?: true)) {
                        fillWeight += weights[index]
                    }
                }
                if (fillWeight > 0f) {
                    for (index in 0 until count) {
                        if (!hasWeight[index] || !(nodes[index]?.weightElement?.fill ?: true)) continue
                        val extra = (leftover * weights[index] / fillWeight).roundToIntCompat()
                        val target = (placeables[index]!!.width + extra).coerceAtLeast(0)
                        placeables[index] =
                            measurables[index].measure(Constraints(target, target, 0, constraints.maxHeight))
                    }
                }
            }
        } else {
            for (index in 0 until count) {
                if (hasWeight[index]) {
                    placeables[index] =
                        measurables[index].measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
                }
            }
        }
    } else if (hasWeight.any { it }) {
        // Weights that sum to zero still form a weighted row; when the main
        // axis is bounded they collapse to zero width like Compose.
        for (index in 0 until count) {
            if (hasWeight[index]) {
                val width = if (boundedWidth) 0 else constraints.maxWidth
                placeables[index] = measurables[index].measure(Constraints(width, width, 0, constraints.maxHeight))
            }
        }
    }
    var contentWidth = gaps
    var maxHeight = constraints.minHeight
    val sizes = IntArray(count)
    for (index in 0 until count) {
        val placeable = placeables[index] ?: continue
        sizes[index] = placeable.width
        contentWidth += placeable.width
        if (placeable.height > maxHeight) maxHeight = placeable.height
    }
    val width = if (totalWeight > 0f && boundedWidth) {
        constraints.constrainWidth(maxWidth)
    } else {
        constraints.constrainWidth(contentWidth)
    }
    val height = constraints.constrainHeight(maxHeight)
    val positions = arrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
    scope.layout(width, height) { originX, originY ->
        var commonAnchor = Int.MIN_VALUE
        val anchors = IntArray(count) { Int.MIN_VALUE }
        for (index in 0 until count) {
            val alignBy = nodes[index]?.alignByElement ?: continue
            val placeable = placeables[index] ?: continue
            val anchor = anchorOffset(alignBy.alignment.verticalBias, placeable.height)
            anchors[index] = anchor
            if (anchor > commonAnchor) commonAnchor = anchor
        }
        for (index in 0 until count) {
            val placeable = placeables[index] ?: continue
            val offsetY = if (anchors[index] != Int.MIN_VALUE) {
                commonAnchor - anchors[index]
            } else {
                val alignment = nodes[index]?.alignmentValue ?: verticalAlignment
                alignment.alignY(placeable.height, height)
            }
            placeable.place(originX + positions[index], originY + offsetY)
        }
    }
}

/** Computes the cross-axis offset of an anchor line in a child of [size]. */
private fun anchorOffset(bias: Float, size: Int): Int =
    ((size - 1).coerceAtLeast(0) * (bias.coerceIn(-1f, 1f) + 1f) * 0.5f).roundToIntCompat()

private val DefaultRowPolicy = createRowPolicy(HorizontalArrangement.Start, CenterVertically)

private fun rowPolicy(
    composition: UiComposition,
    arrangement: HorizontalArrangement,
    verticalAlignment: Alignment,
): MeasurePolicy {
    if (arrangement === HorizontalArrangement.Start && verticalAlignment == CenterVertically) {
        return DefaultRowPolicy
    }
    val last = composition.lastRowPolicy
    if (last != null && verticalAlignment == composition.lastRowAlignment &&
        (arrangement === composition.lastRowArrangement || arrangement == composition.lastRowArrangement)
    ) return last
    val recentAlignments = composition.recentRowAlignments
    val recentArrangements = composition.recentRowArrangements
    for (index in 0 until 4) {
        val recentAlignment = recentAlignments[index] ?: continue
        val recentArrangement = recentArrangements[index] ?: continue
        if (verticalAlignment == recentAlignment &&
            (arrangement === recentArrangement || arrangement == recentArrangement)
        ) {
            val policy = composition.recentRowPolicies[index]!!
            composition.lastRowArrangement = arrangement
            composition.lastRowAlignment = verticalAlignment
            composition.lastRowPolicy = policy
            return policy
        }
    }
    val cache = composition.rowPolicyCache
    val key = arrangement to verticalAlignment
    cache[key]?.let {
        composition.lastRowArrangement = arrangement
        composition.lastRowAlignment = verticalAlignment
        composition.lastRowPolicy = it
        return it
    }
    if (cache.size >= 64) cache.clear()
    return createRowPolicy(arrangement, verticalAlignment).also {
        cache[key] = it
        val slot = composition.recentRowNext
        composition.recentRowNext = (slot + 1) and 3
        recentArrangements[slot] = arrangement
        recentAlignments[slot] = verticalAlignment
        composition.recentRowPolicies[slot] = it
        composition.lastRowArrangement = arrangement
        composition.lastRowAlignment = verticalAlignment
        composition.lastRowPolicy = it
    }
}

private fun createColumnPolicy(
    arrangement: VerticalArrangement,
    horizontalAlignment: Alignment,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val count = measurables.size
    val maxHeight = constraints.maxHeight
    val boundedHeight = constraints.hasBoundedHeight
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(0),
        ) { _, _ -> }
    }
    val fastGap = arrangement.fastSpacing()
    if (fastGap != null) {
        var special = false
        for (index in 0 until count) {
            val node = (measurables[index] as? ChildMeasurable)?.node
            if (node?.weightElement != null || node?.alignByElement != null) {
                special = true
                break
            }
        }
        if (!special) {
            val gap = if (fastGap == Dp.Zero) 0 else with(scope.density) { fastGap.roundToPx() }
            if (count == 1) {
                val placeable = measurables[0].measure(
                    Constraints(0, constraints.maxWidth, 0, maxHeight),
                )
                val width = constraints.constrainWidth(maxOf(constraints.minWidth, placeable.width))
                val height = constraints.constrainHeight(placeable.height)
                val node = (measurables[0] as? ChildMeasurable)?.node
                val alignment = node?.alignmentValue ?: horizontalAlignment
                return@MeasurePolicy scope.layout(width, height) { originX, originY ->
                    val offsetX = alignment.alignX(placeable.width, width, scope.layoutDirection)
                    placeable.place(originX + offsetX, originY)
                }
            }
            val placeables = arrayOfNulls<Placeable>(count)
            var usedHeight = gap * (count - 1)
            var maxWidth = constraints.minWidth
            for (index in 0 until count) {
                val available = if (boundedHeight) (maxHeight - usedHeight).coerceAtLeast(0) else maxHeight
                val placeable = measurables[index].measure(
                    Constraints(0, constraints.maxWidth, 0, available),
                )
                placeables[index] = placeable
                usedHeight += placeable.height
                if (placeable.width > maxWidth) maxWidth = placeable.width
            }
            val width = constraints.constrainWidth(maxWidth)
            val height = constraints.constrainHeight(usedHeight)
            return@MeasurePolicy scope.layout(width, height) { originX, originY ->
                var cursor = 0
                for (index in 0 until count) {
                    val placeable = placeables[index] ?: continue
                    val node = (measurables[index] as? ChildMeasurable)?.node
                    val alignment = node?.alignmentValue ?: horizontalAlignment
                    val offsetX = alignment.alignX(placeable.width, width, scope.layoutDirection)
                    placeable.place(originX + offsetX, originY + cursor)
                    cursor += placeable.height + gap
                }
            }
        }
    }
    val nodes = arrayOfNulls<UiNode>(count)
    val hasWeight = BooleanArray(count)
    val weights = FloatArray(count)
    var totalWeight = 0f
    for (index in 0 until count) {
        val node = (measurables[index] as? ChildMeasurable)?.node
        nodes[index] = node
        val weight = node?.weightElement
        if (weight != null) {
            hasWeight[index] = true
            val value = weight.weight.coerceAtLeast(0f)
            weights[index] = value
            totalWeight += value
        }
    }
    val gap = with(scope.density) { arrangement.spacing.roundToPx() }
    val gaps = gap * (count - 1).coerceAtLeast(0)
    val placeables = arrayOfNulls<Placeable>(count)
    var usedHeight = gaps
    for (index in 0 until count) {
        if (hasWeight[index]) continue
        val available = if (boundedHeight) (maxHeight - usedHeight).coerceAtLeast(0) else maxHeight
        val placeable = measurables[index].measure(Constraints(0, constraints.maxWidth, 0, available))
        placeables[index] = placeable
        usedHeight += placeable.height
    }
    if (totalWeight > 0f) {
        if (boundedHeight) {
            val remaining = (maxHeight - usedHeight).coerceAtLeast(0)
            for (index in 0 until count) {
                if (!hasWeight[index]) continue
                val share = (remaining * weights[index] / totalWeight).roundToIntCompat()
                val fill = nodes[index]?.weightElement?.fill ?: true
                placeables[index] = if (fill) {
                    measurables[index].measure(Constraints(0, constraints.maxWidth, share, share))
                } else {
                    measurables[index].measure(Constraints(0, constraints.maxWidth, 0, share))
                }
            }
            var leftover = remaining
            for (index in 0 until count) {
                if (hasWeight[index]) leftover -= placeables[index]!!.height
            }
            if (leftover > 0) {
                var fillWeight = 0f
                for (index in 0 until count) {
                    if (hasWeight[index] && (nodes[index]?.weightElement?.fill ?: true)) {
                        fillWeight += weights[index]
                    }
                }
                if (fillWeight > 0f) {
                    for (index in 0 until count) {
                        if (!hasWeight[index] || !(nodes[index]?.weightElement?.fill ?: true)) continue
                        val extra = (leftover * weights[index] / fillWeight).roundToIntCompat()
                        val target = (placeables[index]!!.height + extra).coerceAtLeast(0)
                        placeables[index] =
                            measurables[index].measure(Constraints(0, constraints.maxWidth, target, target))
                    }
                }
            }
        } else {
            for (index in 0 until count) {
                if (hasWeight[index]) {
                    placeables[index] =
                        measurables[index].measure(Constraints(0, constraints.maxWidth, 0, maxHeight))
                }
            }
        }
    } else if (hasWeight.any { it }) {
        for (index in 0 until count) {
            if (hasWeight[index]) {
                val height = if (boundedHeight) 0 else constraints.maxHeight
                placeables[index] = measurables[index].measure(Constraints(0, constraints.maxWidth, height, height))
            }
        }
    }
    var maxWidth = constraints.minWidth
    var contentHeight = gaps
    val sizes = IntArray(count)
    for (index in 0 until count) {
        val placeable = placeables[index] ?: continue
        sizes[index] = placeable.height
        contentHeight += placeable.height
        if (placeable.width > maxWidth) maxWidth = placeable.width
    }
    val width = constraints.constrainWidth(maxWidth)
    val height = if (totalWeight > 0f && boundedHeight) {
        constraints.constrainHeight(maxHeight)
    } else {
        constraints.constrainHeight(contentHeight)
    }
    val positions = arrangement.arrange(height, sizes, scope.layoutDirection, scope.density)
    val rtl = scope.layoutDirection.isRtl
    scope.layout(width, height) { originX, originY ->
        var commonAnchor = Int.MIN_VALUE
        val anchors = IntArray(count) { Int.MIN_VALUE }
        for (index in 0 until count) {
            val alignBy = nodes[index]?.alignByElement ?: continue
            val placeable = placeables[index] ?: continue
            val bias = if (rtl) -alignBy.alignment.horizontalBias else alignBy.alignment.horizontalBias
            val anchor = anchorOffset(bias, placeable.width)
            anchors[index] = anchor
            if (anchor > commonAnchor) commonAnchor = anchor
        }
        for (index in 0 until count) {
            val placeable = placeables[index] ?: continue
            val offsetX = if (anchors[index] != Int.MIN_VALUE) {
                commonAnchor - anchors[index]
            } else {
                val alignment = nodes[index]?.alignmentValue ?: horizontalAlignment
                alignment.alignX(placeable.width, width, scope.layoutDirection)
            }
            placeable.place(originX + offsetX, originY + positions[index])
        }
    }
}

private val DefaultColumnPolicy = createColumnPolicy(VerticalArrangement.Top, Alignment.CenterStart)

private fun columnPolicy(
    composition: UiComposition,
    arrangement: VerticalArrangement,
    horizontalAlignment: Alignment,
): MeasurePolicy {
    if (arrangement === VerticalArrangement.Top && horizontalAlignment == Alignment.CenterStart) {
        return DefaultColumnPolicy
    }
    val last = composition.lastColumnPolicy
    if (last != null && horizontalAlignment == composition.lastColumnAlignment &&
        (arrangement === composition.lastColumnArrangement || arrangement == composition.lastColumnArrangement)
    ) return last
    val cache = composition.columnPolicyCache
    val key = arrangement to horizontalAlignment
    cache[key]?.let {
        composition.lastColumnArrangement = arrangement
        composition.lastColumnAlignment = horizontalAlignment
        composition.lastColumnPolicy = it
        return it
    }
    if (cache.size >= 64) cache.clear()
    return createColumnPolicy(arrangement, horizontalAlignment).also {
        cache[key] = it
        composition.lastColumnArrangement = arrangement
        composition.lastColumnAlignment = horizontalAlignment
        composition.lastColumnPolicy = it
    }
}

private val SpacerPolicy: MeasurePolicy = MeasurePolicy { scope, _, constraints ->
    scope.layout(
        constraints.constrainWidth(constraints.minWidth),
        constraints.constrainHeight(constraints.minHeight),
    )
}
