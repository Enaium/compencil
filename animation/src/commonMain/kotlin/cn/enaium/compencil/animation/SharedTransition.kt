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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LookaheadLayout
import cn.enaium.compencil.ui.LookaheadScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.TransformOrigin
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.key
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size

/**
 * Produces the animation spec used to move shared bounds from [initialBounds]
 * to [targetBounds]. The default is a 300ms linear tween.
 */
fun interface BoundsTransform {

    fun createAnimationSpec(initialBounds: Rect, targetBounds: Rect): AnimationSpec
}

/** Default shared-bounds transform, preserved for deterministic linear motion. */
val DefaultBoundsTransform: BoundsTransform = BoundsTransform { _, _ -> tween(300, LinearEasing) }

/** Defaults shared by shared element and shared bounds APIs. */
object SharedTransitionDefaults {

    val BoundsTransform: BoundsTransform get() = DefaultBoundsTransform
}

/** State shared by the source and destination of one shared element key. */
class SharedContentState(
    val key: Any? = null,
) {

    var isMatchFound: Boolean by mutableStateOf(false)
        internal set

    /** Latest target bounds in root coordinates. */
    var bounds: Rect by mutableStateOf(Rect.Zero)
        internal set

    /** Bounds interpolated during the active shared transition. */
    var currentBounds: Rect by mutableStateOf(Rect.Zero)
        internal set

    /** Progress of the active shared transition in `0..1`. */
    var progress: Float by mutableStateOf(1f)
        internal set
}

@Composable
fun rememberSharedContentState(key: Any?): SharedContentState = remember(key) {
    SharedContentState(key)
}

/** Receiver provided by [SharedTransitionLayout]. */
interface SharedTransitionScope : LookaheadScope {

    /** Whether any shared element or shared bounds transition is active. */
    val isTransitionActive: Boolean

    /** Remember a [SharedContentState] in this scope. */
    @Composable
    fun rememberSharedContentState(key: Any?): SharedContentState =
        cn.enaium.compencil.animation.rememberSharedContentState(key)

    /**
     * Measures the child with lookahead constraints when [enabled] is true so
     * animated bounds do not force the child content to reflow. Defaults to
     * being active only while a shared transition is running.
     */
    fun Modifier.skipToLookaheadSize(enabled: () -> Boolean = { isTransitionActive }): Modifier

    /**
     * Animates the layout bounds of the modified node to follow [state].
     *
     * The node itself remains in the layout at its target position; drawing is
     * offset and scaled to [SharedContentState.currentBounds] while a match is
     * active. No overlay content is created, so this is suitable for wrapping
     * content that should animate its own bounds.
     */
    @Composable
    fun Modifier.animateBounds(
        state: SharedContentState,
        boundsTransform: BoundsTransform = DefaultBoundsTransform,
        clip: Boolean = false,
    ): Modifier

    /**
     * Marks this node as a shared element. When [content] is supplied, it is
     * rendered in an overlay at the interpolated bounds while a matching key is
     * transitioning and the original node is hidden. Without [content], the
     * node itself is translated and scaled to the interpolated bounds.
     */
    @Composable
    fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        boundsTransform: BoundsTransform = DefaultBoundsTransform,
        clip: Boolean = false,
    ): Modifier

    @Composable
    fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        boundsTransform: BoundsTransform = DefaultBoundsTransform,
        clip: Boolean = false,
        content: @Composable () -> Unit,
    ): Modifier

    /** Shared bounds variant with optional clipping and overlay content. */
    @Composable
    fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        boundsTransform: BoundsTransform = DefaultBoundsTransform,
        clip: Boolean = false,
    ): Modifier

    @Composable
    fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        boundsTransform: BoundsTransform = DefaultBoundsTransform,
        clip: Boolean = false,
        content: @Composable () -> Unit,
    ): Modifier
}

/** The active shared transition scope, or null outside [SharedTransitionLayout]. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * Hosts shared element transitions.
 *
 * Matching is based on the key supplied to [SharedTransitionScope.sharedElement],
 * [SharedTransitionScope.sharedBounds] or [SharedTransitionScope.animateBounds].
 * Bounds are measured with `Modifier.onPlaced` in root coordinates and animated
 * with the record's [BoundsTransform].
 *
 * Limitations: content without an explicit overlay lambda is transformed with
 * translation and scale on its own layer; the platform renderer does not expose
 * a snapshot bitmap that could be replayed at a different position, so overlay
 * content must be supplied explicitly when it differs from the destination node.
 * Visual-only offset modifiers are not part of `onPlaced` bounds.
 */
