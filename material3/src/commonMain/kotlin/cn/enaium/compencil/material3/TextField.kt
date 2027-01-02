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

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.graphics.StrokeCap
import cn.enaium.compencil.graphics.StrokeJoin
import cn.enaium.compencil.graphics.strokeOutline
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.KeyboardActions
import cn.enaium.compencil.ui.KeyboardOptions
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.TextFieldState
import cn.enaium.compencil.ui.TextFieldValue
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.VisualTransformation
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.textFieldContainer
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) {
    MaterialField(
        value, onValueChange, modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = false,
        readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
        supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    )
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedOutlinedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) {
    MaterialField(
        value, onValueChange, modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = true,
        readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
        supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    )
}

/** Outlined field with the common string label and read-only configuration. */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String?,
    readOnly: Boolean,
) {
    MaterialField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = true,
        label = label,
        placeholder = null,
        singleLine = true,
        isError = false,
        leadingIcon = null,
        trailingIcon = null,
        outlined = true,
        readOnly = readOnly,
        textStyle = LocalTextStyle.current,
        prefix = null,
        suffix = null,
        supportingText = null,
        colors = LocalColorScheme.current.resolvedOutlinedTextFieldColors,
        visualTransformation = VisualTransformation.None,
        keyboardOptions = DefaultKeyboardOptions,
        keyboardActions = KeyboardActions.Default,
        maxLines = 1,
        minLines = 1,
        shape = LocalShapes.current.extraSmall,
        interactionSource = null,
    )
}

private val FieldHeight = MaterialSizeLimits(minHeight = 56.dp)
private val DefaultKeyboardOptions = KeyboardOptions()
private val FieldIconSize = MaterialSizeLimits(minHeight = 48.dp, minWidth = 48.dp)

/** State-based Material 3 filled text field. */
@Composable
fun TextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) {
    MaterialField(
        state.text,
        { if (!readOnly) state.setTextAndPlaceCursorAtEnd(it) },
        modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = false,
        readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
        supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
        state = state,
    )
}

/** State-based Material 3 outlined text field. */
@Composable
fun OutlinedTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedOutlinedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) {
    MaterialField(
        state.text,
        { if (!readOnly) state.setTextAndPlaceCursorAtEnd(it) },
        modifier, enabled, label, placeholder, singleLine, isError,
        leadingIcon, trailingIcon, outlined = true,
        readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
        supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
        state = state,
    )
}

/** Filled text field with a composable label and placeholder. */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) = MaterialField(
    value, onValueChange, modifier, enabled, null, null, singleLine, isError,
    leadingIcon, trailingIcon, outlined = false,
    readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
    supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    labelContent = label, placeholderContent = placeholder,
)

/** Outlined text field with a composable label and placeholder. */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedOutlinedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) = MaterialField(
    value, onValueChange, modifier, enabled, null, null, singleLine, isError,
    leadingIcon, trailingIcon, outlined = true,
    readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
    supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    labelContent = label, placeholderContent = placeholder,
)

/** State-based filled text field with a composable label and placeholder. */
@Composable
fun TextField(
    state: TextFieldState,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) = MaterialField(
    state.text, { if (!readOnly) state.setTextAndPlaceCursorAtEnd(it) },
    modifier, enabled, null, null, singleLine, isError,
    leadingIcon, trailingIcon, outlined = false,
    readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
    supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    labelContent = label, placeholderContent = placeholder,
    state = state,
)

/** State-based outlined text field with a composable label and placeholder. */
@Composable
fun OutlinedTextField(
    state: TextFieldState,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    colors: TextFieldColors = LocalColorScheme.current.resolvedOutlinedTextFieldColors,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = LocalShapes.current.extraSmall,
    interactionSource: MutableInteractionSource? = null,
) = MaterialField(
    state.text, { if (!readOnly) state.setTextAndPlaceCursorAtEnd(it) },
    modifier, enabled, null, null, singleLine, isError,
    leadingIcon, trailingIcon, outlined = true,
    readOnly = readOnly, textStyle = textStyle, prefix = prefix, suffix = suffix,
    supportingText = supportingText, colors = colors, visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    maxLines = maxLines, minLines = minLines, shape = shape, interactionSource = interactionSource,
    labelContent = label, placeholderContent = placeholder,
    state = state,
)

