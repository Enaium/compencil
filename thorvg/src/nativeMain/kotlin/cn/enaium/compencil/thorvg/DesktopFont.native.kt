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

package cn.enaium.compencil.thorvg

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UnsafeNumber
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.posix.FILE
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell

/** Opens the first supported desktop system font. The caller owns the engine, or can use bitmap text on failure. */
expect fun loadDesktopTextEngine(): HarfBuzzTextEngine?

@OptIn(ExperimentalForeignApi::class, UnsafeNumber::class)
internal fun readFont(file: CPointer<FILE>?): ByteArray? {
    if (file == null) return null
    try {
        if (fseek(file, 0.convert(), SEEK_END) != 0) return null
        val size: Long = ftell(file).convert()
        if (size !in 1..Int.MAX_VALUE.toLong() || fseek(file, 0.convert(), SEEK_SET) != 0) return null
        val bytes = ByteArray(size.toInt())
        val count = bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
        return if (count.toLong() == size) bytes else null
    } finally {
        fclose(file)
    }
}
