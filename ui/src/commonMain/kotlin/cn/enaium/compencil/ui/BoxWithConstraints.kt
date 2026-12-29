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
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember

/** Receiver available inside [BoxWithConstraints] content while measuring. */
interface BoxWithConstraintsScope {

    /** The constraints passed to the box. */
    val constraints: Constraints

    val minWidth: Dp
    val maxWidth: Dp
    val minHeight: Dp
    val maxHeight: Dp
}

private class BoxWithConstraintsScopeImpl(
    override val constraints: Constraints,
    private val density: Density,
) : BoxWithConstraintsScope {

    override val minWidth: Dp get() = with(density) { constraints.minWidth.toDp() }
    override val maxWidth: Dp get() = with(density) { constraints.maxWidth.toDp() }
    override val minHeight: Dp get() = with(density) { constraints.minHeight.toDp() }
    override val maxHeight: Dp get() = with(density) { constraints.maxHeight.toDp() }
}

private class BoxWithConstraintsPolicy(
    private val density: Density,
    private val content: @Composable BoxWithConstraintsScope.() -> Unit,
    private val contentAlignment: Alignment,
    private val propagateMinConstraints: Boolean,
) {
    private var lastConstraints: Constraints? = null
    private var slotContent: @Composable () -> Unit = {}

    val measure: SubcomposeMeasureScope.(Constraints) -> MeasureResult = { constraints ->
        val body = content
        val composeContent = if (lastConstraints == constraints) {
            slotContent
        } else {
            lastConstraints = constraints
            val next: @Composable () -> Unit = {
                BoxWithConstraintsScopeImpl(constraints, density).body()
            }
            slotContent = next
            next
        }
        val measurables = subcompose("BoxWithConstraints", composeContent)
        val childConstraints = if (propagateMinConstraints) {
            constraints
        } else {
            constraints.copy(minWidth = 0, minHeight = 0)
        }
        val placeables = measurables.map { it.measure(childConstraints) }
        var width = constraints.minWidth
        var height = constraints.minHeight
        for (placeable in placeables) {
            width = maxOf(width, placeable.width)
            height = maxOf(height, placeable.height)
        }
        width = constraints.constrainWidth(width)
        height = constraints.constrainHeight(height)
        layout(width, height) { originX, originY ->
            for (index in placeables.indices) {
                val placeable = placeables[index]
                val childAlignment = (measurables[index] as? NodeMeasurable)?.node?.alignmentValue
                    ?: contentAlignment
                val offset = childAlignment.align(
                    IntSize(placeable.width, placeable.height),
                    IntSize(width, height),
                    layoutDirection,
                )
                placeable.place(originX + offset.x, originY + offset.y)
            }
        }
    }
}

/**
 * A box that measures its content with the incoming constraints and exposes
 * those constraints to [content] through [BoxWithConstraintsScope].
 *
 * The measure policy is remembered by its inputs so an unchanged box keeps the
 * same subcompose slot content across parent recompositions.
 */
@NonRestartableComposable
@Composable
fun BoxWithConstraints(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val density = LocalDensity.current
    val policy = remember(density, content, contentAlignment, propagateMinConstraints) {
        BoxWithConstraintsPolicy(density, content, contentAlignment, propagateMinConstraints)
    }
    SubcomposeLayout(modifier, policy.measure)
}
