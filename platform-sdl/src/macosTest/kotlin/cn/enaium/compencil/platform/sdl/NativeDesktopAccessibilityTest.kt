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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsProperties
import cn.enaium.compencil.ui.SemanticsRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.getenv
import platform.posix.getpid
import platform.posix.remove
import platform.posix.setenv

class NativeDesktopAccessibilityTest {

    @Test
    fun snapshotFileAndPolledActionRoundTrip() {
        val directory = getenv("TMPDIR")?.toKString()?.trimEnd('/') ?: "/tmp"
        val pid = getpid()
        val snapshotPath = "$directory/compencil-a11y-$pid.bin"
        val actionPath = "$directory/compencil-a11y-$pid.action"
        setenv("COMPENCIL_ACCESSIBILITY_PATH", snapshotPath, 1)
        setenv("COMPENCIL_ACCESSIBILITY_ACTION_PATH", actionPath, 1)
        setNativeDesktopAccessibilityEnabled(true)
        val bridge = NativeDesktopAccessibilityBridge()
        try {
            var clicks = 0
            val button = SemanticsNode(
                "Button",
                Rect(4f, 8f, 44f, 28f),
                SemanticsProperties(role = SemanticsRole.Button, label = "Go", onClick = { clicks++ }),
                id = 7,
            )
            val root = SemanticsNode("Root", Rect(0f, 0f, 100f, 60f), SemanticsProperties(), listOf(button), id = 1)
            var dispatched = false
            bridge.setActionDispatcher { action ->
                dispatched = true
                action()
            }
            bridge.sync(root, 100, 60)
            val bytes = readBytes(snapshotPath)
            assertNotNull(bytes, "snapshot should be written")
            val snapshot = assertNotNull(decodeAccessibilitySnapshot(bytes))
            assertEquals(100, snapshot.pixelWidth)
            assertEquals(60, snapshot.pixelHeight)
            assertEquals(7, snapshot.root?.children?.single()?.id)

            writeBytes(actionPath, "1\n7\n")
            repeat(4) { bridge.poll() }
            assertEquals(1, clicks)
            assertEquals(true, dispatched)
        } finally {
            bridge.close()
            setNativeDesktopAccessibilityEnabled(false)
            remove(snapshotPath)
            remove(actionPath)
        }
    }

    private fun readBytes(path: String): ByteArray? {
        val file = fopen(path, "rb") ?: return null
        try {
            return generateSequence {
                val byte = platform.posix.fgetc(file)
                if (byte < 0) null else byte.toByte()
            }.toList().toByteArray()
        } finally {
            fclose(file)
        }
    }

    private fun writeBytes(path: String, text: String) {
        val bytes = text.encodeToByteArray()
        val file = fopen(path, "wb") ?: error("Cannot open $path")
        try {
            bytes.usePinned { pinned ->
                fwrite(pinned.addressOf(0), 1u, bytes.size.toULong(), file)
            }
        } finally {
            fclose(file)
        }
    }
}
