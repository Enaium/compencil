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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.CompositingStrategy
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.widthIn

private val CenteredPopupPositionProvider = PopupPositionProvider { _, window, _, popup ->
    IntOffset(
        (window.width - popup.width) / 2,
        (window.height - popup.height) / 2,
    )
}

/**
 * A modal Fluent 2 dialog with a 40% black scrim.
 *
 * The dialog is a window-level modal [Popup] with centered content and a
 * fade-and-scale enter transition. Clicking outside the content or pressing
 * Escape invokes [onDismissRequest].
 */
@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val appear = remember { AnimatableFloat(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, FluentEnterMotion)
    }
    val progress = appear.value
    Popup(
        popupPositionProvider = CenteredPopupPositionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            scrimAlpha = 0.4f,
            scrimAlphaState = progress,
            scrimColor = Color.Black,
        ),
    ) {
        Box(
            modifier.graphicsLayer {
                val value = progress.value.coerceIn(0f, 1f)
                alpha = value
                val dialogScale = 0.92f + 0.08f * value
                scaleX = dialogScale
                scaleY = dialogScale
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
        ) {
            content()
        }
    }
}

/** The 8dp-rounded Fluent dialog surface, capped at 600dp with 24dp viewport margins. */
@Composable
fun DialogSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(FluentTheme.radii.medium)
    Box(
        modifier.padding(horizontal = 24.dp)
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, colors.shadow)
            .clip(shape)
            .background(colors.neutralBackground1, shape),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.neutralForeground1) {
            content()
        }
    }
}

/** The padded content column of a Fluent dialog. */
@Composable
fun DialogBody(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.padding(24.dp),
        verticalArrangement = VerticalArrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
fun DialogTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = FluentTheme.colors.neutralForeground1,
        style = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun DialogContent(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = FluentTheme.colors.neutralForeground1,
        style = FluentTheme.typography.body1,
    )
}

@Composable
fun DialogContent(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTextStyle provides FluentTheme.typography.body1,
        LocalContentColor provides FluentTheme.colors.neutralForeground1,
        content = content,
    )
}

/** Right-aligned dialog actions with an 8dp gap. */
@Composable
fun DialogActions(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            content()
        }
    }
}
