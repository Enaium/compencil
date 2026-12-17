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

@Composable
fun Box(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Box", boxPolicy(contentAlignment))
    node.modifier = modifier
    node.measurePolicy = boxPolicy(contentAlignment)
    node.composeChildren(content)
}

@Composable
fun Row(
    modifier: Modifier = Modifier,
    horizontalArrangement: HorizontalArrangement = HorizontalArrangement.Start,
    verticalAlignment: Alignment = CenterVertically,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Row", rowPolicy(horizontalArrangement, verticalAlignment))
    node.modifier = modifier
    node.measurePolicy = rowPolicy(horizontalArrangement, verticalAlignment)
    node.composeChildren(content)
}

@Composable
fun Column(
    modifier: Modifier = Modifier,
    verticalArrangement: VerticalArrangement = VerticalArrangement.Top,
    horizontalAlignment: Alignment = Alignment.CenterStart,
    content: @Composable () -> Unit,
) {
    val node = currentUiScope.obtainLayout("Column", columnPolicy(verticalArrangement, horizontalAlignment))
    node.modifier = modifier
    node.measurePolicy = columnPolicy(verticalArrangement, horizontalAlignment)
    node.composeChildren(content)
}

@Composable
fun Spacer(modifier: Modifier) {
    val node = currentUiScope.obtainLayout("Spacer", spacerPolicy())
    node.modifier = modifier
    node.measurePolicy = spacerPolicy()
}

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
    val resolvedStyle = style.copy(maxLines = maxLines, overflow = overflow)
    val registrar = LocalSelectionRegistrar.current
    val node = currentUiScope.obtainText()
    node.update(text, resolvedStyle, resolvedColor, engine)
    node.selectionRegistrar = registrar
    node.modifier = modifier
    (registrar as? SelectionRegistry)?.register(node)
}

@Composable
fun BasicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(text, modifier, style = style)
}

@Composable
fun Canvas(
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit,
) {
    val node = currentUiScope.obtainCanvas()
    node.onDraw = { scope -> scope.onDraw() }
    node.modifier = modifier
}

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
}

private fun boxPolicy(contentAlignment: Alignment): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placeables = measurables.map { it.measure(childConstraints) }
    var width = constraints.minWidth
    var height = constraints.minHeight
    placeables.forEach {
        width = max(width, it.width)
        height = max(height, it.height)
    }
    width = constraints.constrainWidth(width)
    height = constraints.constrainHeight(height)
    scope.layout(width, height) { originX, originY ->
        for (index in placeables.indices) {
            val placeable = placeables[index]
            val child = (measurables[index] as? ChildMeasurable)?.node
            val alignment = child?.modifier?.alignmentValue ?: contentAlignment
            val offset = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, height),
                scope.layoutDirection,
            )
            placeable.place(originX + offset.x, originY + offset.y)
        }
    }
}

private fun rowPolicy(
    arrangement: HorizontalArrangement,
    verticalAlignment: Alignment,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val weights = measurables.map { (it as? ChildMeasurable)?.node?.modifier?.weightValue }
    val totalWeight = weights.filterNotNull().sumOf { it.weight.toDouble() }.toFloat()
    val weightedIndexes = weights.indices.filter { weights[it] != null }
    val unweightedIndexes = weights.indices.filter { weights[it] == null }

    val maxWidth = constraints.maxWidth
    val unweightedPlaceables = HashMap<Int, Placeable>()
    val gaps = with(scope.density) { arrangement.spacing.roundToPx() } * (measurables.size - 1).coerceAtLeast(0)
    var usedWidth = gaps
    unweightedIndexes.forEach { index ->
        val available = if (constraints.hasBoundedWidth) (maxWidth - usedWidth).coerceAtLeast(0) else maxWidth
        val placeable = measurables[index].measure(
            Constraints(0, available, 0, constraints.maxHeight),
        )
        unweightedPlaceables[index] = placeable
        usedWidth += placeable.width
    }

    val remaining = if (maxWidth == Int.MAX_VALUE) 0 else (maxWidth - usedWidth).coerceAtLeast(0)
    val weightedPlaceables = HashMap<Int, Placeable>()
    weightedIndexes.forEach { index ->
        val weight = weights[index]!!.weight
        val width = if (totalWeight <= 0f) 0 else (remaining * weight / totalWeight).toInt()
        weightedPlaceables[index] = measurables[index].measure(
            Constraints(width, width, 0, constraints.maxHeight),
        )
    }

    val placeables = measurables.indices.map { index ->
        unweightedPlaceables[index] ?: weightedPlaceables[index]!!
    }
    val measuredWidth = constraints.constrainWidth(gaps + placeables.sumOf { it.width })
    val measuredHeight = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: constraints.minHeight)
    val width = measuredWidth
    val sizes = IntArray(placeables.size) { placeables[it].width }
    val positions = arrangement.arrange(width, sizes, scope.layoutDirection, scope.density)
    scope.layout(width, measuredHeight) { originX, originY ->
        for (index in placeables.indices) {
            val placeable = placeables[index]
            val alignment = (measurables[index] as? ChildMeasurable)?.node?.modifier?.alignmentValue
                ?: verticalAlignment
            val offsetY = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(width, measuredHeight),
                scope.layoutDirection,
            ).y
            placeable.place(originX + positions[index], originY + offsetY)
        }
    }
}