@Composable
fun SharedTransitionLayout(
    modifier: Modifier = Modifier,
    content: @Composable SharedTransitionScope.() -> Unit,
) {
    val scope = remember { SharedTransitionScopeImpl() }
    DisposableEffect(scope) { onDispose { scope.dispose() } }
    val origin = remember { mutableStateOf(Rect.Zero) }
    Box(modifier) {
        LookaheadLayout(
            modifier = Modifier.onPlaced { origin.value = it.boundsInRoot() },
            content = {
                scope.updateLookahead(lookaheadConstraints, lookaheadSize)
                CompositionLocalProvider(LocalSharedTransitionScope provides scope) {
                    scope.content()
                    SharedOverlayHost(scope, origin.value)
                }
            },
        )
    }
}

private class SharedElementRecord(
    val key: Any?,
    val state: SharedContentState,
    val boundsTransform: BoundsTransform,
    val clip: Boolean,
) {
    var bounds: Rect by mutableStateOf(Rect.Zero)
    var placed: Boolean = false
    var inTransition: Boolean = false
    var content: (@Composable () -> Unit)? = null
    var hasContent: Boolean = false
    var animatedVisibilityScope: AnimatedVisibilityScope? = null
}

private class SharedOverlay(
    val id: Long,
    val key: Any?,
    val from: Rect,
    val to: Rect,
    val animationSpec: AnimationSpec,
    val clip: Boolean,
    val states: List<SharedContentState>,
    val records: List<SharedElementRecord>,
    val content: (@Composable () -> Unit)?,
) {
    var currentRect: Rect by mutableStateOf(from)
    var progress: Float by mutableStateOf(0f)
    var done: Boolean = false
}

private class SharedTransitionScopeImpl : SharedTransitionScope {

    override var lookaheadConstraints: Constraints = Constraints.Unbounded
        private set
    override var lookaheadSize: IntSize = IntSize.Zero
        private set

    private val records = LinkedHashMap<Any?, ArrayList<SharedElementRecord>>()
    private val lastBounds = LinkedHashMap<Any?, Rect>()
    private var nextOverlayId = 0L

    private var overlaysState by mutableStateOf(emptyList<SharedOverlay>())
    internal val overlays: List<SharedOverlay> get() = overlaysState

    override val isTransitionActive: Boolean get() = overlays.isNotEmpty()

    internal fun updateLookahead(constraints: Constraints, size: IntSize) {
        lookaheadConstraints = constraints
        lookaheadSize = size
    }

    override fun Modifier.skipToLookaheadSize(enabled: () -> Boolean): Modifier =
        then(SkipToLookaheadSizeElement(this@SharedTransitionScopeImpl, enabled))

    @Composable
    override fun Modifier.animateBounds(
        state: SharedContentState,
        boundsTransform: BoundsTransform,
        clip: Boolean,
    ): Modifier = sharedElementModifier(
        sharedContentState = state,
        key = state.key ?: state,
        animatedVisibilityScope = null,
        boundsTransform = boundsTransform,
        clip = clip,
        content = null,
    )

