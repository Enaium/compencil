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
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import kotlinx.coroutines.delay
import kotlin.math.max

/** The color used by text and icons that do not specify an explicit color. */
val LocalContentColor = compositionLocalOf { Color.Black }

/** The default text style used by text and text fields. */
val LocalTextStyle = compositionLocalOf { TextStyle() }

data class BorderStroke(val width: Dp, val color: Color)

@NonRestartableComposable
@Composable
fun Box(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Box", boxPolicy(contentAlignment))
    node.modifier = modifier
    node.composeInlineChildren(content)
}

@NonRestartableComposable
@Composable
fun Row(
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalAlignment: Alignment = CenterVertically,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Row", rowPolicy(horizontalArrangement, verticalAlignment))
    node.modifier = modifier
    node.composeInlineChildren(content)
}

@NonRestartableComposable
@Composable
fun Column(
    modifier: Modifier = Modifier,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalAlignment: Alignment = Alignment.CenterStart,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Column", columnPolicy(verticalArrangement, horizontalAlignment))
    node.modifier = modifier
    node.composeInlineChildren(content)
}

@NonRestartableComposable
@Composable
fun Spacer(modifier: Modifier) {
    val node = currentUiScope.obtainLayout("Spacer", SpacerPolicy)
    node.modifier = modifier
}

@NonRestartableComposable
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: cn.enaium.compencil.graphics.text.TextOverflow =
        cn.enaium.compencil.graphics.text.TextOverflow.Clip,
) {
    val engine = LocalTextEngine.current
    val resolvedColor = color ?: LocalContentColor.current
    val resolvedStyle = if (maxLines == style.maxLines && overflow == style.overflow) style
        else style.copy(maxLines = maxLines, overflow = overflow)
    val registrar = LocalSelectionRegistrar.current
    val node = currentUiScope.obtainText()
    node.update(text, resolvedStyle, resolvedColor, engine)
    node.selectionRegistrar = registrar
    node.modifier = modifier
    (registrar as? SelectionRegistry)?.register(node)
}

@NonRestartableComposable
@Composable
fun BasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(text, modifier, style = style)
}

@NonRestartableComposable
@Composable
fun Canvas(
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit,
) {
    val node = currentUiScope.obtainCanvas()
    node.onDraw = { scope -> scope.onDraw() }
    node.modifier = modifier
}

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
    val painter = remember(image) { BitmapPainter(image) }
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
    onTextLayout: ((TextLayout) -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorBrush: Brush? = null,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
) {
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
    onTextLayout: ((TextLayout) -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorBrush: Brush? = null,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
) {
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
    onTextLayout: ((TextLayout) -> Unit)?,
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

private fun createBoxPolicy(contentAlignment: Alignment): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val count = measurables.size
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(constraints.minHeight),
        )
    }
    val placeables = ArrayList<Placeable>(count)
    var width = constraints.minWidth
    var height = constraints.minHeight
    for (index in 0 until count) {
        val placeable = measurables[index].measure(childConstraints)
        placeables.add(placeable)
        if (placeable.width > width) width = placeable.width
        if (placeable.height > height) height = placeable.height
    }
    width = constraints.constrainWidth(width)
    height = constraints.constrainHeight(height)
    scope.layout(width, height) { originX, originY ->
        for (index in placeables.indices) {
            val placeable = placeables[index]
            val child = (measurables[index] as? ChildMeasurable)?.node
            val alignment = child?.alignmentValue ?: contentAlignment
            val offset = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            )
            placeable.place(originX + offset.x, originY + offset.y)
        }
    }
}

private val DefaultBoxPolicy = createBoxPolicy(Alignment.TopStart)

private fun boxPolicy(contentAlignment: Alignment): MeasurePolicy {
    if (contentAlignment == Alignment.TopStart) return DefaultBoxPolicy
    val composition = currentUiScope.composition
    val last = composition.lastBoxPolicy
    if (last != null && contentAlignment == composition.lastBoxAlignment) return last
    val cache = composition.boxPolicyCache
    cache[contentAlignment]?.let {
        composition.lastBoxAlignment = contentAlignment
        composition.lastBoxPolicy = it
        return it
    }
    if (cache.size >= 64) cache.clear()
    return createBoxPolicy(contentAlignment).also {
        cache[contentAlignment] = it
        composition.lastBoxAlignment = contentAlignment
        composition.lastBoxPolicy = it
    }
}

