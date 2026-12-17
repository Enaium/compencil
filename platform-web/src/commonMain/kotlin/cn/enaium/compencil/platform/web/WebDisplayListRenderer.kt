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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.renderer.SoftwareRenderer
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.set
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.ImageData
import kotlin.math.hypot
import kotlin.math.roundToInt

/** WebGPU falls back to WebGL2, then to the CPU reference renderer. */
enum class WebRenderBackend { WebGPU, WebGL2, Software }

internal class WebDisplayListRenderer(private val canvas: HTMLCanvasElement, backend: WebRenderBackend) {
    private val gpu = openBrowserGpu(canvas, backend.name)
    private var generation = -1
    private var frame = 0L
    private var nextId = 1
    private class Texture(val id: Int, val snapshot: IntArray, var frame: Long)
    private val textures = mutableMapOf<ImageBitmap, Texture>()
    private var context: CanvasRenderingContext2D? = null
    private var software: SoftwareRenderer? = null
    private var imageData: ImageData? = null
    private var bytes: Uint8Array? = null

    fun render(list: DisplayList) {
        if (generation != gpu.generation) {
            textures.clear()
            nextId = 1
            generation = gpu.generation
        }
        if (gpu.begin(canvas.width, canvas.height) && renderGpu(list)) {
            software = null
            imageData = null
            bytes = null
            return
        }
        // Keep a usable surface when the GPU is unavailable or permanently
        // lost. The reference renderer implements backdrop blur and layers.
        renderSoftware(list)
    }

    private fun renderGpu(list: DisplayList): Boolean {
        if (list.commands.any {
                it is DrawCommand.PushClipPath || it is DrawCommand.DrawLayer || usesShaderBrush(it)
            }) return false
        return try {
            frame++
            encode(list)
            val iterator = textures.values.iterator()
            while (iterator.hasNext()) {
                val texture = iterator.next()
                if (texture.frame != frame) {
                    gpu.release(texture.id)
                    iterator.remove()
                }
            }
            gpu.finish()
        } catch (error: Throwable) {
            println("Compencil web GPU presentation failed: ${error.message}")
            gpu.abandon()
            false
        }
    }

    private fun renderSoftware(list: DisplayList) {
        val ctx = context ?: (canvas.getContext("2d") as? CanvasRenderingContext2D)?.also { context = it }
        if (ctx == null) {
            gpu.fallback("unavailable")
            return
        }
        val raster = software ?: SoftwareRenderer(canvas.width, canvas.height).also { software = it }
        raster.resize(canvas.width, canvas.height)
        val data = imageData?.takeIf { it.width == canvas.width && it.height == canvas.height }
            ?: ctx.createImageData(canvas.width.toDouble(), canvas.height.toDouble()).also {
                imageData = it
                bytes = Uint8Array(it.data.buffer)
            }
        raster.render(list)
        writeRgba(raster.pixels, bytes!!)
        ctx.putImageData(data, 0.0, 0.0)
        gpu.fallback("software")
    }

    fun close() {
        gpu.close()
        textures.clear()
    }

