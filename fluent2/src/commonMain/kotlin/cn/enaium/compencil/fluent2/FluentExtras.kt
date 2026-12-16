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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateContentSize
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.heightIn
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.textFieldContainer
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.ui.weight

@Composable
fun Textarea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    validationMessage: String? = null,
    isError: Boolean = false,
    minLines: Int = 3,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val source = remember { MutableInteractionSource() }
    val focused = enabled && source.isFocused.value
    val borderColor = animateColorAsState(
        when {
            !enabled -> colors.neutralStrokeDisabled
            isError && !focused -> colors.fieldErrorBorder
            else -> colors.neutralStroke1
        },
        ControlMotion,
    ).value
    val labelColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val backgroundColor = animateColorAsState(
        if (enabled) colors.neutralBackground1 else Color.Transparent,
        ControlMotion,
    ).value
    val textColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val bottomColor = animateColorAsState(
        when {
            focused -> colors.brandForeground
            isError -> colors.fieldErrorBorder
            else -> colors.neutralStrokeAccessible
        },
        ControlMotion,
    ).value
    val bottomHeight = animateDpAsState(if (focused) 2.dp else 1.dp, ControlMotion).value
    val validationColor = animateColorAsState(
        if (isError) colors.fieldErrorForeground else colors.neutralForeground3,
        ControlMotion,
    ).value
    Column(modifier) {
        if (label != null) Text(label, Modifier.padding(bottom = 4.dp), color = labelColor, style = typography.body1)
        Box(
            Modifier.fillMaxWidth().textFieldContainer().heightIn(min = (minLines * 20 + 12).dp)
                .clip(shape)
                .background(backgroundColor, shape)
                .border(1.dp, borderColor, shape)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth().semantics {
                    this.label = label
                    stateDescription = validationMessage
                }.padding(horizontal = 10.dp, vertical = 6.dp),
                enabled = enabled,
                textStyle = typography.body1,
                singleLine = false,
                interactionSource = source,
                cursorColor = colors.brandBackground,
                textColor = textColor,
                placeholder = placeholder,
            )
            if (enabled) {
                Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomHeight).background(bottomColor))
            }
        }
        if (validationMessage != null) {
            Text(validationMessage, Modifier.padding(top = 4.dp), color = validationColor, style = typography.caption1)
        }
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, required: Boolean = false, disabled: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.Center) {
        Text(text, color = if (disabled) FluentTheme.colors.neutralForegroundDisabled else FluentTheme.colors.neutralForeground1,
            style = FluentTheme.typography.body1Strong)
        if (required) Text(" *", color = FluentTheme.colors.statusDangerForeground, style = FluentTheme.typography.body1Strong)
    }
}

@Composable
fun CardHeader(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    description: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            header()
            description?.invoke()
        }
        action?.invoke()
    }
}

@Composable
fun CardPreview(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().padding(horizontal = 12.dp), Alignment.CenterStart) { content() }
}

@Composable
fun CardFooter(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Center, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
fun MessageBarGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().animateContentSize(ControlMotion),
        verticalArrangement = VerticalArrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
fun InteractionTag(
    text: String,
    modifier: Modifier = Modifier,
    dismissible: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    disabled: Boolean = false,
) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    val source = remember { MutableInteractionSource() }
    val focus = animatedFocus(source, !disabled)
    val background = animateColorAsState(
        if (!disabled && source.isHovered.value) colors.neutralBackgroundHover else colors.neutralBackground2,
        ControlMotion,
    ).value
    val textColor = animateColorAsState(
        if (disabled) colors.neutralForegroundDisabled else colors.neutralForeground1,
        ControlMotion,
    ).value
    Row(
        modifier
            .background(background, shape)
            .border(1.dp, colors.neutralStroke1, shape)
            .let { base ->
                if (focus > 0f) base.border(2.dp, colors.strokeFocus.withAlpha(focus), shape) else base
            }
            .hoverable(!disabled, source)
            .focusable(!disabled, source)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.Center,
        horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
    ) {
        Text(text, style = FluentTheme.typography.caption1, color = textColor)
        if (dismissible) {
            val dismissSource = remember { MutableInteractionSource() }
            val dismissBackground = animateColorAsState(
                if (!disabled && dismissSource.isHovered.value) colors.neutralBackgroundHover else Color.Transparent,
                ControlMotion,
            ).value
            val dismissTint = animateColorAsState(
                if (disabled) colors.neutralForegroundDisabled else colors.neutralForeground2,
                ControlMotion,
            ).value
            Box(
                Modifier.size(12.dp)
                    .background(dismissBackground, RoundedCornerShape(2.dp))
                    .semantics { role = SemanticsRole.Button; label = "Remove $text" }
                    .clickable(!disabled, dismissSource) { onDismiss?.invoke() }
                    .hoverable(!disabled, dismissSource)
                    .focusable(!disabled, dismissSource),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Close, null, Modifier.size(12.dp), tint = dismissTint)
            }
        }
    }
}
