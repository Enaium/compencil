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


import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.LocalSavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.LocalViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistry
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwnerHostDefaultKey
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwnerImpl
import cn.enaium.compencil.lifecycle.viewmodel.defaultViewModelCreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.defaultViewModelProviderFactory
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.CompositionLocalContext
import cn.enaium.compencil.runtime.HostDefaultKey
import cn.enaium.compencil.runtime.HostDefaultProvider
import cn.enaium.compencil.runtime.LocalHostDefaultProvider
import cn.enaium.compencil.runtime.LocalSaveableStatePath
import cn.enaium.compencil.runtime.LocalSaveableStateRegistry
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.SaveableStateRegistry
import cn.enaium.compencil.runtime.Snapshot
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.theme.LocalSystemAppearance
import cn.enaium.compencil.theme.SystemAppearance
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

private const val COMPOSITION_HOST_STATE_KEY = "cn.enaium.compencil.ui.hostState"
private const val COMPOSITION_SAVEABLE_STATE_KEY = "cn.enaium.compencil.ui.saveableState"

/**
 * Owns a retained UI tree, its composition, and the display-list generation.
 *
 * Platform hosts drive the composition by calling [sendFrame] once per frame
 * and [render] with the surface size. All methods must be called from the UI
 * thread.
 */
