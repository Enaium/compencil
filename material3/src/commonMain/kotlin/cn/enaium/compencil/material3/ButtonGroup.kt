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

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier

/** Defaults for [ButtonGroup]. */
object ButtonGroupDefaults {

    /** Space between adjacent buttons in a standard button group. */
    val Spacing: Dp = 8.dp

    /**
     * Shape for one member of a connected button group.
     *
     * The outer corners keep [shape]'s radius while corners facing a neighbour
     * are squared off, so adjacent buttons read as one connected surface. Pass
     * the returned shape to each button's `shape` parameter.
     */
    fun connectedShape(index: Int, count: Int): Shape =
        connectedShape(index, count, RoundedCornerShape(20.dp))

    fun connectedShape(index: Int, count: Int, shape: Shape): Shape {
        if (shape !is RoundedCornerShape || count <= 1) return shape
        val first = index <= 0
        val last = index >= count - 1
        val flat = CornerSize.Absolute(0.dp)
        return RoundedCornerShape(
            topStart = if (first) shape.topStart else flat,
            topEnd = if (last) shape.topEnd else flat,
            bottomEnd = if (last) shape.bottomEnd else flat,
            bottomStart = if (first) shape.bottomStart else flat,
        )
    }
}

/**
 * A horizontal Material 3 Expressive button group.
 *
 * Buttons are separated by [ButtonGroupDefaults.Spacing] (8dp) and centered
 * vertically. When [expanded] is true every button receives an equal share of
 * the available width, which is useful for a group that spans the screen.
 *
 * The group does not change the shape of its children; for connected visual
 * grouping pass [ButtonGroupDefaults.connectedShape] with the child index and
 * count to each button.
 */
@Composable
fun ButtonGroup(
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    val progress = animateFloatAsState(if (expanded) 1f else 0f, tween(220)).value.coerceIn(0f, 1f)
    Layout(modifier, buttonGroupPolicy(progress)) { content() }
}

private fun buttonGroupPolicy(progress: Float): MeasurePolicy = MeasurePolicy { scope, children, constraints ->
    val gap = with(scope.density) { ButtonGroupDefaults.Spacing.roundToPx() }
    val gaps = gap * (children.size - 1).coerceAtLeast(0)
    val bounded = constraints.hasBoundedWidth
    val naturalLimits = Constraints(
        0,
        if (bounded) constraints.maxWidth else Constraints.Infinity,
        0,
        constraints.maxHeight,
    )
    val natural = children.map { it.measure(naturalLimits) }
    val naturalWidth = natural.sumOf { it.width } + gaps
    val expandedWidth = if (bounded) constraints.maxWidth else naturalWidth
    val itemWidth = if (bounded && children.isNotEmpty()) (expandedWidth - gaps).toFloat() / children.size else 0f
    val placeables = children.mapIndexed { index, child ->
        if (!bounded) {
            natural[index]
        } else {
            val width = (natural[index].width + (itemWidth - natural[index].width) * progress)
                .roundToIntCompat()
                .coerceAtLeast(0)
            child.measure(Constraints(width, width, 0, constraints.maxHeight))
        }
    }
    val contentWidth = placeables.sumOf { it.width } + gaps
    val animatedWidth = naturalWidth + (expandedWidth - naturalWidth) * progress
    val width = constraints.constrainWidth(animatedWidth.roundToIntCompat())
    val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: 0)
    scope.layout(width, height) { originX, originY ->
        var x = 0
        placeables.forEachIndexed { index, placeable ->
            placeable.place(originX + x, originY + (height - placeable.height) / 2)
            x += placeable.width
            if (index != placeables.lastIndex) x += gap
        }
    }
}
