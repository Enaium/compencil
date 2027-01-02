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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.NonRestartableComposable
import cn.enaium.compencil.runtime.GroupFreeComposable
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Painter
import cn.enaium.compencil.ui.imageResource as uiImageResource
import cn.enaium.compencil.ui.painterResource as uiPainterResource
import cn.enaium.compencil.ui.rememberVectorPainter
import cn.enaium.compencil.ui.AnimatedImage as UiAnimatedImage
import cn.enaium.compencil.ui.Image as UiImage

/** Foundation image for a [Painter]. */
@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Image(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    UiImage(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/** Foundation image for an [ImageBitmap]. */
@GroupFreeComposable
@NonRestartableComposable
@Composable
fun Image(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    UiImage(
        image = bitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/** Foundation image for an [ImageVector]. */
@Composable
fun Image(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    Image(
        painter = rememberVectorPainter(imageVector),
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/**
 * Foundation image for an encoded [ImageSource], including frame-animated
 * images registered through [cn.enaium.compencil.graphics.ImageDecoders].
 */
@Composable
fun AnimatedImage(
    source: ImageSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    width: Int? = null,
    height: Int? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    filterQuality: FilterQuality = FilterQuality.Low,
    colorFilter: ColorFilter? = null,
    clipToBounds: Boolean = true,
    iterations: Int = Int.MAX_VALUE,
    frame: Int? = null,
) {
    UiAnimatedImage(
        source = source,
        contentDescription = contentDescription,
        modifier = modifier,
        width = width,
        height = height,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        filterQuality = filterQuality,
        colorFilter = colorFilter,
        clipToBounds = clipToBounds,
        iterations = iterations,
        frame = frame,
    )
}

/** Returns the host-provided painter for [id], or an empty painter when absent. */
@Composable
fun painterResource(id: Int): Painter = uiPainterResource(id)

/** Returns the host-provided bitmap for [id], or null when absent. */
@Composable
fun imageResource(id: Int): ImageBitmap? = uiImageResource(id)
