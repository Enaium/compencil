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
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.align
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.textFieldContainer
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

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
) {
    TextField(value, onValueChange, validationMessage = null, modifier = modifier, enabled = enabled,
        label = label, placeholder = placeholder, singleLine = singleLine, isError = isError,
        leadingIcon = leadingIcon, trailingIcon = trailingIcon)
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    validationMessage: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = FluentTheme.colors
    val typography = FluentTheme.typography
    val radii = FluentTheme.radii
    val source = remember { MutableInteractionSource() }
    val focused = enabled && source.isFocused.value
    val shape = RoundedCornerShape(radii.small)
    val borderTarget = when {
        !enabled -> colors.neutralStrokeDisabled
        isError && !focused -> colors.fieldErrorBorder
        else -> colors.neutralStroke1
    }
    val borderColor = animateColorAsState(borderTarget, ControlMotion).value
    val labelColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val iconColor = animateColorAsState(
        if (enabled) colors.neutralForeground3 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    val backgroundColor = animateColorAsState(
        if (enabled) colors.neutralBackground1 else Color.Transparent,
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
    val textColor = animateColorAsState(
        if (enabled) colors.neutralForeground1 else colors.neutralForegroundDisabled,
        ControlMotion,
    ).value
    Column(modifier) {
        if (label != null) {
            Text(
                text = label,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                color = labelColor,
                style = typography.body1,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .textFieldContainer()
                .clip(shape)
                .background(backgroundColor, shape),
        ) {
            Row(Modifier.fillMaxWidth().border(1.dp, borderColor, shape).padding(
                start = if (leadingIcon == null) 13.dp else 11.dp,
                end = if (trailingIcon == null) 13.dp else 11.dp,
            ), verticalAlignment = Alignment.Center) {
                if (leadingIcon != null) {
                    FieldIcon(iconColor, leadingIcon)
                    Spacer(Modifier.width(4.dp))
                }
                Box(Modifier.weight(1f)) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth().semantics {
                            this.label = label
                            stateDescription = validationMessage
                        }.padding(vertical = 6.dp),
                        enabled = enabled,
                        textStyle = typography.body1,
                        singleLine = singleLine,
                        interactionSource = source,
                        cursorColor = colors.brandBackground,
                        textColor = textColor,
                        placeholder = placeholder,
                    )
                }
                if (trailingIcon != null) {
                    Spacer(Modifier.width(4.dp))
                    FieldIcon(iconColor, trailingIcon)
                }
            }
            if (enabled) {
                Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomHeight).background(bottomColor))
            }
        }
        if (validationMessage != null) {
            val ink = animateColorAsState(
                if (isError) colors.fieldErrorForeground else colors.neutralForeground3,
                ControlMotion,
            ).value
            Row(Modifier.padding(top = 2.dp), horizontalArrangement = HorizontalArrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.TopStart) {
                if (isError) StatusIcon(FluentMessageBarIntent.Error, ink, colors.neutralBackground1,
                    modifier = Modifier.padding(top = 2.dp).size(12.dp))
                Text(validationMessage, style = typography.caption1, color = ink)
            }
        }
    }
}

@Composable
private fun FieldIcon(color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides color, content = content)
}

@Composable
fun SearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "Search",
    leadingIcon: (@Composable () -> Unit)? = { Icon(Icons.Search, null, Modifier.size(20.dp)) },
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        placeholder = placeholder,
        singleLine = true,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}
