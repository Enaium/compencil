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
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.text.TextMeasurer
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionEmissionTracker
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.composeInlineWithLocals
import cn.enaium.compencil.runtime.isComposingInline
import cn.enaium.compencil.runtime.RecomposeScope
import cn.enaium.compencil.runtime.currentCompositionLocalContext
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.runtime.key as compositionKey
import kotlin.math.roundToInt

/**
 * Whether [Box], [Row] and [Column] execute their content inline in the
 * enclosing recomposition scope. Scoped content is the default so unchanged
 * layout subtrees can skip recomposition; hosts can opt into inline traversal.
 */
val LocalInlineLayoutContent = staticCompositionLocalOf { false }

private fun matchModifierElements(
    modifier: Modifier,
    expected: List<ModifierElement>,
    index: Int,
): Int = when (modifier) {
    Modifier -> index
    is ChainModifier -> {
        val afterLeft = matchModifierElements(modifier.left, expected, index)
        if (afterLeft < 0) afterLeft else matchModifierElements(modifier.right, expected, afterLeft)
    }
    is ModifierElement -> {
        if (index >= expected.size) {
            -1
        } else {
            val previous = expected[index]
            if (previous === modifier || previous == modifier) index + 1 else -1
        }
    }
    else -> -2
}

private fun modifierMatches(modifier: Modifier, expected: List<ModifierElement>): Boolean {
    val matched = matchModifierElements(modifier, expected, 0)
    if (matched >= 0) return matched == expected.size
    if (matched != -2) return false
    val elements = modifier.elements()
    if (elements.size != expected.size) return false
    for (index in elements.indices) {
        val next = elements[index]
        val previous = expected[index]
        if (previous !== next && previous != next) return false
    }
    return true
}

