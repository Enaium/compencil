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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.sampleBrush
import cn.enaium.compencil.graphics.toImageBitmap
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.renderer.Renderer
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLBlendMode
import cn.enaium.sdl.SDLColor
import cn.enaium.sdl.SDLFRect
import cn.enaium.sdl.SDLFloatPoint
import cn.enaium.sdl.SDLPixelFormat
import cn.enaium.sdl.SDLRect
import cn.enaium.sdl.SDLRenderer
import cn.enaium.sdl.SDLTexture
import cn.enaium.sdl.SDLTextureAccess
import cn.enaium.sdl.SDLVertex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Draws triangle geometry and textured glyphs into an existing SDL_Renderer supplied by the caller. */
class SdlDisplayListRenderer(
    private val renderer: SDLRenderer,
    private val clearColor: Color = Color.White,
) : Renderer {

    override val name: String = "SDL ${renderer.name ?: "renderer"}"

    override val width: Int get() = renderer.outputSize.x

    override val height: Int get() = renderer.outputSize.y

    private val alphaStack = ArrayList<Float>(4)

    private var alpha = 1f

    private val clipStack = ArrayList<Rect>(4)

    private var matrix = Matrix.Identity

    private val matrixStack = ArrayList<Matrix>(4)

    private val textTextures = LinkedHashMap<TextLayout, SDLTexture>()

    private val imageTextures = LinkedHashMap<ImageBitmap, SDLTexture>()
    private val imageSnapshots = HashMap<ImageBitmap, IntArray>()
    private var pathRaster: SoftwareRenderer? = null
    private var pathTexture: SDLTexture? = null
    private var pathTextureWidth = 0
    private var pathTextureHeight = 0
    private var pathBytes = ByteArray(0)

    init {
        renderer.blendMode = SDLBlendMode.BLEND
    }

    override fun resize(width: Int, height: Int) = Unit

    override fun render(displayList: DisplayList) {
        if (displayList.commands.any {
                it is DrawCommand.PushClipPath || it is DrawCommand.DrawLayer ||
                    it is DrawCommand.DrawBackdropBlur || it.usesShaderBrush() ||
                    it.usesNonDefaultBlendMode()
            }) {
            renderPathClips(displayList)
            return
        }
        warmTextMasks(displayList.textLayouts())
        renderer.setDrawColor(clearColor.red, clearColor.green, clearColor.blue, clearColor.alpha)
        renderer.clear()
        alpha = 1f
        matrix = Matrix.Identity
        alphaStack.clear()
        matrixStack.clear()
        clipStack.clear()
        renderer.clipRect = null
        for (command in displayList.commands) {
            when (command) {
                is DrawCommand.DrawRect -> drawRect(command.rect, command.brush, command.alpha)
                is DrawCommand.DrawRoundRect -> drawRoundRect(
                    command.rect, command.cornerRadius, command.brush, command.alpha,
                )
                is DrawCommand.DrawCircle -> drawCircle(
                    command.center, command.radius, command.brush, command.alpha,
                )
                is DrawCommand.DrawPath -> drawPath(command.path, command.brush, command.alpha)
                is DrawCommand.DrawLine -> drawLine(
                    command.from, command.to, command.color, command.width, command.alpha,
                )
                is DrawCommand.DrawBorder -> drawBorder(
                    command.rect, command.cornerRadius, command.color, command.width, command.alpha,
                )
                is DrawCommand.DrawText -> drawText(
                    command.origin, command.layout, command.color, command.alpha,
                )
                is DrawCommand.DrawImage -> drawImage(
                    command.image, command.source, command.destination, command.alpha,
                )
                is DrawCommand.DrawExternalFrame -> {
                    val image = decodePlatformExternalFrame(command.frame) ?: command.frame.toImageBitmap()
                    if (image != null) {
                        drawImage(image, command.source, command.destination, command.alpha)
                    }
                }
                is DrawCommand.DrawShadow -> drawShadow(
                    command.rect,
                    command.cornerRadius,
                    command.color,
                    command.blurRadius,
                    command.spread,
                    command.offsetX,
                    command.offsetY,
                    command.alpha,
                )
                is DrawCommand.PushClip -> pushClip(command.rect)
                is DrawCommand.PushClipPath -> Unit
                is DrawCommand.DrawLayer -> Unit
                is DrawCommand.DrawBackdropBlur -> Unit
                DrawCommand.PopClip -> popClip()
                is DrawCommand.PushTransform -> {
                    matrixStack.add(matrix)
                    matrix *= command.matrix
                }
                DrawCommand.PopTransform -> if (matrixStack.isNotEmpty()) {
                    matrix = matrixStack.removeAt(matrixStack.size - 1)
                }
                is DrawCommand.PushAlpha -> {
                    alphaStack.add(alpha)
                    alpha *= command.alpha
                }
                DrawCommand.PopAlpha -> if (alphaStack.isNotEmpty()) {
                    alpha = alphaStack.removeAt(alphaStack.size - 1)
                }
            }
        }
        renderer.clipRect = null
        alpha = 1f
        matrix = Matrix.Identity
    }

    override fun present() {
        renderer.present()
    }

    override fun close() {
        textTextures.values.forEach { it.close() }
        imageTextures.values.forEach { it.close() }
        textTextures.clear()
        imageTextures.clear()
        imageSnapshots.clear()
        pathTexture?.close()
        pathTexture = null
        pathRaster?.close()
        pathRaster = null
    }

    private fun DrawCommand.usesShaderBrush(): Boolean = when (this) {
        is DrawCommand.DrawRect -> brush is Brush.Shader
        is DrawCommand.DrawRoundRect -> brush is Brush.Shader
        is DrawCommand.DrawCircle -> brush is Brush.Shader
        is DrawCommand.DrawPath -> brush is Brush.Shader
        else -> false
    }

    private fun DrawCommand.usesNonDefaultBlendMode(): Boolean = when (this) {
        is DrawCommand.DrawRect -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawRoundRect -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawCircle -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawPath -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawLine -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawBorder -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawText -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawImage -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawExternalFrame -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawShadow -> blendMode != BlendMode.SrcOver
        is DrawCommand.DrawLayer -> blendMode != BlendMode.SrcOver
        else -> false
    }

    private fun renderPathClips(displayList: DisplayList) {
        val width = width
        val height = height
        if (width <= 0 || height <= 0) return
        val raster = pathRaster?.takeIf { it.width == width && it.height == height }
            ?: SoftwareRenderer(width, height, clearColor).also { pathRaster = it }
        raster.render(displayList)
        val texture = pathTexture?.takeIf {
            pathTextureWidth == width && pathTextureHeight == height
        } ?: run {
            pathTexture?.close()
            renderer.createTexture(SDLPixelFormat.ARGB8888, SDLTextureAccess.STREAMING, width, height).also {
                pathTexture = it
                pathTextureWidth = width
                pathTextureHeight = height
            }
        }
        if (pathBytes.size != raster.pixels.size * 4) pathBytes = ByteArray(raster.pixels.size * 4)
        var index = 0
        for (pixel in raster.pixels) {
            pathBytes[index++] = (pixel and 0xFF).toByte()
            pathBytes[index++] = ((pixel ushr 8) and 0xFF).toByte()
            pathBytes[index++] = ((pixel ushr 16) and 0xFF).toByte()
            pathBytes[index++] = ((pixel ushr 24) and 0xFF).toByte()
        }
        texture.update(null, pathBytes, width * 4)
        texture.blendMode = SDLBlendMode.BLEND
        renderer.renderTexture(texture, null, SDLFRect(0f, 0f, width.toFloat(), height.toFloat()))
    }

    private fun drawRect(rect: Rect, brush: Brush, commandAlpha: Float) {
        val transformed = transformRect(rect)
        val solid = brush as? Brush.Solid
        if (solid != null && matrix.isTranslationOnly()) {
            val color = withCoverage(solid.color, commandAlpha * alpha)
            renderer.setDrawColor(color.r, color.g, color.b, color.a)
            val clipped = transformed.intersectClipBounds() ?: return
            renderer.fillRect(
                clipped.left.toInt(),
                clipped.top.toInt(),
                max(1, clipped.width.toInt()),
                max(1, clipped.height.toInt()),
            )
            return
        }
        drawRounded(
            transformed,
            CornerRadius.Zero,
            brush,
            commandAlpha * alpha,
        )
    }

    private fun drawRoundRect(rect: Rect, corners: CornerRadius, brush: Brush, commandAlpha: Float) {
        drawRounded(transformRect(rect), corners, brush, commandAlpha * alpha)
    }

    private fun drawRounded(rect: Rect, corners: CornerRadius, brush: Brush, coverage: Float) {
        val clipped = rect.intersectClipBounds() ?: return
        if (clipped.isEmpty) return
        val radius = corners.clampedTo(rect)
        val vertices = ArrayList<SDLVertex>(64)
        val indices = ArrayList<Int>(128)
        val cx = rect.center.x
        val cy = rect.center.y
        vertices.add(vertex(cx, cy, brush, coverage))
        val points = roundedPerimeter(rect, radius)
        for (point in points) {
            vertices.add(vertex(point.x, point.y, brush, coverage))
        }
        for (index in 1 until points.size) {
            indices.add(0)
            indices.add(index)
            indices.add(index + 1)
        }
        indices.add(0)
        indices.add(points.size)
        indices.add(1)
        if (vertices.isNotEmpty()) {
            renderer.renderGeometry(null, vertices, indices.toIntArray())
        }
    }

    private fun roundedPerimeter(rect: Rect, radius: CornerRadius): List<Offset> {
        val points = ArrayList<Offset>(48)
        val segments = 8
        fun arc(cx: Float, cy: Float, r: Float, startDegrees: Float) {
            for (index in 0..segments) {
                val angle = (startDegrees + index * 90f / segments) * PI.toFloat() / 180f
                points.add(Offset(cx + r * cos(angle), cy + r * sin(angle)))
            }
        }
        if (radius.topLeft > 0f) {
            arc(rect.left + radius.topLeft, rect.top + radius.topLeft, radius.topLeft, 180f)
        } else {
            points.add(Offset(rect.left, rect.top))
        }
        if (radius.topRight > 0f) {
            arc(rect.right - radius.topRight, rect.top + radius.topRight, radius.topRight, 270f)
        } else {
            points.add(Offset(rect.right, rect.top))
        }
        if (radius.bottomRight > 0f) {
            arc(rect.right - radius.bottomRight, rect.bottom - radius.bottomRight, radius.bottomRight, 0f)
        } else {
            points.add(Offset(rect.right, rect.bottom))
        }
        if (radius.bottomLeft > 0f) {
            arc(rect.left + radius.bottomLeft, rect.bottom - radius.bottomLeft, radius.bottomLeft, 90f)
        } else {
            points.add(Offset(rect.left, rect.bottom))
        }
        return points
    }

    private fun drawCircle(center: Offset, radius: Float, brush: Brush, commandAlpha: Float) {
        val coverage = commandAlpha * alpha
        val mapped = matrix.map(center)
        val points = ArrayList<Offset>(34)
        val segments = 32
        val cx = mapped.x
        val cy = mapped.y
        for (index in 0 until segments) {
            val angle = index * 2f * PI.toFloat() / segments
            points.add(Offset(cx + radius * cos(angle), cy + radius * sin(angle)))
        }
        val vertices = ArrayList<SDLVertex>(segments + 1)
        vertices.add(vertex(cx, cy, brush, coverage))
        points.forEach { vertices.add(vertex(it.x, it.y, brush, coverage)) }
        val indices = IntArray(segments * 3)
        var cursor = 0
        for (index in 0 until segments) {
            indices[cursor++] = 0
            indices[cursor++] = index + 1
            indices[cursor++] = if (index == segments - 1) 1 else index + 2
        }
        renderer.renderGeometry(null, vertices, indices)
    }

    private fun drawPath(path: cn.enaium.compencil.graphics.Path, brush: Brush, commandAlpha: Float) {
        val polygons = path.flatten(0.4f)
        val coverage = commandAlpha * alpha
        for (polygon in polygons) {
            if (polygon.size < 6) continue
            var cx = 0f
            var cy = 0f
            val count = polygon.size / 2
            for (index in 0 until count) {
                val point = matrix.map(Offset(polygon[index * 2], polygon[index * 2 + 1]))
                cx += point.x
                cy += point.y
            }
            cx /= count
            cy /= count
            val vertices = ArrayList<SDLVertex>(count + 1)
            vertices.add(vertex(cx, cy, brush, coverage))
            for (index in 0 until count) {
                val point = matrix.map(Offset(polygon[index * 2], polygon[index * 2 + 1]))
                vertices.add(vertex(point.x, point.y, brush, coverage))
            }
            val indices = IntArray(count * 3)
            var cursor = 0
            for (index in 0 until count) {
                indices[cursor++] = 0
                indices[cursor++] = index + 1
                indices[cursor++] = if (index == count - 1) 1 else index + 2
            }
            renderer.renderGeometry(null, vertices, indices)
        }
    }

    private fun drawLine(from: Offset, to: Offset, color: Color, width: Float, commandAlpha: Float) {
        val start = matrix.map(from)
        val end = matrix.map(to)
        val dx = end.x - start.x
        val dy = end.y - start.y
        val length = kotlin.math.sqrt(dx * dx + dy * dy)
        if (length <= 0.001f) return
        val nx = -dy / length * width * 0.5f
        val ny = dx / length * width * 0.5f
        val coverage = commandAlpha * alpha
        val vertices = listOf(
            vertex(start.x + nx, start.y + ny, Brush.Solid(color), coverage),
            vertex(end.x + nx, end.y + ny, Brush.Solid(color), coverage),
            vertex(end.x - nx, end.y - ny, Brush.Solid(color), coverage),
            vertex(start.x - nx, start.y - ny, Brush.Solid(color), coverage),
        )
        renderer.renderGeometry(null, vertices, intArrayOf(0, 1, 2, 0, 2, 3))
    }

    private fun drawBorder(
        rect: Rect,
        corners: CornerRadius,
        color: Color,
        width: Float,
        commandAlpha: Float,
    ) {
        val mapped = transformRect(rect)
        val inner = Rect(
            mapped.left + width,
            mapped.top + width,
            mapped.right - width,
            mapped.bottom - width,
        )
        if (inner.isEmpty) return
        val coverage = commandAlpha * alpha
        val radius = corners.clampedTo(rect)
        val outerPoints = roundedPerimeter(mapped, radius)
        val innerRadius = CornerRadius(
            (radius.topLeft - width).coerceAtLeast(0f),
            (radius.topRight - width).coerceAtLeast(0f),
            (radius.bottomRight - width).coerceAtLeast(0f),
            (radius.bottomLeft - width).coerceAtLeast(0f),
        )
        val innerPoints = roundedPerimeter(inner, innerRadius)
        if (outerPoints.size != innerPoints.size) return
        val vertices = ArrayList<SDLVertex>(outerPoints.size * 2)
        for (point in outerPoints) vertices.add(vertex(point.x, point.y, Brush.Solid(color), coverage))
        for (point in innerPoints) vertices.add(vertex(point.x, point.y, Brush.Solid(color), coverage))
        val indices = ArrayList<Int>(outerPoints.size * 6)
        val n = outerPoints.size
        for (index in 0 until n) {
            val next = (index + 1) % n
            indices.add(index)
            indices.add(n + index)
            indices.add(n + next)
            indices.add(index)
            indices.add(n + next)
            indices.add(next)
        }
        renderer.renderGeometry(null, vertices, indices.toIntArray())
    }

    private fun drawText(origin: Offset, layout: TextLayout, color: Color, commandAlpha: Float) {
        val mask = layout.mask
        val texture = textTextures.getOrPut(layout) {
            createTexture(mask)
        }
        val drawn = matrix.map(origin)
        texture.colorMod = SDLColor(color.red, color.green, color.blue, 255)
        texture.alphaMod = (commandAlpha * alpha * (color.alpha / 255f) * 255f).toInt().coerceIn(0, 255)
        renderer.renderTexture(
            texture,
            null,
            SDLFRect(drawn.x, drawn.y, mask.width.toFloat(), mask.height.toFloat()),
        )
        if (layout.decoration != TextDecoration.None) {
            val thickness = max(1f, layout.lineHeight / 14f)
            layout.lines.forEach { line ->
                val y = when (layout.decoration) {
                    TextDecoration.Underline -> drawn.y + line.baseline + 2f
                    TextDecoration.LineThrough -> drawn.y + line.baseline - layout.lineHeight / 3f
                    TextDecoration.None -> return@forEach
                }
                drawRect(
                    Rect(drawn.x + line.left, y, drawn.x + line.left + line.width, y + thickness),
                    Brush.Solid(color),
                    commandAlpha,
                )
            }
        }
    }

    private fun drawImage(
        image: ImageBitmap,
        source: Rect?,
        destination: Rect,
        commandAlpha: Float,
    ) {
        val snapshot = imageSnapshots[image]
        val texture = imageTextures[image]?.takeIf { snapshot != null && snapshot.contentEquals(image.pixels) }
            ?: run {
                imageTextures.remove(image)?.close()
                createTexture(image).also {
                    imageTextures[image] = it
                    imageSnapshots[image] = image.pixels.copyOf()
                }
            }
        texture.alphaMod = (commandAlpha * alpha * 255f).toInt().coerceIn(0, 255)
        val src = source?.let { SDLFRect(it.left, it.top, it.width, it.height) }
        renderer.renderTexture(
            texture,
            src,
            SDLFRect(destination.left, destination.top, destination.width, destination.height),
        )
    }

    private fun drawShadow(
        rect: Rect,
        corners: CornerRadius,
        color: Color,
        blurRadius: Float,
        spread: Float,
        offsetX: Float,
        offsetY: Float,
        commandAlpha: Float,
    ) {
        val layers = 6
        for (layer in layers downTo 1) {
            val fraction = layer / layers.toFloat()
            val inflate = spread + blurRadius * fraction
            drawRounded(
                rect.inflate(inflate, inflate).translate(offsetX, offsetY),
                CornerRadius(
                    corners.topLeft + inflate,
                    corners.topRight + inflate,
                    corners.bottomRight + inflate,
                    corners.bottomLeft + inflate,
                ),
                Brush.Solid(color),
                commandAlpha * alpha * (1f - fraction) * 0.35f,
            )
        }
    }

    private fun pushClip(rect: Rect) {
        clipStack.add(transformRect(rect))
        val clipped = clipBounds()
        renderer.clipRect = SDLRect(
            clipped.left.toInt(),
            clipped.top.toInt(),
            max(0, clipped.width.toInt()),
            max(0, clipped.height.toInt()),
        )
    }

    private fun popClip() {
        if (clipStack.isNotEmpty()) clipStack.removeAt(clipStack.size - 1)
        val clipped = clipBounds()
        renderer.clipRect = if (clipStack.isEmpty()) {
            null
        } else {
            SDLRect(
                clipped.left.toInt(),
                clipped.top.toInt(),
                max(0, clipped.width.toInt()),
                max(0, clipped.height.toInt()),
            )
        }
    }

    private fun clipBounds(): Rect {
        if (clipStack.isEmpty()) return Rect(0f, 0f, width.toFloat(), height.toFloat())
        var result = Rect(0f, 0f, width.toFloat(), height.toFloat())
        clipStack.forEach { result = result.intersect(it) }
        return result
    }

    private fun Rect.intersectClipBounds(): Rect? {
        if (isEmpty) return null
        val clipped = intersect(clipBounds())
        return if (clipped.isEmpty) null else clipped
    }

    private fun transformRect(rect: Rect): Rect {
        if (matrix.isTranslationOnly()) {
            return rect.translate(matrix.tx, matrix.ty)
        }
        val topLeft = matrix.map(Offset(rect.left, rect.top))
        val bottomRight = matrix.map(Offset(rect.right, rect.bottom))
        val left = min(topLeft.x, bottomRight.x)
        val top = min(topLeft.y, bottomRight.y)
        val right = max(topLeft.x, bottomRight.x)
        val bottom = max(topLeft.y, bottomRight.y)
        return Rect(left, top, right, bottom)
    }

    private fun withCoverage(color: Color, coverage: Float): SDLColor = SDLColor(
        color.red,
        color.green,
        color.blue,
        (color.alpha * coverage.coerceIn(0f, 1f)).toInt().coerceIn(0, 255),
    )

    private fun vertex(
        x: Float,
        y: Float,
        brush: Brush,
        coverage: Float,
    ): SDLVertex {
        val color = sampleBrush(brush, x, y)
        return SDLVertex(
            position = SDLFloatPoint(x, y),
            color = withCoverage(color, coverage),
            texCoord = SDLFloatPoint(0f, 0f),
        )
    }

    private fun createTexture(image: ImageBitmap): SDLTexture {
        if (textTextures.size > 256) {
            val key = textTextures.keys.first()
            textTextures.remove(key)?.close()
        }
        if (imageTextures.size > 256) {
            val key = imageTextures.keys.first()
            imageTextures.remove(key)?.close()
            imageSnapshots.remove(key)
        }
        val source = if (image.premultiplied) image.toStraight() else image
        val texture = renderer.createTexture(
            SDLPixelFormat.ARGB8888,
            SDLTextureAccess.STATIC,
            source.width,
            source.height,
        )
        val bytes = ByteArray(source.width * source.height * 4)
        var index = 0
        for (pixel in source.pixels) {
            bytes[index++] = (pixel and 0xFF).toByte()
            bytes[index++] = ((pixel ushr 8) and 0xFF).toByte()
            bytes[index++] = ((pixel ushr 16) and 0xFF).toByte()
            bytes[index++] = ((pixel ushr 24) and 0xFF).toByte()
        }
        texture.update(null, bytes, source.width * 4)
        texture.blendMode = SDLBlendMode.BLEND
        return texture
    }
}

private fun Matrix.isTranslationOnly(): Boolean =
    a == 1f && b == 0f && c == 0f && d == 1f
