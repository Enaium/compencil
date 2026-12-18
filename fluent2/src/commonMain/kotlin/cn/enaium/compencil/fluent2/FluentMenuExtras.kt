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

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import cn.enaium.compencil.runtime.mutableStateOf

/** A menu item that toggles a checkbox-style leading indicator. */
@Composable
fun MenuItemCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val progress = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    MenuItem(onClick = { onCheckedChange(!checked) }, modifier = modifier, enabled = enabled) {
        Box(Modifier.size(16.dp), Alignment.Center) {
            Icon(
                Icons.Check,
                null,
                Modifier.size(14.dp).alpha(progress).scale(0.8f + 0.2f * progress),
            )
        }
        Text(text)
    }
}

/** A menu item that selects a single option in a group. */
@Composable
fun MenuItemRadio(
    selected: Boolean,
    onSelect: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val progress = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value.coerceIn(0f, 1f)
    MenuItem(onClick = onSelect, modifier = modifier, enabled = enabled) {
        Box(Modifier.size(16.dp), Alignment.Center) {
            Icon(
                Icons.Check,
                null,
                Modifier.size(14.dp).alpha(progress).scale(0.8f + 0.2f * progress),
            )
        }
        Text(text)
    }
}

/** A labeled group inside a Fluent menu. */
@Composable
fun MenuGroup(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.padding(horizontal = 6.dp)) {
        Text(label, Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            style = FluentTheme.typography.caption1, color = FluentTheme.colors.neutralForeground3)
        content()
    }
}

/**
 * A button that opens a Fluent menu at its own bounds.
 *
 * The caller owns the open state and the menu content; this only wires the
 * trigger's placement and dismissal.
 */
@Composable
fun MenuButton(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
    menuContent: @Composable () -> Unit,
) {
    val anchor = remember { mutableStateOf(Rect.Empty) }
    Box(
        modifier
            .onPlaced { anchor.value = it.boundsInRoot() }
            .clickable(enabled) { onOpenChange(!open) }
            .focusable(enabled),
    ) {
        content()
    }
    if (open) {
        Menu(onDismissRequest = { onOpenChange(false) }, anchor = anchor.value) {
            MenuPopover {
                MenuList {
                    menuContent()
                }
            }
        }
    }
}

/** A menu row with a short supporting line. */
@Composable
fun MenuItemWithDescription(
    text: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MenuItem(onClick = onClick, modifier = modifier, enabled = enabled) {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp), verticalAlignment = Alignment.Center) {
            Column(Modifier.width(160.dp)) {
                Text(text)
                Text(description, style = FluentTheme.typography.caption1,
                    color = FluentTheme.colors.neutralForeground3)
            }
        }
    }
}
