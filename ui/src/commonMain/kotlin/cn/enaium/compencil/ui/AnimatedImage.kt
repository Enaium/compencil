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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos

/**
 * Draws a static or frame-animated encoded image using the registered
 * [ImageDecoders]. Lottie decoders registered through ThorVG expose their
 * frame count and duration and play automatically on the frame clock.
 *
 * Pass an explicit [frame] to render a fixed frame, or set [iterations] to a
 * finite loop count. [width] and [height] override the decoded bitmap size;
 * otherwise the source's intrinsic dimensions are used.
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
    val decoder = remember(source) { ImageDecoders.lookup(source) }
    val info = remember(source, decoder) { decoder?.animationInfo(source) }
    val frameState = remember(source) { mutableStateOf(0) }
    val animations = frame == null && iterations > 0 &&
        info != null && info.frameCount > 1 && info.durationMillis > 0L
    if (animations) {
        LaunchedEffect(source, info, iterations) {
            var firstFrameNanos = Long.MIN_VALUE
            var last = -1
            while (true) {
                val now = withFrameNanos { it }
                if (firstFrameNanos == Long.MIN_VALUE) firstFrameNanos = now
                val elapsedMillis = (now - firstFrameNanos).coerceAtLeast(0L) / 1_000_000L
                val loop = elapsedMillis / info!!.durationMillis
                if (iterations != Int.MAX_VALUE && loop >= iterations) {
                    frameState.value = info.frameCount - 1
                    break
                }
                val within = elapsedMillis % info.durationMillis
                val index = ((within * info.frameCount) / info.durationMillis).toInt()
                    .coerceIn(0, info.frameCount - 1)
                if (index != last) {
                    frameState.value = index
                    last = index
                }
            }
        }
    }
    val frameIndex = frame ?: frameState.value
    val intrinsic = remember(source) { source.intrinsicSize() }
    val baseWidth = intrinsic?.width?.takeIf { it > 0 } ?: 64
    val baseHeight = intrinsic?.height?.takeIf { it > 0 } ?: 64
    val decodeWidth = width ?: if (height != null) {
        (height * baseWidth / baseHeight).coerceAtLeast(1)
    } else {
        baseWidth
    }
    val decodeHeight = height ?: if (width != null) {
        (width * baseHeight / baseWidth).coerceAtLeast(1)
    } else {
        baseHeight
    }
    val bitmap = remember(source, decoder, frameIndex, decodeWidth, decodeHeight) {
        (decoder ?: error("No ImageDecoder registered for ${source.formatName ?: "unknown"} image"))
            .decodeFrame(source, frameIndex, decodeWidth, decodeHeight)
    }
    Image(
        painter = BitmapPainter(bitmap),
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