private fun createRowPolicy(
    arrangement: HorizontalArrangement,
    verticalAlignment: Alignment,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val count = measurables.size
    val maxWidth = constraints.maxWidth
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(0),
            constraints.constrainHeight(constraints.minHeight),
        ) { _, _ -> }
    }
    if (count == 1) {
        val measurable = measurables[0]
        val node = (measurable as? ChildMeasurable)?.node
        val weight = node?.weightElement
        val width: Int
        val placeable: Placeable
        if (weight != null) {
            val weightedWidth = if (constraints.hasBoundedWidth) maxWidth else 0
            placeable = measurable.measure(Constraints(weightedWidth, weightedWidth, 0, constraints.maxHeight))
            width = constraints.constrainWidth(weightedWidth)
        } else {
            placeable = measurable.measure(Constraints(0, maxWidth, 0, constraints.maxHeight))
            width = constraints.constrainWidth(placeable.width)
        }
        val height = constraints.constrainHeight(placeable.height)
        val alignment = node?.alignmentValue ?: verticalAlignment
        val arrangementX = arrangement.arrange(
            width,
            intArrayOf(placeable.width),
            scope.layoutDirection,
            scope.density,
        )[0]
        return@MeasurePolicy scope.layout(width, height) { originX, originY ->
            val offsetY = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            ).y
            placeable.place(originX + arrangementX, originY + offsetY)
        }
    }
    val spacing = with(scope.density) { arrangement.spacing.roundToPx() }
    val gaps = spacing * (count - 1).coerceAtLeast(0)
    var weightedCount = 0
    var totalWeight = 0f
    for (index in 0 until count) {
        val weight = (measurables[index] as? ChildMeasurable)?.node?.weightElement
        if (weight != null) {
            weightedCount++
            totalWeight += weight.weight
        }
    }
    val placeables: List<Placeable>
    if (weightedCount == 0) {
        val measured = ArrayList<Placeable>(count)
        var usedWidth = gaps
        for (index in 0 until count) {
            val available = if (constraints.hasBoundedWidth) (maxWidth - usedWidth).coerceAtLeast(0) else maxWidth
            val placeable = measurables[index].measure(Constraints(0, available, 0, constraints.maxHeight))
            measured.add(placeable)
            usedWidth += placeable.width
        }
        placeables = measured
    } else {
        val weights = FloatArray(count)
        for (index in 0 until count) {
            weights[index] = (measurables[index] as? ChildMeasurable)?.node?.weightElement?.weight ?: -1f
        }
        val measured = arrayOfNulls<Placeable>(count)
        var usedWidth = gaps
        for (index in 0 until count) {
            if (weights[index] >= 0f) continue
            val available = if (constraints.hasBoundedWidth) (maxWidth - usedWidth).coerceAtLeast(0) else maxWidth
            val placeable = measurables[index].measure(Constraints(0, available, 0, constraints.maxHeight))
            measured[index] = placeable
            usedWidth += placeable.width
        }
        val remaining = if (maxWidth == Int.MAX_VALUE) 0 else (maxWidth - usedWidth).coerceAtLeast(0)
        for (index in 0 until count) {
            val weight = weights[index]
            if (weight < 0f) continue
            val width = if (totalWeight <= 0f) 0 else (remaining * weight / totalWeight).toInt()
            measured[index] = measurables[index].measure(Constraints(width, width, 0, constraints.maxHeight))
        }
        @Suppress("UNCHECKED_CAST")
        placeables = (measured as Array<Placeable>).asList()
    }
    var contentWidth = gaps
    var maxHeight = constraints.minHeight
    for (placeable in placeables) {
        contentWidth += placeable.width
        if (placeable.height > maxHeight) maxHeight = placeable.height
    }
    val width = constraints.constrainWidth(contentWidth)
    val height = constraints.constrainHeight(maxHeight)
    val sizes = IntArray(count) { placeables[it].width }
    val positions = arrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
    scope.layout(width, height) { originX, originY ->
        for (index in 0 until count) {
            val placeable = placeables[index]
            val alignment = (measurables[index] as? ChildMeasurable)?.node?.alignmentValue
                ?: verticalAlignment
            val offsetY = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            ).y
            placeable.place(originX + positions[index], originY + offsetY)
        }
    }
}

private val DefaultRowPolicy = createRowPolicy(HorizontalArrangement.Start, CenterVertically)

