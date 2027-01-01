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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.toImageBitmap
import kotlinx.browser.document
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLVideoElement

/**
 * Converts browser media sources carried by [ExternalImageHandle.Custom] into
 * the portable [ImageBitmap] consumed by the Web display-list encoder.
 *
 * WebGL textures and WebGPU textures can be wrapped by an application-provided
 * `ExternalImageProvider`; DOM canvas/image/video sources are handled directly.
 */
internal fun ExternalFrame.toWebImageBitmap(): ImageBitmap? {
    val custom = handle as? ExternalImageHandle.Custom ?: return toImageBitmap()
    when (val payload = custom.payload) {
        is HTMLCanvasElement -> {
            if (payload.width <= 0 || payload.height <= 0) return null
            return rasterize(payload.width, payload.height) { context, width, height ->
                context.drawImage(payload, 0.0, 0.0, width.toDouble(), height.toDouble())
            }
        }
        is HTMLImageElement -> {
            val width = payload.naturalWidth
            val height = payload.naturalHeight
            if (width <= 0 || height <= 0) return null
            return rasterize(width, height) { context, targetWidth, targetHeight ->
                context.drawImage(payload, 0.0, 0.0, targetWidth.toDouble(), targetHeight.toDouble())
            }
        }
        is HTMLVideoElement -> {
            val width = payload.videoWidth
            val height = payload.videoHeight
            if (width <= 0 || height <= 0) return null
            return rasterize(width, height) { context, targetWidth, targetHeight ->
                context.drawImage(payload, 0.0, 0.0, targetWidth.toDouble(), targetHeight.toDouble())
            }
        }
        else -> return toImageBitmap()
    }
}

/**
 * Rebuilds a display list for the software reference renderer, replacing
 * browser-media external frames with decoded CPU images. The common software
 * renderer cannot inspect DOM payloads directly.
 */
internal fun DisplayList.prepareWebExternalFrames(): DisplayList {
    val needsReplacement = commands.any { command ->
        if (command !is DrawCommand.DrawExternalFrame) return@any false
        val custom = command.frame.handle as? ExternalImageHandle.Custom ?: return@any false
        when (val payload = custom.payload) {
            is HTMLCanvasElement, is HTMLImageElement, is HTMLVideoElement -> true
            else -> false
        }
    }
    if (!needsReplacement) return this
    val out = DisplayListBuilder()
    for (command in commands) {
        when (command) {
            is DrawCommand.DrawRect -> out.drawRect(command.rect, command.brush, command.alpha, command.blendMode)
            is DrawCommand.DrawRoundRect -> out.drawRoundRect(
                command.rect, command.cornerRadius, command.brush, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawCircle -> out.drawCircle(
                command.center, command.radius, command.brush, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawPath -> out.drawPath(
                command.path, command.brush, command.alpha, command.fillType, command.blendMode,
            )
            is DrawCommand.DrawLine -> out.drawLine(
                command.from, command.to, command.color, command.width, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawBorder -> out.drawBorder(
                command.rect, command.cornerRadius, command.color, command.width, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawText -> out.drawText(
                command.origin, command.layout, command.color, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawImage -> out.drawImage(
                command.image, command.destination, command.source, command.alpha,
                command.filterQuality, command.blendMode,
            )
            is DrawCommand.DrawExternalFrame -> {
                val bitmap = command.frame.toWebImageBitmap()
                if (bitmap != null) {
                    out.drawImage(
                        bitmap, command.destination, command.source, command.alpha,
                        command.filterQuality, command.blendMode,
                    )
                }
            }
            is DrawCommand.DrawShadow -> out.drawShadow(
                command.rect, command.cornerRadius, command.color, command.blurRadius, command.spread,
                command.offsetX, command.offsetY, command.alpha, command.blendMode,
            )
            is DrawCommand.DrawBackdropBlur -> out.drawBackdropBlur(
                command.bounds, command.sigmaX, command.sigmaY, command.tileMode,
            )
            is DrawCommand.DrawLayer -> out.drawLayer(
                command.bounds, command.content.prepareWebExternalFrames(), command.filter,
                command.alpha, command.blendMode,
            )
            is DrawCommand.PushClip -> out.pushClip(command.rect, command.cornerRadius)
            is DrawCommand.PushClipPath -> out.pushClipPath(command.path, command.fillType)
            DrawCommand.PopClip -> out.popClip()
            is DrawCommand.PushTransform -> out.pushTransform(command.matrix)
            DrawCommand.PopTransform -> out.popTransform()
            is DrawCommand.PushAlpha -> out.pushAlpha(command.alpha)
            DrawCommand.PopAlpha -> out.popAlpha()
        }
    }
    return out.build()
}

private inline fun rasterize(
    width: Int,
    height: Int,
    draw: (CanvasRenderingContext2D, Int, Int) -> Unit,
): ImageBitmap? {
    val canvas = document.createElement("canvas") as HTMLCanvasElement
    canvas.width = width
    canvas.height = height
    val context = canvas.getContext("2d") as? CanvasRenderingContext2D ?: return null
    context.imageSmoothingEnabled = true
    draw(context, width, height)
    val imageData = context.getImageData(0.0, 0.0, width.toDouble(), height.toDouble())
    val rgba = Uint8Array(imageData.data.buffer)
    val pixels = IntArray(width * height)
    for (index in pixels.indices) {
        val offset = index * 4
        val red = rgba[offset].toInt() and 0xFF
        val green = rgba[offset + 1].toInt() and 0xFF
        val blue = rgba[offset + 2].toInt() and 0xFF
        val alpha = rgba[offset + 3].toInt() and 0xFF
        pixels[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }
    return ImageBitmap(width, height, pixels)
}
