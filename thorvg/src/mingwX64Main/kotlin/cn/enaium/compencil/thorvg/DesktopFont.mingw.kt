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

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.cinterop.wcstr
import platform.posix._wfopen
import platform.posix._wgetenv

@OptIn(ExperimentalForeignApi::class)
actual fun loadDesktopTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine()

@OptIn(ExperimentalForeignApi::class)
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val windowsDirectory = _wgetenv("SystemRoot".wcstr)?.toKString()
    val fonts = loadDesktopFontData("Windows", windowsDirectory) { path ->
        readFont(_wfopen(path.wcstr, "rb".wcstr))
    }
    fonts?.let {
        HarfBuzzTextEngine(
            it.faceSources,
            colorFontPath = loadDesktopColorFontPath("Windows", windowsDirectory),
            italicSource = it.italicSource,
            monospaceSource = it.monospaceSource,
        )
    }
} catch (_: Exception) {
    null
}