    @Composable
    override fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        boundsTransform: BoundsTransform,
        clip: Boolean,
    ): Modifier = sharedElementModifier(
        sharedContentState,
        key,
        animatedVisibilityScope,
        boundsTransform,
        clip,
        null,
    )

    @Composable
    override fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        boundsTransform: BoundsTransform,
        clip: Boolean,
        content: @Composable () -> Unit,
    ): Modifier = sharedElementModifier(
        sharedContentState,
        key,
        animatedVisibilityScope,
        boundsTransform,
        clip,
        content,
    )

    @Composable
    override fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        boundsTransform: BoundsTransform,
        clip: Boolean,
    ): Modifier = sharedElementModifier(
        sharedContentState,
        key,
        animatedVisibilityScope,
        boundsTransform,
        clip,
        null,
    )

    @Composable
    override fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        boundsTransform: BoundsTransform,
        clip: Boolean,
        content: @Composable () -> Unit,
    ): Modifier = sharedElementModifier(
        sharedContentState,
        key,
        animatedVisibilityScope,
        boundsTransform,
        clip,
        content,
    )

    @Composable
    private fun Modifier.sharedElementModifier(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        boundsTransform: BoundsTransform,
        clip: Boolean,
        content: (@Composable () -> Unit)?,
    ): Modifier {
        val effectiveKey = key ?: sharedContentState.key ?: sharedContentState
        val record = remember(effectiveKey, sharedContentState, boundsTransform, clip) {
            SharedElementRecord(effectiveKey, sharedContentState, boundsTransform, clip)
        }
        record.content = content
        record.hasContent = content != null
        record.animatedVisibilityScope = animatedVisibilityScope
        DisposableEffect(record) {
            register(record)
            onDispose { unregister(record) }
        }
        val hide = content != null && sharedContentState.isMatchFound
        val visibility = if (hide) Modifier.alpha(0f) else Modifier
        val placed = Modifier.onPlaced { coordinates -> onPlaced(record, coordinates.boundsInRoot()) }
        if (content != null) {
            return visibility.then(placed)
        }
        return placed.then(selfBoundsLayer(record)).then(visibility)
    }

    private fun Modifier.selfBoundsLayer(record: SharedElementRecord): Modifier =
        graphicsLayer {
            val target = record.bounds
            val current = record.state.currentBounds
            if (record.state.isMatchFound &&
                target.width > 0f && target.height > 0f &&
                current.width >= 0f && current.height >= 0f
            ) {
                translationX = current.left - target.left
                translationY = current.top - target.top
                scaleX = current.width / target.width
                scaleY = current.height / target.height
                transformOrigin = TransformOrigin(0f, 0f)
            }
            clip = record.clip && record.state.isMatchFound
        }

    private fun register(record: SharedElementRecord) {
        val list = records.getOrPut(record.key) { ArrayList() }
        if (list.none { it === record }) list.add(record)
    }

    private fun unregister(record: SharedElementRecord) {
        val list = records[record.key]
        if (list != null) {
            list.remove(record)
            if (list.isEmpty()) records.remove(record.key)
        }
        record.inTransition = false
    }

    private fun onPlaced(record: SharedElementRecord, rect: Rect) {
        if (!record.placed) {
            record.placed = true
            record.bounds = rect
            val live = records[record.key].orEmpty()
            val other = live.firstOrNull { it !== record && it.placed }
            val from = other?.bounds ?: lastBounds[record.key]
            record.state.bounds = rect
            if (from != null && from != rect) {
                startOverlay(record, from, rect)
            } else {
                record.state.currentBounds = rect
                record.state.progress = 1f
                record.state.isMatchFound = false
                lastBounds[record.key] = rect
            }
        } else if (record.bounds != rect) {
            val old = record.bounds
            record.bounds = rect
            if (!record.inTransition) {
                record.state.bounds = rect
                if (old != Rect.Zero && old != rect) {
                    startOverlay(record, old, rect)
                } else {
                    record.state.currentBounds = rect
                    lastBounds[record.key] = rect
                }
            }
        }
    }

    private fun startOverlay(target: SharedElementRecord, from: Rect, to: Rect) {
        cancelOverlaysForKey(target.key)
        val live = records[target.key].orEmpty().toList()
        val overlayRecords = if (live.any { it === target }) live else live + target
        val states = LinkedHashSet<SharedContentState>()
        for (record in overlayRecords) {
            record.inTransition = true
            record.state.isMatchFound = true
            record.state.progress = 0f
            record.state.currentBounds = from
            if (record === target) record.state.bounds = to
            states.add(record.state)
        }
        lastBounds[target.key] = to
        val content = overlayRecords.firstOrNull { it === target && it.hasContent }?.content
            ?: overlayRecords.firstOrNull { it.hasContent }?.content
        val animationSpec = target.boundsTransform.createAnimationSpec(from, to)
        val overlay = SharedOverlay(
            id = nextOverlayId++,
            key = target.key,
            from = from,
            to = to,
            animationSpec = animationSpec,
            clip = target.clip,
            states = states.toList(),
            records = overlayRecords,
            content = content,
        )
        overlaysState = overlaysState + overlay
    }

    private fun resetState(state: SharedContentState, bounds: Rect) {
        state.isMatchFound = false
        state.progress = 1f
        state.bounds = bounds
        state.currentBounds = bounds
    }

    private fun finishOverlay(overlay: SharedOverlay) {
        if (overlay.done) return
        overlay.done = true
        overlay.progress = 1f
        overlay.currentRect = overlay.to
        overlaysState = overlaysState.filter { it !== overlay }
        val handled = HashSet<SharedContentState>()
        for (record in overlay.records) {
            record.inTransition = false
            val live = records[overlay.key]?.any { it === record } == true
            val finalRect = if (live) record.bounds else overlay.to
            resetState(record.state, finalRect)
            handled.add(record.state)
        }
        for (state in overlay.states) {
            if (state in handled) continue
            resetState(state, overlay.to)
        }
    }

    private fun cancelOverlaysForKey(key: Any?) {
        val stale = overlaysState.filter { it.key == key }
        for (overlay in stale) finishOverlay(overlay)
    }

    internal fun updateOverlay(overlay: SharedOverlay, progress: Float, rect: Rect) {
        if (overlay.done) return
        val clamped = progress.coerceIn(0f, 1f)
        overlay.progress = clamped
        overlay.currentRect = rect
        for (state in overlay.states) {
            state.currentBounds = rect
            state.progress = clamped
        }
    }

    internal fun completeOverlay(overlay: SharedOverlay) = finishOverlay(overlay)

    internal fun dispose() {
        val pendingOverlays = overlaysState
        overlaysState = emptyList()
        val states = LinkedHashMap<SharedContentState, Rect>()
        for (overlay in pendingOverlays) {
            overlay.done = true
            overlay.progress = 1f
            overlay.currentRect = overlay.to
            for (record in overlay.records) {
                record.inTransition = false
                val live = records[overlay.key]?.any { it === record } == true
                val finalRect = if (live) record.bounds else overlay.to
                if (record.state !in states) states[record.state] = finalRect
            }
            for (state in overlay.states) {
                if (state !in states) states[state] = overlay.to
            }
        }
        for (list in records.values) {
            for (record in list) {
                record.inTransition = false
                if (record.state !in states) states[record.state] = record.bounds
            }
        }
        for ((state, rect) in states) resetState(state, rect)
        records.clear()
        lastBounds.clear()
    }
}

