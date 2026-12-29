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
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.currentCompositionLocalContext
import cn.enaium.compencil.runtime.remember

/**
 * State holder shared by a [SubcomposeLayout] across recompositions. Passing a
 * different state to the same call site resets its composed slots.
 */
class SubcomposeLayoutState

@Composable
fun rememberSubcomposeLayoutState(): SubcomposeLayoutState = remember { SubcomposeLayoutState() }

/** Measure scope that can compose and measure slots during the measure pass. */
interface SubcomposeMeasureScope : MeasureScope {

    fun subcompose(slotId: Any?, content: @Composable () -> Unit): List<Measurable>
}

/** Layout that composes slot content on demand while measuring its constraints. */
@NonRestartableComposable
@Composable
fun SubcomposeLayout(
    modifier: Modifier = Modifier,
    measurePolicy: SubcomposeMeasureScope.(Constraints) -> MeasureResult,
) {
    SubcomposeLayout(remember { SubcomposeLayoutState() }, modifier, measurePolicy)
}

@NonRestartableComposable
@Composable
fun SubcomposeLayout(
    state: SubcomposeLayoutState,
    modifier: Modifier = Modifier,
    measurePolicy: SubcomposeMeasureScope.(Constraints) -> MeasureResult,
) {
    val composition = currentUiScope.composition
    val node = currentUiScope.obtain("SubcomposeLayout") { SubcomposeNode(composition) }
    node.modifier = modifier
    node.updateLayoutState(state, measurePolicy, currentCompositionLocalContext)
}

internal class SubcomposeNode internal constructor(
    composition: UiComposition,
) : UiNode("SubcomposeLayout", composition) {

    private var layoutState: SubcomposeLayoutState? = null
    private var subcomposePolicy: (SubcomposeMeasureScope.(Constraints) -> MeasureResult)? = null
    private var locals: CompositionLocalContext = CompositionLocalContext.Empty
    private var policyVersion: Long = 0L
    private val slots = LinkedHashMap<Any?, Slot>()
    private var passCounter: Long = 0L
    private var activeScope: SubcomposeMeasureScopeImpl? = null

    internal fun updateLayoutState(
        state: SubcomposeLayoutState,
        policy: SubcomposeMeasureScope.(Constraints) -> MeasureResult,
        locals: CompositionLocalContext,
    ) {
        if (layoutState !== state) {
            if (layoutState != null) clearSlots()
            layoutState = state
            invalidateMeasure()
        }
        if (subcomposePolicy !== policy || this.locals !== locals) {
            subcomposePolicy = policy
            this.locals = locals
            policyVersion++
            for (slot in slots.values) slot.holder.deferPendingContentScopes()
            invalidateMeasure()
        }
    }

    internal fun subcompose(slotId: Any?, content: @Composable () -> Unit): List<Measurable> {
        val measureScope = activeScope ?: error("subcompose can only be called while measuring SubcomposeLayout")
        val currentPass = measureScope.pass
        val existing = slots[slotId]
        if (existing != null && existing.lastPass == currentPass) return existing.measurables
        if (existing != null && children.remove(existing.holder)) {
            children.add(existing.holder)
        }
        val slot = existing ?: Slot(SubcomposeSlotNode(composition)).also { created ->
            created.holder.parent = this
            children.add(created.holder)
            slots[slotId] = created
        }
        val constraints = measureScope.constraints
        val needsComposition = existing == null ||
            slot.constraints != constraints ||
            slot.policyVersion != policyVersion
        slot.lastPass = currentPass
        if (needsComposition) {
            slot.constraints = constraints
            slot.policyVersion = policyVersion
            composition.layoutReadSuppression++
            composition.subcomposeSlotComposing++
            try {
                slot.holder.composeChildrenWithLocals(content, locals)
            } finally {
                composition.subcomposeSlotComposing--
                composition.layoutReadSuppression--
            }
        }
        if (needsComposition || slot.childVersion != slot.holder.childVersion) {
            slot.measurables = slot.holder.children.map { child ->
                SubcomposedChildMeasurable(child, slot.holder)
            }
            slot.childVersion = slot.holder.childVersion
        }
        return slot.measurables
    }

    private fun slotContains(slot: Slot, node: UiNode?): Boolean {
        var current: UiNode? = node
        while (current != null) {
            if (current === slot.holder) return true
            current = current.parent
        }
        return false
    }

    private fun clearSlots() {
        val snapshot = slots.values.toList()
        slots.clear()
        for (slot in snapshot) releaseSlot(slot)
    }

    private fun releaseSlot(slot: Slot) {
        children.remove(slot.holder)
        slot.holder.dispose()
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val policy = subcomposePolicy
            ?: return scope.layout(constraints.minWidth, constraints.minHeight)
        val pass = ++passCounter
        val measureScope = SubcomposeMeasureScopeImpl(
            scope.density,
            scope.layoutDirection,
            this,
            constraints,
            pass,
        )
        activeScope = measureScope
        try {
            val result = policy.invoke(measureScope, constraints)
            val focused = composition.focusedNode
            val iterator = slots.entries.iterator()
            while (iterator.hasNext()) {
                val slot = iterator.next().value
                if (slot.lastPass != pass) {
                    if (focused != null && slotContains(slot, focused)) {
                        // Keep a focused (usually scrolled-off) item composed for
                        // one frame so focus reveal can scroll it back into view.
                        // The layout frame counter advances after measure returns.
                        val previousFrame = composition.layoutFrame
                        slot.holder.markSubtreePlaced(previousFrame + 1, previousFrame)
                    } else {
                        iterator.remove()
                        releaseSlot(slot)
                    }
                }
            }
            return result
        } finally {
            activeScope = null
        }
    }

    override fun intrinsicContentWidth(scope: MeasureScope, min: Boolean, height: Int): Int =
        children.maxOfOrNull { holder ->
            holder.children.maxOfOrNull { child ->
                if (min) child.minIntrinsicWidth(height) else child.maxIntrinsicWidth(height)
            } ?: 0
        } ?: 0

    override fun intrinsicContentHeight(scope: MeasureScope, min: Boolean, width: Int): Int =
        children.maxOfOrNull { holder ->
            holder.children.maxOfOrNull { child ->
                if (min) child.minIntrinsicHeight(width) else child.maxIntrinsicHeight(width)
            } ?: 0
        } ?: 0

    private class Slot(val holder: SubcomposeSlotNode) {
        var constraints: Constraints? = null
        var policyVersion: Long = -1L
        var lastPass: Long = -1L
        var childVersion: Long = -1L
        var measurables: List<Measurable> = emptyList()
    }
}

