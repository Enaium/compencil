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

import cn.enaium.compencil.lifecycle.viewmodel.SavedState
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

internal const val AndroidSavedStatePathEnv = "COMPENCIL_SAVED_STATE_PATH"

/**
 * Reads and consumes the instance-state file prepared by
 * [CompencilNativeActivity]. Called by a sample's `SDL_main` before constructing
 * [SdlApplication].
 */
fun restoreAndroidSavedState(): SavedState? {
    val path = getenv(AndroidSavedStatePathEnv)?.toKString() ?: return null
    return runCatching {
        val bytes = readSavedStateFile(path) ?: return@runCatching null
        remove(path)
        SavedStateCodec.decode(bytes)
    }.getOrNull()
}

/**
 * Saves the active composition into the path exported by
 * [CompencilNativeActivity]. Called from the Activity's `onSaveInstanceState`
 * JNI entry point.
 */
fun saveActiveSdlStateToAndroidFile() {
    val path = getenv(AndroidSavedStatePathEnv)?.toKString() ?: return
    val app = SdlApplication.activeInstance ?: return
    app.latestSavedState()?.let { state ->
        runCatching { writeSavedStateFile(path, SavedStateCodec.encode(state)) }
    }
    app.requestSaveSavedState { state ->
        if (state != null) {
            runCatching { writeSavedStateFile(path, SavedStateCodec.encode(state)) }
        }
    }
}

private fun readSavedStateFile(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    try {
        if (fseek(file, 0.convert(), SEEK_END) != 0) return null
        val size = ftell(file)
        if (size <= 0 || size > Int.MAX_VALUE || fseek(file, 0.convert(), SEEK_SET) != 0) return null
        val bytes = ByteArray(size.toInt())
        val read = bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
        return if (read.toLong() == size.toLong()) bytes else null
    } finally {
        fclose(file)
    }
}

private fun writeSavedStateFile(path: String, bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return true
    val file = fopen(path, "wb") ?: return false
    try {
        val written = bytes.usePinned { fwrite(it.addressOf(0), 1.convert(), bytes.size.convert(), file) }
        return written.toLong() == bytes.size.toLong()
    } finally {
        fclose(file)
    }
}
