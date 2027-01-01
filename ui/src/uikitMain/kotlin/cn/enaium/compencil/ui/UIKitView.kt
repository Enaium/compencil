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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import kotlin.concurrent.Volatile
import kotlin.math.roundToInt
import kotlinx.atomicfu.atomic
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSThread

/**
 * Host integration point for [UIKitView].
 *
 * The host owns a UIKit overlay above the Compencil render surface. It is
 * installed by [cn.enaium.compencil.platform.sdl.SdlApplication] on iOS and
 * tvOS hosts and provided through [LocalUIKitViewHost]. Custom hosts that
 * compose [UIKitView] provide their own host here.
 *
 * [UIKitView] invokes these methods on the main thread. Custom hosts can still
 * marshal defensively if they expose the interface directly.
 */
interface UIKitViewHost {
    fun attach(
        id: Long,
        view: platform.UIKit.UIView,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    )

    fun update(
        id: Long,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((platform.UIKit.UIView) -> Unit)?,
    )

    fun detach(id: Long)
}

/**
 * The [UIKitViewHost] for the current composition.
 *
 * `SdlApplication` provides its per-window UIKit overlay around the content.
 * Custom hosts that compose [UIKitView] provide their own host here.
 */
val LocalUIKitViewHost: ProvidableCompositionLocal<UIKitViewHost?> =
    staticCompositionLocalOf { null }

/**
 * Embeds a UIKit [platform.UIKit.UIView] in the Compencil hierarchy.
 *
 * The view is created on the main thread from [factory] and attached to the
 * host overlay above the SDL surface. Compencil measures the node and keeps
 * the native view's frame synchronized with layout and scrolling.
 * Draw-time transforms, opacity, ancestor clip regions, non-rectangular
 * clipping, and Compencil popups above the native view are outside this first
 * implementation.
 *
 * [update] and [onRelease] run on the main thread. They should only manipulate
 * the UIKit view; use Compencil state from the composition thread to change
 * Compencil UI. Provide a bounded size through [modifier], for example
 * `fillMaxWidth().height(320.dp)`; an unbounded axis measures to its minimum
 * constraint. Padding on this modifier expands the placed bounds, so apply
 * padding on a wrapping container instead.
 *
 * Native views receive their own touches; the host overlay passes touches
 * outside them through to the Compencil surface. Cooperative gesture
 * arbitration with Compencil scrolling is not part of this first version.
 *
 * @param factory creates the native view. Called once on the main thread.
 * @param modifier layout and positioning modifiers for the placeholder node.
 * @param update synchronizes the view with composition changes. It runs after
 * creation and after recompositions; it must be idempotent.
 * @param onRelease releases resources when the native view is detached from the
 * host. For a `WKWebView`, call `stopLoading()` and clear delegates here.
 */
@Composable
fun <T : platform.UIKit.UIView> UIKitView(
    factory: () -> T,
    modifier: Modifier = Modifier,
    update: (T) -> Unit = {},
    onRelease: ((T) -> Unit)? = null,
) {
    val host = LocalUIKitViewHost.current
        ?: error("UIKitView requires LocalUIKitViewHost; use SdlApplication or provide LocalUIKitViewHost")
    val holder = remember { UIKitViewHolder() }
    val node = currentUiScope.obtainLayout("UIKitView", UIKitViewMeasurePolicy)
    val placed = remember(node, holder) {
        OnPlacedElement { coordinates ->
            holder.updateBounds(coordinates, node.zIndex)
        }
    }
    node.modifier = modifier.then(placed)
    holder.configure(
        host = host,
        factory = { factory() },
        update = { view -> update(view as T) },
        release = onRelease?.let { callback -> { view -> callback(view as T) } },
    )
    holder.updateZIndex(node.zIndex)
    SideEffect { holder.requestUpdate() }
    DisposableEffect(holder) {
        onDispose { holder.dispose() }
    }
}

private val UIKitViewMeasurePolicy = MeasurePolicy { scope, _, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    scope.layout(constraints.constrainWidth(width), constraints.constrainHeight(height))
}

private val nextUIKitViewId = atomic(1L)

private data class UIKitViewGeometry(
    val bounds: IntRect = IntRect(0, 0, 0, 0),
    val visible: Boolean = false,
    val zIndex: Float = 0f,
)

private fun onMainThread(): Boolean = NSThread.isMainThread()

private fun postToMain(block: () -> Unit) {
    NSOperationQueue.mainQueue.addOperationWithBlock(block)
}

