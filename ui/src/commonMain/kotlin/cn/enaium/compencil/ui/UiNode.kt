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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionEmissionTracker
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.RecomposeScope
import cn.enaium.compencil.runtime.currentCompositionLocalContext
import cn.enaium.compencil.runtime.key as compositionKey
import kotlin.math.roundToInt

/** Base type of every retained UI node. */
open class UiNode internal constructor(
    val tag: String,
    internal val composition: UiComposition,
    internal val isRoot: Boolean = false,
) {

    internal var parent: UiNode? = null
    internal val semanticsId = composition.allocateNodeId()
    internal var placedFrame = -1L
    internal var emissionVersion = 0L

    internal val children = ArrayList<UiNode>(4)

    var modifier: Modifier = Modifier
        set(value) {
            if (field === value) return
            field = value
            modifierElements = value.elements()
            clipsContent = modifierElements.any { it is ClipElement || it is ClipToBoundsElement }
            val next = modifierElements.filterIsInstance<FocusRequesterElement>().firstOrNull()?.requester
            if (attachedFocusRequester !== next) {
                attachedFocusRequester?.let { requester -> if (requester.node === this) requester.node = null }
                next?.node = this
                attachedFocusRequester = next
            }
        }

    private var attachedFocusRequester: FocusRequester? = null

    internal var modifierElements: List<ModifierElement> = emptyList()
        private set
    internal var clipsContent = false
        private set

    // The inner rectangle of a layout modifier can move or resize independently of its node.
    private class LayerBounds(var frame: Long, var rect: Rect)
    private var layers: Array<LayerBounds?> = emptyArray()

    internal fun innerBounds(index: Int): Rect? {
        val layer = layers.getOrNull(index) ?: return null
        return if (layer.frame == composition.layoutFrame) layer.rect else null
    }

    internal fun placeInner(index: Int, x: Int, y: Int, width: Int, height: Int) {
        if (index >= layers.size) layers = layers.copyOf(modifierElements.size)
        val layer = layers[index]
        val left = x.toFloat()
        val top = y.toFloat()
        val right = left + width
        val bottom = top + height
        if (layer == null) {
            layers[index] = LayerBounds(composition.layoutFrame, Rect(left, top, right, bottom))
        } else {
            layer.frame = composition.layoutFrame
            val rect = layer.rect
            if (rect.left != left || rect.top != top || rect.right != right || rect.bottom != bottom) {
                layer.rect = Rect(left, top, right, bottom)
            }
        }
    }

    internal var key: Any? = null

    internal var x: Int = 0
    internal var y: Int = 0

    internal var absoluteX: Int = 0
    internal var absoluteY: Int = 0

    internal var contentX: Int = 0
    internal var contentY: Int = 0

    var width: Int = 0
        internal set

    var height: Int = 0
        internal set

    internal var contentScope: RecomposeScope? = null

    internal var measurePolicy: MeasurePolicy? = null

    open val density: Density get() = composition.density

    open val layoutDirection: LayoutDirection get() = composition.layoutDirection

    val bounds: Rect
        get() = Rect(absoluteX.toFloat(), absoluteY.toFloat(), (absoluteX + width).toFloat(), (absoluteY + height).toFloat())

    val size: IntSize get() = IntSize(width, height)

    /** Measures this node and all its descendants. Framework API. */
    fun measureNode(constraints: Constraints): Placeable {
        val scope = MeasureScopeImpl(density, layoutDirection)
        val placeable = measureChain(0, scope, constraints)
        width = placeable.width
        height = placeable.height
        return placeable
    }

    private fun measureChain(
        start: Int,
        scope: MeasureScope,
        constraints: Constraints,
    ): Placeable {
        var index = start
        while (index < modifierElements.size && modifierElements[index] !is LayoutModifier) index++
        if (index == modifierElements.size) {
            return LayerPlaceable(this, start - 1, measureContent(scope, constraints), content = true)
        }
        val layoutIndex = index
        val modifier = modifierElements[layoutIndex] as LayoutModifier
        val inner = object : Measurable {
            override fun measure(constraints: Constraints): Placeable =
                measureChain(layoutIndex + 1, scope, constraints)

            override fun minIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = true, height = height)

            override fun maxIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = false, height = height)

            override fun minIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = true, width = width)

            override fun maxIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = false, width = width)
        }
        return LayerPlaceable(this, start - 1, modifier.measure(scope, inner, constraints), content = false)
    }

    /** Minimum intrinsic width of the whole node including its modifier chain. */
    fun minIntrinsicWidth(height: Int): Int =
        intrinsicWidth(0, MeasureScopeImpl(density, layoutDirection), min = true, height = height)

    /** Maximum intrinsic width of the whole node including its modifier chain. */
    fun maxIntrinsicWidth(height: Int): Int =
        intrinsicWidth(0, MeasureScopeImpl(density, layoutDirection), min = false, height = height)

    /** Minimum intrinsic height of the whole node including its modifier chain. */
    fun minIntrinsicHeight(width: Int): Int =
        intrinsicHeight(0, MeasureScopeImpl(density, layoutDirection), min = true, width = width)

    /** Maximum intrinsic height of the whole node including its modifier chain. */
    fun maxIntrinsicHeight(width: Int): Int =
        intrinsicHeight(0, MeasureScopeImpl(density, layoutDirection), min = false, width = width)

    private fun intrinsicWidth(start: Int, scope: MeasureScope, min: Boolean, height: Int): Int {
        var index = start
        while (index < modifierElements.size && modifierElements[index] !is LayoutModifier) index++
        if (index == modifierElements.size) {
            return intrinsicContentWidth(scope, min, height)
        }
        val layoutIndex = index
        val modifier = modifierElements[layoutIndex] as LayoutModifier
        val inner = object : Measurable {
            override fun measure(constraints: Constraints): Placeable =
                measureChain(layoutIndex + 1, scope, constraints)

            override fun minIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = true, height = height)

            override fun maxIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = false, height = height)

            override fun minIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = true, width = width)

            override fun maxIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = false, width = width)
        }
        return if (min) {
            modifier.minIntrinsicWidth(scope, inner, height)
        } else {
            modifier.maxIntrinsicWidth(scope, inner, height)
        }
    }

    private fun intrinsicHeight(start: Int, scope: MeasureScope, min: Boolean, width: Int): Int {
        var index = start
        while (index < modifierElements.size && modifierElements[index] !is LayoutModifier) index++
        if (index == modifierElements.size) {
            return intrinsicContentHeight(scope, min, width)
        }
        val layoutIndex = index
        val modifier = modifierElements[layoutIndex] as LayoutModifier
        val inner = object : Measurable {
            override fun measure(constraints: Constraints): Placeable =
                measureChain(layoutIndex + 1, scope, constraints)

            override fun minIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = true, height = height)

            override fun maxIntrinsicWidth(height: Int): Int =
                intrinsicWidth(layoutIndex + 1, scope, min = false, height = height)

            override fun minIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = true, width = width)

            override fun maxIntrinsicHeight(width: Int): Int =
                intrinsicHeight(layoutIndex + 1, scope, min = false, width = width)
        }
        return if (min) {
            modifier.minIntrinsicHeight(scope, inner, width)
        } else {
            modifier.maxIntrinsicHeight(scope, inner, width)
        }
    }

    protected open fun intrinsicContentWidth(scope: MeasureScope, min: Boolean, height: Int): Int {
        when (this) {
            is TextNode -> return intrinsicTextWidth(scope, min, height)
            is BasicTextFieldNode -> return intrinsicTextFieldWidth(scope, min, height)
            is ImageNode -> return intrinsicImageWidth(scope)
        }
        if (tag == "Canvas" || tag == "Spacer") return 0
        val measurables = children.map { ChildMeasurable(it) }
        val policy = measurePolicy
        if (policy != null) {
            val result = if (min) {
                policy.minIntrinsicWidth(scope, measurables, height)
            } else {
                policy.maxIntrinsicWidth(scope, measurables, height)
            }
            if (result != 0) return result
        }
        return when (tag) {
            "Box" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicWidth(height) else it.maxIntrinsicWidth(height)
            } ?: 0
            "Row" -> intrinsicRowWidth(scope, min, height, measurables)
            "Column" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicWidth(height) else it.maxIntrinsicWidth(height)
            } ?: 0
            "FlowRow" -> measurables.sumOf {
                if (min) it.minIntrinsicWidth(height) else it.maxIntrinsicWidth(height)
            }
            "FlowColumn" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicWidth(height) else it.maxIntrinsicWidth(height)
            } ?: 0
            else -> 0
        }
    }

    protected open fun intrinsicContentHeight(scope: MeasureScope, min: Boolean, width: Int): Int {
        when (this) {
            is TextNode -> return intrinsicTextHeight(scope, width)
            is BasicTextFieldNode -> return intrinsicTextFieldHeight(scope, width)
            is ImageNode -> return intrinsicImageHeight(scope)
        }
        if (tag == "Canvas" || tag == "Spacer") return 0
        val measurables = children.map { ChildMeasurable(it) }
        val policy = measurePolicy
        if (policy != null) {
            val result = if (min) {
                policy.minIntrinsicHeight(scope, measurables, width)
            } else {
                policy.maxIntrinsicHeight(scope, measurables, width)
            }
            if (result != 0) return result
        }
        return when (tag) {
            "Box" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicHeight(width) else it.maxIntrinsicHeight(width)
            } ?: 0
            "Row" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicHeight(width) else it.maxIntrinsicHeight(width)
            } ?: 0
            "Column" -> intrinsicColumnHeight(scope, min, width, measurables)
            "FlowRow" -> measurables.maxOfOrNull {
                if (min) it.minIntrinsicHeight(width) else it.maxIntrinsicHeight(width)
            } ?: 0
            "FlowColumn" -> measurables.sumOf {
                if (min) it.minIntrinsicHeight(width) else it.maxIntrinsicHeight(width)
            }
            else -> 0
        }
    }

    private fun intrinsicRowWidth(
        scope: MeasureScope,
        min: Boolean,
        height: Int,
        measurables: List<Measurable>,
    ): Int {
        val gap = probeRowGap(scope, measurables.size)
        var fixed = 0
        var totalWeight = 0f
        var maxWeightUnit = 0f
        var weighted = false
        for (index in measurables.indices) {
            val measurable = measurables[index]
            val size = if (min) measurable.minIntrinsicWidth(height) else measurable.maxIntrinsicWidth(height)
            val weight = children.getOrNull(index)?.modifier?.weightValue?.weight ?: 0f
            if (weight > 0f) {
                weighted = true
                totalWeight += weight
                maxWeightUnit = maxOf(maxWeightUnit, size / weight)
            } else {
                fixed += size
            }
        }
        val weightedSize = if (weighted) (maxWeightUnit * totalWeight).roundToIntCompat() else 0
        return fixed + weightedSize + gap
    }

    private fun intrinsicColumnHeight(
        scope: MeasureScope,
        min: Boolean,
        width: Int,
        measurables: List<Measurable>,
    ): Int {
        val gap = probeColumnGap(scope, measurables.size)
        var fixed = 0
        var totalWeight = 0f
        var maxWeightUnit = 0f
        var weighted = false
        for (index in measurables.indices) {
            val measurable = measurables[index]
            val size = if (min) measurable.minIntrinsicHeight(width) else measurable.maxIntrinsicHeight(width)
            val weight = children.getOrNull(index)?.modifier?.weightValue?.weight ?: 0f
            if (weight > 0f) {
                weighted = true
                totalWeight += weight
                maxWeightUnit = maxOf(maxWeightUnit, size / weight)
            } else {
                fixed += size
            }
        }
        val weightedSize = if (weighted) (maxWeightUnit * totalWeight).roundToIntCompat() else 0
        return fixed + weightedSize + gap
    }

    private fun probeRowGap(scope: MeasureScope, count: Int): Int {
        val policy = measurePolicy ?: return 0
        if (count <= 1) return 0
        val probes = List(count) { ZeroMeasurable }
        return policy.measure(scope, probes, Constraints(0, Constraints.Infinity, 0, Constraints.Infinity))
            .width.coerceAtLeast(0)
    }

    private fun probeColumnGap(scope: MeasureScope, count: Int): Int {
        val policy = measurePolicy ?: return 0
        if (count <= 1) return 0
        val probes = List(count) { ZeroMeasurable }
        return policy.measure(scope, probes, Constraints(0, Constraints.Infinity, 0, Constraints.Infinity))
            .height.coerceAtLeast(0)
    }

    private fun intrinsicTextWidth(scope: MeasureScope, min: Boolean, height: Int): Int {
        val node = this as TextNode
        val measurer = TextMeasurer(node.engine, scope.density, scope.layoutDirection)
        val maxHeight = if (height == Constraints.Infinity) Int.MAX_VALUE else height.coerceAtLeast(0)
        if (!min) return measurer.measure(node.text, node.style, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(0)
        var widest = 0
        for (word in node.text.split(' ', '\n', '\r', '\t')) {
            if (word.isEmpty()) continue
            widest = maxOf(widest, measurer.measure(word, node.style, Int.MAX_VALUE, maxHeight).width)
        }
        return if (widest > 0) widest else measurer.measure(node.text, node.style, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(0)
    }

    private fun intrinsicTextHeight(scope: MeasureScope, width: Int): Int {
        val node = this as TextNode
        val measurer = TextMeasurer(node.engine, scope.density, scope.layoutDirection)
        val maxWidth = if (width == Constraints.Infinity) Int.MAX_VALUE else width.coerceAtLeast(0)
        return measurer.measure(node.text, node.style, maxWidth, Int.MAX_VALUE).height.coerceAtLeast(0)
    }

    private fun intrinsicTextFieldWidth(scope: MeasureScope, min: Boolean, height: Int): Int {
        val node = this as BasicTextFieldNode
        val measurer = TextMeasurer(node.engine, scope.density, scope.layoutDirection)
        val source = node.value.ifEmpty { " " }
        val maxHeight = if (height == Constraints.Infinity) Int.MAX_VALUE else height.coerceAtLeast(0)
        if (node.singleLine) {
            return measurer.measureAdvance(source, node.textStyle).roundToIntCompat().coerceAtLeast(1)
        }
        if (!min) return measurer.measure(source, node.textStyle, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(1)
        var widest = 0
        for (word in source.split(' ', '\n', '\r', '\t')) {
            if (word.isEmpty()) continue
            widest = maxOf(widest, measurer.measure(word, node.textStyle, Int.MAX_VALUE, maxHeight).width)
        }
        return if (widest > 0) widest else measurer.measure(source, node.textStyle, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(1)
    }

    private fun intrinsicTextFieldHeight(scope: MeasureScope, width: Int): Int {
        val node = this as BasicTextFieldNode
        val measurer = TextMeasurer(node.engine, scope.density, scope.layoutDirection)
        val source = node.value.ifEmpty { " " }
        val maxWidth = if (node.singleLine || width == Constraints.Infinity) Int.MAX_VALUE else width.coerceAtLeast(0)
        return measurer.measure(source, node.textStyle, maxWidth, Int.MAX_VALUE).height.coerceAtLeast(1)
    }

    private fun intrinsicImageWidth(scope: MeasureScope): Int =
        (this as ImageNode).painter?.intrinsicSize(scope.density)?.width?.roundToInt()?.coerceAtLeast(0) ?: 0

    private fun intrinsicImageHeight(scope: MeasureScope): Int =
        (this as ImageNode).painter?.intrinsicSize(scope.density)?.height?.roundToInt()?.coerceAtLeast(0) ?: 0

    /** Measures the content (children or leaf renderer) inside the modifier chain. */
    protected open fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        val policy = measurePolicy ?: return scope.layout(
            constraints.constrainWidth(constraints.minWidth),
            constraints.constrainHeight(constraints.minHeight),
        )
        val measurables = children.map { ChildMeasurable(it) }
        return policy.measure(scope, measurables, constraints)
    }

    /** Draws leaf content at this node's absolute origin. */
    open fun drawContent(scope: DrawScope) = Unit

    /** Handles a key event while this node or a descendant has focus. */
    open fun onKeyEvent(event: KeyEvent): Boolean =
        modifierElements.filterIsInstance<KeyInputElement>().firstOrNull()?.handler?.invoke(event) ?: false

    /** Handles committed text input for a focused text field. */
    open fun onTextInput(text: String): Boolean = false

    /** Compose API for tests and custom layouts: whether the node is interactive. */
    internal fun isInteractive(): Boolean = modifierElements.any {
        it.isInteractive || it is ClickableElement || it is PointerInputElement || it is FocusableElement ||
            it is HoverableElement || it is ScrollElement || it is ModalElement || it is KeyInputElement
    }

    /**
     * Composes the content owned by this node into a restart scope and executes
     * it immediately. Called by components when they accept a content lambda.
     */
    fun composeChildren(content: @Composable () -> Unit) {
        composeChildrenWithLocals(content, currentCompositionLocalContext)
    }

    internal fun composeChildrenWithLocals(
        content: @Composable () -> Unit,
        locals: CompositionLocalContext,
    ) {
        val scope = contentScope ?: composition.recomposer.createScope().also { scope ->
            scope.emissionTracker = UiScope.Emissions
            scope.onDisposed = { contentScope = null }
            contentScope = scope
        }
        val wrapped: @Composable () -> Unit = {
            val uiScope = UiScope(this)
            val previous = ActiveUiScope.current
            ActiveUiScope.current = uiScope
            try {
                content()
            } finally {
                uiScope.finish()
                ActiveUiScope.current = previous
            }
        }
        scope.update(wrapped, locals)
        scope.recomposeNow()
    }

    /** Releases this node, its content scope, and all descendants. */
    fun dispose() {
        if (isRoot) return
        attachedFocusRequester?.let { requester -> if (requester.node === this) requester.node = null }
        attachedFocusRequester = null
        composition.inputDispatcher.invalidateFocus(this)
        contentScope?.dispose()
        contentScope = null
        composition.releaseRecycledNodes(this)
        val snapshot = children.toList()
        children.clear()
        snapshot.forEach { it.dispose() }
        parent = null
    }

    override fun toString(): String = "$tag#${absoluteX},${absoluteY} ${width}x${height}"
}

/** A generic layout node driven by a [MeasurePolicy]. */
class LayoutNode internal constructor(
    tag: String,
    composition: UiComposition,
    policy: MeasurePolicy? = null,
    isRoot: Boolean = false,
) : UiNode(tag, composition, isRoot) {

    init {
        measurePolicy = policy
    }
}

/** A measurable whose measurement targets a node, used by layout policies to read child alignment. */
internal interface NodeMeasurable : Measurable {
    val node: UiNode
}

internal class ChildMeasurable(
    override val node: UiNode,
) : NodeMeasurable {

    override fun measure(constraints: Constraints): Placeable = node.measureNode(constraints)

    override fun minIntrinsicWidth(height: Int): Int = node.minIntrinsicWidth(height)

    override fun maxIntrinsicWidth(height: Int): Int = node.maxIntrinsicWidth(height)

    override fun minIntrinsicHeight(width: Int): Int = node.minIntrinsicHeight(width)

    override fun maxIntrinsicHeight(width: Int): Int = node.maxIntrinsicHeight(width)
}

private object ZeroMeasurable : Measurable {

    override fun measure(constraints: Constraints): Placeable = ZeroPlaceable

    override fun minIntrinsicWidth(height: Int): Int = 0

    override fun maxIntrinsicWidth(height: Int): Int = 0

    override fun minIntrinsicHeight(width: Int): Int = 0

    override fun maxIntrinsicHeight(width: Int): Int = 0
}

private object ZeroPlaceable : Placeable {

    override val width: Int = 0

    override val height: Int = 0

    override fun place(x: Int, y: Int) = Unit
}

private class LayerPlaceable(
    private val node: UiNode,
    private val afterModifier: Int,
    private val result: MeasureResult,
    private val content: Boolean,
) : Placeable {

    override val width: Int get() = result.width

    override val height: Int get() = result.height

    override fun place(x: Int, y: Int) {
        if (afterModifier < 0) {
            node.placedFrame = node.composition.layoutFrame
            node.absoluteX = x
            node.absoluteY = y
            node.width = width
            node.height = height
            if (node.modifierElements.any { it is ModalElement }) node.composition.inputDispatcher.placeModal(node)
        } else {
            node.placeInner(afterModifier, x, y, width, height)
        }
        if (content) {
            node.contentX = x
            node.contentY = y
        }
        result.placement.place(x, y)
    }
}

internal object ActiveUiScope {

    var current: UiScope?
        get() = uiThreadContext().scope
        set(value) {
            uiThreadContext().scope = value
        }
}

/** The composition scope currently emitting nodes. */
val currentUiScope: UiScope
    get() = ActiveUiScope.current ?: error("UI components can only be called while composing")

/**
 * Collects the children emitted by one content lambda.
 *
 * Nodes are reconciled positionally; an explicit key (via [key]) moves an
 * existing node to its new position instead of recreating it.
 */
class UiScope internal constructor(
    val node: UiNode,
) {

    val composition: UiComposition get() = node.composition

    private var index = 0

    private var nextKey: Any? = null

    private var hasNextKey = false

    private class Span(val parent: UiNode, val versions: LongArray)

    internal companion object Emissions : CompositionEmissionTracker {
        override fun begin(): Int {
            val scope = ActiveUiScope.current ?: return -1
            return if (scope.hasNextKey) -1 else scope.index
        }

        override fun finish(start: Int): Any {
            val scope = ActiveUiScope.current ?: return Unit
            if (start < 0 || scope.hasNextKey) return Unit
            return Span(scope.node, LongArray(scope.index - start) { offset ->
                scope.node.children[start + offset].emissionVersion
            })
        }

        override fun replay(token: Any): Boolean {
            val span = token as? Span ?: return false
            val scope = ActiveUiScope.current ?: return false
            val children = scope.node.children
            if (scope.hasNextKey || span.parent !== scope.node || span.versions.size > children.size - scope.index) return false
            // A preceding conditional may have reused a same-tag node for different content.
            for (offset in span.versions.indices) {
                if (children[scope.index + offset].emissionVersion != span.versions[offset]) return false
            }
            scope.index += span.versions.size
            return true
        }
    }

    fun setNextKey(key: Any?) {
        nextKey = key
        hasNextKey = true
    }

    fun clearNextKey() {
        nextKey = null
        hasNextKey = false
    }

    fun <T : UiNode> obtain(tag: String, factory: () -> T): T {
        val requestedKey = if (hasNextKey) nextKey else null
        hasNextKey = false
        var result: T? = null

        if (requestedKey != null) {
            val found = node.children.subList(index, node.children.size).firstOrNull {
                it.key == requestedKey && it.tag == tag
            }
            if (found != null) {
                node.children.remove(found)
                node.children.add(index, found)
                @Suppress("UNCHECKED_CAST")
                result = found as T
            }
        } else if (index < node.children.size) {
            val existing = node.children[index]
            if (existing.tag == tag && existing.key == null) {
                @Suppress("UNCHECKED_CAST")
                result = existing as T
            } else {
                // A conditional sibling inserted before this call site shifts
                // later nodes without changing their identity. Keep the
                // mismatched node in place for the following emission and
                // consume a later same-tag sibling instead of disposing state.
                val later = (index + 1 until node.children.size).firstOrNull { position ->
                    val candidate = node.children[position]
                    candidate.tag == tag && candidate.key == null
                }
                if (later != null) {
                    val found = node.children.removeAt(later)
                    node.children.add(index, found)
                    @Suppress("UNCHECKED_CAST")
                    result = found as T
                }
                // Otherwise leave the mismatched node in place: a later call
                // site may still consume it, and finish() disposes the rest.
            }
        }

        if (result == null) {
            result = composition.acquireNode(node, tag, requestedKey) as T?
            if (result == null) {
                result = factory()
                result.key = requestedKey
            }
            result.parent = node
            node.children.add(index, result)
        } else {
            result.key = requestedKey
        }
        result.emissionVersion = ++composition.emissionCounter
        index++
        return result
    }

    fun obtainLayout(tag: String, policy: MeasurePolicy?): LayoutNode {
        val node = obtain(tag) { LayoutNode(tag, composition, policy) }
        node.measurePolicy = policy
        return node
    }

    fun obtainText(): TextNode = obtain("Text") { TextNode(composition) }

    fun obtainCanvas(): CanvasNode = obtain("Canvas") { CanvasNode(composition) }

    fun obtainImage(): ImageNode = obtain("Image") { ImageNode(composition) }

    fun obtainBasicTextField(): BasicTextFieldNode =
        obtain("BasicTextField") { BasicTextFieldNode(composition) }

    internal fun finish() {
        while (node.children.size > index) {
            val removed = node.children.removeAt(index)
            if (!composition.recycleNode(removed)) removed.dispose()
        }
        clearNextKey()
    }
}

/**
 * A bounded pool of detached keyed nodes owned by a [UiComposition].
 *
 * Lazy containers enable this pool so an item that leaves the visible window
 * can return with the same key without rebuilding its node tree or state.
 * Pool entries retain their content composition; unkeyed nodes are never
 * recycled.
 */
class UiNodePool internal constructor(private val capacity: Int) : AutoCloseable {

    private data class Entry(val parent: UiNode, val tag: String, val key: Any)

    private val entries = LinkedHashMap<Entry, UiNode>()
    private var closed = false

    internal val size: Int get() = entries.size

    internal fun acquire(parent: UiNode, tag: String, key: Any?): UiNode? {
        if (closed || key == null) return null
        return entries.remove(Entry(parent, tag, key))
    }

    internal fun recycle(node: UiNode, composition: UiComposition): Boolean {
        if (closed || node.isRoot || node.key == null) return false
        val parent = node.parent ?: return false
        if (entries.size >= capacity) {
            val oldest = entries.entries.iterator()
            if (oldest.hasNext()) {
                val removed = oldest.next().value
                oldest.remove()
                removed.dispose()
            }
        }
        composition.inputDispatcher.invalidateFocus(node)
        node.parent = null
        val previous = entries.put(Entry(parent, node.tag, node.key!!), node)
        previous?.dispose()
        return true
    }

    internal fun release(parent: UiNode) {
        if (closed) return
        val removed = entries.entries.filter { it.key.parent === parent }
        if (removed.isEmpty()) return
        removed.forEach { entries.remove(it.key) }
        removed.forEach { it.value.dispose() }
    }

    override fun close() {
        if (closed) return
        closed = true
        entries.values.forEach { it.dispose() }
        entries.clear()
    }
}

/**
 * Groups descendants under a key. The key is also applied to the next emitted
 * node so list items can be reordered without losing state.
 */
@Composable
fun key(vararg keys: Any?, content: @Composable () -> Unit) {
    val scope = currentUiScope
    scope.setNextKey(keys.toList())
    compositionKey(*keys) {
        content()
    }
    scope.clearNextKey()
}

private fun LayoutNode.attachPolicy(policy: MeasurePolicy?) {
    measurePolicy = policy
}

internal fun UiScope.updateLayoutNode(node: LayoutNode, policy: MeasurePolicy?) {
    node.attachPolicy(policy)
}

internal fun UiScope.updateNodeModifier(node: UiNode, modifier: Modifier) {
    node.modifier = modifier
}

internal fun UiScope.composeNodeChildren(node: UiNode, content: @Composable () -> Unit) {
    node.composeChildren(content)
}

internal fun UiScope.disposeIfNeeded(node: UiNode) {
    if (node.parent == null && !node.isRoot) node.dispose()
}