@NonRestartableComposable
@Composable
private fun MaterialField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    label: String?,
    placeholder: String?,
    singleLine: Boolean,
    isError: Boolean,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    outlined: Boolean,
    readOnly: Boolean,
    textStyle: TextStyle,
    prefix: (@Composable () -> Unit)?,
    suffix: (@Composable () -> Unit)?,
    supportingText: (@Composable () -> Unit)?,
    colors: TextFieldColors,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    maxLines: Int,
    minLines: Int,
    shape: Shape,
    interactionSource: MutableInteractionSource?,
    labelContent: (@Composable () -> Unit)? = null,
    placeholderContent: (@Composable () -> Unit)? = null,
    state: TextFieldState? = null,
) {
    val typography = MaterialTheme.typography
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused = enabled && source.isFocused.value
    val hasLabel = label != null || labelContent != null
    val floating = hasLabel && (focused || value.isNotEmpty())
    val displayValue = if (value.isEmpty() && visualTransformation !== VisualTransformation.None) {
        visualTransformation.filter(AnnotatedString(value)).text.text
    } else {
        value
    }
    val labelColor = animateColorAsState(
        when {
            !enabled -> colors.disabledLabelColor
            isError -> colors.errorLabelColor
            focused -> colors.focusedLabelColor
            else -> colors.unfocusedLabelColor
        },
        ControlMotion,
    ).value
    val strokeColor = animateColorAsState(
        when {
            !enabled -> colors.disabledIndicatorColor
            isError -> colors.errorIndicatorColor
            focused -> colors.focusedIndicatorColor
            else -> colors.unfocusedIndicatorColor
        },
        ControlMotion,
    ).value
    val stroke = animateDpAsState(if (focused) 2.dp else 1.dp, ControlMotion).value
    val textColor = when {
        !enabled -> colors.disabledTextColor
        isError -> colors.errorTextColor
        focused -> colors.focusedTextColor
        else -> colors.unfocusedTextColor
    }
    val cursorColor = if (isError) colors.errorCursorColor else colors.cursorColor
    val containerColor = when {
        !enabled -> colors.disabledContainerColor
        isError -> colors.errorContainerColor
        focused -> colors.focusedContainerColor
        else -> colors.unfocusedContainerColor
    }
    val hintColor = when {
        !enabled -> colors.disabledPlaceholderColor
        isError -> colors.errorPlaceholderColor
        focused -> colors.focusedPlaceholderColor
        else -> colors.unfocusedPlaceholderColor
    }
    val prefixColor = when {
        !enabled -> colors.disabledPrefixColor
        isError -> colors.errorPrefixColor
        focused -> colors.focusedPrefixColor
        else -> colors.unfocusedPrefixColor
    }
    val suffixColor = when {
        !enabled -> colors.disabledSuffixColor
        isError -> colors.errorSuffixColor
        focused -> colors.focusedSuffixColor
        else -> colors.unfocusedSuffixColor
    }
    val leadingColor = when {
        !enabled -> colors.disabledLeadingIconColor
        isError -> colors.errorLeadingIconColor
        focused -> colors.focusedLeadingIconColor
        else -> colors.unfocusedLeadingIconColor
    }
    val trailingColor = when {
        !enabled -> colors.disabledTrailingIconColor
        isError -> colors.errorTrailingIconColor
        focused -> colors.focusedTrailingIconColor
        else -> colors.unfocusedTrailingIconColor
    }
    val supportingColor = when {
        !enabled -> colors.disabledSupportingTextColor
        isError -> colors.errorSupportingTextColor
        focused -> colors.focusedSupportingTextColor
        else -> colors.unfocusedSupportingTextColor
    }
    val effectiveSingleLine = singleLine || (maxLines == 1 && minLines <= 1)
    val fieldModifier = if (supportingText == null) modifier else Modifier
    val body: @Composable () -> Unit = {
        val row = Modifier.fillMaxWidth().then(FieldHeight)
        Row(if (outlined) row.textFieldContainer() else row, verticalAlignment = Alignment.Center) {
            FieldIcon(leadingIcon, leadingColor)
            Spacer(Modifier.width(if (leadingIcon == null) 16.dp else 4.dp))
            Column(Modifier.weight(1f)) {
                if (outlined) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                        if (prefix != null) {
                            Box(Modifier.padding(end = 4.dp)) {
                                CompositionLocalProvider(
                                    LocalContentColor provides prefixColor,
                                    LocalTextStyle provides textStyle,
                                    content = prefix,
                                )
                            }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            val hint = if (hasLabel) (if (floating) placeholder else null) else placeholder
                            val showPlaceholder = displayValue.isEmpty() && (if (hasLabel) floating else true)
                            if (showPlaceholder) {
                                if (placeholderContent != null) {
                                    Box(Modifier.padding(top = 16.dp, bottom = 16.dp)) {
                                        CompositionLocalProvider(
                                            LocalContentColor provides hintColor,
                                            LocalTextStyle provides textStyle,
                                            content = placeholderContent,
                                        )
                                    }
                                } else if (hint != null) {
                                    Text(
                                        hint,
                                        Modifier.padding(top = 16.dp, bottom = 16.dp),
                                        color = hintColor,
                                        style = textStyle,
                                        maxLines = if (effectiveSingleLine) 1 else Int.MAX_VALUE,
                                    )
                                }
                            }
                            val editor = Modifier.fillMaxWidth().semantics { this.label = label ?: placeholder }
                                .padding(top = 16.dp, bottom = 16.dp).clipToBounds()
                            if (state != null) {
                                StateTextField(
                                    state = state,
                                    modifier = editor,
                                    enabled = enabled,
                                    textStyle = textStyle,
                                    singleLine = effectiveSingleLine,
                                    interactionSource = source,
                                    cursorColor = cursorColor,
                                    textColor = textColor,
                                    readOnly = readOnly,
                                    visualTransformation = visualTransformation,
                                    keyboardOptions = keyboardOptions,
                                    keyboardActions = keyboardActions,
                                    minLines = minLines,
                                    maxLines = maxLines,
                                )
                            } else {
                                BasicTextField(
                                    value = value,
                                    onValueChange = onValueChange,
                                    modifier = editor,
                                    enabled = enabled,
                                    textStyle = textStyle,
                                    singleLine = effectiveSingleLine,
                                    interactionSource = source,
                                    cursorColor = cursorColor,
                                    textColor = textColor,
                                    readOnly = readOnly,
                                    visualTransformation = visualTransformation,
                                    keyboardOptions = keyboardOptions,
                                    keyboardActions = keyboardActions,
                                    minLines = minLines,
                                    maxLines = maxLines,
                                )
                            }
                        }
                        if (suffix != null) {
                            Box(Modifier.padding(start = 4.dp)) {
                                CompositionLocalProvider(
                                    LocalContentColor provides suffixColor,
                                    LocalTextStyle provides textStyle,
                                    content = suffix,
                                )
                            }
                        }
                    }
                } else {
                    FilledFieldContent(
                        value = value,
                        displayValue = displayValue,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        label = label,
                        placeholder = placeholder,
                        singleLine = effectiveSingleLine,
                        labelColor = labelColor,
                        hintColor = hintColor,
                        prefixColor = prefixColor,
                        suffixColor = suffixColor,
                        textColor = textColor,
                        cursorColor = cursorColor,
                        floating = floating,
                        typography = typography,
                        source = source,
                        textStyle = textStyle,
                        prefix = prefix,
                        suffix = suffix,
                        readOnly = readOnly,
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        minLines = minLines,
                        maxLines = maxLines,
                        labelContent = labelContent,
                        placeholderContent = placeholderContent,
                        state = state,
                    )
                }
            }
            Spacer(Modifier.width(if (trailingIcon == null) 16.dp else 4.dp))
            FieldIcon(trailingIcon, trailingColor)
        }
    }
    val fieldContent: @Composable () -> Unit = {
        if (outlined) {
            val frameModifier = if (containerColor.isTransparent) {
                fieldModifier
            } else {
                fieldModifier.background(containerColor, shape)
            }
            OutlinedFieldFrame(
                frameModifier,
                label,
                floating,
                labelColor,
                stroke,
                strokeColor,
                labelRestInset = if (leadingIcon == null) OutlinedFieldLabelRestInset else OutlinedFieldLabelLeadingInset,
                shape = shape,
                body = body,
                labelContent = labelContent,
            )
        } else {
            val topShape = remember(shape) {
                if (shape is RoundedCornerShape) RoundedCornerShape(
                    shape.topStart,
                    shape.topEnd,
                    CornerSize.Absolute(0.dp),
                    CornerSize.Absolute(0.dp),
                ) else {
                    shape
                }
            }
            Box(fieldModifier.textFieldContainer().clip(topShape).background(containerColor)) {
                body()
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stroke).background(strokeColor)) {}
            }
        }
    }
    if (supportingText == null) {
        fieldContent()
    } else {
        Column(modifier) {
            fieldContent()
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)) {
                CompositionLocalProvider(
                    LocalContentColor provides supportingColor,
                    LocalTextStyle provides typography.bodySmall,
                    content = supportingText,
                )
            }
        }
    }
}

