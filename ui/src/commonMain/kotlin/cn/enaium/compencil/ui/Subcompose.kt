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

    /**
     * Returns the cached measurables for [slotId] when its composition and
     * constraints are already valid for this pass, without creating a new
     * content lambda. Callers must only use this for content that is stable
     * for the same slot id; otherwise fall back to [subcompose].
     */
    fun cachedMeasurables(slotId: Any?): List<Measurable>? = null

    /** Schedules another layout pass on the next frame without invalidating this one. */
    fun requestRemeasure() {}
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
    private var orderCounter: Long = 0L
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

    internal fun requestRemeasure() {
        composition.requestLayoutAfterFrame()
    }

    internal fun cachedMeasurables(slotId: Any?): List<Measurable>? {
        val measureScope = activeScope ?: return null
        val existing = slots[slotId] ?: return null
        if (existing.lastPass == measureScope.pass) return existing.measurables
        val constraints = measureScope.constraints
        if (existing.constraints != constraints || existing.policyVersion != policyVersion) return null
        existing.holder.order = orderCounter++
        existing.lastPass = measureScope.pass
        if (existing.childVersion != existing.holder.childVersion) {
            existing.measurables = existing.holder.children.map { child ->
                SubcomposedChildMeasurable(child, existing.holder)
            }
            existing.childVersion = existing.holder.childVersion
        }
        return existing.measurables
    }

    internal fun subcompose(slotId: Any?, content: @Composable () -> Unit): List<Measurable> {
        val measureScope = activeScope ?: error("subcompose can only be called while measuring SubcomposeLayout")
        val currentPass = measureScope.pass
        val existing = slots[slotId]
        if (existing != null && existing.lastPass == currentPass) return existing.measurables
        existing?.holder?.order = orderCounter++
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
            // Restore subclassing/z-order to the order in which slots were
            // requested in this pass without per-lookup list churn.
            for (i in 1 until children.size) {
                val moved = children[i]
                val order = (moved as SubcomposeSlotNode).order
                var j = i - 1
                while (j >= 0 && (children[j] as SubcomposeSlotNode).order > order) {
                    children[j + 1] = children[j]
                    j--
                }
                children[j + 1] = moved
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

    internal var order: Long = -1L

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
    private var delegate: Placeable? = null
    private var cachedSerial: Long = -1L
    private var cachedEpoch: Long = -1L
    private var cachedMinWidth: Int = 0
    private var cachedMaxWidth: Int = 0
    private var cachedMinHeight: Int = 0
    private var cachedMaxHeight: Int = 0
    private val wrapper = object : Placeable {
        override val width: Int get() = delegate?.width ?: 0
        override val height: Int get() = delegate?.height ?: 0
        override fun place(x: Int, y: Int) {
            val placeable = delegate ?: return
            placeable.place(x, y)
            if (node.placedFrame == node.composition.layoutFrame) holder.markPlaced(node)
        }
    }

    override fun measure(constraints: Constraints): Placeable {
        val current = delegate
        if (current != null &&
            node.measureInvalidationSerial == cachedSerial &&
            node.composition.measureEpoch == cachedEpoch &&
            constraints.minWidth == cachedMinWidth && constraints.maxWidth == cachedMaxWidth &&
            constraints.minHeight == cachedMinHeight && constraints.maxHeight == cachedMaxHeight
        ) {
            return wrapper
        }
        val serial = node.measureInvalidationSerial
        val epoch = node.composition.measureEpoch
        delegate = node.measureNode(constraints)
        cachedSerial = serial
        cachedEpoch = epoch
        cachedMinWidth = constraints.minWidth
        cachedMaxWidth = constraints.maxWidth
        cachedMinHeight = constraints.minHeight
        cachedMaxHeight = constraints.maxHeight
        return wrapper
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

    override fun cachedMeasurables(slotId: Any?): List<Measurable>? =
        node.cachedMeasurables(slotId)

    override fun requestRemeasure() {
        node.requestRemeasure()
    }
}
