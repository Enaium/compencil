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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.UnsafeNumber::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.platform.AccessibilityAction
import cn.enaium.compencil.ui.SemanticsNode
import kotlin.concurrent.Volatile
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.fwrite
import platform.posix.getenv
import platform.posix.remove
import platform.posix.rename

private const val ACCESSIBILITY_PATH_ENV = "COMPENCIL_ACCESSIBILITY_PATH"
private const val ACCESSIBILITY_ACTION_PATH_ENV = "COMPENCIL_ACCESSIBILITY_ACTION_PATH"

private object AndroidNativeAccessibilityRuntime {
    @Volatile
    var enabled = false

    @Volatile
    var syncRequested = false
}

private fun accessibilityPath(): String? = getenv(ACCESSIBILITY_PATH_ENV)?.toKString()

private fun accessibilityActionPath(): String? = getenv(ACCESSIBILITY_ACTION_PATH_ENV)?.toKString()

/**
 * Called by [CompencilNativeActivity] when the system accessibility manager
 * changes state. Snapshot publication only runs while accessibility is active.
 */
fun setAndroidNativeAccessibilityEnabled(enabled: Boolean) {
    AndroidNativeAccessibilityRuntime.enabled = enabled
    if (enabled) {
        AndroidNativeAccessibilityRuntime.syncRequested = true
        SdlApplication.activeInstance?.requestAccessibilitySync()
    }
}

/**
 * Dispatches an accessibility action from [CompencilNativeActivity]'s virtual
 * node provider onto the active SDL composition thread.
 */
fun dispatchAndroidNativeAccessibilityAction(actionCode: Int, nodeId: Long): Boolean {
    val text = when (actionCode) {
        A11Y_ACTION_SET_TEXT,
        A11Y_ACTION_INSERT_TEXT,
        A11Y_ACTION_SCROLL_BY,
        A11Y_ACTION_CUSTOM,
        -> readAccessibilityActionText()
        else -> null
    }
    val action = when (actionCode) {
        A11Y_ACTION_CLICK -> AccessibilityAction.Click
        A11Y_ACTION_LONG_CLICK -> AccessibilityAction.LongClick
        A11Y_ACTION_DISMISS -> AccessibilityAction.Dismiss
        A11Y_ACTION_COPY -> AccessibilityAction.Copy
        A11Y_ACTION_PASTE -> AccessibilityAction.Paste
        A11Y_ACTION_CUT -> AccessibilityAction.Cut
        A11Y_ACTION_SELECT_ALL -> AccessibilityAction.SelectAll
        A11Y_ACTION_IME_ACTION -> AccessibilityAction.ImeAction
        A11Y_ACTION_SET_TEXT -> AccessibilityAction.SetText(text ?: return false)
        A11Y_ACTION_INSERT_TEXT -> AccessibilityAction.InsertTextAtCursor(text ?: return false)
        A11Y_ACTION_FOCUS -> AccessibilityAction.Focus
        A11Y_ACTION_SCROLL_BY -> {
            val parts = text?.split(',') ?: return false
            if (parts.size != 2) return false
            val x = parts[0].toFloatOrNull() ?: return false
            val y = parts[1].toFloatOrNull() ?: return false
            AccessibilityAction.ScrollBy(x, y)
        }
        A11Y_ACTION_CUSTOM -> AccessibilityAction.Custom(text ?: return false)
        else -> return false
    }
    return activeSdlAccessibilityTree()?.performAction(nodeId, action) == true
}

private fun readAccessibilityActionText(): String? {
    val path = accessibilityActionPath() ?: return null
    val bytes = readFile(path)
    remove(path)
    if (bytes == null) return null
    return runCatching { bytes.decodeToString(throwOnInvalidSequence = true) }.getOrNull()
}

internal class AndroidNativeAccessibilityBridge : SdlAccessibilityBridge {
    private val delegate = InProcessSdlAccessibilityBridge()
    private var lastSnapshot: ByteArray? = null

    override val requiresSync: Boolean
        get() = AndroidNativeAccessibilityRuntime.enabled

    override val inProcessTree get() = delegate.inProcessTree

    override fun consumeSyncRequest(): Boolean {
        val requested = AndroidNativeAccessibilityRuntime.syncRequested
        AndroidNativeAccessibilityRuntime.syncRequested = false
        return requested
    }

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        delegate.sync(root, pixelWidth, pixelHeight)
        if (!AndroidNativeAccessibilityRuntime.enabled) return
        val path = accessibilityPath() ?: return
        val snapshot = AccessibilitySnapshot(
            pixelWidth = pixelWidth,
            pixelHeight = pixelHeight,
            root = root?.toAccessibilitySnapshot(),
        )
        val bytes = encodeAccessibilitySnapshot(snapshot)
        if (bytes.contentEquals(lastSnapshot)) return
        if (writeSnapshotFile(path, bytes)) lastSnapshot = bytes
    }

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        delegate.setActionDispatcher(dispatcher)
    }

    override fun close() {
        lastSnapshot = null
        AndroidNativeAccessibilityRuntime.syncRequested = false
        delegate.close()
    }
}

private fun writeSnapshotFile(path: String, bytes: ByteArray): Boolean {
    val temporary = "$path.tmp"
    val file = fopen(temporary, "wb") ?: return false
    val written = try {
        bytes.usePinned { fwrite(it.addressOf(0), 1.convert(), bytes.size.convert(), file) }
    } finally {
        fclose(file)
    }
    if (written.toLong() != bytes.size.toLong()) {
        remove(temporary)
        return false
    }
    if (rename(temporary, path) != 0) {
        remove(temporary)
        return false
    }
    return true
}

private fun readFile(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    try {
        if (fseek(file, 0.convert(), SEEK_END) != 0) return null
        val size = ftell(file).toLong()
        if (size < 0 || size > Int.MAX_VALUE || fseek(file, 0.convert(), SEEK_SET) != 0) return null
        if (size == 0L) return ByteArray(0)
        val bytes = ByteArray(size.toInt())
        val read = bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
        return if (read.toLong() == size) bytes else null
    } finally {
        fclose(file)
    }
}
