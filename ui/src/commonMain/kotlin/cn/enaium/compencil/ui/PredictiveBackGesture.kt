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

import kotlin.math.abs

/**
 * Platform-neutral predictor for edge-swipe predictive back gestures.
 *
 * Desktop and browser hosts feed raw pointer/touch coordinates into this
 * detector, then translate the callbacks to [BackDispatcher] calls. The
 * detector never consumes events itself: hosts decide whether the GUI should
 * receive the subsequent move/release events.
 */
class PredictiveBackGestureDetector(
    private val onStart: (BackEvent) -> Boolean,
    private val onProgress: (BackEvent) -> Unit,
    private val onCancel: () -> Unit,
    private val onCommit: (BackEvent) -> Unit,
    private val edgeFraction: Float = 0.08f,
    private val activationSlop: Float = 8f,
    private val commitProgress: Float = 0.5f,
) {
    private var pointerId: Int? = null
    private var edge: BackEdge = BackEdge.Unknown
    private var startX = 0f
    private var startY = 0f
    private var width = 0f
    private var progress = 0f

    val isTracking: Boolean get() = pointerId != null
    val isActive: Boolean get() = pointerId != null && progress > 0f

    /**
     * Notes a pointer press. Returns true when the press is an edge candidate
     * that may become a predictive gesture.
     */
    fun pointerDown(pointerId: Int, x: Float, y: Float, width: Float): Boolean {
        if (width <= 0f) return false
        val candidateEdge = when {
            x <= width * edgeFraction -> BackEdge.Left
            x >= width * (1f - edgeFraction) -> BackEdge.Right
            else -> BackEdge.Unknown
        }
        if (candidateEdge == BackEdge.Unknown) return false
        this.pointerId = pointerId
        this.edge = candidateEdge
        this.startX = x
        this.startY = y
        this.width = width
        this.progress = 0f
        return true
    }

    /**
     * Advances a tracked pointer. Returns true while a predictive gesture is
     * active and the host may want to suppress the corresponding GUI move.
     */
    fun pointerMove(pointerId: Int, x: Float, y: Float): Boolean {
        if (pointerId != this.pointerId) return false
        val direction = if (edge == BackEdge.Left) 1f else -1f
        val dx = (x - startX) * direction
        val dy = y - startY
        if (progress == 0f) {
            if (dx < activationSlop || dx < abs(dy)) return false
            val event = BackEvent(progress = 0f, edge = edge, touchX = x, touchY = y)
            if (!onStart(event)) {
                reset()
                return false
            }
        }
        progress = (dx / (width * 0.5f)).coerceIn(0.001f, 1f)
        onProgress(BackEvent(progress = progress, edge = edge, touchX = x, touchY = y))
        return true
    }

    /**
     * Finishes a tracked pointer. Returns true when it committed or cancelled
     * a predictive gesture; false means it was an ordinary pointer press.
     */
    fun pointerUp(pointerId: Int, x: Float, y: Float): Boolean {
        if (pointerId != this.pointerId) return false
        if (progress == 0f) {
            reset()
            return false
        }
        val direction = if (edge == BackEdge.Left) 1f else -1f
        val finalProgress = (((x - startX) * direction) / (width * 0.5f)).coerceIn(0f, 1f)
        val event = BackEvent(progress = finalProgress, edge = edge, touchX = x, touchY = y)
        if (finalProgress >= commitProgress) {
            onCommit(event)
        } else {
            onCancel()
        }
        reset()
        return true
    }

    /** Cancels any active gesture and clears tracking state. */
    fun pointerCancel(pointerId: Int? = null) {
        if (pointerId != null && pointerId != this.pointerId) return
        if (progress > 0f) onCancel()
        reset()
    }

    private fun reset() {
        pointerId = null
        edge = BackEdge.Unknown
        startX = 0f
        startY = 0f
        width = 0f
        progress = 0f
    }
}
