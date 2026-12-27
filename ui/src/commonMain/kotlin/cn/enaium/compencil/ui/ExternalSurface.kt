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
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalFrameLease
import cn.enaium.compencil.graphics.ExternalFrameSource
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.mutableStateOf
import kotlinx.atomicfu.atomic

/**
 * A draw node that samples an [ExternalFrameSource] without reading its
 * pixels into a bitmap on the UI thread.
 *
 * Frame metadata is resolved during layout only when the display size
 * changes; frame publication invalidates drawing and schedules a redraw
 * without triggering composition.
 */
internal class ExternalSurfaceNode(composition: UiComposition) : UiNode("ExternalSurface", composition) {

    var frameSource: ExternalFrameSource? = null
    var contentScale: ContentScale = ContentScale.Fit
    var alignment: Alignment = Alignment.Center
    var alpha: Float = 1f
    var filterQuality: FilterQuality = FilterQuality.Bilinear
    var clipToBounds: Boolean = true
    var contentDescription: String? = null

    private val drawVersion = mutableStateOf(0L)
    private val layoutVersion = mutableStateOf(0L)
    private var knownDisplaySize: OffscreenFrameSize? = null
    private var currentLease: ExternalFrameLease? = null
    private var lastDrawVersion: Long = -1L
    private var lastFrameSequence: Long = -1L

    fun update(
        frameSource: ExternalFrameSource,
        contentScale: ContentScale,
        alignment: Alignment,
        alpha: Float,
        filterQuality: FilterQuality,
        clipToBounds: Boolean,
        contentDescription: String?,
    ) {
        if (this.frameSource !== frameSource) {
            releaseFrame()
            this.frameSource = frameSource
            knownDisplaySize = frameSource.latestFrameInfo?.orientedSize
            lastDrawVersion = -1L
            lastFrameSequence = -1L
            invalidateMeasure()
        }
        this.contentScale = contentScale
        this.alignment = alignment
        this.alpha = alpha.coerceIn(0f, 1f)
        this.filterQuality = filterQuality
        this.clipToBounds = clipToBounds
        this.contentDescription = contentDescription
    }

    /** Called by [ExternalFrameSource] after a frame is published. */
    fun onFrameAvailable(source: ExternalFrameSource) {
        if (frameSource !== source) return
        val size = source.latestFrameInfo?.orientedSize
        if (size != null && size != knownDisplaySize) {
            knownDisplaySize = size
            layoutVersion.value = layoutVersion.value + 1
        }
        drawVersion.value = drawVersion.value + 1
        composition.requestFrame()
    }

    fun onSourceDetached(source: ExternalFrameSource) {
        if (frameSource === source) releaseFrame()
    }

    private fun releaseFrame() {
        currentLease?.release()
        currentLease = null
    }

    override fun measureContent(scope: MeasureScope, constraints: Constraints): MeasureResult {
        layoutVersion.value
        val info = frameSource?.latestFrameInfo ?: currentLease?.frame?.info
        val oriented = info?.orientedSize ?: knownDisplaySize
        if (oriented != null) knownDisplaySize = oriented
        val intrinsic = oriented?.let { Size(it.width.toFloat(), it.height.toFloat()) } ?: Size.Zero
        val width = constraints.constrainWidth(intrinsic.width.toInt().coerceAtLeast(0))
        val height = constraints.constrainHeight(intrinsic.height.toInt().coerceAtLeast(0))
        return scope.layout(width, height)
    }

    override fun drawContent(scope: DrawScope) {
        if (alpha <= 0f) {
            releaseFrame()
            lastDrawVersion = -1L
            lastFrameSequence = -1L
            return
        }
        val source = frameSource ?: return
        val version = drawVersion.value
        val sequence = source.frameSequence
        if (currentLease == null || version != lastDrawVersion || sequence != lastFrameSequence) {
            val lease = source.acquireLatestFrame()
            if (lease != null) {
                val previous = currentLease
                if (previous != null && previous !== lease) previous.release()
                currentLease = lease
                lastDrawVersion = version
                lastFrameSequence = sequence
            } else {
                releaseFrame()
                lastDrawVersion = -1L
                lastFrameSequence = -1L
            }
        }
        val frame = currentLease?.frame ?: return
        drawFrame(scope, frame)
    }

    private fun drawFrame(scope: DrawScope, frame: ExternalFrame) {
        val info = frame.info
        val oriented = info.orientedSize
        val destination = destinationRect(
            intrinsic = Size(oriented.width.toFloat(), oriented.height.toFloat()),
            width = scope.size.width.toInt(),
            height = scope.size.height.toInt(),
            contentScale = contentScale,
            alignment = alignment,
            layoutDirection = scope.layoutDirection,
        )
        if (destination.width <= 0f || destination.height <= 0f) return

        fun drawTransformed() {
            val rotation = info.rotationDegrees
            if (rotation == 0) {
                scope.drawExternalFrame(
                    frame,
                    destination,
                    alpha = alpha,
                    filterQuality = filterQuality,
                )
                return
            }
            val center = destination.center
            val base = if (rotation % 180 == 90) {
                Rect(
                    center.x - destination.height * 0.5f,
                    center.y - destination.width * 0.5f,
                    center.x + destination.height * 0.5f,
                    center.y + destination.width * 0.5f,
                )
            } else {
                destination
            }
            scope.withTransform(Matrix.rotationAroundPivot(rotation.toFloat(), center)) {
                drawExternalFrame(
                    frame,
                    base,
                    alpha = alpha,
                    filterQuality = filterQuality,
                )
            }
        }

        if (clipToBounds) {
            scope.clipRect(Rect(0f, 0f, scope.size.width, scope.size.height)) {
                drawTransformed()
            }
        } else {
            drawTransformed()
        }
    }
}

/**
 * Displays frames produced by an [ExternalFrameSource] such as a video player,
 * camera, WebView or GPU renderer.
 *
 * The component does not convert GPU frames to bitmaps: it emits a display
 * list command that backends can draw directly from the source texture. Frame
 * notifications only invalidate drawing (and layout when the display size
 * changes), never composition. When frames are published off the UI thread,
 * install [UiComposition.externalFrameDispatcher] before setting content so
 * listener callbacks run on the UI thread and wake its render loop.
 */
@Composable
fun ExternalSurface(
    frameSource: ExternalFrameSource,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f,
    filterQuality: FilterQuality = FilterQuality.Bilinear,
    clipToBounds: Boolean = true,
    contentDescription: String? = null,
) {
    val composition = currentUiScope.composition
    val node = currentUiScope.obtain("ExternalSurface") { ExternalSurfaceNode(composition) }
    node.update(
        frameSource = frameSource,
        contentScale = contentScale,
        alignment = alignment,
        alpha = alpha,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
        contentDescription = contentDescription,
    )
    DisposableEffect(node, frameSource) {
        val active = atomic(true)
        val notificationQueued = atomic(false)
        val subscription = frameSource.addFrameAvailableListener {
            if (active.value && notificationQueued.compareAndSet(false, true)) {
                try {
                    composition.externalFrameDispatcher {
                        notificationQueued.value = false
                        if (active.value) node.onFrameAvailable(frameSource)
                    }
                } catch (error: Throwable) {
                    notificationQueued.value = false
                    throw error
                }
            }
        }
        onDispose {
            active.value = false
            subscription.cancel()
            node.onSourceDetached(frameSource)
        }
    }
    node.modifier = if (contentDescription != null) {
        modifier.semantics {
            role = SemanticsRole.Image
            this.contentDescription = contentDescription
            label = contentDescription
        }
    } else {
        modifier
    }
}
