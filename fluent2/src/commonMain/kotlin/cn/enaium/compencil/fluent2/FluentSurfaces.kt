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
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size

@Composable
fun Card(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val radii = FluentTheme.radii
    val shape = RoundedCornerShape(radii.small)
    val background = animateColorAsState(colors.neutralBackground1, ControlMotion).value
    Column(
        modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(background, shape)
            .padding(12.dp),
        verticalArrangement = VerticalArrangement.spacedBy(12.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.neutralForeground1) {
            content()
        }
    }
}

enum class FluentMessageBarIntent {
    Info,
    Success,
    Warning,
    Error,
}

@Composable
fun MessageBar(
    intent: FluentMessageBarIntent,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = FluentTheme.colors
    val (backgroundTarget, iconTarget, borderTarget) = when (intent) {
        FluentMessageBarIntent.Info -> Triple(colors.neutralBackground3, colors.brandForeground, colors.neutralStroke1)
        FluentMessageBarIntent.Success -> Triple(colors.statusSuccessBackground, colors.statusSuccessForeground, colors.statusSuccessBorder)
        FluentMessageBarIntent.Warning -> Triple(colors.statusWarningBackground, colors.statusWarningForeground, colors.statusWarningBorder)
        FluentMessageBarIntent.Error -> Triple(colors.statusDangerBackground, colors.statusDangerForeground, colors.statusDangerBorder)
    }
    val background = animateColorAsState(backgroundTarget, ControlMotion).value
    val iconColor = animateColorAsState(iconTarget, ControlMotion).value
    val border = animateColorAsState(borderTarget, ControlMotion).value
    val shape = RoundedCornerShape(FluentTheme.radii.small)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background, shape)
            .border(1.dp, border, shape)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.TopStart,
    ) {
        StatusIcon(intent, iconColor, background)
        CompositionLocalProvider(LocalContentColor provides colors.neutralForeground1, LocalTextStyle provides FluentTheme.typography.body1) {
            FlowRow(Modifier.weight(1f), horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                if (title != null) Text(title, style = FluentTheme.typography.body1Strong)
                content()
            }
        }
    }
}

@Composable
internal fun StatusIcon(intent: FluentMessageBarIntent, color: Color, background: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier.semantics { contentDescription = intent.name }) {
        val unit = size.width / 20f
        fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
        when (intent) {
            FluentMessageBarIntent.Info, FluentMessageBarIntent.Success -> drawCircle(point(10, 10), 8 * unit, color)
            FluentMessageBarIntent.Warning -> drawPath(Path().moveTo(10 * unit, 2 * unit)
                .lineTo(19 * unit, 17 * unit).lineTo(unit, 17 * unit).close(), color)
            FluentMessageBarIntent.Error -> drawPath(Path().moveTo(10 * unit, unit).lineTo(19 * unit, 10 * unit)
                .lineTo(10 * unit, 19 * unit).lineTo(unit, 10 * unit).close(), color)
        }
        fun line(x1: Int, y1: Int, x2: Int, y2: Int) = drawLine(point(x1, y1), point(x2, y2), background, 1.5f * unit)
        when (intent) {
            FluentMessageBarIntent.Info -> { drawCircle(point(10, 6), unit, background); line(10, 9, 10, 14) }
            FluentMessageBarIntent.Success -> { line(6, 10, 9, 13); line(9, 13, 14, 7) }
            FluentMessageBarIntent.Warning -> { line(10, 7, 10, 11); drawCircle(point(10, 14), unit, background) }
            FluentMessageBarIntent.Error -> { line(7, 7, 13, 13); line(13, 7, 7, 13) }
        }
    }
}

@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    image: ImageBitmap? = null,
) {
    val colors = FluentTheme.colors
    if (image != null) {
        Image(
            image = image,
            contentDescription = name,
            modifier = modifier.size(size).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.brandBackground),
            contentAlignment = Alignment.Center,
        ) {
            val initials = name.trim().split(' ').filter { it.isNotEmpty() }.take(2)
                .joinToString("") { it.first().uppercase() }
            Text(initials, color = colors.onBrand, style = FluentTheme.typography.body1Strong)
        }
    }
}

@Composable
fun Persona(
    name: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    avatar: @Composable () -> Unit = { Avatar(name, size = 32.dp) },
) {
    val colors = FluentTheme.colors
    Row(modifier, horizontalArrangement = HorizontalArrangement.spacedBy(8.dp), verticalAlignment = Alignment.Center) {
        avatar()
        Column {
            Text(name, style = FluentTheme.typography.body1, color = colors.neutralForeground1)
            if (secondaryText != null) {
                Text(secondaryText, style = FluentTheme.typography.caption1, color = colors.neutralForeground2)
            }
        }
    }
}

@Composable
fun Divider(
    modifier: Modifier = Modifier,
    color: Color = FluentTheme.colors.neutralStroke2,
) {
    val stroke = animateColorAsState(color, ControlMotion).value
    Box(modifier.fillMaxWidth().height(1.dp).background(stroke)) {}
}
