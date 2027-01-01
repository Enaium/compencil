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

package cn.enaium.compencil.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import cn.enaium.compencil.geometry.IntRect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.ProvidableCompositionLocal
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

/**
 * Host integration point for [AndroidView].
 *
 * The host owns an Android overlay above the Compencil render surface. It is
 * installed by `SdlApplicationActivity` on Android JVM hosts and provided
 * through [LocalAndroidViewHost] so each Activity composition keeps its own
 * overlay.
 *
 * [AndroidView] invokes these methods on the Android main thread. Custom hosts
 * can still marshal defensively if they expose the interface directly.
 */
interface AndroidViewHost {
    /** The Activity context used to create Android views. */
    val androidContext: Context

    fun attach(
        id: Long,
        view: View,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((View) -> Unit)?,
    )

    fun update(
        id: Long,
        bounds: IntRect,
        visible: Boolean,
        zIndex: Float,
        onRelease: ((View) -> Unit)?,
    )

    fun detach(id: Long)
}

/**
 * The [AndroidViewHost] for the current composition.
 *
 * `SdlApplicationActivity` provides its per-Activity overlay around `Content`.
 * Custom hosts that compose [AndroidView] provide their own host here.
 */
val LocalAndroidViewHost: ProvidableCompositionLocal<AndroidViewHost?> =
    staticCompositionLocalOf { null }

/**
 * Embeds an Android [View] in the Compencil hierarchy.
 *
 * The view is created on the Android main thread from [factory] and attached
 * to the host overlay above the SDL surface. Compencil measures the node and
 * keeps the native view's bounds synchronized with layout and scrolling.
 * Draw-time transforms, opacity, ancestor clip regions, non-rectangular
 * clipping, and Compencil popups above the native view are outside this first
 * implementation.
 *
 * [update] and [onRelease] run on the Android main thread. They should only
 * manipulate the Android view; use Compencil state from the composition thread
 * to change Compencil UI. Provide a bounded size through [modifier], for
 * example `fillMaxWidth().height(320.dp)`; an unbounded axis measures to its
 * minimum constraint. Padding on this modifier expands the placed bounds, so
 * apply padding on a wrapping container instead.
 *
 * @param factory creates the native view. Called once on the Android main
 * thread with the host Activity [Context].
 * @param modifier layout and positioning modifiers for the placeholder node.
 * @param update synchronizes the view with composition changes. It runs after
 * creation and after recompositions; it must be idempotent.
 * @param onRelease releases resources when the native view is detached from the
 * host. For a `WebView`, call `destroy()` here.
 */
@Composable
fun <T : View> AndroidView(
    factory: (Context) -> T,
    modifier: Modifier = Modifier,
    update: (T) -> Unit = {},
    onRelease: ((T) -> Unit)? = null,
) {
    val host = LocalAndroidViewHost.current
        ?: error("AndroidView requires LocalAndroidViewHost; use SdlApplicationActivity or provide LocalAndroidViewHost")
    val holder = remember { AndroidViewHolder() }
    val node = currentUiScope.obtainLayout("AndroidView", AndroidViewMeasurePolicy)
    val placed = remember(node, holder) {
        OnPlacedElement { coordinates ->
            holder.updateBounds(coordinates, node.zIndex)
        }
    }
    node.modifier = modifier.then(placed)
    holder.configure(
        host = host,
        factory = { context -> factory(context) },
        update = { view -> update(view as T) },
        release = onRelease?.let { callback -> { view -> callback(view as T) } },
    )
    holder.updateZIndex(node.zIndex)
    SideEffect { holder.requestUpdate() }
    DisposableEffect(holder) {
        onDispose { holder.dispose() }
    }
}

private val AndroidViewMeasurePolicy = MeasurePolicy { scope, _, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    scope.layout(constraints.constrainWidth(width), constraints.constrainHeight(height))
}

private val nextAndroidViewId = AtomicLong(1L)

private data class ViewGeometry(
    val bounds: IntRect = IntRect(0, 0, 0, 0),
    val visible: Boolean = false,
    val zIndex: Float = 0f,
)

/**
 * Keeps the cross-thread state of one [AndroidView] node. Geometry and
 * callbacks are written on the Compencil UI thread and applied on the Android
 * main thread; duplicate frame updates coalesce into one posted runnable.
 */
private class AndroidViewHolder {
    private val id = nextAndroidViewId.getAndIncrement()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val syncQueued = AtomicBoolean(false)
    private val updateGeneration = AtomicLong(0L)

    @Volatile
    private var disposed = false

    @Volatile
    private var host: AndroidViewHost? = null

    @Volatile
    private var factory: ((Context) -> View)? = null

    @Volatile
    private var update: (View) -> Unit = {}

    @Volatile
    private var latestRelease: ((View) -> Unit)? = null

    @Volatile
    private var geometry = ViewGeometry()

    // The fields below are only touched on the Android main thread.
    private var view: View? = null
    private var attachedHost: AndroidViewHost? = null
    private var appliedUpdateGeneration = -1L
    private var appliedGeometry: ViewGeometry? = null
    private var hostReleasedView = false

    private val releaseBridge: (View) -> Unit = { released ->
        if (view === released) {
            view = null
            attachedHost = null
            hostReleasedView = true
        }
        latestRelease?.invoke(released)
    }

    fun configure(
        host: AndroidViewHost,
        factory: (Context) -> View,
        update: (View) -> Unit,
        release: ((View) -> Unit)?,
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
        val next = ViewGeometry(rect, intersects, zIndex)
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
        if (syncQueued.compareAndSet(false, true)) {
            mainHandler.post {
                syncQueued.set(false)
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
            return
        }
        if (hostReleasedView) return
        val activeHost = host ?: return
        var current = view
        if (current == null) {
            val create = factory ?: return
            val created = create(activeHost.androidContext)
            if (disposed) {
                latestRelease?.invoke(created)
                return
            }
            current = created
            view = created
            attachedHost = activeHost
            appliedUpdateGeneration = updateGeneration.get()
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
        val generation = updateGeneration.get()
        if (generation != appliedUpdateGeneration) {
            appliedUpdateGeneration = generation
            update(current)
        }
    }
}
