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

import cn.enaium.compencil.animation.AnimatedVisibility
import cn.enaium.compencil.animation.scaleIn
import cn.enaium.compencil.animation.scaleOut
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.weight

/**
 * A Material 3 bottom app bar.
 *
 * The bar is 80dp tall, uses the `surfaceContainer` role and insets its
 * contents by 8dp. Actions are placed in a row with 8dp gaps; their icons are
 * expected to occupy 24dp. [floatingActionButton] is optional and sits at the
 * trailing edge of the bar.
 */
@Composable
fun BottomAppBar(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(containerColor)
            .padding(horizontal = 8.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Center,
            ) {
                content()
            }
            val holder = remember { BottomAppBarFabHolder() }
            SideEffect {
                if (floatingActionButton != null) holder.content = floatingActionButton
            }
            AnimatedVisibility(
                visible = floatingActionButton != null,
                enter = scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = scaleOut(targetScale = 0.8f, animationSpec = tween(120)),
            ) {
                holder.content?.invoke()
            }
        }
    }
}

private class BottomAppBarFabHolder {
    var content: (@Composable () -> Unit)? by mutableStateOf(null)
}