private fun UiNode.deferPendingContentScopes() {
    contentScope?.deferUntilContentUpdate()
    for (child in children) child.deferPendingContentScopes()
}

internal class SubcomposeSlotNode internal constructor(
    composition: UiComposition,
) : UiNode("SubcomposeSlot", composition) {

    internal fun markPlaced(child: UiNode) {
        val frame = composition.layoutFrame
        val left = child.absoluteX
        val top = child.absoluteY
        val right = left + child.width
        val bottom = top + child.height
        if (placedFrame != frame) {
            placedFrame = frame
            absoluteX = left
            absoluteY = top
            width = child.width
            height = child.height
            contentX = left
            contentY = top
        } else {
            val oldRight = absoluteX + width
            val oldBottom = absoluteY + height
            val newLeft = minOf(absoluteX, left)
            val newTop = minOf(absoluteY, top)
            absoluteX = newLeft
            absoluteY = newTop
            width = maxOf(oldRight, right) - newLeft
            height = maxOf(oldBottom, bottom) - newTop
            contentX = newLeft
            contentY = newTop
        }
    }
}

private class SubcomposedChildMeasurable(
    override val node: UiNode,
    private val holder: SubcomposeSlotNode,
) : NodeMeasurable {

    override fun measure(constraints: Constraints): Placeable {
        val placeable = node.measureNode(constraints)
        return object : Placeable {
            override val width: Int get() = placeable.width
            override val height: Int get() = placeable.height
            override fun place(x: Int, y: Int) {
                placeable.place(x, y)
                if (node.placedFrame == node.composition.layoutFrame) holder.markPlaced(node)
            }
        }
    }

    override fun minIntrinsicWidth(height: Int): Int = node.minIntrinsicWidth(height)

    override fun maxIntrinsicWidth(height: Int): Int = node.maxIntrinsicWidth(height)

    override fun minIntrinsicHeight(width: Int): Int = node.minIntrinsicHeight(width)

    override fun maxIntrinsicHeight(width: Int): Int = node.maxIntrinsicHeight(width)
}

private class SubcomposeMeasureScopeImpl(
    override val density: Density,
    override val layoutDirection: LayoutDirection,
    private val node: SubcomposeNode,
    val constraints: Constraints,
    val pass: Long,
) : SubcomposeMeasureScope {

    override fun layout(width: Int, height: Int, placement: Placement): MeasureResult =
        MeasureResult(width, height, placement)

    override fun subcompose(slotId: Any?, content: @Composable () -> Unit): List<Measurable> =
        node.subcompose(slotId, content)
}