private fun rowPolicy(
    arrangement: HorizontalArrangement,
    verticalAlignment: Alignment,
): MeasurePolicy {
    if (arrangement === HorizontalArrangement.Start && verticalAlignment == CenterVertically) {
        return DefaultRowPolicy
    }
    val composition = currentUiScope.composition
    val last = composition.lastRowPolicy
    if (last != null && verticalAlignment == composition.lastRowAlignment &&
        (arrangement === composition.lastRowArrangement || arrangement == composition.lastRowArrangement)
    ) return last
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
    if (count == 0) {
        return@MeasurePolicy scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(0),
        ) { _, _ -> }
    }
    if (count == 1) {
        val measurable = measurables[0]
        val node = (measurable as? ChildMeasurable)?.node
        val weight = node?.weightElement
        val height: Int
        val placeable: Placeable
        if (weight != null) {
            val weightedHeight = if (constraints.hasBoundedHeight) maxHeight else 0
            placeable = measurable.measure(Constraints(0, constraints.maxWidth, weightedHeight, weightedHeight))
            height = constraints.constrainHeight(weightedHeight)
        } else {
            placeable = measurable.measure(Constraints(0, constraints.maxWidth, 0, maxHeight))
            height = constraints.constrainHeight(placeable.height)
        }
        val width = constraints.constrainWidth(placeable.width)
        val alignment = node?.alignmentValue ?: horizontalAlignment
        val arrangementY = arrangement.arrange(
            height,
            intArrayOf(placeable.height),
            scope.layoutDirection,
            scope.density,
        )[0]
        return@MeasurePolicy scope.layout(width, height) { originX, originY ->
            val offsetX = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            ).x
            placeable.place(originX + offsetX, originY + arrangementY)
        }
    }
    val spacing = with(scope.density) { arrangement.spacing.roundToPx() }
    val gaps = spacing * (count - 1).coerceAtLeast(0)
    var weightedCount = 0
    var totalWeight = 0f
    for (index in 0 until count) {
        val weight = (measurables[index] as? ChildMeasurable)?.node?.weightElement
        if (weight != null) {
            weightedCount++
            totalWeight += weight.weight
        }
    }
    val placeables: List<Placeable>
    if (weightedCount == 0) {
        val measured = ArrayList<Placeable>(count)
        var usedHeight = gaps
        for (index in 0 until count) {
            val available = if (constraints.hasBoundedHeight) (maxHeight - usedHeight).coerceAtLeast(0) else maxHeight
            val placeable = measurables[index].measure(Constraints(0, constraints.maxWidth, 0, available))
            measured.add(placeable)
            usedHeight += placeable.height
        }
        placeables = measured
    } else {
        val weights = FloatArray(count)
        for (index in 0 until count) {
            weights[index] = (measurables[index] as? ChildMeasurable)?.node?.weightElement?.weight ?: -1f
        }
        val measured = arrayOfNulls<Placeable>(count)
        var usedHeight = gaps
        for (index in 0 until count) {
            if (weights[index] >= 0f) continue
            val available = if (constraints.hasBoundedHeight) (maxHeight - usedHeight).coerceAtLeast(0) else maxHeight
            val placeable = measurables[index].measure(Constraints(0, constraints.maxWidth, 0, available))
            measured[index] = placeable
            usedHeight += placeable.height
        }
        val remaining = if (maxHeight == Int.MAX_VALUE) 0 else (maxHeight - usedHeight).coerceAtLeast(0)
        for (index in 0 until count) {
            val weight = weights[index]
            if (weight < 0f) continue
            val height = if (totalWeight <= 0f) 0 else (remaining * weight / totalWeight).toInt()
            measured[index] = measurables[index].measure(Constraints(0, constraints.maxWidth, height, height))
        }
        @Suppress("UNCHECKED_CAST")
        placeables = (measured as Array<Placeable>).asList()
    }
    var maxWidth = constraints.minWidth
    var contentHeight = gaps
    for (placeable in placeables) {
        if (placeable.width > maxWidth) maxWidth = placeable.width
        contentHeight += placeable.height
    }
    val width = constraints.constrainWidth(maxWidth)
    val height = constraints.constrainHeight(contentHeight)
    val sizes = IntArray(count) { placeables[it].height }
    val positions = arrangement.arrange(height, sizes, scope.layoutDirection, scope.density)
    scope.layout(width, height) { originX, originY ->
        for (index in 0 until count) {
            val placeable = placeables[index]
            val alignment = (measurables[index] as? ChildMeasurable)?.node?.alignmentValue
                ?: horizontalAlignment
            val offsetX = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            ).x
            placeable.place(originX + offsetX, originY + positions[index])
        }
    }
}

private val DefaultColumnPolicy = createColumnPolicy(VerticalArrangement.Top, Alignment.CenterStart)

private fun columnPolicy(
    arrangement: VerticalArrangement,
    horizontalAlignment: Alignment,
): MeasurePolicy {
    if (arrangement === VerticalArrangement.Top && horizontalAlignment == Alignment.CenterStart) {
        return DefaultColumnPolicy
    }
    val composition = currentUiScope.composition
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
