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

@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class, kotlinx.cinterop.ExperimentalForeignApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.ui.BackEdge
import cn.enaium.compencil.ui.BackEvent

private const val BACK_PHASE_STARTED = 1
private const val BACK_PHASE_PROGRESSED = 2
private const val BACK_PHASE_CANCELLED = 3
private const val BACK_PHASE_COMMITTED = 4

private fun nativeBackEdge(value: Int): BackEdge = when (value) {
    1 -> BackEdge.Left
    2 -> BackEdge.Right
    else -> BackEdge.Unknown
}

private fun nativeBackEvent(progress: Float, edge: Int, touchX: Float, touchY: Float) = BackEvent(
    progress = progress.coerceIn(0f, 1f),
    edge = nativeBackEdge(edge),
    touchX = touchX,
    touchY = touchY,
)

private fun dispatchActiveSdlBackStarted(event: BackEvent): Boolean =
    SdlApplication.activeInstance?.dispatchBackStarted(event) == true

private fun dispatchActiveSdlBackProgressed(event: BackEvent): Boolean =
    SdlApplication.activeInstance?.dispatchBackProgressed(event) == true

private fun dispatchActiveSdlBackCancelled(): Boolean =
    SdlApplication.activeInstance?.dispatchBackCancelled() == true

private fun dispatchActiveSdlBackCommittedBlocking(): Boolean =
    SdlApplication.activeInstance?.dispatchBackCommittedBlocking() == true

/**
 * Dispatches a [CompencilNativeActivity] predictive back phase from a sample's
 * JNI entry point.
 *
 * Phases are intentionally encoded as primitives so Kotlin/Native does not
 * need to construct JNI objects on the Activity thread.
 */
fun dispatchAndroidNativeBackPhase(
    phase: Int,
    progress: Float,
    edge: Int,
    touchX: Float,
    touchY: Float,
): Boolean {
    val event = nativeBackEvent(progress, edge, touchX, touchY)
    val handled = when (phase) {
        BACK_PHASE_STARTED -> dispatchActiveSdlBackStarted(event)
        BACK_PHASE_PROGRESSED -> dispatchActiveSdlBackProgressed(event)
        BACK_PHASE_CANCELLED -> dispatchActiveSdlBackCancelled()
        BACK_PHASE_COMMITTED -> dispatchActiveSdlBackCommittedBlocking()
        else -> false
    }
    return handled
}
