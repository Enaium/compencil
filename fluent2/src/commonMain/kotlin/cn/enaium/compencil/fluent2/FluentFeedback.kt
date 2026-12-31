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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.rememberRepeatingPhase
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.drawArc
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size

@Composable
fun ProgressBar(
    modifier: Modifier = Modifier,
    value: Float? = null,
    color: Color = FluentTheme.colors.brandBackground,
) {
    val colors = FluentTheme.colors
    val phase = if (value == null) rememberRepeatingPhase(1400) else null
    val animatedValue = animateFloatAsState(value?.coerceIn(0f, 1f) ?: 0f, ControlMotion)
    val trackColor = animateColorAsState(colors.neutralStroke2, ControlMotion)
    val barColor = animateColorAsState(color, ControlMotion)
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val radius = size.height * 0.5f
        val track = trackColor.value
        val bar = barColor.value
        drawRoundRect(Rect(0f, 0f, size.width, size.height), radius, track)
        val start: Float
        val end: Float
        if (value == null) {
            val t = ((phase?.value ?: 0f) + 0.25f) % 1f
            start = (1.35f * t - 0.35f).coerceAtLeast(0f)
            end = (1.35f * t).coerceAtMost(1f)
        } else {
            start = 0f
            end = animatedValue.value.coerceIn(0f, 1f)
        }
        if (end > start) {
            val left = size.width * (if (layoutDirection.isRtl) 1f - end else start)
            val right = size.width * (if (layoutDirection.isRtl) 1f - start else end)
            drawRoundRect(Rect(left, 0f, right, size.height), minOf(radius, (right - left) / 2f), bar)
        }
    }
}

@Composable
fun Spinner(
    modifier: Modifier = Modifier.size(24.dp),
    color: Color = FluentTheme.colors.brandBackground,
) {
    val colors = FluentTheme.colors
    val phase = rememberRepeatingPhase(1100)
    val trackColor = animateColorAsState(colors.neutralStroke2, ControlMotion)
    val arcColor = animateColorAsState(color, ControlMotion)
    Canvas(modifier) {
        val width = with(density) { 2.5f.dp.toPx() }
        val start = phase.value * 360f - 90f
        drawArc(start + 240f, 120f, trackColor.value, width)
        drawArc(start, 240f, arcColor.value, width)
    }
}

@Composable
fun CounterBadge(
    count: Int,
    modifier: Modifier = Modifier,
    max: Int = 99,
    backgroundColor: Color = FluentTheme.colors.brandBackground,
    contentColor: Color = FluentTheme.colors.onBrand,
) {
    val shape = RoundedCornerShape(8.dp)
    val text = if (count > max) "$max+" else count.toString()
    val background = animateColorAsState(backgroundColor, ControlMotion).value
    val content = animateColorAsState(contentColor, ControlMotion).value
    Box(
        modifier
            .height(16.dp)
            .clip(shape)
            .background(background)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, style = FluentTheme.typography.caption1)
    }
}

@Composable
fun Badge(
    modifier: Modifier = Modifier,
    color: Color = FluentTheme.colors.statusDangerForeground,
) {
    val fill = animateColorAsState(color, ControlMotion).value
    Box(modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(fill)) {}
}