/** Base type of every retained UI node. */
open class UiNode internal constructor(
    val tag: String,
    internal val composition: UiComposition,
    internal val isRoot: Boolean = false,
) {

        internal var parent: UiNode? = null
    internal val semanticsId = composition.allocateNodeId()
        internal var placedFrame = -1L
        internal var placementInvalidated = false
        internal var placementSubtreeInvalidated = false
    internal var placementDependencies: ArrayList<Any>? = null
        internal var emissionVersion = 0L
        internal var childVersion = 0L
    internal var hasDrawModifiers = false
        private set
    internal var hasOnPlaced = false
        private set
    internal var hasOnSizeChanged = false
        private set
    internal var onPlacedSubtreeCount = 0
        private set
    private var cachedLayoutCoordinates: NodeLayoutCoordinates? = null
    internal var pendingBringIntoView = false
    internal var reportedSize: IntSize? = null
    internal var pointerInputElements: List<SuspendPointerInputElement>? = null
        private set
    internal var focusChangedElements: List<OnFocusChangedElement>? = null
        private set
    internal var hoverableElements: List<HoverableElement>? = null
        private set

        internal val children = ArrayList<UiNode>()

    private var measureValid = false
    private var measuredConstraints: Constraints? = null
    private var measuredPlaceable: Placeable? = null
    private var measuredEpoch = -1L
    internal var measureInvalidationSerial = 0L
    private var layoutDependencies: ArrayList<Any>? = null

    var modifier: Modifier = Modifier
        set(value) {
            if (field === value) return
            val previousElements = modifierElements
            if (modifierMatches(value, previousElements)) {
                field = value
                return
            }
            field = value
            val nextElements = when (value) {
                Modifier -> emptyList()
                is ChainModifier -> value.elements
                is ModifierElement -> listOf(value)
                else -> value.elements()
            }
            if (previousElements === nextElements) return
            if (previousElements.size == nextElements.size) {
                var equal = true
                for (index in previousElements.indices) {
                    val previous = previousElements[index]
                    val next = nextElements[index]
                    if (previous !== next && previous != next) {
                        equal = false
                        break
                    }
                }
                if (equal) {
                    modifierElements = nextElements
                    return
                }
            }
            var layoutChanged = !sameLayoutModifiers(previousElements, nextElements)
            modifierElements = nextElements
            val hadPointer = pointerInputElements != null
            val hadFocusListener = focusChangedElements != null
            val wasModal = isModal
            var clips = false
            var combinedZIndex = 0f
            var nextFocusRequester: FocusRequester? = null
            val nextBringIntoViewRequesters = ArrayList<BringIntoViewRequester>()
            var modal = false
            var draws = false
            var nextOnPlaced = false
            var nextOnSizeChanged = false
            var nextWeight: WeightElement? = null
            var nextAlignment: Alignment? = null
            var nextAlignBy: AlignByElement? = null
            var nextMatchParent = false
            var pointerList: ArrayList<SuspendPointerInputElement>? = null
            var focusList: ArrayList<OnFocusChangedElement>? = null
            var hoverList: ArrayList<HoverableElement>? = null
            for (element in nextElements) {
                when (element) {
                    is ClipElement, is ClipToBoundsElement -> clips = true
                    is ZIndexElement -> combinedZIndex += element.zIndex
                    is FocusRequesterElement -> if (nextFocusRequester == null) nextFocusRequester = element.requester
                    is BringIntoViewRequesterElement -> if (element.requester !in nextBringIntoViewRequesters) {
                        nextBringIntoViewRequesters.add(element.requester)
                    }
                    is ModalElement -> modal = true
                    is OnPlacedElement -> nextOnPlaced = true
                    is OnSizeChangedElement -> {
                        nextOnPlaced = true
                        nextOnSizeChanged = true
                    }
                    is WeightElement -> nextWeight = element
                    is AlignElement -> nextAlignment = element.alignment
                    is AlignByElement -> nextAlignBy = element
                    is MatchParentSizeElement -> nextMatchParent = true
                    is SuspendPointerInputElement -> {
                        val list = pointerList ?: ArrayList<SuspendPointerInputElement>(2).also { pointerList = it }
                        list.add(element)
                    }
                    is OnFocusChangedElement -> {
                        val list = focusList ?: ArrayList<OnFocusChangedElement>(1).also { focusList = it }
                        list.add(element)
                    }
                    is HoverableElement -> {
                        val list = hoverList ?: ArrayList<HoverableElement>(1).also { hoverList = it }
                        list.add(element)
                    }
                }
                if (!draws && element.affectsDrawing()) draws = true
            }
            clipsContent = clips
            zIndex = combinedZIndex
            if (attachedFocusRequester !== nextFocusRequester) {
                attachedFocusRequester?.let { requester -> if (requester.node === this) requester.node = null }
                nextFocusRequester?.node = this
                attachedFocusRequester = nextFocusRequester
            }
            if (attachedBringIntoViewRequesters != nextBringIntoViewRequesters) {
                for (requester in attachedBringIntoViewRequesters) {
                    if (requester !in nextBringIntoViewRequesters && requester.node === this) requester.node = null
                }
                for (requester in nextBringIntoViewRequesters) requester.node = this
                attachedBringIntoViewRequesters = nextBringIntoViewRequesters
            }
            isModal = modal
            weightElement = nextWeight
            alignmentValue = nextAlignment
            alignByElement = nextAlignBy
            matchParentSize = nextMatchParent
            if (wasModal != modal) layoutChanged = true
            hasDrawModifiers = draws
            pointerInputElements = pointerList
            focusChangedElements = focusList
            hoverableElements = hoverList
            if ((pointerList != null) != hadPointer || (focusList != null) != hadFocusListener) {
                composition.inputDispatcher.syncNodeFeatures(this)
            }
            if (nextOnPlaced != hasOnPlaced) {
                hasOnPlaced = nextOnPlaced
                composition.onPlacedPresenceChanged(nextOnPlaced)
                updateOnPlacedSubtreeCount(if (nextOnPlaced) 1 else -1)
                layoutChanged = true
            }
            if (nextOnSizeChanged != hasOnSizeChanged) {
                hasOnSizeChanged = nextOnSizeChanged
                if (!nextOnSizeChanged) reportedSize = null
                layoutChanged = true
            }
            if (layoutChanged) invalidateMeasure()
        }

    internal var isModal = false

    /**
     * Marks an unchanged cached subtree as placed for this layout pass without
     * re-running placement closures. Only descendants that were placed in the
     * previous pass remain visible; stale subcompose slots keep their old frame.
     */
    internal fun markSubtreePlaced(frame: Long, previousFrame: Long) {
        placedFrame = frame
        if (isModal) composition.inputDispatcher.placeModal(this)
        if (layers.isNotEmpty()) {
            for (index in layers.indices) {
                layers[index]?.frame = frame
            }
        }
        for (index in children.indices) {
            val child = children[index]
            if (child.placedFrame == previousFrame) child.markSubtreePlaced(frame, previousFrame)
        }
    }

    /** Shifts a previously placed subtree uniformly without re-running placement closures. */
    internal fun shiftSubtree(dx: Int, dy: Int, frame: Long, previousFrame: Long) {
        absoluteX += dx
        absoluteY += dy
        if (this is SelectableTextNode) {
            contentX += dx
            contentY += dy
        }
        placedFrame = frame
        if (isModal) composition.inputDispatcher.placeModal(this)
        if (layers.isNotEmpty()) {
            for (index in layers.indices) {
                val layer = layers[index] ?: continue
                layer.frame = frame
                layer.shiftX += dx
                layer.shiftY += dy
            }
        }
        for (index in children.indices) {
            val child = children[index]
            if (child.placedFrame == previousFrame) child.shiftSubtree(dx, dy, frame, previousFrame)
        }
    }

    /** Marks this node and its ancestors for remeasurement on the next layout pass. */
    internal fun invalidateMeasure() {
        val active = composition.activeMeasuringNode
        val measuringSlot = composition.subcomposeSlotComposing > 0
        var node: UiNode? = this
        var reachedLayoutRoot = false
        while (node != null) {
            if (measuringSlot && node === active) {
                // Subcompose content is composed while its host is being
                // measured; the host's in-progress pass will measure these
                // nodes, so it needs neither a second pass nor an ancestor
                // remeasure.
                return
            }
            node.measureInvalidationSerial++
            node.measureValid = false
            node.measuredPlaceable = null
            if (node === composition.overlayRoot || node === composition.rootNode) {
                reachedLayoutRoot = true
                break
            }
            node = node.parent
        }
        if (reachedLayoutRoot) composition.onMeasureInvalidated()
    }

    private fun sameLayoutModifiers(
        previous: List<ModifierElement>,
        next: List<ModifierElement>,
    ): Boolean {
        if (previous === next) return true
        var oldIndex = 0
        var newIndex = 0
        while (true) {
            while (oldIndex < previous.size && !previous[oldIndex].affectsLayout()) oldIndex++
            while (newIndex < next.size && !next[newIndex].affectsLayout()) newIndex++
            val oldDone = oldIndex >= previous.size
            val newDone = newIndex >= next.size
            if (oldDone || newDone) return oldDone && newDone
            // Layout layers are cached by modifier index, so inserting or
            // removing an earlier non-layout modifier shifts those indexes and
            // requires a fresh measure/place pass even when the layout
            // modifier sequence itself is unchanged.
            if (oldIndex != newIndex) return false
            val oldElement = previous[oldIndex]
            val newElement = next[newIndex]
            if (oldElement !== newElement && oldElement != newElement) return false
            oldIndex++
            newIndex++
        }
    }

    private fun ModifierElement.affectsLayout(): Boolean =
        this is LayoutModifier || this is WeightElement || this is AlignElement ||
            this is MatchParentSizeElement || this is AlignByElement ||
            this is FlexElement || this is GridElement || this is ClipElement || this is ClipToBoundsElement

    internal fun recordLayoutDependency(state: Any) {
        val deps = layoutDependencies ?: ArrayList<Any>(2).also { layoutDependencies = it }
        if (state in deps) return
        deps.add(state)
        composition.registerLayoutDependency(state, this)
    }

    internal fun clearLayoutDependencies() {
        val deps = layoutDependencies ?: return
        for (index in deps.indices) composition.unregisterLayoutDependency(deps[index], this)
        deps.clear()
    }

    private var attachedFocusRequester: FocusRequester? = null
    private var attachedBringIntoViewRequesters: List<BringIntoViewRequester> = emptyList()

    internal var modifierElements: List<ModifierElement> = emptyList()
        private set
    internal var clipsContent = false
        private set
    internal var zIndex: Float = 0f
        private set

    // The inner rectangle of a layout modifier can move or resize independently of its node.
    private class LayerBounds(var frame: Long, var rect: Rect) {
        var shiftX: Int = 0
        var shiftY: Int = 0
    }
    private var layers: Array<LayerBounds?> = emptyArray()

    internal fun innerBounds(index: Int): Rect? {
        val layer = layers.getOrNull(index) ?: return null
        if (layer.frame != composition.layoutFrame) return null
        val shiftX = layer.shiftX
        val shiftY = layer.shiftY
        if (shiftX != 0 || shiftY != 0) {
            val rect = layer.rect
            layer.rect = Rect(
                rect.left + shiftX,
                rect.top + shiftY,
                rect.right + shiftX,
                rect.bottom + shiftY,
            )
            layer.shiftX = 0
            layer.shiftY = 0
        }
        return layer.rect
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
            layer.shiftX = 0
            layer.shiftY = 0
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

    /** Whether this node bounded inside its parent's current clip and was drawn. */
        internal var drawVisible: Boolean = true

    internal fun recomposeVisible(): Boolean {
        var node: UiNode? = this
        while (node != null) {
            if (!node.drawVisible) return false
            node = node.parent
        }
        return true
    }

    internal var measurePolicy: MeasurePolicy? = null
        set(value) {
            if (field === value) return
            field = value
            invalidateMeasure()
        }

    open val density: Density get() = composition.displayDensity

    open val layoutDirection: LayoutDirection get() = composition.displayLayoutDirection

    internal var outlineCache: Array<CachedOutline?>? = null
    internal var weightElement: WeightElement? = null
        private set
    internal var alignmentValue: Alignment? = null
        private set
    internal var alignByElement: AlignByElement? = null
        private set
    internal var matchParentSize: Boolean = false
        private set

    val bounds: Rect
        get() = Rect(absoluteX.toFloat(), absoluteY.toFloat(), (absoluteX + width).toFloat(), (absoluteY + height).toFloat())

    val size: IntSize get() = IntSize(width, height)

    internal val childMeasurable = ChildMeasurable(this)

    private var innerMeasurables: Array<Measurable?> = emptyArray()

    private fun chainMeasurable(start: Int): Measurable {
        if (start >= innerMeasurables.size) {
            innerMeasurables = innerMeasurables.copyOf(maxOf(start + 1, innerMeasurables.size * 2))
        }
        innerMeasurables[start]?.let { return it }
        val created = object : Measurable {
            override fun measure(constraints: Constraints): Placeable =
                measureChain(start, composition.measureScope, constraints)

            override fun minIntrinsicWidth(height: Int): Int =
                intrinsicWidth(start, composition.measureScope, min = true, height = height)

            override fun maxIntrinsicWidth(height: Int): Int =
                intrinsicWidth(start, composition.measureScope, min = false, height = height)

            override fun minIntrinsicHeight(width: Int): Int =
                intrinsicHeight(start, composition.measureScope, min = true, width = width)

            override fun maxIntrinsicHeight(width: Int): Int =
                intrinsicHeight(start, composition.measureScope, min = false, width = width)
        }
        innerMeasurables[start] = created
        return created
    }

    private var childMeasurablesView: List<Measurable>? = null

    internal fun childMeasurables(): List<Measurable> {
        childMeasurablesView?.let { return it }
        val view = object : AbstractList<Measurable>() {
            override val size: Int get() = children.size
            override fun get(index: Int): Measurable = children[index].childMeasurable
        }
        childMeasurablesView = view
        return view
    }

    /** Measures this node and all its descendants. Framework API. */
    fun measureNode(constraints: Constraints): Placeable {
        if (measureValid && measuredEpoch == composition.measureEpoch && measuredConstraints == constraints) {
            val cached = measuredPlaceable
            if (cached != null) {
                width = cached.width
                height = cached.height
                return cached
            }
            measureValid = false
        }
        measureValid = false
        measuredPlaceable = null
        placementInvalidated = false
        placementSubtreeInvalidated = false
        composition.clearPlacementDependencies(this)
        clearLayoutDependencies()
        val serial = measureInvalidationSerial
        val epoch = composition.measureEpoch
        val previousNode = composition.activeMeasuringNode
        composition.activeMeasuringNode = this
        try {
            val placeable = measureChain(0, composition.measureScope, constraints)
            width = placeable.width
            height = placeable.height
            if (measureInvalidationSerial == serial && composition.measureEpoch == epoch) {
                measuredConstraints = constraints
                measuredPlaceable = placeable
                measuredEpoch = epoch
                measureValid = true
            } else {
                measuredConstraints = null
            }
            return placeable
        } finally {
            composition.activeMeasuringNode = previousNode
        }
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
        return LayerPlaceable(
            this,
            start - 1,
            modifier.measure(scope, chainMeasurable(layoutIndex + 1), constraints),
            content = false,
        )
    }

    /** Minimum intrinsic width of the whole node including its modifier chain. */
    fun minIntrinsicWidth(height: Int): Int =
        intrinsicWidth(0, composition.measureScope, min = true, height = height)

    /** Maximum intrinsic width of the whole node including its modifier chain. */
    fun maxIntrinsicWidth(height: Int): Int =
        intrinsicWidth(0, composition.measureScope, min = false, height = height)

    /** Minimum intrinsic height of the whole node including its modifier chain. */
    fun minIntrinsicHeight(width: Int): Int =
        intrinsicHeight(0, composition.measureScope, min = true, width = width)

    /** Maximum intrinsic height of the whole node including its modifier chain. */
    fun maxIntrinsicHeight(width: Int): Int =
        intrinsicHeight(0, composition.measureScope, min = false, width = width)

    private fun intrinsicWidth(start: Int, scope: MeasureScope, min: Boolean, height: Int): Int {
        var index = start
        while (index < modifierElements.size && modifierElements[index] !is LayoutModifier) index++
        if (index == modifierElements.size) {
            return intrinsicContentWidth(scope, min, height)
        }
        val layoutIndex = index
        val modifier = modifierElements[layoutIndex] as LayoutModifier
        val inner = chainMeasurable(layoutIndex + 1)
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
        val inner = chainMeasurable(layoutIndex + 1)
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
        val measurables = childMeasurables()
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
        val measurables = childMeasurables()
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
            val weight = children.getOrNull(index)?.weightElement?.weight ?: 0f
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
            val weight = children.getOrNull(index)?.weightElement?.weight ?: 0f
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
        val unboundedSingleLine = maxHeight == Int.MAX_VALUE && node.style.maxLines >= node.text.count { it == '\n' } + 1
        if (!min) {
            if (unboundedSingleLine) {
                var widest = 0f
                var start = 0
                while (start <= node.text.length) {
                    var end = start
                    while (end < node.text.length && node.text[end] != '\n' && node.text[end] != '\r') end++
                    widest = maxOf(widest, measurer.measureAdvance(node.text.substring(start, end), node.style))
                    start = end + 1
                }
                return widest.roundToIntCompat().coerceAtLeast(0)
            }
            return measurer.measure(node.text, node.style, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(0)
        }
        var widest = 0
        for (word in node.text.split(' ', '\n', '\r', '\t')) {
            if (word.isEmpty()) continue
            widest = maxOf(widest, measurer.measureAdvance(word, node.style).roundToIntCompat())
        }
        return if (widest > 0) widest else measurer.measureAdvance(node.text, node.style).roundToIntCompat().coerceAtLeast(0)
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
        if (!min) {
            if (maxHeight == Int.MAX_VALUE) {
                var widest = 0f
                var start = 0
                while (start <= source.length) {
                    var end = start
                    while (end < source.length && source[end] != '\n' && source[end] != '\r') end++
                    widest = maxOf(widest, measurer.measureAdvance(source.substring(start, end), node.textStyle))
                    start = end + 1
                }
                return widest.roundToIntCompat().coerceAtLeast(1)
            }
            return measurer.measure(source, node.textStyle, Int.MAX_VALUE, maxHeight).width.coerceAtLeast(1)
        }
        var widest = 0
        for (word in source.split(' ', '\n', '\r', '\t')) {
            if (word.isEmpty()) continue
            widest = maxOf(widest, measurer.measureAdvance(word, node.textStyle).roundToIntCompat())
        }
        return if (widest > 0) widest else measurer.measureAdvance(source, node.textStyle).roundToIntCompat().coerceAtLeast(1)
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
        return policy.measure(scope, childMeasurables(), constraints)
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

    internal fun composeInlineChildren(content: @Composable () -> Unit) {
        if (LocalInlineLayoutContent.current) {
            composeChildrenWithLocals(content, currentCompositionLocalContext, inline = true)
        } else {
            composeChildren(content)
        }
    }

    private var scopedReceiver: Any? = null
    private var scopedReceiverContent: Any? = null
    private var scopedReceiverWrapper: (@Composable () -> Unit)? = null

    /**
     * Like [composeInlineChildren], but supplies a receiver to [content]. The
     * wrapper is cached by content and receiver identity so non-inline scopes
     * keep their skip behavior across recompositions.
     */
    internal fun <S> composeInlineChildren(scope: S, content: @Composable S.() -> Unit) {
        val wrapper = if (scopedReceiver === scope && scopedReceiverContent === content &&
            scopedReceiverWrapper != null
        ) {
            scopedReceiverWrapper!!
        } else {
            scopedReceiver = scope
            scopedReceiverContent = content
            val created: @Composable () -> Unit = { content(scope) }
            scopedReceiverWrapper = created
            created
        }
        composeInlineChildren(wrapper)
    }

    private var scopedContent: (@Composable () -> Unit)? = null
    private var scopedLocals: CompositionLocalContext? = null
    private var scopedWrapper: (@Composable () -> Unit)? = null
    private var cachedUiScope: UiScope? = null

    private fun resetUiScope(): UiScope {
        val scope = cachedUiScope ?: UiScope(this).also { cachedUiScope = it }
        scope.reset()
        return scope
    }

    internal fun composeChildrenWithLocals(
        content: @Composable () -> Unit,
        locals: CompositionLocalContext,
        inline: Boolean = false,
    ) {
        if (inline && isComposingInline()) {
            // Compose parity: layout containers are inline primitives whose
            // content runs in the caller's recomposition scope. State reads in
            // the content invalidate that caller, just like Compose's inline
            // Row/Column/Box. This avoids one scope and composer per node.
            val uiScope = resetUiScope()
            val context = uiThreadContext()
            val previous = context.scope
            context.scope = uiScope
            try {
                composeInlineWithLocals(locals, content)
            } finally {
                uiScope.finish()
                uiScope.reset()
                context.scope = previous
            }
            return
        }
        val existing = contentScope
        // Compiler-memoized lambdas keep their identity while their captures
        // are unchanged. Skip re-emitting the same children when neither the
        // content lambda nor the composition locals changed; any state read
        // by the child scope schedules it independently in the recomposer.
        if (existing != null && scopedContent === content && scopedLocals === locals) {
            return
        }
        val scope = existing ?: composition.recomposer.createChildScope().also { scope ->
            scope.emissionTracker = UiScope.Emissions
            scope.recomposeGate = { recomposeVisible() }
            scope.onDisposed = { contentScope = null }
            contentScope = scope
        }
        scopedContent = content
        scopedLocals = locals
        val wrapper: @Composable () -> Unit = scopedWrapper ?: (@Composable {
            val uiScope = resetUiScope()
            val context = uiThreadContext()
            val previous = context.scope
            context.scope = uiScope
            try {
                scopedContent?.invoke()
            } finally {
                uiScope.finish()
                uiScope.reset()
                context.scope = previous
            }
            Unit
        }).also { scopedWrapper = it }
        scope.update(wrapper, locals)
        scope.recomposeNow()
    }

    /** Releases this node, its content scope, and all descendants. */
    fun dispose() {
        if (isRoot) return
        if (this is SelectableTextNode) {
            val registrar = selectionRegistrar
            selectionRegistrar = null
            (registrar as? SelectionRegistry)?.unregister(this)
        }
        composition.clearPlacementDependencies(this)
        attachedFocusRequester?.let { requester -> if (requester.node === this) requester.node = null }
        attachedFocusRequester = null
        for (requester in attachedBringIntoViewRequesters) {
            if (requester.node === this) requester.node = null
        }
        attachedBringIntoViewRequesters = emptyList()
        if (hasOnPlaced) {
            hasOnPlaced = false
            composition.onPlacedPresenceChanged(false)
            updateOnPlacedSubtreeCount(-1)
        }
        hasOnSizeChanged = false
        reportedSize = null
        composition.inputDispatcher.invalidateFocus(this)
        composition.inputDispatcher.forgetNode(this)
        clearLayoutDependencies()
        contentScope?.dispose()
        contentScope = null
        scopedReceiver = null
        scopedReceiverContent = null
        scopedReceiverWrapper = null
        composition.releaseRecycledNodes(this)
        while (children.isNotEmpty()) {
            children.removeAt(children.lastIndex).dispose()
        }
        parent = null
    }

    private fun updateOnPlacedSubtreeCount(delta: Int) {
        var current: UiNode? = this
        while (current != null) {
            current.onPlacedSubtreeCount += delta
            if (current.isRoot) break
            current = current.parent
        }
    }

    internal fun layoutCoordinates(): LayoutCoordinates =
        cachedLayoutCoordinates ?: NodeLayoutCoordinates(this).also { cachedLayoutCoordinates = it }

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

    private var placed = false

    override val width: Int get() = result.width

    override val height: Int get() = result.height

    override fun place(x: Int, y: Int) {
        val frame = node.composition.layoutFrame
        if (afterModifier < 0 && placed && !node.placementInvalidated && !node.placementSubtreeInvalidated) {
            val previousFrame = frame - 1
            // Ancestor shifts update node.absoluteX/Y in place, so stale
            // placeable-local coordinates must never drive the delta: doing
            // so double-shifts subtrees when a cached child placeable is
            // reused after a fast scroll.
            val dx = x - node.absoluteX
            val dy = y - node.absoluteY
            if (dx == 0 && dy == 0) {
                node.markSubtreePlaced(frame, previousFrame)
            } else {
                node.shiftSubtree(dx, dy, frame, previousFrame)
            }
            return
        }
        node.placementInvalidated = false
        node.placementSubtreeInvalidated = false
        if (afterModifier < 0) {
            node.placedFrame = frame
            node.absoluteX = x
            node.absoluteY = y
            node.width = width
            node.height = height
            if (node.isModal) node.composition.inputDispatcher.placeModal(node)
        } else {
            node.placeInner(afterModifier, x, y, width, height)
        }
        if (content) {
            node.contentX = x
            node.contentY = y
        }
        val composition = node.composition
        val previousPlacing = composition.activePlacingNode
        composition.activePlacingNode = node
        try {
            result.placement.place(x, y)
        } finally {
            node.placementSubtreeInvalidated = false
            composition.activePlacingNode = previousPlacing
        }
        if (afterModifier < 0) placed = true
    }
}

internal object ActiveUiScope {

    var current: UiScope?
        inline get() = uiThreadContext().scope
        set(value) {
            uiThreadContext().scope = value
        }
}

/** The composition scope currently emitting nodes. */
val currentUiScope: UiScope
    inline get() = uiThreadContext().scope ?: error("UI components can only be called while composing")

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

    private class Span(
        val parent: UiNode,
        var count: Int,
        var versions: LongArray,
    )

    internal companion object Emissions : CompositionEmissionTracker {
        override fun begin(): Int {
            val scope = uiThreadContext().scope ?: return -1
            return if (scope.hasNextKey) -1 else scope.index
        }

        override fun finish(start: Int): Any = finish(start, null)

        override fun finish(start: Int, previous: Any?): Any {
            val scope = uiThreadContext().scope ?: return Unit
            if (start < 0 || scope.hasNextKey) return Unit
            val count = scope.index - start
            if (count == 0) return scope.node
            val parent = scope.node
            val children = parent.children
            val reusable = previous as? Span
            val span = if (reusable != null && reusable.parent === parent && reusable.versions.size >= count) {
                reusable.also { it.count = count }
            } else {
                Span(parent, count, LongArray(count))
            }
            for (offset in 0 until count) {
                span.versions[offset] = children[start + offset].emissionVersion
            }
            return span
        }

        override fun replay(token: Any): Boolean {
            val scope = uiThreadContext().scope ?: return false
            if (scope.hasNextKey) return false
            val parent = scope.node
            if (token === parent) return true
            val span = token as? Span ?: return false
            if (span.parent !== parent) return false
            val children = parent.children
            if (span.count > children.size - scope.index) return false
            // A preceding conditional may have reused a same-tag node for different content.
            for (offset in 0 until span.count) {
                if (children[scope.index + offset].emissionVersion != span.versions[offset]) return false
            }
            scope.index += span.count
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

    private inline fun <reified T : UiNode> existingUnkeyed(tag: String): T? {
        if (hasNextKey || index >= node.children.size) return null
        val existing = node.children[index]
        if (existing.tag != tag || existing.key != null || existing !is T) return null
        index++
        existing.emissionVersion = ++composition.emissionCounter
        return existing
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
                val moved = node.children.indexOf(found) != index
                node.children.remove(found)
                node.children.add(index, found)
                if (moved) {
                    node.childVersion++
                    node.invalidateMeasure()
                }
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
                    node.childVersion++
                    node.invalidateMeasure()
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
            } else {
                result.key = requestedKey
            }
            result.parent = node
            composition.inputDispatcher.syncNodeFeatures(result)
            node.children.add(index, result)
            node.childVersion++
            node.invalidateMeasure()
        } else {
            result.key = requestedKey
        }
        result.emissionVersion = ++composition.emissionCounter
        index++
        return result
    }

    fun obtainLayout(tag: String, policy: MeasurePolicy?): LayoutNode {
        val existing = existingUnkeyed<LayoutNode>(tag)
        if (existing != null) {
            existing.measurePolicy = policy
            return existing
        }
        val node = obtain(tag) { LayoutNode(tag, composition, policy) }
        node.measurePolicy = policy
        return node
    }

    fun obtainText(): TextNode =
        existingUnkeyed<TextNode>("Text") ?: obtain("Text") { TextNode(composition) }

    fun obtainCanvas(): CanvasNode =
        existingUnkeyed<CanvasNode>("Canvas") ?: obtain("Canvas") { CanvasNode(composition) }

    fun obtainImage(): ImageNode =
        existingUnkeyed<ImageNode>("Image") ?: obtain("Image") { ImageNode(composition) }

    fun obtainBasicTextField(): BasicTextFieldNode =
        existingUnkeyed<BasicTextFieldNode>("BasicTextField")
            ?: obtain("BasicTextField") { BasicTextFieldNode(composition) }

    internal fun reset() {
        index = 0
        nextKey = null
        hasNextKey = false
    }

    internal fun finish() {
        var removedAny = false
        while (node.children.size > index) {
            val removed = node.children.removeAt(index)
            if (!composition.recycleNode(removed)) removed.dispose()
            removedAny = true
        }
        if (removedAny) {
            node.childVersion++
            node.invalidateMeasure()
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
        node.clearLayoutDependencies()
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
@NonRestartableComposable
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

internal class CachedOutline(
    val shape: Shape,
    val width: Float,
    val height: Float,
    val density: Density,
    val direction: LayoutDirection,
    val outline: Outline,
)