    private fun encode(list: DisplayList) {
        val transforms = ArrayList<Matrix>()
        val opacities = ArrayList<Float>()
        var matrix = Matrix.Identity
        var opacity = 1f
        for (command in list.commands) {
            when (command) {
                is DrawCommand.PushTransform -> {
                    transforms.add(matrix)
                    matrix *= command.matrix
                    transform(matrix)
                }
                DrawCommand.PopTransform -> {
                    matrix = transforms.removeLast()
                    transform(matrix)
                }
                is DrawCommand.PushAlpha -> { opacities.add(opacity); opacity *= command.alpha }
                DrawCommand.PopAlpha -> opacity = opacities.removeLast()
                is DrawCommand.PushClip -> {
                    val r = command.rect.transformedBounds(matrix)
                    val scale = hypot(matrix.a, matrix.b)
                    val c = command.cornerRadius.scaled(scale).clampedTo(r)
                    gpu.clip(r.left, r.top, r.width, r.height, c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
                }
                is DrawCommand.PushClipPath -> Unit
                is DrawCommand.DrawLayer -> Unit
                is DrawCommand.DrawBackdropBlur -> gpu.backdrop(
                    command.bounds.left, command.bounds.top,
                    command.bounds.width, command.bounds.height,
                    kotlin.math.max(command.sigmaX, command.sigmaY),
                )
                DrawCommand.PopClip -> gpu.popClip()
                is DrawCommand.DrawRect -> {
                    paint(command.brush, command.alpha * opacity)
                    rect(command.rect)
                }
                is DrawCommand.DrawRoundRect -> {
                    paint(command.brush, command.alpha * opacity)
                    rect(command.rect, command.cornerRadius)
                }
                is DrawCommand.DrawCircle -> {
                    paint(command.brush, command.alpha * opacity)
                    val r = command.radius
                    gpu.rect(command.center.x - r, command.center.y - r, 2 * r, 2 * r, r, r, r, r, 0f)
                }
                is DrawCommand.DrawBorder -> {
                    gpu.solid(command.color.toArgb(), command.alpha * opacity)
                    rect(command.rect, command.cornerRadius, command.width)
                }
                is DrawCommand.DrawLine -> {
                    val dx = command.to.x - command.from.x
                    val dy = command.to.y - command.from.y
                    val length = hypot(dx, dy)
                    gpu.solid(command.color.toArgb(), command.alpha * opacity)
                    if (length > 0f) {
                        transform(matrix * Matrix(dx / length, dy / length, -dy / length, dx / length, command.from.x, command.from.y))
                        gpu.rect(0f, -command.width / 2, length, command.width, 0f, 0f, 0f, 0f, 0f)
                        transform(matrix)
                    } else {
                        val r = command.width / 2
                        gpu.rect(command.from.x - r, command.from.y - r, 2 * r, 2 * r, r, r, r, r, 0f)
                    }
                }
                is DrawCommand.DrawShadow -> {
                    for (layer in 5 downTo 1) {
                        val f = layer / 6f
                        val inflate = command.spread + command.blurRadius * f
                        val corners = command.cornerRadius
                        gpu.solid(command.color.toArgb(), command.alpha * opacity * (1f - f) * 0.35f)
                        rect(command.rect.inflate(inflate, inflate).translate(command.offsetX, command.offsetY),
                            CornerRadius(corners.topLeft + inflate, corners.topRight + inflate, corners.bottomRight + inflate, corners.bottomLeft + inflate))
                    }
                }
                is DrawCommand.DrawPath -> {
                    gpu.beginPath()
                    for (contour in command.path.flatten(0.3f)) {
                        var i = 0
                        while (i < contour.size) {
                            gpu.point(contour[i], contour[i + 1], i == 0)
                            i += 2
                        }
                    }
                    paint(command.brush, command.alpha * opacity)
                    gpu.fillPath(command.fillType == PathFillType.EvenOdd)
                }
                is DrawCommand.DrawText -> {
                    gpu.solid(command.color.toArgb(), command.alpha * opacity)
                    val layout = command.layout
                    val mask = layout.mask
                    val x = command.origin.x.roundToInt().toFloat()
                    val y = command.origin.y.roundToInt().toFloat()
                    gpu.image(texture(mask), x, y, mask.width.toFloat(), mask.height.toFloat(), 0f, 0f, 1f, 1f, false, true)
                    if (layout.decoration != TextDecoration.None) for (line in layout.lines) {
                        val dy = if (layout.decoration == TextDecoration.Underline) 2f else -layout.lineHeight / 3f
                        gpu.rect(x + line.left, y + line.baseline + dy, line.width.toFloat(), maxOf(1f, layout.lineHeight / 14f), 0f, 0f, 0f, 0f, 0f)
                    }
                }
                is DrawCommand.DrawImage -> {
                    val bitmap = command.image
                    val w = bitmap.width.toFloat()
                    val h = bitmap.height.toFloat()
                    val bounds = Rect(0f, 0f, w, h)
                    val source = command.source?.intersect(bounds) ?: bounds
                    if (source.isEmpty) continue
                    val dst = command.destination
                    gpu.solid(Color.White.toArgb(), command.alpha * opacity)
                    gpu.image(texture(bitmap), dst.left, dst.top, dst.width, dst.height, source.left / w, source.top / h,
                        source.right / w, source.bottom / h, command.filterQuality.isLinear, false)
                }
            }
        }
    }

    private fun Rect.transformedBounds(matrix: Matrix): Rect {
        val points = listOf(
            matrix.map(Offset(left, top)),
            matrix.map(Offset(right, top)),
            matrix.map(Offset(right, bottom)),
            matrix.map(Offset(left, bottom)),
        )
        val minX = points.minOf { it.x }
        val minY = points.minOf { it.y }
        val maxX = points.maxOf { it.x }
        val maxY = points.maxOf { it.y }
        return Rect(minX, minY, maxX, maxY)
    }

    private fun rect(r: Rect, corners: CornerRadius = CornerRadius.Zero, border: Float = 0f) {
        val c = corners.clampedTo(r)
        gpu.rect(r.left, r.top, r.width, r.height, c.topLeft, c.topRight, c.bottomRight, c.bottomLeft, border)
    }

    private fun transform(m: Matrix) = gpu.transform(m.a, m.b, m.c, m.d, m.tx, m.ty)

    private fun usesShaderBrush(command: DrawCommand): Boolean = when (command) {
        is DrawCommand.DrawRect -> command.brush is Brush.Shader
        is DrawCommand.DrawRoundRect -> command.brush is Brush.Shader
        is DrawCommand.DrawCircle -> command.brush is Brush.Shader
        is DrawCommand.DrawPath -> command.brush is Brush.Shader
        else -> false
    }

    private fun paint(brush: Brush, alpha: Float) {
        when (brush) {
            is Brush.Solid -> gpu.solid(brush.color.toArgb(), alpha)
            is Brush.Linear -> gradient(1, brush.start.x, brush.start.y, brush.end.x - brush.start.x, brush.end.y - brush.start.y,
                brush.colors, brush.stops, brush.tileMode, alpha)
            is Brush.Radial -> gradient(2, brush.center.x, brush.center.y, brush.radius, 0f, brush.colors, brush.stops, brush.tileMode, alpha)
            is Brush.Sweep -> gradient(3, brush.center.x, brush.center.y, brush.startAngleDegrees, 0f, brush.colors, brush.stops, brush.tileMode, alpha)
            // Procedural brushes force renderGpu to fall back to the CPU renderer.
            is Brush.Shader -> gpu.solid(brush.shader.colorAt(0f, 0f).toArgb(), alpha)
        }
    }

    private fun gradient(kind: Int, x: Float, y: Float, dx: Float, dy: Float, colors: List<Color>, stops: List<Float>, tile: TileMode, alpha: Float) {
        val mode = when (tile) { TileMode.Repeat -> 1; TileMode.Mirror -> 2; else -> 0 }
        gpu.gradient(kind, x, y, dx, dy, mode, alpha)
        for (i in colors.indices) {
            val stop = if (stops.size == colors.size) stops[i] else i.toFloat() / maxOf(1, colors.lastIndex)
            gpu.stop(stop, colors[i].toArgb())
        }
    }

    private fun texture(image: ImageBitmap): Int {
        val cached = textures[image]
        if (cached != null && (cached.frame == frame || cached.snapshot.contentEquals(image.pixels))) {
            cached.frame = frame
            return cached.id
        }
        val id = cached?.id ?: nextId++
        val rgba = Uint8Array(image.pixels.size * 4)
        writeRgba(image.pixels, rgba)
        if (!gpu.upload(id, image.width, image.height, rgba)) return id
        val item = cached ?: Texture(id, IntArray(image.pixels.size), frame).also { textures[image] = it }
        image.pixels.copyInto(item.snapshot)
        item.frame = frame
        return id
    }
}

private fun writeRgba(pixels: IntArray, bytes: Uint8Array) {
    // A Uint8Array preserves channel values above 127 from signed Kotlin bytes.
    var i = 0
    for (pixel in pixels) {
        bytes.set(i++, (pixel ushr 16).toByte())
        bytes.set(i++, (pixel ushr 8).toByte())
        bytes.set(i++, pixel.toByte())
        bytes.set(i++, (pixel ushr 24).toByte())
    }
}
