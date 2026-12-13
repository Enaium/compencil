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

private val androidPrimaryFonts = listOf(
    "Roboto-Regular.ttf",
    "MiSansLatinVF.ttf",
    "MiSansVF.ttf",
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJKsc-Regular.otf",
    "DroidSansFallback.ttf",
)

private val androidFallbackFonts = listOf(
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJKsc-Regular.otf",
    "NotoNaskhArabic-Regular.ttf",
    "NotoNaskhArabicUI-Regular.ttf",
    "NotoSansDevanagari-VF.ttf",
    "NotoSansBengali-VF.ttf",
    "NotoSansTamil-VF.ttf",
    "DroidSansFallback.ttf",
)

/**
 * Opens a HarfBuzz text engine from Android system fonts. The platform Android
 * text engine remains the default backend because it also provides Typeface
 * weight, italic and full platform fallback; this loader is for applications
 * that want HarfBuzz shaping and HarfBuzz outline extraction on Android.
 */
fun loadAndroidHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val directory = File("/system/fonts")
    val available = directory.listFiles()?.associateBy { it.name } ?: emptyMap()
    fun read(name: String): ByteArray? {
        val file = available[name] ?: return null
        return try {
            file.readBytes().takeIf { it.isNotEmpty() }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    val (primaryName, primary) = androidPrimaryFonts
        .asSequence()
        .mapNotNull { name -> read(name)?.let { name to it } }
        .firstOrNull() ?: return null
    val fallbacks = androidFallbackFonts
        .asSequence()
        .filter { it != primaryName }
        .mapNotNull(::read)
        .toList()
    HarfBuzzTextEngine(primary, fallbacks)
} catch (_: LinkageError) {
    null
}