private class SkipToLookaheadSizeElement(
    private val scope: SharedTransitionScopeImpl,
    private val enabled: () -> Boolean,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val measureConstraints = if (enabled()) {
            this.scope.lookaheadConstraints
        } else {
            constraints
        }
        val placeable = measurable.measure(measureConstraints)
        return scope.layout(placeable.width, placeable.height) { x, y ->
            placeable.place(x, y)
        }
    }
}

@Composable
private fun SharedOverlayHost(scope: SharedTransitionScopeImpl, origin: Rect) {
    val overlays = scope.overlays
    for (overlay in overlays) {
        key(overlay.id) {
            SharedOverlayItem(scope, overlay, origin)
        }
    }
}

@Composable
private fun SharedOverlayItem(scope: SharedTransitionScopeImpl, overlay: SharedOverlay, origin: Rect) {
    val density = LocalDensity.current
    LaunchedEffect(overlay.id) {
        val animation = TargetBasedAnimation(
            overlay.animationSpec,
            Rect.VectorConverter,
            overlay.from,
            overlay.to,
        )
        if (animation.durationNanos <= 0L) {
            scope.updateOverlay(overlay, 1f, overlay.to)
            scope.completeOverlay(overlay)
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            val elapsed = (withFrameNanos { it } - start).coerceAtLeast(0L)
            val finished = elapsed >= animation.durationNanos
            val progress = if (finished) {
                1f
            } else {
                (elapsed / animation.durationNanos.toFloat()).coerceIn(0f, 1f)
            }
            val rect = if (finished) overlay.to else animation.getValueFromNanos(elapsed)
            scope.updateOverlay(overlay, progress, rect)
            if (finished) break
        }
        scope.completeOverlay(overlay)
    }
    val content: @Composable () -> Unit = overlay.content ?: return
    val rect = overlay.currentRect
    val target = overlay.to
    val dx = with(density) { (rect.left - origin.left).toDp() }
    val dy = with(density) { (rect.top - origin.top).toDp() }
    val targetWidth = with(density) { target.width.coerceAtLeast(1f).toDp() }
    val targetHeight = with(density) { target.height.coerceAtLeast(1f).toDp() }
    val scaleX = if (target.width > 0f) rect.width / target.width else 1f
    val scaleY = if (target.height > 0f) rect.height / target.height else 1f
    Box(
        Modifier
            .offset(x = dx, y = dy)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
                transformOrigin = TransformOrigin(0f, 0f)
                clip = overlay.clip
            }
            .size(targetWidth, targetHeight),
    ) {
        content()
    }
}
