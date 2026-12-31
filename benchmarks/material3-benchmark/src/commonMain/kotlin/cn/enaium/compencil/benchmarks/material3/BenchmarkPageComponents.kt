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

package cn.enaium.compencil.benchmarks.material3

import cn.enaium.compencil.foundation.Image as FoundationImage
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.material3.ColorScheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.size

@Composable
internal fun BenchmarkAvatar(index: Int, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    FoundationImage(
        bitmap = BenchmarkImages.image(index),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
        contentScale = ContentScale.Crop,
    )
}

@Composable
internal fun BenchmarkImage(index: Int, modifier: Modifier = Modifier) {
    FoundationImage(
        bitmap = BenchmarkImages.image(index),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

@Composable
internal fun BenchmarkCardProbe(counters: BenchmarkCompositionCounters) {
    SideEffect { counters.itemCompositions++ }
}

internal fun priceText(cents: Int): String = "$${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

internal fun accentColor(scheme: ColorScheme, index: Int): Color = when (index.mod(5)) {
    0 -> scheme.primaryContainer
    1 -> scheme.secondaryContainer
    2 -> scheme.tertiaryContainer
    3 -> scheme.surfaceVariant
    else -> scheme.errorContainer
}