private fun columnPolicy(
    arrangement: VerticalArrangement,
    horizontalAlignment: Alignment,
): MeasurePolicy = MeasurePolicy { scope, measurables, constraints ->
    val weights = measurables.map { (it as? ChildMeasurable)?.node?.modifier?.weightValue }
    val totalWeight = weights.filterNotNull().sumOf { it.weight.toDouble() }.toFloat()
    val weightedIndexes = weights.indices.filter { weights[it] != null }
    val unweightedIndexes = weights.indices.filter { weights[it] == null }

    val maxHeight = constraints.maxHeight
    val unweightedPlaceables = HashMap<Int, Placeable>()
    val gaps = with(scope.density) { arrangement.spacing.roundToPx() } * (measurables.size - 1).coerceAtLeast(0)
    var usedHeight = gaps
    unweightedIndexes.forEach { index ->
        val available = if (constraints.hasBoundedHeight) (maxHeight - usedHeight).coerceAtLeast(0) else maxHeight
        val placeable = measurables[index].measure(
            Constraints(0, constraints.maxWidth, 0, available),
        )
        unweightedPlaceables[index] = placeable
        usedHeight += placeable.height
    }

    val remaining = if (maxHeight == Int.MAX_VALUE) 0 else (maxHeight - usedHeight).coerceAtLeast(0)
    val weightedPlaceables = HashMap<Int, Placeable>()
    weightedIndexes.forEach { index ->
        val weight = weights[index]!!.weight
        val height = if (totalWeight <= 0f) 0 else (remaining * weight / totalWeight).toInt()
        weightedPlaceables[index] = measurables[index].measure(
            Constraints(0, constraints.maxWidth, height, height),
        )
    }

    val placeables = measurables.indices.map { index ->
        unweightedPlaceables[index] ?: weightedPlaceables[index]!!
    }
    val measuredWidth = constraints.constrainWidth(placeables.maxOfOrNull { it.width } ?: constraints.minWidth)
    val measuredHeight = constraints.constrainHeight(gaps + placeables.sumOf { it.height })
    val height = measuredHeight
    val sizes = IntArray(placeables.size) { placeables[it].height }
    val positions = arrangement.arrange(height, sizes, scope.layoutDirection, scope.density)
    scope.layout(measuredWidth, height) { originX, originY ->
        for (index in placeables.indices) {
            val placeable = placeables[index]
            val alignment = (measurables[index] as? ChildMeasurable)?.node?.modifier?.alignmentValue
                ?: horizontalAlignment
            val offsetX = alignment.align(
                IntSize(placeable.width, placeable.height),
                IntSize(measuredWidth, height),
                scope.layoutDirection,
            ).x
            placeable.place(originX + offsetX, originY + positions[index])
        }
    }
}

private fun spacerPolicy(): MeasurePolicy = MeasurePolicy { scope, _, constraints ->
    scope.layout(
        constraints.constrainWidth(constraints.minWidth),
        constraints.constrainHeight(constraints.minHeight),
    )
}
