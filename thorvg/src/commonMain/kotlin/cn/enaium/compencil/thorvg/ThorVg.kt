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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.ImageAnimationInfo
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.thorvg.ThorVG
import cn.enaium.thorvg.TvgAnimation
import cn.enaium.thorvg.TvgCanvas
import cn.enaium.thorvg.TvgPicture
import cn.enaium.thorvg.TvgPixelBuffer
import cn.enaium.thorvg.TvgPoint
import cn.enaium.thorvg.TvgResult
import cn.enaium.thorvg.require
import kotlin.math.roundToInt

/**
 * A small ThorVG bridge for vector assets.
 *
 * ThorVG is used for SVG/Lottie and other vector resources, not as the UI
 * renderer itself. UI primitives continue to flow through Compencil's display
 * list so that every renderer can consume them.
 */
object ThorVg {

    /** Renders SVG bytes into an ARGB image of the requested size. */
    fun renderSvg(
        data: ByteArray,
        width: Int,
        height: Int,
        threads: Int = 0,
    ): ImageBitmap {
        require(width > 0 && height > 0) { "size must be positive" }
        return ThorVG.use(threads) {
            TvgPixelBuffer(width, height).use { buffer ->
                TvgCanvas.sw().use { canvas ->
                    canvas.setTarget(buffer).require("canvas.setTarget")
                    TvgPicture().use { picture ->
                        picture.loadData(data, "svg").require("picture.loadData")
                        picture.size = TvgPoint(width.toFloat(), height.toFloat())
                        canvas.add(picture).require("canvas.add")
                        canvas.update().require("canvas.update")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                    }
                    ImageBitmap(width, height, buffer.readPixels())
                }
            }
        }
    }

    /** Renders an SVG document into an ARGB image of the requested size. */
    fun renderSvg(
        svg: String,
        width: Int,
        height: Int,
        threads: Int = 0,
    ): ImageBitmap = renderSvg(svg.encodeToByteArray(), width, height, threads)


    /** Renders any ThorVG picture resource (SVG, PNG, JPEG, WebP, GIF or Lottie) into an ARGB bitmap. */
    fun renderPicture(
        data: ByteArray,
        width: Int,
        height: Int,
        mimeType: String? = null,
        resourcePath: String? = null,
        threads: Int = 0,
    ): ImageBitmap {
        require(width > 0 && height > 0) { "size must be positive" }
        return ThorVG.use(threads) {
            TvgPixelBuffer(width, height).use { buffer ->
                TvgCanvas.sw().use { canvas ->
                    canvas.setTarget(buffer).require("canvas.setTarget")
                    TvgPicture().use { picture ->
                        picture.loadData(data, mimeType, resourcePath).require("picture.loadData")
                        picture.size = TvgPoint(width.toFloat(), height.toFloat())
                        canvas.add(picture).require("canvas.add")
                        canvas.update().require("canvas.update")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                    }
                    ImageBitmap(width, height, buffer.readPixels())
                }
            }
        }
    }

    /** Registers a font for [ThorVgText]. Requires an initialized ThorVG engine. */
    fun loadFontData(name: String, data: ByteArray, mimeType: String = "ttf"): TvgResult =
        ThorVgText.loadFontData(name, data, mimeType)

    /** Registers a font file path for [ThorVgText]. */
    fun loadFont(path: String): TvgResult = ThorVgText.loadFont(path)

    /** Measures [text] with ThorVG's native text paint. */
    fun measureText(text: String, style: ThorVgTextStyle): ThorVgTextMetrics =
        ThorVgText.measure(text, style)

    /** Renders [text] with ThorVG's native text paint. */
    fun renderText(
        text: String,
        style: ThorVgTextStyle,
        width: Int,
        height: Int,
        threads: Int = 0,
    ): ImageBitmap = ThorVgText.render(text, style, width, height, threads)

    /** Renders an encoded PNG/JPEG image into an ARGB bitmap. */
    fun renderImage(data: ByteArray, width: Int, height: Int, format: String = "png", threads: Int = 0): ImageBitmap {
        require(width > 0 && height > 0) { "size must be positive" }
        return ThorVG.use(threads) {
            TvgPixelBuffer(width, height).use { buffer ->
                TvgCanvas.sw().use { canvas ->
                    canvas.setTarget(buffer).require("canvas.setTarget")
                    TvgPicture().use { picture ->
                        picture.loadData(data, format).require("picture.loadData")
                        picture.size = TvgPoint(width.toFloat(), height.toFloat())
                        canvas.add(picture).require("canvas.add")
                        canvas.update().require("canvas.update")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                    }
                    ImageBitmap(width, height, buffer.readPixels())
                }
            }
        }
    }

    /** Reads frame count and duration from a Lottie document. */
    fun lottieInfo(
        data: ByteArray,
        threads: Int = 0,
    ): ImageAnimationInfo {
        require(data.isNotEmpty()) { "Lottie data must not be empty" }
        return ThorVG.use(threads) {
            TvgAnimation.lottie().use { animation ->
                val picture = animation.picture as TvgPicture
                picture.loadData(data, "lottie").require("picture.loadData")
                val total = animation.totalFrame
                val duration = animation.duration
                val frameCount = if (total.isFinite() && total > 0f) {
                    total.roundToInt().coerceAtLeast(1)
                } else {
                    1
                }
                val durationMillis = if (duration.isFinite() && duration > 0f) {
                    (duration * 1000f).roundToInt().toLong().coerceAtLeast(1L)
                } else {
                    1L
                }
                ImageAnimationInfo(frameCount, durationMillis)
            }
        }
    }

    /** Renders Lottie JSON into an ARGB image of the requested size. */
    fun renderLottie(
        data: ByteArray,
        width: Int,
        height: Int,
        frame: Float = 0f,
        threads: Int = 0,
    ): ImageBitmap {
        require(width > 0 && height > 0) { "size must be positive" }
        return ThorVG.use(threads) {
            TvgAnimation.lottie().use { animation ->
                val picture = animation.picture as TvgPicture
                picture.loadData(data, "lottie").require("picture.loadData")
                picture.size = TvgPoint(width.toFloat(), height.toFloat())
                // ThorVG treats setting the already-current frame as a no-op error.
                if (frame != 0f) animation.frame = frame
                TvgPixelBuffer(width, height).use { buffer ->
                    TvgCanvas.sw().use { canvas ->
                        canvas.setTarget(buffer).require("canvas.setTarget")
                        canvas.add(picture).require("canvas.add")
                        canvas.update().require("canvas.update")
                        canvas.draw().require("canvas.draw")
                        canvas.sync().require("canvas.sync")
                        ImageBitmap(width, height, buffer.readPixels())
                    }
                }
            }
        }
    }
}
