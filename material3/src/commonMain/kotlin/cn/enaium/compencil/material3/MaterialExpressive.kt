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
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width

/** A connected Material 3 Expressive split button. */
@Composable
fun SplitButton(
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, enabled)
    val menuContainer = animateColorAsState(
        if (enabled) scheme.primary else scheme.onSurface.withAlpha(0.12f),
        ControlMotion,
    ).value
    val menuContent = animateColorAsState(
        if (enabled) scheme.onPrimary else scheme.onSurface.withAlpha(0.38f),
        ControlMotion,
    ).value
    val menuFill = menuContent.withAlpha(layer).compositeOver(menuContainer)
    Row(modifier.height(40.dp).clip(shape)) {
        Button(
            onClick = onClick,
            modifier = Modifier.height(40.dp),
            enabled = enabled,
            shape = RoundedCornerShape(CornerSize.Absolute(20.dp), CornerSize.Absolute(0.dp), CornerSize.Absolute(0.dp), CornerSize.Absolute(20.dp)),
            elevation = 0.dp,
        ) { content() }
        Box(
            Modifier.width(1.dp).height(40.dp)
                .background(scheme.onPrimary.withAlpha(0.16f)),
        ) {}
        Box(
            Modifier.width(40.dp).height(40.dp)
                .background(menuFill,
                    RoundedCornerShape(CornerSize.Absolute(0.dp), CornerSize.Absolute(20.dp), CornerSize.Absolute(20.dp), CornerSize.Absolute(0.dp)))
                .clickable(enabled, source, onClick = onMenuClick)
                .hoverable(enabled, source)
                .focusable(enabled, source)
                .semantics { role = SemanticsRole.Button; label = "More actions" },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides menuContent) {
                Icon(Icons.MoreVert, null, Modifier.size(20.dp))
            }
        }
    }
}

/** A Material 3 Expressive vertical floating action button. */
@Composable
fun VerticalFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    val elevation = animateDpAsState(if (source.isPressed.value) 3.dp else 6.dp, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val fill = contentColor.withAlpha(layer).compositeOver(containerColor)
    Box(
        modifier.size(56.dp).shadow(elevation, shape).clip(shape).background(fill, shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
    }
}

@Composable
fun PrimaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = ScrollableTabRow(selectedTabIndex, modifier, content = content)

@Composable
fun SecondaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = ScrollableTabRow(selectedTabIndex, modifier.background(MaterialTheme.colorScheme.surfaceContainer), content = content)