@Composable
private fun StateTextField(
    state: TextFieldState,
    modifier: Modifier,
    enabled: Boolean,
    textStyle: TextStyle,
    singleLine: Boolean,
    interactionSource: MutableInteractionSource,
    cursorColor: Color,
    textColor: Color,
    readOnly: Boolean,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    minLines: Int,
    maxLines: Int,
) {
    val composition = remember(state) { mutableStateOf(state.composition) }
    val text = state.text
    val value = TextFieldValue(
        text = text,
        selection = TextRange(
            state.selection.start.coerceIn(0, text.length),
            state.selection.end.coerceIn(0, text.length),
        ),
        composition = composition.value?.let { range ->
            TextRange(
                range.start.coerceIn(0, text.length),
                range.end.coerceIn(0, text.length),
            )
        },
    )
    BasicTextField(
        value = value,
        onValueChange = { updated ->
            val next = updated.text
            val nextSelection = TextRange(
                updated.selection.start.coerceIn(0, next.length),
                updated.selection.end.coerceIn(0, next.length),
            )
            composition.value = updated.composition?.let { range ->
                TextRange(
                    range.start.coerceIn(0, next.length),
                    range.end.coerceIn(0, next.length),
                )
            }
            if (next != state.text) {
                state.edit {
                    replace(0, length, next)
                    selection = nextSelection
                }
            } else if (nextSelection != state.selection) {
                state.edit { selection = nextSelection }
            }
        },
        modifier = modifier,
        enabled = enabled,
        textStyle = textStyle,
        singleLine = singleLine,
        interactionSource = interactionSource,
        cursorColor = cursorColor,
        textColor = textColor,
        readOnly = readOnly,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        minLines = minLines,
        maxLines = maxLines,
    )
}

