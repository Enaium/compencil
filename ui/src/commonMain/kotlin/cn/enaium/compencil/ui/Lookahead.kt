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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.runtime.Composable

/** Read-only information from the most recent lookahead measure pass. */
interface LookaheadScope {

    val lookaheadConstraints: Constraints

    val lookaheadSize: IntSize

    val lookaheadWidth: Int get() = lookaheadSize.width

    val lookaheadHeight: Int get() = lookaheadSize.height
}

/** Measure scope for the lookahead pass, exposing the lookahead result. */
interface LookaheadMeasureScope : MeasureScope, LookaheadScope

/** Receiver of [LookaheadLayout] content. */
interface LookaheadLayoutScope : LookaheadScope {

    /**
     * Runs [block] while measuring the decorated node, after the lookahead
     * pass has updated the scope's lookahead size and constraints.
     */
    fun Modifier.usingLookahead(block: LookaheadScope.() -> Unit): Modifier
}

internal class LookaheadLayoutScopeImpl : LookaheadLayoutScope {

    override var lookaheadConstraints: Constraints = Constraints.Unbounded

    override var lookaheadSize: IntSize = IntSize.Zero

    private var collecting = false
    private val pendingCallbacks = ArrayList<LookaheadScope.() -> Unit>()

    internal fun beginLookaheadMeasure() {
        pendingCallbacks.clear()
        collecting = true
    }

    internal fun applyLookaheadBlock(block: LookaheadScope.() -> Unit) {
        if (collecting) {
            pendingCallbacks.add(block)
        } else {
            block.invoke(this)
        }
    }

    internal fun finishLookaheadMeasure(size: IntSize) {
        lookaheadSize = size
        collecting = false
        if (pendingCallbacks.isNotEmpty()) {
            val callbacks = pendingCallbacks.toList()
            pendingCallbacks.clear()
            for (callback in callbacks) callback.invoke(this)
        }
    }

    internal fun abortLookaheadMeasure() {
        collecting = false
        pendingCallbacks.clear()
    }

    override fun Modifier.usingLookahead(block: LookaheadScope.() -> Unit): Modifier =
        then(UsingLookaheadElement(this@LookaheadLayoutScopeImpl, block))
}

private data class UsingLookaheadElement(
    private val lookaheadScope: LookaheadLayoutScopeImpl,
    private val block: LookaheadScope.() -> Unit,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        lookaheadScope.applyLookaheadBlock(block)
        val placeable = measurable.measure(constraints)
        return scope.layout(placeable.width, placeable.height) { originX, originY ->
            placeable.place(originX, originY)
        }
    }
}

private class LookaheadMeasureScopeImpl(
    override val density: Density,
    override val layoutDirection: LayoutDirection,
    private val state: LookaheadLayoutScopeImpl,
) : LookaheadMeasureScope {

    override val lookaheadConstraints: Constraints get() = state.lookaheadConstraints

    override val lookaheadSize: IntSize get() = state.lookaheadSize

    override fun layout(width: Int, height: Int, placement: Placement): MeasureResult =
        MeasureResult(width, height, placement)
}

internal class LookaheadNode(
    composition: UiComposition,
) : UiNode("LookaheadLayout", composition) {

    internal val lookaheadScope = LookaheadLayoutScopeImpl()

    var policy: MeasurePolicy? = null
        set(value) {
            if (field === value) return
            field = value
            invalidateMeasure()
        }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val lookaheadMeasureScope = LookaheadMeasureScopeImpl(scope.density, scope.layoutDirection, lookaheadScope)
        lookaheadScope.lookaheadConstraints = constraints
        lookaheadScope.beginLookaheadMeasure()
        try {
            val policy = policy
            val result = if (policy != null) {
                policy.measure(lookaheadMeasureScope, children.map { ChildMeasurable(it) }, constraints)
            } else {
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val placeables = children.map { ChildMeasurable(it).measure(loose) }
                var width = constraints.minWidth
                var height = constraints.minHeight
                for (placeable in placeables) {
                    width = maxOf(width, placeable.width)
                    height = maxOf(height, placeable.height)
                }
                width = constraints.constrainWidth(width)
                height = constraints.constrainHeight(height)
                scope.layout(width, height) { originX, originY ->
                    for (placeable in placeables) placeable.place(originX, originY)
                }
            }
            lookaheadScope.finishLookaheadMeasure(IntSize(result.width, result.height))
            return result
        } catch (throwable: Throwable) {
            lookaheadScope.abortLookaheadMeasure()
            throw throwable
        }
    }

    override fun intrinsicContentWidth(scope: MeasureScope, min: Boolean, height: Int): Int =
        children.maxOfOrNull { child ->
            if (min) child.minIntrinsicWidth(height) else child.maxIntrinsicWidth(height)
        } ?: 0

    override fun intrinsicContentHeight(scope: MeasureScope, min: Boolean, width: Int): Int =
        children.maxOfOrNull { child ->
            if (min) child.minIntrinsicHeight(width) else child.maxIntrinsicHeight(width)
        } ?: 0
}

/**
 * Measures content in a lookahead pass before laying it out with the incoming
 * constraints. The latest lookahead result is visible through
 * [LookaheadLayoutScope].
 */
@Composable
fun LookaheadLayout(
    content: @Composable LookaheadLayoutScope.() -> Unit,
    modifier: Modifier = Modifier,
    measurePolicy: MeasurePolicy? = null,
) {
    val composition = currentUiScope.composition
    val node = currentUiScope.obtain("LookaheadLayout") { LookaheadNode(composition) }
    node.modifier = modifier
    node.policy = measurePolicy
    node.composeChildren { node.lookaheadScope.content() }
}

/** Trailing-lambda overload of [LookaheadLayout]. */
@Composable
fun LookaheadLayout(
    modifier: Modifier = Modifier,
    block: @Composable LookaheadLayoutScope.() -> Unit,
) {
    LookaheadLayout(content = block, modifier = modifier)
}

/** Lookahead layout with a custom measure policy and trailing content. */
@Composable
fun LookaheadLayout(
    modifier: Modifier = Modifier,
    measurePolicy: MeasurePolicy,
    content: @Composable LookaheadLayoutScope.() -> Unit,
) {
    LookaheadLayout(content = content, modifier = modifier, measurePolicy = measurePolicy)
}
