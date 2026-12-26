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

package cn.enaium.compencil.platform.sdl

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import java.io.File
import java.util.concurrent.Executors

/**
 * Bridges the Android Native composition's accessibility snapshots to the
 * Android virtual view hierarchy.
 *
 * The native composition runs on SDL's worker thread. It publishes an atomic
 * snapshot file only while accessibility is enabled; this controller reads and
 * decodes that file on a private I/O thread and posts changed snapshots to the
 * UI thread, where they feed the virtual-node overlay. Actions travel back
 * through the Activity's JNI entries and are queued onto the composition thread.
 */
internal class AndroidNativeAccessibilityController(
    private val activity: Activity,
    private val parent: ViewGroup,
    private val snapshotFile: File,
    private val actionFile: File,
    private val enabledSink: (Boolean) -> Boolean,
    private val nativeAction: (Int, Long) -> Boolean,
) : AccessibilityManager.AccessibilityStateChangeListener {

    private val manager = activity.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    private val handler = Handler(Looper.getMainLooper())
    private val overlay = AndroidAccessibilityOverlay(activity)
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "compencil-native-a11y").apply { isDaemon = true }
    }

    private var running = false
    private var generation = 0
    private var enabledAcknowledged = false
    private var pendingReadGeneration = -1

    // Accessed only on ioExecutor.
    private var lastSeen: ByteArray? = null

    private val poll = object : Runnable {
        override fun run() {
            if (!running) return
            if (manager?.isEnabled != true) {
                updateEnabled()
                return
            }
            if (!enabledAcknowledged) {
                enabledAcknowledged = runCatching { enabledSink(true) }.getOrDefault(false)
            }
            if (pendingReadGeneration != generation) {
                val requestGeneration = generation
                pendingReadGeneration = requestGeneration
                ioExecutor.execute { readSnapshot(requestGeneration) }
            }
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    fun start() {
        if (running) return
        running = true
        overlay.importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES
        parent.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        runCatching { manager?.addAccessibilityStateChangeListener(this) }
        updateEnabled()
    }

    fun stop() {
        if (!running) return
        running = false
        generation++
        pendingReadGeneration = -1
        handler.removeCallbacks(poll)
        runCatching { manager?.removeAccessibilityStateChangeListener(this) }
        runCatching { enabledSink(false) }
        overlay.clear()
        overlay.release()
        (overlay.parent as? ViewGroup)?.removeView(overlay)
        ioExecutor.shutdownNow()
    }

    override fun onAccessibilityStateChanged(enabled: Boolean) {
        updateEnabled()
    }

    private fun updateEnabled() {
        val enabled = manager?.isEnabled == true
        handler.removeCallbacks(poll)
        generation++
        pendingReadGeneration = -1
        enabledAcknowledged = runCatching { enabledSink(enabled) }.getOrDefault(false)
        if (!ioExecutor.isShutdown) {
            ioExecutor.execute { lastSeen = null }
        }
        if (enabled && running) {
            handler.post(poll)
        } else {
            overlay.clear()
        }
    }

    private fun readSnapshot(requestGeneration: Int) {
        val bytes = runCatching {
            snapshotFile.takeIf { it.isFile }?.readBytes()
        }.getOrNull()
        var changed = false
        var decoded: AccessibilitySnapshot? = null
        if (bytes == null) {
            if (lastSeen != null) {
                lastSeen = null
                changed = true
            }
        } else if (!bytes.contentEquals(lastSeen)) {
            lastSeen = bytes
            changed = true
            decoded = decodeAccessibilitySnapshot(bytes)
        }
        if (!changed) {
            handler.post {
                if (requestGeneration == generation) pendingReadGeneration = -1
            }
            return
        }
        val root = decoded?.root?.toSemanticsNode { id, action, text ->
            sendAction(id, action, text)
        }
        handler.post {
            if (requestGeneration != generation) return@post
            pendingReadGeneration = -1
            if (!running || manager?.isEnabled != true) return@post
            overlay.submit(root, decoded?.pixelWidth ?: 0, decoded?.pixelHeight ?: 0)
        }
    }

    private fun sendAction(nodeId: Long, actionCode: Int, text: String?): Boolean {
        if (text != null) {
            val written = runCatching {
                actionFile.parentFile?.mkdirs()
                actionFile.writeText(text)
                true
            }.getOrDefault(false)
            if (!written) return false
        }
        return runCatching { nativeAction(actionCode, nodeId) }.getOrDefault(false)
    }

    private companion object {
        const val POLL_INTERVAL_MS = 80L
    }
}
