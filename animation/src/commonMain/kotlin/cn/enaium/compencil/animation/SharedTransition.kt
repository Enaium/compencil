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

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.key
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size

/**
 * Minimal visibility-scope marker accepted by shared element modifiers.
 *
 * Navigation hosts can pass an instance to identify the visibility owner. The
 * current shared transition implementation only requires a match by key; it
 * keeps this parameter so call sites stay source-compatible with scopes that
 * expose their own visibility lifetime.
 */
class AnimatedVisibilityScope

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
interface SharedTransitionScope {

    /**
     * Marks this node as a shared element. When [content] is supplied, it is
     * rendered in an overlay at the interpolated bounds while a matching key is
     * transitioning and the original node is hidden.
     */
    @Composable
    fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
    ): Modifier

    @Composable
    fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        content: @Composable () -> Unit,
    ): Modifier

    /** Shared bounds variant; currently shares the same tracking and overlay path. */
    @Composable
    fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
    ): Modifier

    @Composable
    fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any? = null,
        animatedVisibilityScope: AnimatedVisibilityScope? = null,
        content: @Composable () -> Unit,
    ): Modifier
}

/** The active shared transition scope, or null outside [SharedTransitionLayout]. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * Hosts shared element transitions.
 *
 * Matching is based on the key supplied to [SharedTransitionScope.sharedElement]
 * or [SharedTransitionScope.sharedBounds]. Bounds are measured with
 * `Modifier.onPlaced` in root coordinates and interpolated for 300ms in a
 * [Box] overlay when a key reappears at different bounds or two live nodes use
 * the same key. Full navigation integration is intentionally minimal: the
 * animated visibility scope is treated as an identity marker and only node
 * layout bounds (as reported by `onPlaced`; visual-only offset modifiers are
 * not included) are interpolated, without a captured snapshot layer.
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
        Box(Modifier.onPlaced { origin.value = it.boundsInRoot() }) {
            CompositionLocalProvider(LocalSharedTransitionScope provides scope) {
                scope.content()
                SharedOverlayHost(scope, origin.value)
            }
        }
    }
}

private class SharedElementRecord(
    val key: Any?,
    val state: SharedContentState,
) {
    var bounds: Rect = Rect.Zero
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
    val states: List<SharedContentState>,
    val records: List<SharedElementRecord>,
    val content: (@Composable () -> Unit)?,
) {
    var currentRect: Rect by mutableStateOf(from)
    var progress: Float by mutableStateOf(0f)
    var done: Boolean = false
}

private class SharedTransitionScopeImpl : SharedTransitionScope {

    private val records = LinkedHashMap<Any?, ArrayList<SharedElementRecord>>()
    private val lastBounds = LinkedHashMap<Any?, Rect>()
    private var nextOverlayId = 0L

    private var overlaysState by mutableStateOf(emptyList<SharedOverlay>())
    internal val overlays: List<SharedOverlay> get() = overlaysState

    @Composable
    override fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
    ): Modifier = sharedElementModifier(sharedContentState, key, animatedVisibilityScope, null)

    @Composable
    override fun Modifier.sharedElement(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        content: @Composable () -> Unit,
    ): Modifier = sharedElementModifier(sharedContentState, key, animatedVisibilityScope, content)

    @Composable
    override fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
    ): Modifier = sharedElementModifier(sharedContentState, key, animatedVisibilityScope, null)

    @Composable
    override fun Modifier.sharedBounds(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        content: @Composable () -> Unit,
    ): Modifier = sharedElementModifier(sharedContentState, key, animatedVisibilityScope, content)

    @Composable
    private fun Modifier.sharedElementModifier(
        sharedContentState: SharedContentState,
        key: Any?,
        animatedVisibilityScope: AnimatedVisibilityScope?,
        content: (@Composable () -> Unit)?,
    ): Modifier {
        val effectiveKey = key ?: sharedContentState.key ?: sharedContentState
        val record = remember(effectiveKey, sharedContentState) {
            SharedElementRecord(effectiveKey, sharedContentState)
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
        return visibility.then(Modifier.onPlaced { coordinates -> onPlaced(record, coordinates.boundsInRoot()) })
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
            record.bounds = rect
            if (!record.inTransition) {
                record.state.bounds = rect
                record.state.currentBounds = rect
                lastBounds[record.key] = rect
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
        val overlay = SharedOverlay(
            id = nextOverlayId++,
            key = target.key,
            from = from,
            to = to,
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

    internal fun updateOverlay(overlay: SharedOverlay, progress: Float) {
        if (overlay.done) return
        val clamped = progress.coerceIn(0f, 1f)
        overlay.progress = clamped
        val rect = lerp(overlay.from, overlay.to, clamped)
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
        val animation = createVectorAnimation(
            tween(300, LinearEasing),
            AnimationVector1D(0f),
            AnimationVector1D(1f),
            null,
            DefaultVisibilityThreshold,
        )
        val start = withFrameNanos { it }
        val out = AnimationVector1D()
        while (true) {
            val elapsed = (withFrameNanos { it } - start).coerceAtLeast(0L)
            val finished = animation.isFinished(elapsed)
            val progress = if (finished) {
                1f
            } else {
                animation.valueAt(elapsed, out)
                out.value.coerceIn(0f, 1f)
            }
            scope.updateOverlay(overlay, progress)
            if (finished) break
        }
        scope.completeOverlay(overlay)
    }
    val content: @Composable () -> Unit = overlay.content ?: return
    val rect = overlay.currentRect
    val dx = with(density) { (rect.left - origin.left).toDp() }
    val dy = with(density) { (rect.top - origin.top).toDp() }
    val width = with(density) { rect.width.coerceAtLeast(0f).toDp() }
    val height = with(density) { rect.height.coerceAtLeast(0f).toDp() }
    Box(Modifier.offset(x = dx, y = dy).size(width, height)) {
        content()
    }
}
