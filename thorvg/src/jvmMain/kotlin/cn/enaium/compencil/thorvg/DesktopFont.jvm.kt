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

/**
 * Opens the JVM desktop text engine. HarfBuzz supplies script shaping,
 * bidi ordering and platform font fallback; glyphs are rasterized into the
 * same coverage-mask contract as the other engines.
 */
fun loadDesktopTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine()

/**
 * Opens the JVM desktop text engine with an explicit BCP-47 locale for
 * locale-sensitive CJK face and HarfBuzz language selection.
 */
fun loadDesktopTextEngine(locale: String?): HarfBuzzTextEngine? =
    loadDesktopHarfBuzzTextEngine(locale)