/**
 * Keeps the cross-thread state of one [UIKitView] node. Geometry and callbacks
 * are written on the Compencil UI thread and applied on the main thread;
 * updates scheduled from another thread coalesce into one main-queue block.
 */
private class UIKitViewHolder {
    private val id = nextUIKitViewId.getAndIncrement()
    private val syncQueued = atomic(false)
    private val updateGeneration = atomic(0L)

    @Volatile
    private var disposed = false

    @Volatile
    private var host: UIKitViewHost? = null

    @Volatile
    private var factory: (() -> platform.UIKit.UIView)? = null

    @Volatile
    private var update: (platform.UIKit.UIView) -> Unit = {}

    @Volatile
    private var latestRelease: ((platform.UIKit.UIView) -> Unit)? = null

    @Volatile
    private var geometry = UIKitViewGeometry()

    // The fields below are only touched on the main thread.
    private var view: platform.UIKit.UIView? = null
    private var attachedHost: UIKitViewHost? = null
    private var appliedUpdateGeneration = -1L
    private var appliedGeometry: UIKitViewGeometry? = null
    private var hostReleasedView = false

    private val releaseBridge: (platform.UIKit.UIView) -> Unit = { released ->
        if (view === released) {
            view = null
            attachedHost = null
            hostReleasedView = true
        }
        latestRelease?.invoke(released)
    }

    fun configure(
        host: UIKitViewHost,
        factory: () -> platform.UIKit.UIView,
        update: (platform.UIKit.UIView) -> Unit,
        release: ((platform.UIKit.UIView) -> Unit)?,
    ) {
        if (disposed) return
        this.host = host
        if (this.factory == null) this.factory = factory
        this.update = update
        this.latestRelease = release
        schedule()
    }

    fun requestUpdate() {
        if (disposed) return
        updateGeneration.incrementAndGet()
        schedule()
    }

    fun updateZIndex(value: Float) {
        if (disposed) return
        val current = geometry
        if (current.zIndex == value) return
        geometry = current.copy(zIndex = value)
        schedule()
    }

    fun updateBounds(coordinates: LayoutCoordinates, zIndex: Float) {
        if (disposed) return
        val root = coordinates.findRootCoordinates().size
        val rootRect = coordinates.boundsInRoot()
        val rect = IntRect(
            rootRect.left.roundToInt(),
            rootRect.top.roundToInt(),
            rootRect.right.roundToInt(),
            rootRect.bottom.roundToInt(),
        )
        val intersects = coordinates.isAttached &&
            rootRect.right > 0f && rootRect.bottom > 0f &&
            rootRect.left < root.width && rootRect.top < root.height &&
            rootRect.right > rootRect.left && rootRect.bottom > rootRect.top
        val next = UIKitViewGeometry(rect, intersects, zIndex)
        if (geometry != next) {
            geometry = next
            schedule()
        }
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        schedule()
    }

    private fun schedule() {
        if (onMainThread()) {
            syncOnMain()
            return
        }
        if (syncQueued.compareAndSet(false, true)) {
            postToMain {
                syncQueued.value = false
                syncOnMain()
            }
        }
    }

    private fun syncOnMain() {
        val currentGeometry = geometry
        if (disposed) {
            val current = view
            val currentHost = attachedHost
            view = null
            attachedHost = null
            if (current != null && currentHost != null) {
                currentHost.update(
                    id,
                    currentGeometry.bounds,
                    currentGeometry.visible,
                    currentGeometry.zIndex,
                    releaseBridge,
                )
                currentHost.detach(id)
            }
            host = null
            factory = null
            update = {}
            latestRelease = null
            return
        }
        if (hostReleasedView) return
        val activeHost = host ?: return
        var current = view
        if (current == null) {
            val create = factory ?: return
            val created = create()
            if (disposed) {
                latestRelease?.invoke(created)
                return
            }
            current = created
            view = created
            attachedHost = activeHost
            appliedUpdateGeneration = updateGeneration.value
            appliedGeometry = currentGeometry
            update(created)
            activeHost.attach(
                id,
                created,
                currentGeometry.bounds,
                currentGeometry.visible,
                currentGeometry.zIndex,
                releaseBridge,
            )
            return
        }

        if (appliedGeometry != currentGeometry) {
            appliedGeometry = currentGeometry
            activeHost.update(
                id,
                currentGeometry.bounds,
                currentGeometry.visible,
                currentGeometry.zIndex,
                releaseBridge,
            )
        }
        val generation = updateGeneration.value
        if (generation != appliedUpdateGeneration) {
            appliedUpdateGeneration = generation
            update(current)
        }
    }
}
