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
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.BlurEffect
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.TileMode
import cn.enaium.compencil.graphics.filtered
import cn.enaium.compencil.graphics.toGradientBrush
import cn.enaium.compencil.graphics.toImageBitmap
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.renderer.ShaderShapeCacheKey
import cn.enaium.compencil.renderer.rasterizeShaderShape
import org.khronos.webgl.Float32Array
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.set
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLVideoElement
import org.w3c.dom.ImageData
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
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
    private val temporaryMediaIds = ArrayList<Int>()
    private data class PathFlattenKey(val path: Path, val tolerance: Float)
    private data class FilteredLayerKey(
        val content: DisplayList,
        val filter: ImageFilter,
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val matrix: Matrix,
    )
    private val pathFlattenCache = LinkedHashMap<PathFlattenKey, List<FloatArray>>()
    private val filteredLayerCache = LinkedHashMap<FilteredLayerKey, ImageBitmap>()
    private var context: CanvasRenderingContext2D? = null
    private var software: SoftwareRenderer? = null
    private var imageData: ImageData? = null
    private var bytes: Uint8Array? = null

    fun render(list: DisplayList) {
        if (generation != gpu.generation) {
            textures.clear()
            pathFlattenCache.clear()
            filteredLayerCache.clear()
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
            val finished = gpu.finish()
            releaseTemporaryMedia()
            finished
        } catch (error: Throwable) {
            releaseTemporaryMedia()
            println("Compencil web GPU presentation failed: ${error.message}")
            gpu.abandon()
            false
        }
    }

    private fun releaseTemporaryMedia() {
        for (id in temporaryMediaIds) gpu.release(id)
        temporaryMediaIds.clear()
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
        raster.render(list.prepareWebExternalFrames())
        writeRgba(raster.pixels, bytes!!)
        ctx.putImageData(data, 0.0, 0.0)
        gpu.fallback("software")
    }

    fun close() {
        gpu.close()
        textures.clear()
        pathFlattenCache.clear()
        filteredLayerCache.clear()
    }

    private fun encode(
        list: DisplayList,
        initialMatrix: Matrix = Matrix.Identity,
        initialClip: Rect = Rect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat()),
    ) {
        val transforms = ArrayList<Matrix>()
        val opacities = ArrayList<Float>()
        val clips = ArrayList<Rect>()
        var clipBounds = initialClip
        var matrix = initialMatrix
        var opacity = 1f
        transform(matrix)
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
                    clips.add(clipBounds)
                    clipBounds = clipBounds.intersect(r)
                    gpu.clip(r.left, r.top, r.width, r.height, c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
                }
                is DrawCommand.PushClipPath -> {
                    val contours = flattenPath(command.path, flattenTolerance(matrix))
                    var minX = Float.POSITIVE_INFINITY
                    var minY = Float.POSITIVE_INFINITY
                    var maxX = Float.NEGATIVE_INFINITY
                    var maxY = Float.NEGATIVE_INFINITY
                    for (contour in contours) {
                        var i = 0
                        while (i < contour.size) {
                            val point = matrix.map(Offset(contour[i], contour[i + 1]))
                            if (point.x < minX) minX = point.x
                            if (point.y < minY) minY = point.y
                            if (point.x > maxX) maxX = point.x
                            if (point.y > maxY) maxY = point.y
                            i += 2
                        }
                    }
                    val hasBounds = minX <= maxX && minY <= maxY
                    clips.add(clipBounds)
                    clipBounds = if (hasBounds) {
                        clipBounds.intersect(Rect(minX, minY, maxX, maxY))
                    } else {
                        Rect(0f, 0f, 0f, 0f)
                    }
                    gpu.clipPath(
                        if (hasBounds) minX else 0f,
                        if (hasBounds) minY else 0f,
                        if (hasBounds) maxX - minX else 0f,
                        if (hasBounds) maxY - minY else 0f,
                        command.fillType == PathFillType.EvenOdd,
                    )
                    for (contour in contours) {
                        val count = contour.size / 2
                        if (count < 3) continue
                        for (index in 0 until count) {
                            val next = (index + 1) % count
                            val a = matrix.map(Offset(contour[index * 2], contour[index * 2 + 1]))
                            val b = matrix.map(Offset(contour[next * 2], contour[next * 2 + 1]))
                            if (a.x == b.x && a.y == b.y) continue
                            gpu.clipPathEdge(a.x, a.y, b.x, b.y)
                        }
                    }
                }
                is DrawCommand.DrawLayer -> encodeLayer(command, matrix, opacity, clipBounds)
                is DrawCommand.DrawBackdropBlur -> {
                    val bounds = command.bounds.transformedBounds(matrix)
                    if (!bounds.isEmpty) {
                        gpu.backdrop(
                            bounds.left, bounds.top, bounds.width, bounds.height,
                            command.sigmaX, command.sigmaY, tileIndex(command.tileMode),
                        )
                    }
                }
                DrawCommand.PopClip -> {
                    clipBounds = clips.removeLast()
                    gpu.popClip()
                }
                is DrawCommand.DrawRect -> {
                    gpu.blend(command.blendMode.webBlendCode())
                    val brush = command.brush.resolveShaderBrush()
                    if (brush is Brush.Shader) {
                        shaderShape(
                            command.rect,
                            command.alpha * opacity,
                            ShaderShapeCacheKey(brush.shader, Triple("rect", command.rect, brush)),
                        ) { drawRect(command.rect, brush) }
                    } else {
                        paint(brush, command.alpha * opacity)
                        rect(command.rect)
                    }
                }
                is DrawCommand.DrawRoundRect -> {
                    gpu.blend(command.blendMode.webBlendCode())
                    val brush = command.brush.resolveShaderBrush()
                    if (brush is Brush.Shader) {
                        shaderShape(
                            command.rect,
                            command.alpha * opacity,
                            ShaderShapeCacheKey(brush.shader, listOf("round", command.rect, command.cornerRadius, brush)),
                        ) {
                            drawRoundRect(command.rect, command.cornerRadius, brush)
                        }
                    } else {
                        paint(brush, command.alpha * opacity)
                        rect(command.rect, command.cornerRadius)
                    }
                }
                is DrawCommand.DrawCircle -> {
                    gpu.blend(command.blendMode.webBlendCode())
                    val brush = command.brush.resolveShaderBrush()
                    if (brush is Brush.Shader) {
                        val r = command.radius
                        shaderShape(
                            Rect(command.center.x - r, command.center.y - r, command.center.x + r, command.center.y + r),
                            command.alpha * opacity,
                            ShaderShapeCacheKey(brush.shader, listOf("circle", command.center, r, brush)),
                        ) { drawCircle(command.center, r, brush) }
                    } else {
                        paint(brush, command.alpha * opacity)
                        val r = command.radius
                        gpu.rect(command.center.x - r, command.center.y - r, 2 * r, 2 * r, r, r, r, r, 0f)
                    }
                }
                is DrawCommand.DrawBorder -> {
                    gpu.blend(command.blendMode.webBlendCode())
                    gpu.solid(command.color.toArgb(), command.alpha * opacity)
                    rect(command.rect, command.cornerRadius, command.width)
                }
                is DrawCommand.DrawLine -> {
                    gpu.blend(command.blendMode.webBlendCode())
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
                    gpu.blend(command.blendMode.webBlendCode())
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
                    gpu.blend(command.blendMode.webBlendCode())
                    val brush = command.brush.resolveShaderBrush()
                    if (brush is Brush.Shader) {
                        shaderShape(
                            command.path.bounds(),
                            command.alpha * opacity,
                            ShaderShapeCacheKey(
                                brush.shader,
                                listOf("path", command.path, command.fillType, brush),
                            ),
                        ) {
                            drawPath(command.path, brush, fillType = command.fillType)
                        }
                    } else {
                        gpu.beginPath()
                        for (contour in flattenPath(command.path, flattenTolerance(matrix))) {
                            var i = 0
                            while (i < contour.size) {
                                gpu.point(contour[i], contour[i + 1], i == 0)
                                i += 2
                            }
                        }
                        paint(brush, command.alpha * opacity)
                        gpu.fillPath(command.fillType == PathFillType.EvenOdd)
                    }
                }
                is DrawCommand.DrawText -> {
                    gpu.blend(command.blendMode.webBlendCode())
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
                    gpu.blend(command.blendMode.webBlendCode())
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
                is DrawCommand.DrawExternalFrame -> {
                    var mediaId: Int? = null
                    var mediaWidth = 0f
                    var mediaHeight = 0f
                    when (val payload = (command.frame.handle as? ExternalImageHandle.Custom)?.payload) {
                        is HTMLCanvasElement -> if (payload.width > 0 && payload.height > 0) {
                            val candidate = nextId++
                            if (gpu.uploadCanvas(candidate, payload.width, payload.height, payload)) {
                                temporaryMediaIds.add(candidate)
                                mediaId = candidate
                                mediaWidth = payload.width.toFloat()
                                mediaHeight = payload.height.toFloat()
                            } else gpu.release(candidate)
                        }
                        is HTMLImageElement -> if (payload.naturalWidth > 0 && payload.naturalHeight > 0) {
                            val candidate = nextId++
                            if (gpu.uploadImage(candidate, payload.naturalWidth, payload.naturalHeight, payload)) {
                                temporaryMediaIds.add(candidate)
                                mediaId = candidate
                                mediaWidth = payload.naturalWidth.toFloat()
                                mediaHeight = payload.naturalHeight.toFloat()
                            } else gpu.release(candidate)
                        }
                        is HTMLVideoElement -> if (payload.videoWidth > 0 && payload.videoHeight > 0) {
                            val candidate = nextId++
                            if (gpu.uploadVideo(candidate, payload.videoWidth, payload.videoHeight, payload)) {
                                temporaryMediaIds.add(candidate)
                                mediaId = candidate
                                mediaWidth = payload.videoWidth.toFloat()
                                mediaHeight = payload.videoHeight.toFloat()
                            } else gpu.release(candidate)
                        }
                        else -> Unit
                    }
                    val id = mediaId ?: run {
                        val bitmap = command.frame.toWebImageBitmap() ?: continue
                        mediaWidth = bitmap.width.toFloat()
                        mediaHeight = bitmap.height.toFloat()
                        texture(bitmap)
                    }
                    gpu.blend(command.blendMode.webBlendCode())
                    val w = mediaWidth
                    val h = mediaHeight
                    val bounds = Rect(0f, 0f, w, h)
                    val source = command.source?.intersect(bounds) ?: bounds
                    if (source.isEmpty) continue
                    val dst = command.destination
                    gpu.solid(Color.White.toArgb(), command.alpha * opacity)
                    gpu.image(id, dst.left, dst.top, dst.width, dst.height, source.left / w, source.top / h,
                        source.right / w, source.bottom / h, command.filterQuality.isLinear, false)
                }
            }
        }
    }

    private fun encodeLayer(command: DrawCommand.DrawLayer, matrix: Matrix, opacity: Float, clipBounds: Rect) {
        if (command.alpha <= 0f) return
        val alpha = command.alpha * opacity
        if (alpha <= 0f) return
        val filter = command.filter
        val rawBounds = command.bounds.transformedBounds(matrix)
        if (rawBounds.isEmpty) return
        val padding = layerPadding(filter)
        val allowed = clipBounds.inflate(padding.first.toFloat(), padding.second.toFloat())
        val renderBounds = rawBounds.inflate(padding.first.toFloat(), padding.second.toFloat()).intersect(allowed)
        if (renderBounds.isEmpty) return
        val left = floor(renderBounds.left).toInt()
        val top = floor(renderBounds.top).toInt()
        val right = ceil(renderBounds.right).toInt()
        val bottom = ceil(renderBounds.bottom).toInt()
        val width = right - left
        val height = bottom - top
        if (width <= 0 || height <= 0) return
        check(width <= gpu.limit && height <= gpu.limit) { "WebGPU layer target exceeds texture limits" }
        val plan = webLayerPlan(filter)
        if (plan != null) {
            val progressive = plan.progressive
            val blur = if (progressive == null) plan.blur else null
            val sigmaX = blur?.sigmaX ?: 0f
            val sigmaY = blur?.sigmaY ?: 0f
            val blurring = blur != null && (sigmaX > 0f || sigmaY > 0f)
            val tile = blur?.tileMode ?: progressive?.tileMode ?: TileMode.Clamp
            gpu.layerBegin(
                left.toFloat(), top.toFloat(), width.toFloat(), height.toFloat(),
                if (progressive != null) 0 else if (blurring) 1 else 0,
                sigmaX, sigmaY, tileIndex(tile), alpha,
            )
            if (progressive != null) encodeWebProgressive(gpu, progressive, width, height)
            val matrixValues = plan.matrix
            if (matrixValues != null) {
                val array = Float32Array(matrixValues.size)
                for (index in matrixValues.indices) array.set(index, matrixValues[index])
                gpu.layerMatrix(array)
            }
            if (plan.offsetX != 0f || plan.offsetY != 0f) {
                gpu.layerOffset(plan.offsetX, plan.offsetY)
            }
            encode(
                command.content,
                Matrix.translation(-left.toFloat(), -top.toFloat()) * matrix,
                Rect(0f, 0f, width.toFloat(), height.toFloat()),
            )
            gpu.layerBlend(command.blendMode.webBlendCode())
            gpu.layerEnd()
        } else {
            // Filters without a GPU pass (for example ProgressiveBlur or a
            // non-linear tint mode) are isolated on the CPU: the layer is
            // rasterized by the reference renderer, filtered, uploaded, and
            // composited on the GPU so the rest of the frame stays on GPU.
            val cpuFilter = filter ?: return
            val key = FilteredLayerKey(command.content, cpuFilter, left, top, width, height, matrix)
            val mutableContent = command.content.hasMutableImageContent()
            val cachedFiltered = if (mutableContent) null else filteredLayerCache.remove(key)
            val filtered = if (cachedFiltered != null) {
                filteredLayerCache[key] = cachedFiltered
                cachedFiltered
            } else {
                val raster = SoftwareRenderer(width, height)
                raster.render(
                    command.content.transformed(Matrix.translation(-left.toFloat(), -top.toFloat()) * matrix)
                        .prepareWebExternalFrames(),
                )
                val rendered = ImageBitmap(width, height, raster.pixels).filtered(cpuFilter, 1f)
                if (!mutableContent) {
                    if (filteredLayerCache.size >= 16) filteredLayerCache.remove(filteredLayerCache.keys.first())
                    filteredLayerCache[key] = rendered
                }
                rendered
            }
            val id = texture(filtered)
            transform(Matrix.Identity)
            gpu.blend(command.blendMode.webBlendCode())
            gpu.solid(Color.White.toArgb(), alpha)
            gpu.image(id, left.toFloat(), top.toFloat(), width.toFloat(), height.toFloat(), 0f, 0f, 1f, 1f, true, false)
            transform(matrix)
        }
    }

    private fun DisplayList.hasMutableImageContent(): Boolean {
        for (command in commands) {
            when (command) {
                is DrawCommand.DrawImage -> if (!command.image.isSealed) return true
                is DrawCommand.DrawExternalFrame -> {
                    val handle = command.frame.handle
                    if (handle !is cn.enaium.compencil.graphics.ExternalImageHandle.Cpu || !handle.image.isSealed) {
                        return true
                    }
                }
                is DrawCommand.DrawLayer -> if (command.content.hasMutableImageContent()) return true
                is DrawCommand.DrawRect -> if (command.brush !is Brush.Solid) return true
                is DrawCommand.DrawRoundRect -> if (command.brush !is Brush.Solid) return true
                is DrawCommand.DrawCircle -> if (command.brush !is Brush.Solid) return true
                is DrawCommand.DrawPath -> if (command.brush !is Brush.Solid) return true
                else -> Unit
            }
        }
        return false
    }

    private fun flattenTolerance(matrix: Matrix): Float {
        val scale = max(abs(matrix.a) + abs(matrix.c), abs(matrix.b) + abs(matrix.d)).coerceAtLeast(0.0001f)
        return 0.3f / scale
    }

    private fun blurPadding(sigma: Float): Int =
        if (sigma <= 0f) 0 else 2 * ceil(sigma * 1.5f).toInt().coerceAtLeast(1) + 1

    private fun layerPadding(filter: ImageFilter?): Pair<Int, Int> {
        fun forBlur(sigmaX: Float, sigmaY: Float, tile: TileMode): Pair<Int, Int> =
            if (tile != TileMode.Decal) 0 to 0 else blurPadding(sigmaX) to blurPadding(sigmaY)
        return when (filter) {
            null, is ImageFilter.Color -> 0 to 0
            is ImageFilter.Blur -> forBlur(filter.sigmaX, filter.sigmaY, filter.tileMode)
            is ImageFilter.Chain -> {
                val inner = layerPadding(filter.inner)
                val outer = layerPadding(filter.outer)
                (inner.first + outer.first) to (inner.second + outer.second)
            }
            is ImageFilter.ProgressiveBlur -> {
                val radius = when (val spec = filter.radiusSpec) {
                    is BlurRadiusSpec.Uniform -> spec.radius.value
                    is BlurRadiusSpec.LinearGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.VerticalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.HorizontalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.RadialGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                } * filter.density
                forBlur(radius, radius, filter.tileMode)
            }
            is BlurEffect -> {
                val blur = filter.toBlur(1f)
                forBlur(blur.sigmaX, blur.sigmaY, blur.tileMode)
            }
            else -> 0 to 0
        }
    }

    private class WebLayerPlan(
        val blur: ImageFilter.Blur?,
        val matrix: FloatArray?,
        val offsetX: Float,
        val offsetY: Float,
        val progressive: ImageFilter.ProgressiveBlur? = null,
    )

    private fun encodeWebProgressive(
        gpu: BrowserGpu,
        filter: ImageFilter.ProgressiveBlur,
        width: Int,
        height: Int,
    ) {
        val density = filter.density
        val spec = filter.radiusSpec
        val stops = when (spec) {
            is BlurRadiusSpec.LinearGradient -> spec.stops
            is BlurRadiusSpec.VerticalGradient -> spec.stops
            is BlurRadiusSpec.HorizontalGradient -> spec.stops
            is BlurRadiusSpec.RadialGradient -> spec.stops
            is BlurRadiusSpec.Uniform -> emptyList()
        }.sortedBy { it.fraction }
        val radius = when (spec) {
            is BlurRadiusSpec.Uniform -> spec.radius.value
            else -> stops.maxOfOrNull { it.radius.value } ?: 0f
        } * density
        val encodedStops = Float32Array(32)
        var count = 0
        if (spec is BlurRadiusSpec.Uniform) {
            encodedStops[0] = 0f
            encodedStops[1] = radius
            count = 1
        } else {
            for (stop in stops) {
                encodedStops[count * 2] = stop.fraction
                encodedStops[count * 2 + 1] = stop.radius.value * density
                count++
            }
        }
        val kind = when (spec) {
            is BlurRadiusSpec.Uniform -> 0
            is BlurRadiusSpec.LinearGradient -> 1
            is BlurRadiusSpec.VerticalGradient -> 2
            is BlurRadiusSpec.HorizontalGradient -> 3
            is BlurRadiusSpec.RadialGradient -> 4
        }
        var startX = 0f
        var startY = 0f
        var endX = 0f
        var endY = 0f
        var falloff = 0f
        when (spec) {
            is BlurRadiusSpec.LinearGradient -> {
                startX = spec.start.x.value * density
                startY = spec.start.y.value * density
                endX = spec.end.x.value * density
                endY = spec.end.y.value * density
            }
            is BlurRadiusSpec.RadialGradient -> {
                val centerX = if (spec.center.x.value.isNaN()) width / 2f else spec.center.x.value * density
                val centerY = if (spec.center.y.value.isNaN()) height / 2f else spec.center.y.value * density
                falloff = if (spec.fallOffRadius.value.isNaN()) {
                    minOf(width, height) / 2f
                } else {
                    spec.fallOffRadius.value * density
                }
                startX = centerX
                startY = centerY
            }
            else -> Unit
        }
        gpu.layerProgressive(
            kind, startX, startY, endX, endY, falloff,
            filter.grainIntensity, radius, encodedStops,
        )
    }

    private fun colorMatrixOf(filter: ColorFilter?): FloatArray? = when (filter) {
        null -> null
        is ColorFilter.Matrix -> filter.colorMatrix.values.copyOf()
        is ColorFilter.Tint -> if (filter.blendMode == BlendMode.SrcIn) {
            val color = filter.color
            floatArrayOf(
                0f, 0f, 0f, 0f, color.red / 255f,
                0f, 0f, 0f, 0f, color.green / 255f,
                0f, 0f, 0f, 0f, color.blue / 255f,
                0f, 0f, 0f, color.alphaFloat, 0f,
            )
        } else {
            null
        }
    }

    /** Multiplies two 4x5 color matrices, applying [inner] before [outer]. */
    private fun composeMatrices(outer: FloatArray?, inner: FloatArray?): FloatArray? {
        if (inner == null) return outer
        if (outer == null) return inner
        val result = FloatArray(20)
        for (row in 0 until 4) {
            for (column in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) sum += outer[row * 5 + k] * inner[k * 5 + column]
                result[row * 5 + column] = sum
            }
            var offset = outer[row * 5 + 4]
            for (k in 0 until 4) offset += outer[row * 5 + k] * inner[k * 5 + 4]
            result[row * 5 + 4] = offset
        }
        return result
    }

    /**
     * Reduces a filter tree to the pass order the web layer compositor
     * supports: optional blur, then a color matrix, then a pixel offset.
     */
    private fun webLayerPlan(filter: ImageFilter?): WebLayerPlan? {
        if (filter == null) return WebLayerPlan(null, null, 0f, 0f)
        return when (filter) {
            is ImageFilter.Blur -> WebLayerPlan(filter, null, 0f, 0f)
            is ImageFilter.ProgressiveBlur -> {
                if (!filter.density.isFinite() || filter.density <= 0f) return null
                if (!filter.grainIntensity.isFinite()) return null
                val spec = filter.radiusSpec
                val stops = when (spec) {
                    is BlurRadiusSpec.Uniform -> emptyList()
                    is BlurRadiusSpec.LinearGradient -> spec.stops
                    is BlurRadiusSpec.VerticalGradient -> spec.stops
                    is BlurRadiusSpec.HorizontalGradient -> spec.stops
                    is BlurRadiusSpec.RadialGradient -> spec.stops
                }
                if (spec !is BlurRadiusSpec.Uniform) {
                    if (stops.size !in 2..16) return null
                    if (stops.any {
                            !it.fraction.isFinite() || !it.radius.value.isFinite() || it.radius.value < 0f
                        }
                    ) return null
                    val sorted = stops.sortedBy { it.fraction }
                    if (sorted.zipWithNext().any { (left, right) ->
                            right.fraction - left.fraction <= 0.0001f
                        }
                    ) return null
                }
                val maxSigma = when (spec) {
                    is BlurRadiusSpec.Uniform -> spec.radius.value
                    is BlurRadiusSpec.LinearGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.VerticalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.HorizontalGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                    is BlurRadiusSpec.RadialGradient -> spec.stops.maxOfOrNull { it.radius.value } ?: 0f
                } * filter.density
                if (!maxSigma.isFinite() || maxSigma < 0f || maxSigma > 64f) return null
                if (spec is BlurRadiusSpec.Uniform && filter.grainIntensity <= 0f) {
                    WebLayerPlan(ImageFilter.Blur(maxSigma, maxSigma, filter.tileMode), null, 0f, 0f)
                } else {
                    WebLayerPlan(null, null, 0f, 0f, progressive = filter)
                }
            }
            is ImageFilter.Color -> {
                val matrix = colorMatrixOf(filter.colorFilter) ?: return null
                WebLayerPlan(null, matrix, 0f, 0f)
            }
            is ImageFilter.Offset -> WebLayerPlan(null, null, filter.offsetX, filter.offsetY)
            is ImageFilter.Chain -> {
                val outer = webLayerPlan(filter.outer) ?: return null
                val inner = webLayerPlan(filter.inner) ?: return null
                val outerBlur = outer.blur != null || outer.progressive != null
                val innerBlur = inner.blur != null || inner.progressive != null
                if (innerBlur && outerBlur) return null
                if (outerBlur &&
                    (inner.matrix != null || inner.offsetX != 0f || inner.offsetY != 0f)
                ) return null
                WebLayerPlan(
                    blur = outer.blur ?: inner.blur,
                    matrix = composeMatrices(outer.matrix, inner.matrix),
                    offsetX = inner.offsetX + outer.offsetX,
                    offsetY = inner.offsetY + outer.offsetY,
                    progressive = outer.progressive ?: inner.progressive,
                )
            }
            is BlurEffect -> {
                val converted = filter.toBlur(1f)
                WebLayerPlan(converted, null, 0f, 0f)
            }
            else -> null
        }
    }

    private fun tileIndex(tile: TileMode): Int = when (tile) {
        TileMode.Clamp -> 0
        TileMode.Repeat -> 1
        TileMode.Mirror -> 2
        TileMode.Decal -> 3
    }

    private fun Rect.transformedBounds(matrix: Matrix): Rect {
        val x0 = matrix.a * left + matrix.c * top + matrix.tx
        val y0 = matrix.b * left + matrix.d * top + matrix.ty
        val x1 = matrix.a * right + matrix.c * top + matrix.tx
        val y1 = matrix.b * right + matrix.d * top + matrix.ty
        val x2 = matrix.a * right + matrix.c * bottom + matrix.tx
        val y2 = matrix.b * right + matrix.d * bottom + matrix.ty
        val x3 = matrix.a * left + matrix.c * bottom + matrix.tx
        val y3 = matrix.b * left + matrix.d * bottom + matrix.ty
        return Rect(
            minOf(x0, x1, x2, x3),
            minOf(y0, y1, y2, y3),
            maxOf(x0, x1, x2, x3),
            maxOf(y0, y1, y2, y3),
        )
    }

    private fun flattenPath(path: Path, tolerance: Float): List<FloatArray> {
        val key = PathFlattenKey(path, tolerance)
        val cached = pathFlattenCache.remove(key)
        if (cached != null) {
            pathFlattenCache[key] = cached
            return cached
        }
        val contours = path.flatten(tolerance)
        if (pathFlattenCache.size >= 64) pathFlattenCache.remove(pathFlattenCache.keys.first())
        pathFlattenCache[key] = contours
        return contours
    }

    private fun rect(r: Rect, corners: CornerRadius = CornerRadius.Zero, border: Float = 0f) {
        val c = corners.clampedTo(r)
        gpu.rect(r.left, r.top, r.width, r.height, c.topLeft, c.topRight, c.bottomRight, c.bottomLeft, border)
    }

    private fun transform(m: Matrix) = gpu.transform(m.a, m.b, m.c, m.d, m.tx, m.ty)

    private fun shaderShape(
        bounds: Rect,
        alpha: Float,
        cacheKey: ShaderShapeCacheKey,
        draw: DisplayListBuilder.() -> Unit,
    ) {
        if (bounds.isEmpty || alpha <= 0f) return
        val rasterized = rasterizeShaderShape(bounds, cacheKey, draw)
        val destination = rasterized.destination
        gpu.solid(Color.White.toArgb(), alpha)
        gpu.image(
            texture(rasterized.image),
            destination.left,
            destination.top,
            destination.width,
            destination.height,
            0f,
            0f,
            1f,
            1f,
            true,
            false,
        )
    }

    private fun Brush.resolveShaderBrush(): Brush = if (this is Brush.Shader) toGradientBrush() else this

    private fun paint(brush: Brush, alpha: Float) {
        when (brush) {
            is Brush.Solid -> gpu.solid(brush.color.toArgb(), alpha)
            is Brush.Linear -> gradient(1, brush.start.x, brush.start.y, brush.end.x - brush.start.x, brush.end.y - brush.start.y,
                brush.colors, brush.stops, brush.tileMode, alpha)
            is Brush.Radial -> gradient(2, brush.center.x, brush.center.y, brush.radius, 0f, brush.colors, brush.stops, brush.tileMode, alpha)
            is Brush.Sweep -> gradient(3, brush.center.x, brush.center.y, brush.startAngleDegrees, 0f, brush.colors, brush.stops, brush.tileMode, alpha)
            // Shader brushes are rasterized into bounded images at the command
            // site before reaching paint().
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
        val uploadPixels = if (image.premultiplied) image.toStraight().pixels else image.pixels
        val rgba = Uint8Array(uploadPixels.size * 4)
        writeRgba(uploadPixels, rgba)
        if (!gpu.upload(id, image.width, image.height, rgba)) return id
        val item = if (cached != null) {
            image.pixels.copyInto(cached.snapshot)
            cached.frame = frame
            cached
        } else {
            Texture(id, image.pixels.copyOf(), frame).also { textures[image] = it }
        }
        return item.id
    }
}