class UiComposition(
    val recomposer: Recomposer = Recomposer(),
    val saveableStateRegistry: SaveableStateRegistry = SaveableStateRegistry(),
    externalViewModelStoreOwner: ViewModelStoreOwner? = null,
    externalLifecycleOwner: LifecycleOwner? = null,
    externalSavedStateRegistryOwner: SavedStateRegistryOwner? = null,
    initialSavedState: SavedState? = null,
    private val clipboardManager: ClipboardManager = MemoryClipboardManager,
    val uriHandler: UriHandler = NoOpUriHandler,
    val hapticFeedback: HapticFeedback = NoOpHapticFeedback,
    val viewConfiguration: ViewConfiguration = ViewConfiguration.Default,
) : AutoCloseable, BackDispatcherOwner {

    private val ownedViewModelStoreOwner: ViewModelStoreOwnerImpl? =
        if (externalViewModelStoreOwner == null) ViewModelStoreOwnerImpl() else null

    /** ViewModel owner supplied by the window host, or this composition's own store. */
    val viewModelStoreOwner: ViewModelStoreOwner =
        externalViewModelStoreOwner ?: checkNotNull(ownedViewModelStoreOwner)

    private val ownedLifecycleOwner: MutableLifecycleOwner? =
        if (externalLifecycleOwner == null) MutableLifecycleOwner(LifecycleState.CREATED) else null

    /** Lifecycle supplied by the window host, or a composition-scoped lifecycle. */
    val lifecycleOwner: LifecycleOwner =
        externalLifecycleOwner ?: checkNotNull(ownedLifecycleOwner)

    private val ownedSavedStateRegistryOwner: SavedStateRegistryOwner? =
        if (externalSavedStateRegistryOwner == null) {
            CompositionSavedStateRegistryOwner(lifecycleOwner)
        } else {
            null
        }

    /** Saved-state owner supplied by the window host, or this composition's own registry. */
    val savedStateRegistryOwner: SavedStateRegistryOwner =
        externalSavedStateRegistryOwner ?: checkNotNull(ownedSavedStateRegistryOwner)

    /** Saved state registry exposed for host restore/save integration. */
    val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryOwner.savedStateRegistry

    private val initialHostState: SavedState? = initialSavedState?.let { state ->
        state[COMPOSITION_HOST_STATE_KEY] as? SavedState ?: state
    }

    @Suppress("UNCHECKED_CAST")
    private val initialSaveableState: Map<Any, List<Any?>>? =
        initialSavedState?.get(COMPOSITION_SAVEABLE_STATE_KEY) as? Map<Any, List<Any?>>

    /** Restores host state into the composition's registries. */
    fun restoreSavedState(state: SavedState) {
        val host = state[COMPOSITION_HOST_STATE_KEY] as? SavedState ?: state
        savedStateRegistry.restore(host)
        @Suppress("UNCHECKED_CAST")
        (state[COMPOSITION_SAVEABLE_STATE_KEY] as? Map<Any, List<Any?>>)?.let(saveableStateRegistry::restore)
    }

    /** Saves both host saved-state providers and rememberSaveable fields. */
    fun saveSavedState(): SavedState = linkedMapOf(
        COMPOSITION_HOST_STATE_KEY to savedStateRegistry.performSave(),
        COMPOSITION_SAVEABLE_STATE_KEY to saveableStateRegistry.performSave(),
    )

    init {
        initialHostState?.let(savedStateRegistry::restore)
        initialSaveableState?.let(saveableStateRegistry::restore)
    }

    private val localViewModelStoreOwner: ViewModelStoreOwner = ViewModelStoreOwner(
        viewModelStore = viewModelStoreOwner.viewModelStore,
        savedStateRegistryOwner = savedStateRegistryOwner,
        defaultCreationExtras = viewModelStoreOwner.defaultViewModelCreationExtras,
        defaultFactory = viewModelStoreOwner.defaultViewModelProviderFactory,
    )

    private val hostDefaultProvider: HostDefaultProvider = object : HostDefaultProvider {
        @Suppress("UNCHECKED_CAST")
        override fun <T> getHostDefault(key: HostDefaultKey<T>): T? =
            if (key === ViewModelStoreOwnerHostDefaultKey) {
                localViewModelStoreOwner as T?
            } else {
                null
            }
    }

    override val backDispatcher: BackDispatcher = BackDispatcherImpl()

    /** The focus controller exposed through [LocalFocusManager]. */
    val focusManager: FocusManager = CompositionFocusManager(this)

    private val densityState = mutableStateOf(Density.Default)

    private var currentDensity = Density.Default

    private val directionState = mutableStateOf(LayoutDirection.Ltr)

    private var currentLayoutDirection = LayoutDirection.Ltr

    private val textEngineState = mutableStateOf<TextEngine>(BitmapTextEngine)

    private val windowInsetsState = mutableStateOf(WindowInsets())

    private val windowSizeState = mutableStateOf(IntSize.Zero)

    private val systemAppearanceState = mutableStateOf(SystemAppearance.Light)

    /**
     * System appearance forwarded by the platform host.
     *
     * Hosts update this when the OS light/dark preference changes. Theme
     * providers read it through [LocalSystemAppearance] and never query the OS
     * directly.
     */
    var systemAppearance: SystemAppearance
        get() = systemAppearanceState.value
        set(value) {
            if (systemAppearanceState.value != value) {
                systemAppearanceState.value = value
                invalidateLayout()
            }
        }

    internal val displayDensity: Density get() = currentDensity

    internal val displayLayoutDirection: LayoutDirection get() = currentLayoutDirection

    var density: Density
        get() = densityState.value
        set(value) {
            currentDensity = value
            densityState.value = value
            invalidateLayoutTree()
        }

    var layoutDirection: LayoutDirection
        get() = directionState.value
        set(value) {
            currentLayoutDirection = value
            directionState.value = value
            invalidateLayoutTree()
        }

    var textEngine: TextEngine
        get() = textEngineState.value
        set(value) {
            textEngineState.value = value
            invalidateLayoutTree()
        }

    /** IME and system-bar insets forwarded by the platform host. */
    var windowInsets: WindowInsets
        get() = windowInsetsState.value
        set(value) {
            if (windowInsetsState.value != value) {
                windowInsetsState.value = value
                invalidateLayoutTree()
            }
        }

    private val saveablePath: () -> List<Any?> = ::saveableNodePath

    private var nextNodeId = 1L
    internal fun allocateNodeId() = nextNodeId++
    internal var emissionCounter = 0L
    internal var layoutFrame = 0L
        private set
    internal val pointerScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined + recomposer.frameClock)

    internal val rootNode: LayoutNode = LayoutNode("Root", this, RootMeasurePolicy(), isRoot = true)

    internal val measureScope: MeasureScope = object : MeasureScope {
        override val density: Density get() = currentDensity
        override val layoutDirection: LayoutDirection get() = currentLayoutDirection
        override fun layout(width: Int, height: Int, placement: Placement): MeasureResult =
            MeasureResult(width, height, placement)
    }

    private val rootScope = recomposer.createScope().also { it.emissionTracker = UiScope.Emissions }

    private val displayListBuilder = DisplayListBuilder()
    private var cachedDisplayList: DisplayList? = null

    internal val inputDispatcher = InputDispatcher(this)

    internal val popupPortal = PopupPortal()

    internal val overlayRoot: LayoutNode = LayoutNode("PopupOverlay", this, OverlayRootMeasurePolicy())

    private var content: (@Composable () -> Unit)? = null

    private var frameInvalidated = true

    /** Display refresh interval supplied by the host, used for the first animation step. */
    var frameIntervalNanos: Long = 16_666_667L
    private var layoutDirty = true
    private var layoutInvalidatedAfterFrame = false
    /** Whether the host window currently owns input focus. */
    var windowFocused by mutableStateOf(true)
    private var laidOutWidth = -1
    private var laidOutHeight = -1
    internal var snapshotGeneration = 0L
        private set
    internal var measureEpoch = 0L
        private set
    internal var activeMeasuringNode: UiNode? = null
    private var onPlacedNodeCount = 0
    private val pendingBringIntoViews = ArrayList<UiNode>()
    private val layoutStateOwners = HashMap<Any, ArrayList<UiNode>>()
    internal val boxPolicyCache = HashMap<Pair<Alignment, Boolean>, MeasurePolicy>()
    internal val rowPolicyCache = HashMap<Pair<HorizontalArrangement, Alignment>, MeasurePolicy>()
    internal val columnPolicyCache = HashMap<Pair<VerticalArrangement, Alignment>, MeasurePolicy>()
    internal var lastBoxAlignment: Alignment? = null
    internal var lastBoxPropagate: Boolean = false
    internal var lastBoxPolicy: MeasurePolicy? = null
    internal var lastRowArrangement: HorizontalArrangement? = null
    internal var lastRowAlignment: Alignment? = null
    internal var lastRowPolicy: MeasurePolicy? = null
    internal val recentRowArrangements = arrayOfNulls<HorizontalArrangement>(4)
    internal val recentRowAlignments = arrayOfNulls<Alignment>(4)
    internal val recentRowPolicies = arrayOfNulls<MeasurePolicy>(4)
    internal var recentRowNext = 0
    internal var lastColumnArrangement: VerticalArrangement? = null
    internal var lastColumnAlignment: Alignment? = null
    internal var lastColumnPolicy: MeasurePolicy? = null

    internal fun onPlacedPresenceChanged(present: Boolean) {
        onPlacedNodeCount = (onPlacedNodeCount + if (present) 1 else -1).coerceAtLeast(0)
    }
    private var layoutReadSet: HashSet<Any>? = null
    private var layoutObservedStates: Set<Any> = emptySet()
    private var placementReadSet: HashSet<Any>? = null
    private var placementObservedStates: Set<Any> = emptySet()
    private val placementStateOwners = HashMap<Any, ArrayList<UiNode>>()
    internal var activePlacingNode: UiNode? = null
    internal var layoutReadSuppression: Int = 0
    internal var subcomposeSlotComposing: Int = 0
    private val frameObserver = Snapshot.observe(writeObserver = { state ->
        frameInvalidated = true
        snapshotGeneration++
        val owners = layoutStateOwners[state]
        val owned = owners != null && owners.isNotEmpty()
        if (owned) {
            layoutDirty = true
            val list = owners!!
            for (index in list.indices) list[index].invalidateMeasure()
        }
        val active = layoutReadSet
        if (!owned && ((active != null && state in active) || state in layoutObservedStates)) {
            layoutDirty = true
            rootNode.invalidateMeasure()
            overlayRoot.invalidateMeasure()
        } else if (!owned && state in placementObservedStates) {
            layoutDirty = true
        }
        val placementOwners = placementStateOwners[state]
        if (placementOwners != null && placementOwners.isNotEmpty()) {
            layoutDirty = true
            for (index in placementOwners.indices) {
                val owner = placementOwners[index]
                owner.placementInvalidated = true
                var ancestor: UiNode? = owner
                while (ancestor != null && !ancestor.placementSubtreeInvalidated) {
                    ancestor.placementSubtreeInvalidated = true
                    ancestor = ancestor.parent
                }
            }
        }
    })
    private var closed = false

    internal fun registerLayoutDependency(state: Any, node: UiNode) {
        val owners = layoutStateOwners[state] ?: ArrayList<UiNode>(2).also { layoutStateOwners[state] = it }
        owners.add(node)
    }

    internal fun unregisterLayoutDependency(state: Any, node: UiNode) {
        val owners = layoutStateOwners[state] ?: return
        owners.remove(node)
        if (owners.isEmpty()) layoutStateOwners.remove(state)
    }

    internal fun registerPlacementDependency(state: Any, node: UiNode) {
        val dependencies = node.placementDependencies ?: ArrayList<Any>(2).also { node.placementDependencies = it }
        if (dependencies.contains(state)) return
        dependencies.add(state)
        val owners = placementStateOwners[state] ?: ArrayList<UiNode>(2).also { placementStateOwners[state] = it }
        owners.add(node)
    }

    internal fun clearPlacementDependencies(node: UiNode) {
        val dependencies = node.placementDependencies ?: return
        node.placementDependencies = null
        for (index in dependencies.indices) {
            val state = dependencies[index]
            val owners = placementStateOwners[state] ?: continue
            owners.remove(node)
            if (owners.isEmpty()) placementStateOwners.remove(state)
        }
    }

    init {
        overlayRoot.parent = rootNode
        overlayRoot.composeChildren { PopupOverlayHost(popupPortal) }
    }

    val root: UiNode get() = rootNode

    private val externalFrameTaskLock = reentrantLock()
    private val externalFrameTasks = ArrayDeque<() -> Unit>()

    /**
     * Schedules work that invalidates an [ExternalSurface] from a frame
     * producer thread. The default queues callbacks and drains them at the
     * start of [render] on the UI thread, so producers may publish directly
     * from their own threads. Hosts with a custom render loop may install a
     * dispatcher that runs callbacks on their UI thread and wakes that loop.
     */
    var externalFrameDispatcher: ((() -> Unit) -> Unit) = { task ->
        externalFrameTaskLock.withLock { externalFrameTasks.addLast(task) }
    }

    private fun hasPendingExternalFrameTasks(): Boolean =
        externalFrameTaskLock.withLock { externalFrameTasks.isNotEmpty() }

    private fun drainExternalFrameTasks() {
        val tasks = externalFrameTaskLock.withLock {
            if (externalFrameTasks.isEmpty()) return
            val pending = externalFrameTasks.toList()
            externalFrameTasks.clear()
            pending
        }
        for (task in tasks) task()
    }

    /** True when the host must render another frame. */
    val hasFrameWork: Boolean
        get() = frameInvalidated || recomposer.hasPendingWork || hasPendingExternalFrameTasks()

    /** Requests a frame without changing the composition. */
    fun requestFrame() {
        frameInvalidated = true
    }

    internal fun requestLayoutAfterFrame() {
        layoutInvalidatedAfterFrame = true
    }

    private fun invalidateLayout() {
        frameInvalidated = true
        layoutDirty = true
    }

    /** Called when a node's measure is invalidated, without forcing unrelated siblings to remeasure. */
    internal fun onMeasureInvalidated() {
        frameInvalidated = true
        layoutDirty = true
    }

    private fun invalidateLayoutTree() {
        measureEpoch++
        invalidateLayout()
    }

    /** Sets or replaces the root content. */
    fun setContent(content: @Composable () -> Unit) {
        check(!closed) { "UiComposition is closed" }
        this.content = content
        invalidateLayout()
        rootScope.update(
            {
                CompositionLocalProvider(
                    LocalDensity provides densityState.value,
                    LocalLayoutDirection provides directionState.value,
                    LocalTextEngine provides textEngineState.value,
                    LocalSaveableStateRegistry provides saveableStateRegistry,
                    LocalSaveableStatePath provides saveablePath,
                    LocalWindowInsets provides windowInsetsState.value,
                    LocalWindowSize provides windowSizeState.value,
                    LocalWindowInfo provides WindowInfo(
                        isWindowFocused = windowFocused,
                        containerSize = windowSizeState.value,
                        isImeVisible = windowInsetsState.value.ime.bottom > 0f,
                    ),
                    LocalFocusManager provides focusManager,
                    LocalClipboardManager provides clipboardManager,
                    LocalUriHandler provides uriHandler,
                    LocalHapticFeedback provides hapticFeedback,
                    LocalViewConfiguration provides viewConfiguration,
                    LocalSystemAppearance provides systemAppearanceState.value,
                    LocalBackDispatcher provides backDispatcher,
                    LocalLifecycleOwner provides lifecycleOwner,
                    LocalSavedStateRegistryOwner provides savedStateRegistryOwner,
                    LocalHostDefaultProvider provides hostDefaultProvider,
                ) {
                    val scope = UiScope(rootNode)
                    val previous = ActiveUiScope.current
                    ActiveUiScope.current = scope
                    try {
                        content()
                    } finally {
                        scope.finish()
                        ActiveUiScope.current = previous
                    }
                }
            },
            CompositionLocalContext.Empty,
        )
        rootScope.recomposeNow()
        recomposer.performRecompose()
        ownedLifecycleOwner?.setCurrentState(LifecycleState.RESUMED)
    }

    /** Delivers a frame time to waiting coroutines and recomposes dirty scopes. */
    fun sendFrame(frameTimeNanos: Long): Boolean {
        val recomposed = recomposer.sendFrame(frameTimeNanos)
        if (recomposed) frameInvalidated = true
        return recomposed
    }

    /** Measures the tree and builds a display list for the given surface size. */
    fun render(width: Int, height: Int): DisplayList {
        if (closed || width <= 0 || height <= 0) return DisplayList.Empty
        drainExternalFrameTasks()
        val size = IntSize(width, height)
        if (windowSizeState.value != size) {
            windowSizeState.value = size
            invalidateLayout()
        }
        if (recomposer.hasPendingRecomposition() && recomposer.performRecompose()) frameInvalidated = true
        val imeBottom = windowInsets.ime.bottom
        val revealEditor = focusedNode is BasicTextFieldNode &&
            (imeBottom > 0f || height < rootNode.height || width < rootNode.width)
        val constraints = Constraints.fixed(width, height)
        val layoutRan = layoutDirty || laidOutWidth != width || laidOutHeight != height
        if (layoutRan) {
            layoutReadSet = null
            placementReadSet = null
            val layoutReadHandle = Snapshot.observe(readObserver = { state ->
                if (layoutReadSuppression == 0) {
                    val active = activeMeasuringNode
                    if (active != null) {
                        val reads = layoutReadSet ?: HashSet<Any>(8).also { layoutReadSet = it }
                        reads.add(state)
                        active.recordLayoutDependency(state)
                    } else {
                        val reads = placementReadSet ?: HashSet<Any>(4).also { placementReadSet = it }
                        reads.add(state)
                        activePlacingNode?.let { registerPlacementDependency(state, it) }
                    }
                }
            })
            try {
                var layoutPasses = 0
                var more = true
                while (more) {
                    layoutDirty = false
                    placeRoot(constraints)
                    laidOutWidth = width
                    laidOutHeight = height
                    recomposer.flushDeferred()
                    more = layoutDirty ||
                        (revealEditor && inputDispatcher.revealFocusedEditor((height - imeBottom).coerceAtLeast(0f)))
                    if (layoutPasses++ >= 4) break
                    recomposer.performRecompose()
                    if (layoutDirty) more = true
                }
                inputDispatcher.finishLayout()
                if (onPlacedNodeCount > 0) dispatchOnPlaced(rootNode)
            } finally {
                layoutReadHandle.close()
                val measuredReads = layoutReadSet
                layoutObservedStates = measuredReads ?: emptySet()
                val placedReads = placementReadSet
                placementObservedStates = placedReads ?: emptySet()
                layoutReadSet = null
                placementReadSet = null
            }
        } else {
            inputDispatcher.finishLayout()
        }
        if (!layoutRan && !frameInvalidated) {
            cachedDisplayList?.let { return it }
        }
        displayListBuilder.clear()
        val viewport = rootNode.bounds
        val rootChildren = rootNode.children
        for (rootIndex in rootChildren.indices) {
            val child = rootChildren[rootIndex]
            val placed = child.placedFrame == child.composition.layoutFrame
            val visible = !placed || child.width <= 0 || child.height <= 0 ||
                (child.bounds.right > viewport.left && child.bounds.bottom > viewport.top &&
                    child.bounds.left < viewport.right && child.bounds.top < viewport.bottom)
            child.drawVisible = visible
            drawNode(child, displayListBuilder, viewport)
        }
        if (overlayRoot.children.isNotEmpty()) {
            overlayRoot.drawVisible = true
            drawNode(overlayRoot, displayListBuilder, viewport)
        }
        val list = displayListBuilder.build()
        if (recomposer.scheduleGatedScopes()) {
            frameInvalidated = true
            requestFrame()
        }
        cachedDisplayList = list
        frameInvalidated = false
        if (layoutInvalidatedAfterFrame) {
            layoutInvalidatedAfterFrame = false
            invalidateLayout()
        }
        if (pendingBringIntoViews.isNotEmpty()) {
            val pending = pendingBringIntoViews.toList()
            pendingBringIntoViews.clear()
            for (node in pending) {
                node.pendingBringIntoView = false
                if (node.placedFrame == layoutFrame) bringIntoView(node)
            }
        }
        return list
    }

    private fun placeRoot(constraints: Constraints) {
        val placeable = rootNode.measureNode(constraints)
        layoutFrame++
        inputDispatcher.beginLayout()
        placeable.place(0, 0)
        if (overlayRoot.children.isNotEmpty()) {
            val overlay = overlayRoot.measureNode(constraints)
            overlay.place(0, 0)
        }
    }

    private fun dispatchOnPlaced(node: UiNode) {
        if (node.onPlacedSubtreeCount == 0 || node.placedFrame != layoutFrame) return
        if (node.hasOnSizeChanged) {
            val size = node.size
            if (node.reportedSize != size) {
                node.reportedSize = size
                for (element in node.modifierElements) {
                    if (element is OnSizeChangedElement) element.callback(size)
                }
            }
        }
        if (node.hasOnPlaced) {
            for (element in node.modifierElements) {
                if (element is OnPlacedElement) element.callback(node.layoutCoordinates())
            }
        }
        for (child in node.children) {
            if (child.onPlacedSubtreeCount > 0) dispatchOnPlaced(child)
        }
        if (node === rootNode && overlayRoot.onPlacedSubtreeCount > 0) dispatchOnPlaced(overlayRoot)
    }

    /** Returns the root node's semantics tree. */
    fun semanticsTree(): SemanticsNode? = inputDispatcher.inputRoot.let { it.semanticsTree(it.visibleBounds()) }

    /**
     * Scrolls placed ancestor [ScrollElement]s by the minimum amount needed to
     * reveal [node] inside their viewports.
     */
    internal fun bringIntoView(node: UiNode): Boolean {
        if (closed) return false
        var root: UiNode? = node
        while (root?.parent != null) root = root.parent
        if (root !== rootNode && root !== overlayRoot) return false
        if (node.placedFrame != layoutFrame) {
            if (!node.pendingBringIntoView) {
                node.pendingBringIntoView = true
                pendingBringIntoViews.add(node)
            }
            requestFrame()
            return false
        }
        var target = node.bounds
        var scrolled = false
        var ancestor = node.parent
        while (ancestor != null) {
            val elements = ancestor.modifierElements
            for (index in elements.indices.reversed()) {
                val scroll = elements[index] as? ScrollElement ?: continue
                val viewport = ancestor.boundsAt(scroll)
                if (viewport.isEmpty) continue
                val delta = if (scroll.isHorizontal) {
                    revealDelta(target.left, target.right, viewport.left, viewport.right)
                } else {
                    revealDelta(target.top, target.bottom, viewport.top, viewport.bottom)
                }
                if (delta == 0f) continue
                val scrollDelta = if (scroll.isHorizontal && scroll.horizontalReverse) -delta else delta
                val consumed = scroll.scrollByConsuming(scrollDelta)
                if (consumed != 0f) {
                    scrolled = true
                    target = when {
                        scroll.isHorizontal && scroll.horizontalReverse -> target.translate(consumed, 0f)
                        scroll.isHorizontal -> target.translate(-consumed, 0f)
                        else -> target.translate(0f, -consumed)
                    }
                }
            }
            ancestor = ancestor.parent
        }
        if (scrolled) invalidateLayout()
        return scrolled
    }

    private fun revealDelta(start: Float, end: Float, viewportStart: Float, viewportEnd: Float): Float = when {
        start < viewportStart && end > viewportEnd -> start - viewportStart
        start < viewportStart -> start - viewportStart
        end > viewportEnd -> end - viewportEnd
        else -> 0f
    }

    /** Dispatches a pointer event in root coordinates. */
    fun pointerEvent(event: PointerEvent) {
        frameInvalidated = true
        inputDispatcher.pointerEvent(event)
    }

    /**
     * Dispatches a platform back intent. Active modals consume the event first,
     * then the window-scoped [BackDispatcher]. Returns false when the platform
     * should apply its default behavior.
     */
    fun dispatchBack(event: BackEvent = BackEvent()): Boolean {
        if (closed) return false
        invalidateLayout()
        if (inputDispatcher.dismissTopModal()) return true
        return dispatchBackHandlers(event)
    }

    internal fun dispatchBackHandlers(event: BackEvent): Boolean {
        return backDispatcher.dispatchBack(event) == BackResult.Consumed
    }

    /** Dispatches a keyboard event to the focused node. */
    fun keyEvent(event: KeyEvent): Boolean {
        invalidateLayout()
        return inputDispatcher.keyEvent(event)
    }

    /** Dispatches committed text input to the focused text field. */
    fun textInput(text: String): Boolean {
        invalidateLayout()
        return inputDispatcher.textInput(text)
    }

    val textInputState: TextInputState? get() = (focusedNode as? BasicTextFieldNode)?.inputState

    /** The visible bounds of the focused input surface, including its decoration, in root pixels. */
    val textInputBounds: Rect? get() = (focusedNode as? BasicTextFieldNode)?.editorBounds(clipped = true)

    /** Bounds of the rendered selection edge in root pixels for platform input methods. */
    val textInputCaretBounds: Rect? get() = (focusedNode as? BasicTextFieldNode)?.caretBoundsInRoot

    fun editText(event: TextEditEvent): Boolean {
        invalidateLayout()
        return (focusedNode as? BasicTextFieldNode)?.edit(event) ?: false
    }

    fun clearFocus() {
        frameInvalidated = true
        inputDispatcher.clearFocus()
    }

    /** Requests focus for a node, typically a text field. */
    fun requestFocus(node: UiNode) {
        if (node is BasicTextFieldNode) invalidateLayout() else frameInvalidated = true
        inputDispatcher.focus(node)
    }

    /** The node currently holding input focus, if any. */
    val focusedNode: UiNode? get() = inputDispatcher.focusedNode
    val focusedSemanticsId: Long? get() = focusedNode?.semanticsId

    /** Cursor requested by the topmost hovered pointer icon modifier, if any. */
    val pointerIcon: PointerIcon? get() = inputDispatcher.hoveredPointerIcon

    internal var nodePool: UiNodePool? = null

    /** Enables bounded keyed-node reuse for lazy containers. */
    fun enableNodeRecycling(capacity: Int = 64) {
        if (nodePool == null) nodePool = UiNodePool(capacity.coerceAtLeast(1))
    }

    internal fun recycleNode(node: UiNode): Boolean = nodePool?.recycle(node, this) == true

    internal fun acquireNode(parent: UiNode, tag: String, key: Any?): UiNode? = nodePool?.acquire(parent, tag, key)

    internal fun releaseRecycledNodes(parent: UiNode) {
        nodePool?.release(parent)
    }

    override fun close() {
        if (closed) return
        closed = true
        cachedDisplayList = null
        (backDispatcher as? BackDispatcherImpl)?.clear()
        frameObserver.close()
        clearFocus()
        pointerScope.cancel()
        rootNode.children.toList().forEach { it.dispose() }
        rootNode.children.clear()
        overlayRoot.dispose()
        popupPortal.clear()
        nodePool?.close()
        nodePool = null
        rootScope.dispose()
        externalFrameTaskLock.withLock { externalFrameTasks.clear() }
        recomposer.close()
        ownedLifecycleOwner?.setCurrentState(LifecycleState.DESTROYED)
        ownedViewModelStoreOwner?.clear()
        clearDigitCellCache()
    }
}

