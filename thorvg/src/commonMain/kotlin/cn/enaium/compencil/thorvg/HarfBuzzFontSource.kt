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

import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight

/** Logical role of a desktop font face. */
internal enum class HarfBuzzFontCategory {
    /** Legacy or Android face list: preserve the caller-provided order. */
    DEFAULT,
    SANS,
    SERIF,
    MONOSPACE,
    CURSIVE,
    CJK,
    FALLBACK,
}

/**
 * One face inside a system or bundled font file. [index] selects a face in a
 * TTC collection; [weight] and [style] describe the selected face so variable
 * or static families can resolve real weight/style faces before synthesizing.
 */
internal data class HarfBuzzFontSource(
    val bytes: ByteArray,
    val index: Int = 0,
    val weight: FontWeight = FontWeight.Normal,
    val style: FontStyle = FontStyle.Normal,
    val family: String = "",
    val weightAxisValues: Map<Int, Float> = emptyMap(),
    val category: HarfBuzzFontCategory = HarfBuzzFontCategory.DEFAULT,
    val scriptTags: Set<String> = emptySet(),
)

/**
 * A font file that is read only when text actually needs its glyphs. Linux
 * discovery uses these to keep startup independent of the number of installed
 * weights, CJK faces, and script fallbacks.
 */
internal data class LazyHarfBuzzFontSource(
    val path: String,
    val index: Int = 0,
    val weight: FontWeight = FontWeight.Normal,
    val style: FontStyle = FontStyle.Normal,
    val family: String = "",
    val category: HarfBuzzFontCategory = HarfBuzzFontCategory.FALLBACK,
    val scriptTags: Set<String> = emptySet(),
    /** Resolve a TTC face by name (for example "CJK SC") before using [index]. */
    val preferredFaceName: String? = null,
)
