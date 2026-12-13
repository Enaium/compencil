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

import java.io.File
import java.io.IOException

/**
 * Opens the JVM desktop HarfBuzz engine from the first supported system font.
 * The engine tries the remaining candidates as explicit shaping fallbacks.
 */
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val candidates = loadDesktopFontCandidates(System.getProperty("os.name"), System.getenv("SystemRoot")) { path ->
        try { File(path).readBytes() } catch (_: IOException) { null } catch (_: SecurityException) { null }
    }
    if (candidates.isEmpty()) null else HarfBuzzTextEngine(
        candidates.first(),
        candidates.drop(1),
        colorFontPath = loadDesktopColorFontPath(System.getProperty("os.name"), System.getenv("SystemRoot")),
    )
} catch (_: LinkageError) {
    null
}