/**
 * Numeric blend codes shared with `platform-web/gpu/{scene,webgl,webgpu}.js`.
 * Codes 0..15 are fixed-function blend states; 16..28 use the GPU blend shader.
 */
private fun BlendMode.webBlendCode(): Int = when (this) {
    BlendMode.SrcOver -> 0
    BlendMode.Clear -> 1
    BlendMode.Src -> 2
    BlendMode.Dst -> 3
    BlendMode.DstOver -> 4
    BlendMode.SrcIn -> 5
    BlendMode.DstIn -> 6
    BlendMode.SrcOut -> 7
    BlendMode.DstOut -> 8
    BlendMode.SrcAtop -> 9
    BlendMode.DstAtop -> 10
    BlendMode.Xor -> 11
    BlendMode.Plus -> 12
    BlendMode.Modulate -> 13
    BlendMode.Multiply -> 14
    BlendMode.Screen -> 15
    BlendMode.Overlay -> 16
    BlendMode.Darken -> 17
    BlendMode.Lighten -> 18
    BlendMode.ColorDodge -> 19
    BlendMode.ColorBurn -> 20
    BlendMode.HardLight -> 21
    BlendMode.SoftLight -> 22
    BlendMode.Difference -> 23
    BlendMode.Exclusion -> 24
    BlendMode.Hue -> 25
    BlendMode.Saturation -> 26
    BlendMode.Color -> 27
    BlendMode.Luminosity -> 28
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
