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

package cn.enaium.compencil.foundation.lazy.layout

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp

typealias LazyLayoutCacheWindow = cn.enaium.compencil.foundation.LazyLayoutCacheWindow

fun LazyLayoutCacheWindow(): LazyLayoutCacheWindow = cn.enaium.compencil.foundation.LazyLayoutCacheWindow()

fun LazyLayoutCacheWindow(
    ahead: Dp = 0.dp,
    behind: Dp = 0.dp,
    isNonScrollCachingEnabled: Boolean = true,
): LazyLayoutCacheWindow = cn.enaium.compencil.foundation.LazyLayoutCacheWindow(ahead, behind, isNonScrollCachingEnabled)

fun LazyLayoutCacheWindow(
    aheadFraction: Float = 0f,
    behindFraction: Float = 0f,
    isNonScrollCachingEnabled: Boolean = true,
): LazyLayoutCacheWindow = cn.enaium.compencil.foundation.LazyLayoutCacheWindow(
    aheadFraction, behindFraction, isNonScrollCachingEnabled,
)

object LazyListDefaults {
    fun cacheWindow(): LazyLayoutCacheWindow =
        cn.enaium.compencil.foundation.LazyLayoutCacheWindow(
            aheadFraction = 0.5f,
            behindFraction = 0f,
            isNonScrollCachingEnabled = true,
        )

    @cn.enaium.compencil.runtime.Composable
    fun cacheWindow(state: cn.enaium.compencil.foundation.LazyListState): LazyLayoutCacheWindow =
        cacheWindow()
}
