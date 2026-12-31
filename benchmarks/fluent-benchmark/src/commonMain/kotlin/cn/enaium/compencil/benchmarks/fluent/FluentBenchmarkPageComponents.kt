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

package cn.enaium.compencil.benchmarks.fluent

import cn.enaium.compencil.fluent2.Avatar
import cn.enaium.compencil.fluent2.FluentColorScheme
import cn.enaium.compencil.fluent2.Image as FluentImage
import cn.enaium.compencil.fluent2.FluentImageFit
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.ui.Modifier

@Composable
internal fun FluentBenchmarkAvatar(index: Int, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Avatar(
        name = "User ${index % 97}",
        modifier = modifier,
        size = size,
        image = BenchmarkImages.image(index),
    )
}

@Composable
internal fun FluentBenchmarkImage(index: Int, modifier: Modifier = Modifier) {
    FluentImage(
        image = BenchmarkImages.image(index),
        contentDescription = null,
        modifier = modifier,
        fit = FluentImageFit.Cover,
    )
}

@Composable
internal fun FluentCardProbe(counters: BenchmarkCompositionCounters) {
    SideEffect { counters.itemCompositions++ }
}

internal fun priceText(cents: Int): String = "$${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

internal fun accentColor(scheme: FluentColorScheme, index: Int): Color = when (index.mod(5)) {
    0 -> scheme.brandBackground
    1 -> scheme.statusSuccessBackground
    2 -> scheme.statusWarningBackground
    3 -> scheme.neutralBackground3
    else -> scheme.statusDangerBackground
}