@Composable
private fun FilledFieldContent(
    value: String,
    displayValue: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    label: String?,
    placeholder: String?,
    singleLine: Boolean,
    labelColor: Color,
    hintColor: Color,
    prefixColor: Color,
    suffixColor: Color,
    textColor: Color,
    cursorColor: Color,
    floating: Boolean,
    typography: Typography,
    source: MutableInteractionSource,
    textStyle: TextStyle,
    prefix: (@Composable () -> Unit)?,
    suffix: (@Composable () -> Unit)?,
    readOnly: Boolean,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    minLines: Int,
    maxLines: Int,
    labelContent: (@Composable () -> Unit)?,
    placeholderContent: (@Composable () -> Unit)?,
    state: TextFieldState? = null,
) {
    val progress = animateFloatAsState(if (floating) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    val labelStyle = lerpTextStyle(typography.bodyLarge, typography.bodySmall, progress)
    val hasLabel = label != null || labelContent != null
    val contentTop = 16.dp + 8.dp * progress
    val contentBottom = 16.dp - 8.dp * progress
    val labelTop = 16.dp - 8.dp * progress
    val labelY = with(LocalDensity.current) { labelTop.roundToPx() }
    val hint = if (hasLabel) (if (floating) placeholder else null) else placeholder
    val showPlaceholder = displayValue.isEmpty() && (if (hasLabel) floating else true)
    Layout(
        Modifier.fillMaxWidth(),
        MeasurePolicy { scope, slots, constraints ->
            val body = slots[0].measure(constraints)
            val caption = if (!hasLabel) null else slots[1].measure(constraints.loosen())
            val width = body.width
            val height = body.height
            val captionX = if (caption == null) 0 else if (scope.layoutDirection.isRtl) width - caption.width else 0
            scope.layout(width, height) { x, y ->
                body.place(x, y)
                if (caption != null) caption.place(x + captionX, y + labelY)
            }
        },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = contentTop, bottom = contentBottom),
            verticalAlignment = Alignment.Center,
        ) {
            if (prefix != null) {
                Box(Modifier.padding(end = 4.dp)) {
                    CompositionLocalProvider(
                        LocalContentColor provides prefixColor,
                        LocalTextStyle provides textStyle,
                        content = prefix,
                    )
                }
            }
             Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (showPlaceholder) {
                    if (placeholderContent != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides hintColor,
                            LocalTextStyle provides textStyle,
                            content = placeholderContent,
                        )
                    } else if (hint != null) {
                        Text(
                            hint,
                            color = hintColor,
                            style = textStyle,
                            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                        )
                    }
                }
                val editor = Modifier.fillMaxWidth().semantics { this.label = label ?: placeholder }.clipToBounds()
                if (state != null) {
                    StateTextField(
                        state = state,
                        modifier = editor,
                        enabled = enabled,
                        textStyle = textStyle,
                        singleLine = singleLine,
                        interactionSource = source,
                        cursorColor = cursorColor,
                        textColor = textColor,
                        readOnly = readOnly,
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        minLines = minLines,
                        maxLines = maxLines,
                    )
                } else {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = editor,
                        enabled = enabled,
                        textStyle = textStyle,
                        singleLine = singleLine,
                        interactionSource = source,
                        cursorColor = cursorColor,
                        textColor = textColor,
                        readOnly = readOnly,
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        minLines = minLines,
                        maxLines = maxLines,
                    )
                }
            }
            if (suffix != null) {
                Box(Modifier.padding(start = 4.dp)) {
                    CompositionLocalProvider(
                        LocalContentColor provides suffixColor,
                        LocalTextStyle provides textStyle,
                        content = suffix,
                    )
                }
            }
        }
        if (hasLabel) {
            if (labelContent != null) {
                CompositionLocalProvider(
                    LocalContentColor provides labelColor,
                    LocalTextStyle provides labelStyle,
                    content = labelContent,
                )
            } else if (label != null) {
                Text(label, color = labelColor, style = labelStyle)
            }
        }
    }
}

