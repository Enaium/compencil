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

private val androidFontCandidates = listOf(
    "/system/fonts/Roboto-Regular.ttf",
    "/system/fonts/DroidSans.ttf",
    "/system/fonts/NotoSans-Regular.ttf",
    "/system/fonts/MiSansLatinVF.ttf",
    "/system/fonts/MiSansVF.ttf",
)

/**
 * Loads the platform's proportional system face through ThorVG.
 *
 * Android's font files are world-readable on production devices. A missing or
 * incompatible face returns null so the caller can fall back to the bitmap
 * engine instead of failing application startup.
 */
fun loadAndroidTextEngine(): ThorVgTextEngine? {
    for (path in androidFontCandidates) {
        val data = try {
            File(path).readBytes()
        } catch (_: IOException) {
            continue
        } catch (_: SecurityException) {
            continue
        }
        if (data.isEmpty()) continue
        try {
            return ThorVgTextEngine(data, "compencil-android")
        } catch (_: Throwable) {
            // Try the next system face. Some vendor variable fonts are unsupported.
        }
    }
    return null
}
