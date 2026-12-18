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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat

/**
 * Configures the off-screen area retained by a lazy layout. Items in the
 * ahead window are composed before they become visible; items in the behind
 * window stay composed after they leave the viewport.
 */
interface LazyLayoutCacheWindow {

    val isNonScrollCachingEnabled: Boolean get() = true

    fun Density.calculateAheadWindow(viewport: Int): Int = 0

    fun Density.calculateBehindWindow(viewport: Int): Int = 0
}

/** A [LazyLayoutCacheWindow] expressed as fixed dp margins. */
fun LazyLayoutCacheWindow(
    ahead: Dp = 0.dp,
    behind: Dp = 0.dp,
    isNonScrollCachingEnabled: Boolean = true,
): LazyLayoutCacheWindow = DpLazyLayoutCacheWindow(ahead, behind, isNonScrollCachingEnabled)

/** A [LazyLayoutCacheWindow] expressed as fractions of the viewport. */
fun LazyLayoutCacheWindow(
    aheadFraction: Float = 0f,
    behindFraction: Float = 0f,
    isNonScrollCachingEnabled: Boolean = true,
): LazyLayoutCacheWindow =
    FractionLazyLayoutCacheWindow(aheadFraction, behindFraction, isNonScrollCachingEnabled)

private class DpLazyLayoutCacheWindow(
    private val ahead: Dp,
    private val behind: Dp,
    override val isNonScrollCachingEnabled: Boolean,
) : LazyLayoutCacheWindow {
    override fun Density.calculateAheadWindow(viewport: Int): Int = ahead.roundToPx()
    override fun Density.calculateBehindWindow(viewport: Int): Int = behind.roundToPx()
    override fun equals(other: Any?): Boolean =
        other is DpLazyLayoutCacheWindow && other.ahead == ahead && other.behind == behind &&
            other.isNonScrollCachingEnabled == isNonScrollCachingEnabled
    override fun hashCode(): Int = (ahead.hashCode() * 31 + behind.hashCode()) * 31 + isNonScrollCachingEnabled.hashCode()
}

private class FractionLazyLayoutCacheWindow(
    private val aheadFraction: Float,
    private val behindFraction: Float,
    override val isNonScrollCachingEnabled: Boolean,
) : LazyLayoutCacheWindow {
    init {
        require(aheadFraction >= 0f && behindFraction >= 0f) { "Cache window fractions must be non-negative" }
    }
    override fun Density.calculateAheadWindow(viewport: Int): Int =
        (viewport * aheadFraction).roundToIntCompat()
    override fun Density.calculateBehindWindow(viewport: Int): Int =
        (viewport * behindFraction).roundToIntCompat()
    override fun equals(other: Any?): Boolean =
        other is FractionLazyLayoutCacheWindow && other.aheadFraction == aheadFraction &&
            other.behindFraction == behindFraction && other.isNonScrollCachingEnabled == isNonScrollCachingEnabled
    override fun hashCode(): Int =
        (aheadFraction.hashCode() * 31 + behindFraction.hashCode()) * 31 + isNonScrollCachingEnabled.hashCode()
}

/** The default cache window used when no explicit window is supplied. */
fun LazyLayoutCacheWindow(): LazyLayoutCacheWindow = DefaultLazyCacheWindow

/**
 * The default ahead window retained by the lazy layouts in this module.
 * Prefetch is enabled once the list has been scrolled, so initial page
 * composition stays limited to visible items.
 */
val DefaultLazyCacheWindow: LazyLayoutCacheWindow =
    LazyLayoutCacheWindow(aheadFraction = 0.5f, behindFraction = 0f, isNonScrollCachingEnabled = false)
