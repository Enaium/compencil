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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable

/**
 * Places one popup child below [anchor] and keeps it inside the viewport.
 *
 * The layout fills the available bounds and does not add a scrim or consume
 * pointer input itself. A parent overlay should provide [Modifier.modal].
 * When the popup would cross the bottom edge it flips above the anchor, and a
 * popup that would cross the right edge is shifted left. An empty anchor
 * places the popup at the viewport's top-leading inset.
 */
@Composable
fun PopupLayout(
    anchor: Rect,
    modifier: Modifier = Modifier.fillMaxSize(),
    gap: Dp = 0.dp,
    margin: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val gapPx = with(density) { gap.roundToPx() }
    val marginPx = with(density) { margin.roundToPx() }
    Layout(modifier, MeasurePolicy { scope, children, constraints ->
        val boundedWidth = constraints.maxWidth != Int.MAX_VALUE
        val boundedHeight = constraints.maxHeight != Int.MAX_VALUE
        val inset = marginPx * 2
        val contentConstraints = Constraints(
            maxWidth = if (boundedWidth) (constraints.maxWidth - inset).coerceAtLeast(0) else constraints.maxWidth,
            maxHeight = if (boundedHeight) (constraints.maxHeight - inset).coerceAtLeast(0) else constraints.maxHeight,
        )
        val child = children.single().measure(contentConstraints)
        val width = if (boundedWidth) constraints.maxWidth else child.width
        val height = if (boundedHeight) constraints.maxHeight else child.height
        val empty = anchor.isEmpty
        var x = if (empty) marginPx else anchor.left.roundToIntCompat()
        var y = if (empty) marginPx else anchor.bottom.roundToIntCompat() + gapPx
        if (boundedWidth) {
            x = x.coerceIn(marginPx, (width - marginPx - child.width).coerceAtLeast(marginPx))
        }
        if (boundedHeight) {
            val below = y
            val above = anchor.top.roundToIntCompat() - gapPx - child.height
            y = if (!empty && below + child.height > height - marginPx && above >= marginPx) {
                above
            } else {
                below.coerceIn(marginPx, (height - marginPx - child.height).coerceAtLeast(marginPx))
            }
        }
        scope.layout(width, height) { originX, originY ->
            child.place(originX + x, originY + y)
        }
    }) {
        content()
    }
}

/** Configuration for a popup overlay. */
data class PopupProperties(
    val focusable: Boolean = false,
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
    val clippingEnabled: Boolean = true,
    val scrimAlpha: Float = 0f,
    val blurBehindRadius: Dp = 0.dp,
)

/** Places a popup with explicit [properties]. */
@Composable
fun PopupLayout(
    anchor: Rect,
    properties: PopupProperties,
    modifier: Modifier = Modifier.fillMaxSize(),
    gap: Dp = 0.dp,
    margin: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val overlay = if (properties.scrimAlpha > 0f || properties.blurBehindRadius.value > 0f) {
        modifier
            .background(Color.Black.withAlpha(properties.scrimAlpha.coerceIn(0f, 1f)))
            .backdropBlur(properties.blurBehindRadius)
    } else {
        modifier
    }
    PopupLayout(anchor, overlay, gap, margin, content)
}
