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

package cn.enaium.compencil.material3

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.ReadOnlyComposable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.shadow

data class CardColors(
    val containerColor: Color,
    val contentColor: Color,
)

internal val ColorScheme.resolvedCardColors: CardColors
    get() = cachedCardColors ?: CardColors(surfaceVariant, onSurface).also { cachedCardColors = it }

internal val ColorScheme.resolvedElevatedCardColors: CardColors
    get() = cachedElevatedCardColors ?: CardColors(surfaceContainerHigh, onSurface).also {
        cachedElevatedCardColors = it
    }

internal val ColorScheme.resolvedOutlinedCardColors: CardColors
    get() = cachedOutlinedCardColors ?: CardColors(surface, onSurface).also { cachedOutlinedCardColors = it }

internal val defaultCardColors: CardColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedCardColors

internal val defaultElevatedCardColors: CardColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedElevatedCardColors

internal val defaultOutlinedCardColors: CardColors
    @Composable @ReadOnlyComposable get() = LocalColorScheme.current.resolvedOutlinedCardColors

object CardDefaults {

    @Composable
    fun cardColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ): CardColors = CardColors(containerColor, contentColor)

    @Composable
    fun elevatedCardColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ): CardColors = CardColors(containerColor, contentColor)

    @Composable
    fun outlinedCardColors(
        containerColor: Color = MaterialTheme.colorScheme.surface,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ): CardColors = CardColors(containerColor, contentColor)

    val defaultElevation: Dp = 1.dp

    val elevatedElevation: Dp = 4.dp
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: CardColors = defaultCardColors,
    elevation: Dp = CardDefaults.defaultElevation,
    content: @Composable () -> Unit,
) {
    val animatedElevation = animateDpAsState(elevation, ControlMotion).value
    val container = animateColorAsState(colors.containerColor, ControlMotion).value
    val contentColor = animateColorAsState(colors.contentColor, ControlMotion).value
    Box(
        modifier
            .shadow(animatedElevation, shape)
            .clip(shape)
            .background(container, shape),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun ElevatedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: CardColors = defaultElevatedCardColors,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = CardDefaults.elevatedElevation,
        content = content,
    )
}

@Composable
fun OutlinedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: CardColors = defaultOutlinedCardColors,
    content: @Composable () -> Unit,
) {
    val container = animateColorAsState(colors.containerColor, ControlMotion).value
    val contentColor = animateColorAsState(colors.contentColor, ControlMotion).value
    val borderColor = animateColorAsState(MaterialTheme.colorScheme.outlineVariant, ControlMotion).value
    Box(
        modifier
            .clip(shape)
            .background(container, shape)
            .border(1.dp, borderColor, shape),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