private class CompositionSavedStateRegistryOwner(
    private val lifecycleOwner: LifecycleOwner,
) : SavedStateRegistryOwner {
    override val lifecycle get() = lifecycleOwner.lifecycle
    override val savedStateRegistry = SavedStateRegistry()
}

private fun saveableNodePath(): List<Any?> {
    var node = currentUiScope.node
    if (node.isRoot) return emptyList()
    return buildList {
        while (!node.isRoot) {
            val parent = node.parent ?: break
            val key = node.key
            add(if (key == null) listOf(node.tag, "index", parent.children.indexOf(node)) else listOf(node.tag, "key", key))
            node = parent
        }
        reverse()
    }
}

private class RootMeasurePolicy : MeasurePolicy {

    override fun measure(
        scope: MeasureScope,
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val childConstraints = Constraints(0, width, 0, height)
        val placeables = measurables.map { it.measure(childConstraints) }
        return scope.layout(width, height) { originX, originY ->
            for (index in placeables.indices) placeables[index].place(originX, originY)
        }
    }
}

private class OverlayRootMeasurePolicy : MeasurePolicy {

    override fun measure(
        scope: MeasureScope,
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val childConstraints = Constraints(0, width, 0, height)
        val placeables = measurables.map { it.measure(childConstraints) }
        return scope.layout(width, height) { originX, originY ->
            for (index in placeables.indices) placeables[index].place(originX, originY)
        }
    }
}

