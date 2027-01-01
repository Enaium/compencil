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
import cn.enaium.compencil.platform.SemanticsAccessibilityTree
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

internal const val NATIVE_ACCESSIBILITY_PATH_ENV = "COMPENCIL_ACCESSIBILITY_PATH"
internal const val NATIVE_ACCESSIBILITY_ACTION_PATH_ENV = "COMPENCIL_ACCESSIBILITY_ACTION_PATH"
internal const val NATIVE_ACCESSIBILITY_ACTION_TEXT_ENV = "COMPENCIL_ACCESSIBILITY_ACTION_TEXT_PATH"

private object NativeDesktopAccessibilityRuntime {
    @Volatile
    var enabled: Boolean = getenv(NATIVE_ACCESSIBILITY_PATH_ENV) != null

    @Volatile
    var syncRequested: Boolean = false

    @Volatile
    var tree: SemanticsAccessibilityTree? = null
}

/**
 * Enables or disables publication of the desktop accessibility snapshot.
 * Linux AT-SPI and Windows UIA adapters consume the snapshot file configured
 * through [ACCESSIBILITY_PATH_ENV] and write actions to
 * [ACCESSIBILITY_ACTION_PATH_ENV]; actions are polled on the SDL loop.
 */
fun setNativeDesktopAccessibilityEnabled(enabled: Boolean) {
    NativeDesktopAccessibilityRuntime.enabled = enabled
    if (enabled) {
        NativeDesktopAccessibilityRuntime.syncRequested = true
        SdlApplication.activeInstance?.requestAccessibilitySync()
    }
}

/** Dispatches an accessibility action on the active native desktop composition thread. */
fun dispatchNativeDesktopAccessibilityAction(actionCode: Int, nodeId: Long): Boolean {
    val textPath = getenv(NATIVE_ACCESSIBILITY_ACTION_TEXT_ENV)?.toKString()
    val text = textPath?.let { path ->
        val bytes = readNativeFile(path)
        remove(path)
        bytes?.decodeToString(throwOnInvalidSequence = true)
    }
    val action = nativeAccessibilityAction(actionCode, text) ?: return false
    return NativeDesktopAccessibilityRuntime.tree?.performAction(nodeId, action) == true
}

private fun nativeAccessibilityAction(actionCode: Int, text: String?): AccessibilityAction? = when (actionCode) {
    A11Y_ACTION_CLICK -> AccessibilityAction.Click
    A11Y_ACTION_LONG_CLICK -> AccessibilityAction.LongClick
    A11Y_ACTION_DISMISS -> AccessibilityAction.Dismiss
    A11Y_ACTION_COPY -> AccessibilityAction.Copy
    A11Y_ACTION_PASTE -> AccessibilityAction.Paste
    A11Y_ACTION_CUT -> AccessibilityAction.Cut
    A11Y_ACTION_SELECT_ALL -> AccessibilityAction.SelectAll
    A11Y_ACTION_IME_ACTION -> AccessibilityAction.ImeAction
    A11Y_ACTION_SET_TEXT -> text?.let { AccessibilityAction.SetText(it) }
    A11Y_ACTION_INSERT_TEXT -> text?.let { AccessibilityAction.InsertTextAtCursor(it) }
    A11Y_ACTION_FOCUS -> AccessibilityAction.Focus
    A11Y_ACTION_SCROLL_BY -> {
        val parts = text?.split(',')
        if (parts?.size != 2) null else {
            val x = parts[0].toFloatOrNull()
            val y = parts[1].toFloatOrNull()
            if (x == null || y == null) null else AccessibilityAction.ScrollBy(x, y)
        }
    }
    A11Y_ACTION_CUSTOM -> text?.let { AccessibilityAction.Custom(it) }
    else -> null
}

/**
 * Native desktop bridge shared by Linux and Windows Native targets.
 *
 * The retained tree is projected into the same compact binary snapshot used by
 * Android Native; a platform adapter (AT-SPI on Linux, UIA on Windows) mirrors
 * the snapshot into the system accessibility tree and writes action requests
 * back to the action file. Polling happens on the SDL frame loop, so actions
 * mutate the composition on its owning thread.
 */
internal open class NativeDesktopAccessibilityBridge : SdlAccessibilityBridge {
    private val delegate = InProcessSdlAccessibilityBridge()
    private var lastSnapshot: ByteArray? = null
    private var pollCountdown = 0

    override val requiresSync: Boolean get() = NativeDesktopAccessibilityRuntime.enabled

    override val inProcessTree get() = delegate.inProcessTree

    override fun consumeSyncRequest(): Boolean {
        val requested = NativeDesktopAccessibilityRuntime.syncRequested
        NativeDesktopAccessibilityRuntime.syncRequested = false
        return requested
    }

    override fun sync(root: SemanticsNode?, pixelWidth: Int, pixelHeight: Int) {
        delegate.sync(root, pixelWidth, pixelHeight)
        NativeDesktopAccessibilityRuntime.tree = delegate.inProcessTree
        if (!NativeDesktopAccessibilityRuntime.enabled) return
        val path = getenv(NATIVE_ACCESSIBILITY_PATH_ENV)?.toKString() ?: return
        val snapshot = AccessibilitySnapshot(
            pixelWidth = pixelWidth,
            pixelHeight = pixelHeight,
            root = root?.toAccessibilitySnapshot(),
        )
        val bytes = encodeAccessibilitySnapshot(snapshot)
        if (bytes.contentEquals(lastSnapshot)) return
        if (writeNativeSnapshot(path, bytes)) lastSnapshot = bytes
    }

    override fun setActionDispatcher(dispatcher: (() -> Unit) -> Unit) {
        delegate.setActionDispatcher(dispatcher)
    }

    override fun poll() {
        if (!NativeDesktopAccessibilityRuntime.enabled) return
        if (++pollCountdown < 4) return
        pollCountdown = 0
        val path = getenv(NATIVE_ACCESSIBILITY_ACTION_PATH_ENV)?.toKString() ?: return
        val bytes = readNativeFile(path) ?: return
        remove(path)
        val lines = bytes.decodeToString(throwOnInvalidSequence = true).trim().lines()
        if (lines.size < 2) return
        val actionCode = lines[0].trim().toIntOrNull() ?: return
        val nodeId = lines[1].trim().toLongOrNull() ?: return
        val text = lines.drop(2).joinToString("\n").takeIf { it.isNotEmpty() }
        val action = nativeAccessibilityAction(actionCode, text) ?: return
        val tree = NativeDesktopAccessibilityRuntime.tree ?: return
        tree.performAction(nodeId, action)
    }

    override fun close() {
        lastSnapshot = null
        NativeDesktopAccessibilityRuntime.syncRequested = false
        if (NativeDesktopAccessibilityRuntime.tree === delegate.inProcessTree) {
            NativeDesktopAccessibilityRuntime.tree = null
        }
        delegate.close()
    }
}

private fun writeNativeSnapshot(path: String, bytes: ByteArray): Boolean {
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

private fun readNativeFile(path: String): ByteArray? {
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