@Composable
private fun FieldIcon(icon: (@Composable () -> Unit)?, color: Color) {
    if (icon != null) {
        Box(Modifier.then(FieldIconSize), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides color, content = icon)
        }
    }
}

private class OutlineSlice(var x: Int = 0, var y: Int = 0, var frame: IntSize = IntSize.Zero)

private class OutlineBorderCache {
    var width: Int = -1
    var height: Int = -1
    var gapX: Int = -1
    var gapEnd: Int = -1
    var middleTop: Int = 0
    var strokePx: Float = -1f
    var topLeft: Float = 0f
    var topRight: Float = 0f
    var bottomRight: Float = 0f
    var bottomLeft: Float = 0f
    var path: Path? = null
}

private val FieldLabelHorizontalPadding = 4.dp
private val OutlinedFieldLabelRestInset = 16.dp
private val OutlinedFieldLabelLeadingInset = 52.dp

@Composable
internal fun OutlinedFieldFrame(
    modifier: Modifier, label: String?, floating: Boolean, labelColor: Color, stroke: Dp,
    strokeColor: Color, labelRestInset: Dp, shape: Shape = MaterialTheme.shapes.extraSmall,
    body: @Composable () -> Unit,
    labelContent: (@Composable () -> Unit)? = null,
) {
    if (label == null && labelContent == null) {
        Box(modifier.border(stroke, strokeColor, shape)) {
            body()
        }
        return
    }
    OutlinedFieldFrameWithLabel(
        modifier, label, floating, labelColor, stroke, strokeColor, labelRestInset, shape, body, labelContent,
    )
}

@Composable
private fun OutlinedFieldFrameWithLabel(
    modifier: Modifier, label: String?, floating: Boolean, labelColor: Color, stroke: Dp,
    strokeColor: Color, labelRestInset: Dp, shape: Shape,
    body: @Composable () -> Unit,
    labelContent: (@Composable () -> Unit)?,
) {
    val typography = MaterialTheme.typography
    val labelProgress = animateFloatAsState(if (floating) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    val labelStyle = lerpTextStyle(typography.bodyLarge, typography.bodySmall, labelProgress)
    val roundedShape = shape as? RoundedCornerShape
    val sliceCount = if (roundedShape != null) 1 else 3
    val slices = remember { Array(3) { OutlineSlice() } }
    val borderCache = remember { OutlineBorderCache() }
    val measurePolicy = remember(labelProgress, sliceCount, labelRestInset, typography, slices, shape) {
        MeasurePolicy { scope, slots, constraints ->
            val limits = constraints.loosen()
            val inset = with(scope.density) { 12.dp.roundToPx() }
            val caption = slots[1 + sliceCount].measure(limits.shrink(inset * 2, 0))
            val targetLineHeight = with(scope.density) {
                val fontPx = max(1, typography.bodySmall.fontSize.toPx().roundToInt())
                if (typography.bodySmall.lineHeight.isSpecified) {
                    max(fontPx, typography.bodySmall.lineHeight.toPx().roundToInt())
                } else {
                    max(fontPx, (fontPx * 1.3f).roundToInt())
                }
            }
            // Keep the field geometry stable while the animated caption changes size.
            val headroom = targetLineHeight / 2
            val field = slots[0].measure(constraints.shrink(0, headroom))
            val width = field.width
            val height = field.height
            val captionWidth = caption.width
            val gapProgress = (labelProgress * 2f).coerceAtMost(1f)
            val gapWidth = (captionWidth * gapProgress).roundToInt()
                .coerceAtMost((width - inset * 2).coerceAtLeast(0))
            val gapX = (if (scope.layoutDirection.isRtl) width - inset - gapWidth else inset)
                .coerceIn(0, width - gapWidth)
            val gapEnd = gapX + gapWidth
            val labelPadding = with(scope.density) { FieldLabelHorizontalPadding.roundToPx() }
            val restInset = with(scope.density) { labelRestInset.roundToPx() }
            val labelX = if (scope.layoutDirection.isRtl) {
                val restRight = width - restInset + labelPadding
                val endRight = width - inset
                val boxRight = (restRight + (endRight - restRight) * labelProgress).roundToInt()
                boxRight - captionWidth
            } else {
                val restLeft = restInset - labelPadding
                val endLeft = inset
                (restLeft + (endLeft - restLeft) * labelProgress).roundToInt()
            }
            // Rest at the vertical center of the outline and float onto its top edge.
            val restCenter = headroom + height / 2f
            val labelCenter = restCenter + (headroom - restCenter) * labelProgress
            val labelY = (labelCenter - caption.height / 2f).roundToInt()
            if (roundedShape != null) {
                val size = Size(width.toFloat(), height.toFloat())
                val rtl = scope.layoutDirection.isRtl
                val topLeft = (if (rtl) roundedShape.topEnd else roundedShape.topStart).toPx(size, scope.density)
                val topRight = (if (rtl) roundedShape.topStart else roundedShape.topEnd).toPx(size, scope.density)
                val bottomRight = (if (rtl) roundedShape.bottomStart else roundedShape.bottomEnd).toPx(size, scope.density)
                val bottomLeft = (if (rtl) roundedShape.bottomEnd else roundedShape.bottomStart).toPx(size, scope.density)
                val strokePx = with(scope.density) { stroke.toPx() }
                val middleTop = headroom.coerceAtMost(height / 2)
                if (borderCache.width != width || borderCache.height != height ||
                    borderCache.gapX != gapX || borderCache.gapEnd != gapEnd ||
                    borderCache.middleTop != middleTop || borderCache.strokePx != strokePx ||
                    borderCache.topLeft != topLeft || borderCache.topRight != topRight ||
                    borderCache.bottomRight != bottomRight || borderCache.bottomLeft != bottomLeft
                ) {
                    borderCache.width = width
                    borderCache.height = height
                    borderCache.gapX = gapX
                    borderCache.gapEnd = gapEnd
                    borderCache.middleTop = middleTop
                    borderCache.strokePx = strokePx
                    borderCache.topLeft = topLeft
                    borderCache.topRight = topRight
                    borderCache.bottomRight = bottomRight
                    borderCache.bottomLeft = bottomLeft
                    borderCache.path = if (width <= 700 && height <= 320) {
                        buildOutlinedBorderPath(
                            width, height, gapX, gapEnd, strokePx,
                            topLeft, topRight, bottomRight, bottomLeft,
                        )
                    } else {
                        null
                    }
                }
                val border = slots[1].measure(Constraints.fixed(width, height))
                scope.layout(width, constraints.constrainHeight(headroom + height)) { x, y ->
                    field.place(x, y + headroom)
                    border.place(x, y + headroom)
                    caption.place(x + labelX, y + labelY)
                }
            } else {
                val pieces = List(sliceCount) { i ->
                    val slice = slices[i]
                    slice.x = when (i) { 1 -> gapX; 2 -> gapEnd; else -> 0 }
                    slice.y = if (i == 1) headroom.coerceAtMost(height / 2) else 0
                    slice.frame = IntSize(width, height)
                    val end = when (i) {
                        0 -> if (sliceCount > 1) gapX else width
                        1 -> gapEnd
                        else -> width
                    }
                    slots[1 + i].measure(
                        Constraints.fixed((end - slice.x).coerceAtLeast(0), (height - slice.y).coerceAtLeast(0)),
                    )
                }
                scope.layout(width, constraints.constrainHeight(headroom + height)) { x, y ->
                    field.place(x, y + headroom)
                    caption.place(x + labelX, y + labelY)
                    pieces.forEachIndexed { i, piece -> piece.place(x + slices[i].x, y + headroom + slices[i].y) }
                }
            }
        }
    }
    val slicePolicies = remember(slices, sliceCount) {
        Array(sliceCount) { index ->
            MeasurePolicy { scope, slots, limits ->
                val slice = slices[index]
                val border = slots.single().measure(Constraints.fixed(slice.frame))
                scope.layout(limits.maxWidth, limits.maxHeight) { x, y -> border.place(x - slice.x, y - slice.y) }
            }
        }
    }
    Layout(modifier, measurePolicy) {
        body()
        if (roundedShape != null) {
            Box(Modifier.drawBehind {
                val path = borderCache.path
                if (path != null) {
                    drawPath(path, strokeColor)
                } else {
                    val full = Rect(0f, 0f, borderCache.width.toFloat(), borderCache.height.toFloat())
                    val radii = CornerRadius(
                        borderCache.topLeft,
                        borderCache.topRight,
                        borderCache.bottomRight,
                        borderCache.bottomLeft,
                    ).clampedTo(full)
                    val gapX = borderCache.gapX.toFloat()
                    val gapEnd = borderCache.gapEnd.toFloat()
                    val strokePx = borderCache.strokePx
                    val height = borderCache.height.toFloat()
                    clipRect(Rect(0f, 0f, gapX, height)) { drawBorder(full, radii, strokeColor, strokePx) }
                    clipRect(Rect(gapEnd, 0f, borderCache.width.toFloat(), height)) {
                        drawBorder(full, radii, strokeColor, strokePx)
                    }
                    if (gapEnd > gapX) {
                        clipRect(Rect(gapX, borderCache.middleTop.toFloat(), gapEnd, height)) {
                            drawBorder(full, radii, strokeColor, strokePx)
                        }
                    }
                }
            }) {}
        } else {
            repeat(sliceCount) { i ->
                Layout(Modifier.clipToBounds(), slicePolicies[i]) { Box(Modifier.border(stroke, strokeColor, shape)) {} }
            }
        }
        if (labelContent != null) {
            Box(Modifier.padding(horizontal = FieldLabelHorizontalPadding)) {
                CompositionLocalProvider(
                    LocalContentColor provides labelColor,
                    LocalTextStyle provides labelStyle,
                    content = labelContent,
                )
            }
        } else if (label != null) {
            Text(
                label,
                Modifier.padding(horizontal = FieldLabelHorizontalPadding),
                color = labelColor,
                style = labelStyle,
            )
        }
    }
}

private fun buildOutlinedBorderPath(
    width: Int,
    height: Int,
    gapX: Int,
    gapEnd: Int,
    strokePx: Float,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
): Path? {
    if (width <= 0 || height <= 0 || strokePx <= 0f) return null
    val half = strokePx * 0.5f
    val left = half
    val top = half
    val right = width - half
    val bottom = height - half
    if (right <= left || bottom <= top) return null
    val rect = Rect(left, top, right, bottom)
    val radii = CornerRadius(
        (topLeft - half).coerceAtLeast(0f),
        (topRight - half).coerceAtLeast(0f),
        (bottomRight - half).coerceAtLeast(0f),
        (bottomLeft - half).coerceAtLeast(0f),
    ).clampedTo(rect)
    val hasGap = gapEnd > gapX
    if (hasGap && (gapX < left + radii.topLeft || gapEnd > right - radii.topRight)) return null
    val path = Path()
    if (hasGap) path.moveTo(gapEnd.toFloat(), top) else path.moveTo(left + radii.topLeft, top)
    val k = 0.5522848f
    path.lineTo(right - radii.topRight, top)
    if (radii.topRight > 0f) {
        path.cubicTo(
            right - radii.topRight * (1f - k), top,
            right, top + radii.topRight * (1f - k),
            right, top + radii.topRight,
        )
    }
    path.lineTo(right, bottom - radii.bottomRight)
    if (radii.bottomRight > 0f) {
        path.cubicTo(
            right, bottom - radii.bottomRight * (1f - k),
            right - radii.bottomRight * (1f - k), bottom,
            right - radii.bottomRight, bottom,
        )
    }
    path.lineTo(left + radii.bottomLeft, bottom)
    if (radii.bottomLeft > 0f) {
        path.cubicTo(
            left + radii.bottomLeft * (1f - k), bottom,
            left, bottom - radii.bottomLeft * (1f - k),
            left, bottom - radii.bottomLeft,
        )
    }
    path.lineTo(left, top + radii.topLeft)
    if (radii.topLeft > 0f) {
        path.cubicTo(
            left, top + radii.topLeft * (1f - k),
            left + radii.topLeft * (1f - k), top,
            left + radii.topLeft, top,
        )
    }
    if (hasGap) path.lineTo(gapX.toFloat(), top) else path.close()
    return path.strokeOutline(Stroke(width = strokePx, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
}

private fun lerpSp(start: Sp, stop: Sp, fraction: Float): Sp =
    if (start.isSpecified && stop.isSpecified) {
        Sp(start.value + (stop.value - start.value) * fraction)
    } else if (fraction >= 1f) {
        stop
    } else {
        start
    }

private fun lerpTextStyle(start: TextStyle, stop: TextStyle, fraction: Float): TextStyle {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return stop
    return start.copy(
        fontSize = lerpSp(start.fontSize, stop.fontSize, fraction),
        letterSpacing = lerpSp(start.letterSpacing, stop.letterSpacing, fraction),
        lineHeight = lerpSp(start.lineHeight, stop.lineHeight, fraction),
    )
}
