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

import cn.enaium.compencil.geometry.*
import cn.enaium.compencil.graphics.*
import cn.enaium.compencil.graphics.filtered
import cn.enaium.compencil.graphics.text.TextDecoration
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.renderer.ShaderShapeCacheKey
import cn.enaium.compencil.renderer.rasterizeShaderShape
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// These tags and record offsets are consumed by draw.frag on every device backend.
private const val RECT = 0
private const val ROUNDED_RECT = 1
private const val BORDER = 2
private const val PATH = 3
private const val IMAGE = 4
private const val TEXT_MASK = 5
private const val LAYER_IMAGE = 6

internal data class FastRect(val bounds: Rect, val color: Int, val opaque: Boolean)

/**
 * Solid axis-aligned rounded fills use an analytic distance field instead of the general
 * parameter-table shader. The clip keeps its device-space rounded shape; nested or rotated
 * clips fall back to their axis-aligned bounds.
 */
internal data class FastRoundRect(
    val bounds: Rect,
    val rect: Rect,
    val radii: CornerRadius,
    val color: Int,
    val clip: Rect,
    val clipRadii: CornerRadius,
)
/** Two-stop linear gradient rounded fills bypass the parameter-table shader. */
internal data class FastLinearGradient(
    val bounds: Rect,
    val rect: Rect,
    val radii: CornerRadius,
    val color0: Int,
    val color1: Int,
    val start: Offset,
    val dir: Offset,
    val clip: Rect,
    val clipRadii: CornerRadius,
)

/** Thin rounded borders shade only their edge bands instead of the whole control. */
internal data class FastBorder(
    val bounds: Rect,
    val rect: Rect,
    val radii: CornerRadius,
    val color: Int,
    val clip: Rect,
    val clipRadii: CornerRadius,
    val width: Float,
)
/** Text masks and solid-colour image quads bypass the supersampled general shader. */
internal data class FastImage(
    val bounds: Rect,
    val rect: Rect,
    val uv: Rect,
    val color: Int,
    val clip: Rect,
    val clipRadii: CornerRadius,
    val image: ImageBitmap,
    val linear: Boolean,
    val blur: Boolean = false,
    val mask: Boolean = false,
)
internal data class DeviceDraw(
    val record: Int,
    val bounds: Rect,
    val image: ImageBitmap?,
    val linear: Boolean,
    val fast: FastRect? = null,
    val rounded: FastRoundRect? = null,
    val gradient: FastLinearGradient? = null,
    val border: FastBorder? = null,
    val imageFast: FastImage? = null,
    val backdrop: DrawCommand.DrawBackdropBlur? = null,
    val layer: DeviceLayer? = null,
    val external: ExternalFrame? = null,
    val blendMode: BlendMode = BlendMode.SrcOver,
)

/**
 * A [DrawCommand.DrawLayer] kept as an offscreen GPU layer instead of a CPU-rasterized bitmap.
 * [content] is already translated into the layer texture coordinate space; [renderRect] is its
 * integer pixel rectangle in the caller's coordinate space.
 */
internal class DeviceLayer(
    val content: DisplayList,
    val renderRect: Rect,
    val textureWidth: Int,
    val textureHeight: Int,
    val filter: ImageFilter.Blur?,
    val blurPasses: Int,
    val progressive: ImageFilter.ProgressiveBlur? = null,
    val blurParams: FloatArray? = null,
    val blurSeparable: Boolean = false,
    val colorMatrix: FloatArray? = null,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blendMode: BlendMode = BlendMode.SrcOver,
)

/** Blend modes representable by fixed-function GPU blend state. */
internal fun BlendMode.usesFixedFunctionBlend(): Boolean = when (this) {
    BlendMode.Clear, BlendMode.Src, BlendMode.Dst, BlendMode.SrcOver,
    BlendMode.DstOver, BlendMode.SrcIn, BlendMode.DstIn, BlendMode.SrcOut,
    BlendMode.DstOut, BlendMode.SrcAtop, BlendMode.DstAtop, BlendMode.Xor,
    BlendMode.Plus, BlendMode.Modulate, BlendMode.Multiply, BlendMode.Screen -> true
    else -> false
}

// General draws use two vec4s per instance. The OpenGL round/image shaders declare
// 1 + MAX_BATCH_DRAWS * 6 vec4 uniforms, which must stay within the GLES 3 vertex limit.
internal const val MAX_BATCH_DRAWS = 32

/** Sentinel for a shape that is already contained by a rectangular clip. */
private val EmptyClip = Rect(1f, 1f, 0f, 0f)

/** Packs scalar parameters into an RGBA8 texture, independently of host endianness. */
internal class ParameterTable {
    private var bytes = ByteArray(1024)
    var size = 0
        private set
    fun clear() { size = 0 }
    fun word(value: Int) {
        val offset = size++ * 4
        if (offset == bytes.size) bytes = bytes.copyOf(bytes.size * 2)
        for (i in 0..3) bytes[offset+i] = (value ushr (8*i)).toByte()
    }
    fun scalar(value: Float) = word(value.toBits())
    fun point(x: Float, y: Float) { scalar(x); scalar(y) }
    fun rect(r: Rect) { point(r.left,r.top); point(r.right,r.bottom) }
    fun radii(r: CornerRadius) { point(r.topLeft,r.topRight); point(r.bottomRight,r.bottomLeft) }
    fun matrix(m: Matrix) { point(m.a,m.b); point(m.c,m.d); point(m.tx,m.ty) }
    fun color(c: Color) = word(c.red or (c.green shl 8) or (c.blue shl 16) or (c.alpha shl 24))
    // A fixed texture width keeps the parameter texture reusable across frames.
    val width get() = 1024
    val height get() = ((size + 1023) / 1024).coerceAtLeast(1)
    fun pixels(): ByteArray {
        val length = width * height * 4
        if (bytes.size != length) bytes = bytes.copyOf(length)
        return bytes
    }
}

/**
 * True when the list uses a non-source-over blend mode that the device
 * pipelines cannot express. GPU backends rasterize these lists through
 * [SoftwareRenderer] instead of silently drawing them as source-over.
 */
internal fun DisplayList.requiresSoftwareBlend(): Boolean = commands.any { command ->
    when (command) {
        is DrawCommand.DrawRect -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawRoundRect -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawCircle -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawPath -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawLine -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawBorder -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawText -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawImage -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawExternalFrame -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawShadow -> command.blendMode.requiresSoftwareBlend()
        is DrawCommand.DrawLayer -> command.blendMode.requiresSoftwareBlend() ||
            command.content.requiresSoftwareBlend()
        else -> false
    }
}

internal fun BlendMode.requiresSoftwareBlend(): Boolean = !usesFixedFunctionBlend()

/**
 * Rasterizes [this] list with the reference renderer and wraps the result as
 * one GPU-friendly image draw. Used only for mode combinations the GPU
 * pipelines cannot represent, preserving exact blend output.
 */
internal fun DisplayList.rasterizedFallback(width: Int, height: Int, clearColor: Color): DisplayList {
    if (width <= 0 || height <= 0) return this
    val raster = SoftwareRenderer(width, height, clearColor)
    raster.render(this)
    val image = ImageBitmap(width, height, raster.pixels).seal()
    return DisplayListBuilder().apply {
        drawImage(image, Rect(0f, 0f, width.toFloat(), height.toFloat()))
    }.build()
}

internal fun ImageBitmap.rgba(): ByteArray {
    val source = if (premultiplied) toStraight().pixels else pixels
    val bytes = ByteArray(source.size * 4)
    for (i in source.indices) {
        val argb = source[i]
        bytes[4*i] = (argb ushr 16).toByte()
        bytes[4*i+1] = (argb ushr 8).toByte()
        bytes[4*i+2] = argb.toByte()
        bytes[4*i+3] = (argb ushr 24).toByte()
    }
    return bytes
}

/**
 * Each draw record contains a shape tag, clip and brush offsets, opacity, six inverse-transform
 * coefficients, the local rectangle, and shape-specific data. Clip records form a parent-linked
 * chain so pushing a clip preserves both its transform and its parent without copying the stack.
 */
internal class DeviceFrame(
    list: DisplayList,
    private val width: Int,
    private val height: Int,
    private val table: ParameterTable,
    private val enableFastRects: Boolean = true,
    private val enableFastBorders: Boolean = false,
    private val enableGpuBlur: Boolean = false,
    private val enableGpuLayers: Boolean = false,
    private val enableGpuYuv: Boolean = false,
    private val flipLayerV: Boolean = false,
    private val pathMasks: PathMaskCache? = null,
    private val enableFastGradients: Boolean = false,
) {
    val draws = ArrayList<DeviceDraw>(list.commands.size.coerceAtLeast(8))
    private var transform = Matrix.Identity
    private var transformTranslationOnly = true
    private var transformFastScale = 1f
    private var transforms: ArrayList<Matrix>? = null
    private fun updateTransformFlags() {
        transformTranslationOnly = transform.isTranslationOnly
        transformFastScale = if (
            transform.b == 0f && transform.c == 0f &&
            transform.a > 0f && transform.a == transform.d
        ) {
            transform.a
        } else {
            0f
        }
    }
    private var alpha = 1f
    private var alphas: ArrayList<Float>? = null
    private var visible = Rect(0f, 0f, width.toFloat(), height.toFloat())
    private class ClipRecord(
        val parent: ClipRecord?,
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val path: Path?,
        val fillType: PathFillType,
        val transform: Matrix,
        var tableIndex: Int = -1,
    )
    private class ClipState(
        val record: ClipRecord?,
        val visible: Rect,
        val fastOk: Boolean,
        val fastRect: Rect?,
        val fastRadii: CornerRadius?,
        val pathActive: Boolean,
    )
    private var clipRecord: ClipRecord? = null
    private var clips: ArrayList<ClipState>? = null
    // Fast shaders support one rounded clip; nested axis-aligned clips are
    // already enforced by the draw bounds intersected with [visible].
    private var fastClipRect: Rect? = null
    private var fastClipRadii: CornerRadius? = null
    private var fastClipOk = true
    private var pathClipActive = false
    private var brushes: HashMap<Brush, Int>? = null
    private var activeBlend = BlendMode.SrcOver

    init {
        table.clear()
        table.word(0) // Null clip link.
        for (command in list.commands) encode(command)
    }

    private fun encodeShaderShape(
        bounds: Rect,
        brush: Brush.Shader,
        opacity: Float,
        shapeKey: Any,
        draw: DisplayListBuilder.() -> Unit,
    ) {
        if (bounds.isEmpty) return
        val rasterized = rasterizeShaderShape(
            bounds,
            ShaderShapeCacheKey(brush.shader, Pair(brush, shapeKey)),
            draw,
        )
        shape(
            IMAGE,
            rasterized.destination,
            Brush.Solid(Color.White),
            opacity,
            rasterized.image,
            linear = true,
        ) {
            table.rect(Rect(0f, 0f, 1f, 1f))
        }
    }

    /** Adjacent shapes can share an image sampler because only images and text read from it. */
    inline fun forEachBatch(submit: (first: Int, count: Int, image: ImageBitmap?, linear: Boolean) -> Unit) {
        var first = 0
        while (first < draws.size) {
            var end = first
            val limit = minOf(first + MAX_BATCH_DRAWS, draws.size)
            var image: ImageBitmap? = null
            var linear = false
            while (end < limit) {
                val draw = draws[end]
                if (draw.image != null) {
                    if (image != null && (image !== draw.image || linear != draw.linear)) break
                    image = draw.image
                    linear = draw.linear
                }
                end++
            }
            submit(first, end - first, image, linear)
            first = end
        }
    }

    inline fun writeInstances(first: Int, count: Int, scalar: (Int, Float) -> Unit) {
        scalar(4, width.toFloat())
        scalar(5, height.toFloat())
        for (i in 0 until count) {
            val draw = draws[first + i]
            val bounds = draw.bounds
            val offset = i * 8
            scalar(offset, bounds.left)
            scalar(offset + 1, bounds.top)
            scalar(offset + 2, bounds.right)
            scalar(offset + 3, bounds.bottom)
            scalar(offset + 6, draw.record.toFloat())
        }
    }

    /** Writes six vec4 attributes per fast rounded rectangle into an instance vertex buffer. */
    inline fun writeRoundVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val round = draws[first + i].rounded ?: continue
            val bounds = round.bounds
            val rect = round.rect
            val radii = round.radii
            val offset = base + i * 24
            write(offset, bounds.left)
            write(offset + 1, bounds.top)
            write(offset + 2, bounds.right)
            write(offset + 3, bounds.bottom)
            write(offset + 4, rect.left)
            write(offset + 5, rect.top)
            write(offset + 6, rect.right)
            write(offset + 7, rect.bottom)
            write(offset + 8, radii.topLeft)
            write(offset + 9, radii.topRight)
            write(offset + 10, radii.bottomRight)
            write(offset + 11, radii.bottomLeft)
            write(offset + 12, ((round.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((round.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (round.color and 0xFF) / 255f)
            write(offset + 15, ((round.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, round.clip.left)
            write(offset + 17, round.clip.top)
            write(offset + 18, round.clip.right)
            write(offset + 19, round.clip.bottom)
            write(offset + 20, round.clipRadii.topLeft)
            write(offset + 21, round.clipRadii.topRight)
            write(offset + 22, round.clipRadii.bottomRight)
            write(offset + 23, round.clipRadii.bottomLeft)
        }
    }

    /** Writes eight vec4 attributes per fast linear gradient into an instance vertex buffer. */
    inline fun writeGradientVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val gradient = draws[first + i].gradient ?: continue
            val bounds = gradient.bounds
            val rect = gradient.rect
            val radii = gradient.radii
            val offset = base + i * 32
            write(offset, bounds.left)
            write(offset + 1, bounds.top)
            write(offset + 2, bounds.right)
            write(offset + 3, bounds.bottom)
            write(offset + 4, rect.left)
            write(offset + 5, rect.top)
            write(offset + 6, rect.right)
            write(offset + 7, rect.bottom)
            write(offset + 8, radii.topLeft)
            write(offset + 9, radii.topRight)
            write(offset + 10, radii.bottomRight)
            write(offset + 11, radii.bottomLeft)
            write(offset + 12, ((gradient.color0 ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((gradient.color0 ushr 8) and 0xFF) / 255f)
            write(offset + 14, (gradient.color0 and 0xFF) / 255f)
            write(offset + 15, ((gradient.color0 ushr 24) and 0xFF) / 255f)
            write(offset + 16, ((gradient.color1 ushr 16) and 0xFF) / 255f)
            write(offset + 17, ((gradient.color1 ushr 8) and 0xFF) / 255f)
            write(offset + 18, (gradient.color1 and 0xFF) / 255f)
            write(offset + 19, ((gradient.color1 ushr 24) and 0xFF) / 255f)
            write(offset + 20, gradient.start.x)
            write(offset + 21, gradient.start.y)
            write(offset + 22, gradient.dir.x)
            write(offset + 23, gradient.dir.y)
            write(offset + 24, gradient.clip.left)
            write(offset + 25, gradient.clip.top)
            write(offset + 26, gradient.clip.right)
            write(offset + 27, gradient.clip.bottom)
            write(offset + 28, gradient.clipRadii.topLeft)
            write(offset + 29, gradient.clipRadii.topRight)
            write(offset + 30, gradient.clipRadii.bottomRight)
            write(offset + 31, gradient.clipRadii.bottomLeft)
        }
    }

    /** Writes seven vec4 attributes per fast border into an instance vertex buffer. */
    inline fun writeBorderVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val border = draws[first + i].border ?: continue
            val bounds = border.bounds
            val rect = border.rect
            val radii = border.radii
            val offset = base + i * 28
            write(offset, bounds.left)
            write(offset + 1, bounds.top)
            write(offset + 2, bounds.right)
            write(offset + 3, bounds.bottom)
            write(offset + 4, rect.left)
            write(offset + 5, rect.top)
            write(offset + 6, rect.right)
            write(offset + 7, rect.bottom)
            write(offset + 8, radii.topLeft)
            write(offset + 9, radii.topRight)
            write(offset + 10, radii.bottomRight)
            write(offset + 11, radii.bottomLeft)
            write(offset + 12, ((border.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((border.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (border.color and 0xFF) / 255f)
            write(offset + 15, ((border.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, border.clip.left)
            write(offset + 17, border.clip.top)
            write(offset + 18, border.clip.right)
            write(offset + 19, border.clip.bottom)
            write(offset + 20, border.clipRadii.topLeft)
            write(offset + 21, border.clipRadii.topRight)
            write(offset + 22, border.clipRadii.bottomRight)
            write(offset + 23, border.clipRadii.bottomLeft)
            write(offset + 24, border.width)
        }
    }

    /** Writes six vec4 attributes per fast image into an instance vertex buffer. */
    inline fun writeImageVertices(
        first: Int,
        count: Int,
        base: Int = 0,
        uvTransform: (ImageBitmap, Rect) -> Rect = { _, uv -> uv },
        write: (Int, Float) -> Unit,
    ) {
        for (i in 0 until count) {
            val image = draws[first + i].imageFast ?: continue
            val bounds = image.bounds
            val rect = image.rect
            val uv = uvTransform(image.image, image.uv)
            val offset = base + i * 24
            write(offset, bounds.left)
            write(offset + 1, bounds.top)
            write(offset + 2, bounds.right)
            write(offset + 3, bounds.bottom)
            write(offset + 4, rect.left)
            write(offset + 5, rect.top)
            write(offset + 6, rect.right)
            write(offset + 7, rect.bottom)
            write(offset + 8, uv.left)
            write(offset + 9, uv.top)
            write(offset + 10, uv.right)
            write(offset + 11, uv.bottom)
            write(offset + 12, ((image.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((image.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (image.color and 0xFF) / 255f)
            write(offset + 15, ((image.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, image.clip.left)
            write(offset + 17, image.clip.top)
            write(offset + 18, image.clip.right)
            write(offset + 19, image.clip.bottom)
            write(offset + 20, image.clipRadii.topLeft)
            write(offset + 21, image.clipRadii.topRight)
            write(offset + 22, image.clipRadii.bottomRight)
            write(offset + 23, image.clipRadii.bottomLeft)
        }
    }

    /** Writes two vec4 attributes per fast rectangle into an instance vertex buffer. */
    inline fun writeFastVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val fast = draws[first + i].fast ?: continue
            val bounds = fast.bounds
            val offset = base + i * 8
            write(offset, bounds.left)
            write(offset + 1, bounds.top)
            write(offset + 2, bounds.right)
            write(offset + 3, bounds.bottom)
            write(offset + 4, ((fast.color ushr 16) and 0xFF) / 255f)
            write(offset + 5, ((fast.color ushr 8) and 0xFF) / 255f)
            write(offset + 6, (fast.color and 0xFF) / 255f)
            write(offset + 7, ((fast.color ushr 24) and 0xFF) / 255f)
        }
    }

    /**
     * Preserves painter order while routing consecutive solid rectangles, rounded fills and
     * image/text quads through their specialized pipelines. Everything else uses the general
     * parameter-table pipeline. Batches stay within [maxGenericBatch] (default [MAX_BATCH_DRAWS]).
     */
    inline fun forEachOrderedBatch(
        maxSpecialized: Int = MAX_BATCH_DRAWS,
        maxGenericBatch: Int = MAX_BATCH_DRAWS,
        fast: (first: Int, count: Int, opaque: Boolean) -> Unit,
        rounded: (first: Int, count: Int) -> Unit,
        gradient: (first: Int, count: Int) -> Unit = { _, _ -> },
        border: (first: Int, count: Int) -> Unit = { _, _ -> },
        fastImage: (first: Int, count: Int, image: ImageBitmap, linear: Boolean, blur: Boolean, mask: Boolean) -> Unit,
        generic: (first: Int, count: Int, image: ImageBitmap?, linear: Boolean) -> Unit,
        backdrop: (DrawCommand.DrawBackdropBlur) -> Unit = {},
        layer: (Int) -> Unit = {},
        external: (first: Int, count: Int, frame: ExternalFrame, linear: Boolean) -> Unit = { _, _, _, _ -> },
        fastImageGroup: (ImageBitmap, Boolean, Boolean) -> Any? = { image, _, _ -> image },
    ) {
        var index = 0
        while (index < draws.size) {
            val draw = draws[index]
            draw.backdrop?.let {
                backdrop(it)
                index++
                continue
            }
            if (draw.layer != null) {
                layer(index)
                index++
                continue
            }
            if (draw.blendMode != BlendMode.SrcOver && draw.external == null) {
                var end = index + 1
                val limit = minOf(index + maxGenericBatch, draws.size)
                while (end < limit) {
                    val candidate = draws[end]
                    if (candidate.blendMode != draw.blendMode || candidate.backdrop != null ||
                        candidate.layer != null || candidate.external != null
                    ) break
                    end++
                }
                generic(index, end - index, null, false)
                index = end
                continue
            }
            if (draw.external != null) {
                val frame = draw.external
                val linear = draw.linear
                val blend = draw.blendMode
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                while (end < limit && draws[end].external === frame && draws[end].linear == linear &&
                    draws[end].blendMode == blend
                ) end++
                external(index, end - index, frame, linear)
                index = end
                continue
            }
            val fastDraw = draw.fast
            if (fastDraw != null) {
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                while (end < limit && draws[end].fast?.opaque == fastDraw.opaque) end++
                fast(index, end - index, fastDraw.opaque)
                index = end
            } else if (draw.gradient != null) {
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                val capped = minOf(limit, index + 24)
                while (end < capped && draws[end].gradient != null) end++
                gradient(index, end - index)
                index = end
            } else if (draw.rounded != null) {
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                while (end < limit && draws[end].rounded != null) end++
                rounded(index, end - index)
                index = end
            } else if (draw.border != null) {
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                while (end < limit && draws[end].border != null) end++
                border(index, end - index)
                index = end
            } else if (draw.imageFast != null) {
                val first = draw.imageFast
                val firstGroup = fastImageGroup(first.image, first.mask, first.blur)
                var end = index + 1
                val limit = if (maxSpecialized == Int.MAX_VALUE) draws.size
                    else minOf(index + maxSpecialized, draws.size)
                while (end < limit) {
                    val candidate = draws[end].imageFast ?: break
                    if (candidate.mask != first.mask ||
                        fastImageGroup(candidate.image, candidate.mask, candidate.blur) != firstGroup ||
                        candidate.linear != first.linear || candidate.blur != first.blur
                    ) break
                    end++
                }
                fastImage(index, end - index, first.image, first.linear, first.blur, first.mask)
                index = end
            } else {
                var end = index
                val limit = minOf(index + maxGenericBatch, draws.size)
                var image: ImageBitmap? = null
                var linear = false
                while (end < limit) {
                    val candidate = draws[end]
                    if (candidate.blendMode != draw.blendMode ||
                        candidate.backdrop != null || candidate.layer != null || candidate.external != null ||
                        candidate.fast != null || candidate.rounded != null || candidate.gradient != null ||
                        candidate.border != null || candidate.imageFast != null) break
                    if (candidate.image != null) {
                        if (image != null && (image !== candidate.image || linear != candidate.linear)) break
                        image = candidate.image
                        linear = candidate.linear
                    }
                    end++
                }
                generic(index, end - index, image, linear)
                index = end
            }
        }
    }

    private fun encode(c: DrawCommand) {
        when (c) {
            is DrawCommand.PushTransform -> {
                (transforms ?: ArrayList<Matrix>(4).also { transforms = it }).add(transform)
                transform *= c.matrix
                updateTransformFlags()
            }
            DrawCommand.PopTransform -> {
                val stack = transforms
                if (stack != null && stack.isNotEmpty()) {
                    transform = stack.removeAt(stack.lastIndex)
                    updateTransformFlags()
                }
            }
            is DrawCommand.PushAlpha -> {
                (alphas ?: ArrayList<Float>(4).also { alphas = it }).add(alpha)
                alpha *= c.alpha
            }
            DrawCommand.PopAlpha -> {
                val stack = alphas
                if (stack != null && stack.isNotEmpty()) alpha = stack.removeAt(stack.lastIndex)
            }
            is DrawCommand.PushClip -> {
                (clips ?: ArrayList<ClipState>(4).also { clips = it })
                    .add(ClipState(clipRecord, visible, fastClipOk, fastClipRect, fastClipRadii, pathClipActive))
                visible = visible.intersect(bounds(c.rect))
                val radii = c.cornerRadius.clampedTo(c.rect)
                val invertible = transform.a * transform.d - transform.b * transform.c != 0f
                if (!invertible) {
                    visible = Rect.Empty
                } else {
                    clipRecord = ClipRecord(clipRecord, c.rect, radii, null, PathFillType.NonZero, transform)
                }
                if (!pathClipActive && fastClipOk && transformFastScale > 0f) {
                    if (radii != CornerRadius.Zero) {
                        val scale = transformFastScale
                        val candidate = if (scale == 1f) {
                            c.rect.translate(transform.tx, transform.ty)
                        } else {
                            Rect(
                                c.rect.left * scale + transform.tx,
                                c.rect.top * scale + transform.ty,
                                c.rect.right * scale + transform.tx,
                                c.rect.bottom * scale + transform.ty,
                            )
                        }
                        val candidateRadii = if (scale == 1f) radii else radii.scaled(scale)
                        val existing = fastClipRect
                        if (existing != null && (existing != candidate || fastClipRadii != candidateRadii)) {
                            // Fast shaders evaluate one rounded clip. When the inner clip is
                            // fully inside the outer rounded rect, dropping the outer clip is
                            // exact and keeps the nested content on the specialized path.
                            val outerRadii = fastClipRadii ?: CornerRadius.Zero
                            if (roundedRectContains(existing, outerRadii, candidate) ||
                                roundedClipContained(existing, outerRadii, candidate, candidateRadii)
                            ) {
                                fastClipRect = candidate
                                fastClipRadii = candidateRadii
                            } else {
                                fastClipOk = false
                                fastClipRect = null
                                fastClipRadii = null
                            }
                        } else if (existing == null) {
                            fastClipRect = candidate
                            fastClipRadii = candidateRadii
                        }
                    }
                } else {
                    fastClipOk = false
                    fastClipRect = null
                    fastClipRadii = null
                }
            }
            is DrawCommand.PushClipPath -> {
                (clips ?: ArrayList<ClipState>(4).also { clips = it })
                    .add(ClipState(clipRecord, visible, fastClipOk, fastClipRect, fastClipRadii, pathClipActive))
                val pathBounds = c.path.bounds()
                visible = visible.intersect(bounds(pathBounds))
                val invertible = transform.a * transform.d - transform.b * transform.c != 0f
                if (!invertible) {
                    visible = Rect.Empty
                } else {
                    clipRecord = ClipRecord(
                        clipRecord, pathBounds, CornerRadius.Zero, c.path, c.fillType, transform,
                    )
                }
                pathClipActive = true
                fastClipOk = false
                fastClipRect = null
                fastClipRadii = null
            }
            DrawCommand.PopClip -> {
                val stack = clips
                if (stack != null && stack.isNotEmpty()) {
                    val previous = stack.removeAt(stack.lastIndex)
                    clipRecord = previous.record
                    visible = previous.visible
                    fastClipOk = previous.fastOk
                    fastClipRect = previous.fastRect
                    fastClipRadii = previous.fastRadii
                    pathClipActive = previous.pathActive
                }
            }
            is DrawCommand.DrawRect -> { activeBlend = c.blendMode; shape(RECT, c.rect, c.brush, c.alpha) {} }
            is DrawCommand.DrawRoundRect -> { activeBlend = c.blendMode; rounded(c.rect,c.cornerRadius,c.brush,c.alpha) }
            is DrawCommand.DrawCircle -> {
                activeBlend = c.blendMode
                val r = c.radius
                rounded(Rect(c.center.x-r,c.center.y-r,c.center.x+r,c.center.y+r),CornerRadius.all(r),c.brush,c.alpha)
            }
            is DrawCommand.DrawBorder -> { activeBlend = c.blendMode; shape(BORDER, c.rect, Brush.Solid(c.color), c.alpha,
                corners = c.cornerRadius.clampedTo(c.rect), borderWidth = c.width) {
                table.radii(c.cornerRadius.clampedTo(c.rect))
                table.scalar(c.width)
            } }
            is DrawCommand.DrawPath -> { activeBlend = c.blendMode; path(c.path,c.fillType,c.brush,c.alpha) }
            is DrawCommand.DrawLine -> {
                activeBlend = c.blendMode
                val direction = c.to - c.from
                val half = c.width * 0.5f
                val length = sqrt(direction.x * direction.x + direction.y * direction.y)
                if (length <= 0.001f) {
                    encode(DrawCommand.DrawCircle(c.from, half, Brush.Solid(c.color), c.alpha))
                } else if (abs(direction.y) <= 0.001f) {
                    val left = min(c.from.x, c.to.x)
                    val right = max(c.from.x, c.to.x)
                    shape(RECT, Rect(left, c.from.y - half, right, c.from.y + half), Brush.Solid(c.color), c.alpha) {}
                } else if (abs(direction.x) <= 0.001f) {
                    val top = min(c.from.y, c.to.y)
                    val bottom = max(c.from.y, c.to.y)
                    shape(RECT, Rect(c.from.x - half, top, c.from.x + half, bottom), Brush.Solid(c.color), c.alpha) {}
                } else {
                    val previous = transform
                    transform *= Matrix.translation(c.from.x, c.from.y)
                    try {
                        val scale = sqrt(abs(transform.a * transform.d - transform.b * transform.c))
                            .coerceAtLeast(0.5f)
                        val mask = pathMasks?.lineMask(direction.x, direction.y, c.width, scale)
                        if (mask != null) {
                            shape(TEXT_MASK, mask.rect, Brush.Solid(c.color), c.alpha, image = mask.image, linear = true) {
                                table.rect(Rect(0f, 0f, 1f, 1f))
                            }
                        } else {
                            val localPath = pathMasks?.linePath(direction.x, direction.y, c.width) ?: run {
                                val normal = Offset(-direction.y, direction.x) * (half / length)
                                Path().moveTo(normal.x, normal.y)
                                    .lineTo(direction.x + normal.x, direction.y + normal.y)
                                    .lineTo(direction.x - normal.x, direction.y - normal.y)
                                    .lineTo(-normal.x, -normal.y)
                                    .close()
                            }
                            vectorPath(localPath, PathFillType.NonZero, Brush.Solid(c.color), c.alpha)
                        }
                    } finally {
                        transform = previous
                    }
                }
            }
            is DrawCommand.DrawImage -> {
                activeBlend = c.blendMode
                val whole = Rect(0f,0f,c.image.width.toFloat(),c.image.height.toFloat())
                val source = c.source?.intersect(whole) ?: whole
                if (!source.isEmpty) shape(IMAGE, c.destination, Brush.Solid(Color.White), c.alpha, c.image,
                    c.filterQuality.isLinear,
                    source = Rect(source.left / whole.width, source.top / whole.height,
                        source.right / whole.width, source.bottom / whole.height)) {
                    table.rect(Rect(source.left / whole.width, source.top / whole.height,
                        source.right / whole.width, source.bottom / whole.height))
                }
            }
            is DrawCommand.DrawExternalFrame -> {
                activeBlend = c.blendMode
                val frame = c.frame
                val handle = frame.handle
                val gpuYuv = handle is ExternalImageHandle.Yuv && enableGpuYuv && canUseGpuYuv(frame, handle)
                val readable = if (handle is ExternalImageHandle.OpenGl || gpuYuv) null
                    else decodePlatformExternalFrame(frame) ?: frame.toImageBitmap()
                if (readable != null) {
                    encode(DrawCommand.DrawImage(
                        readable,
                        c.source,
                        c.destination,
                        c.alpha,
                        c.filterQuality,
                        c.blendMode,
                    ))
                } else {
                    val whole = Rect(0f, 0f, frame.width.toFloat(), frame.height.toFloat())
                    val source = c.source?.intersect(whole) ?: whole
                    if (!source.isEmpty) {
                        var uv = Rect(
                            source.left / whole.width,
                            source.top / whole.height,
                            source.right / whole.width,
                            source.bottom / whole.height,
                        )
                        if ((handle as? ExternalImageHandle.OpenGl)?.flipY == true) {
                            uv = Rect(uv.left, 1f - uv.bottom, uv.right, 1f - uv.top)
                        }
                        shape(
                            IMAGE,
                            c.destination,
                            Brush.Solid(Color.White),
                            c.alpha,
                            image = null,
                            linear = c.filterQuality.isLinear,
                            source = uv,
                            external = frame,
                        ) {
                            table.rect(uv)
                            if (gpuYuv) {
                                val info = frame.colorInfo
                                table.scalar(if (info.range == OffscreenColorRange.LIMITED) 1f else 0f)
                                val (kr, kb) = when (info.primaries) {
                                    OffscreenColorPrimaries.BT601 -> 0.299f to 0.114f
                                    OffscreenColorPrimaries.BT709, OffscreenColorPrimaries.DISPLAY_P3 -> 0.2126f to 0.0722f
                                    OffscreenColorPrimaries.BT2020 -> 0.2627f to 0.0593f
                                }
                                table.scalar(kr)
                                table.scalar(kb)
                                table.scalar(when (info.transfer) {
                                    OffscreenTransferFunction.SRGB -> 0f
                                    OffscreenTransferFunction.LINEAR -> 1f
                                    OffscreenTransferFunction.PQ -> 2f
                                    OffscreenTransferFunction.HLG -> 3f
                                })
                            }
                        }
                    }
                }
            }
            is DrawCommand.DrawText -> {
                activeBlend = c.blendMode
                val brush = Brush.Solid(c.color)
                val glyphs = c.layout.glyphs
                if (glyphs != null && c.layout.colorMask == null) {
                    val factor = c.alpha * alpha
                    val packedAlpha = (c.color.alpha * factor).roundToInt().coerceIn(0, 255)
                    val fast = c.blendMode == BlendMode.SrcOver && packedAlpha > 0 && !visible.isEmpty &&
                        transformFastScale > 0f && !pathClipActive && (clipRecord == null || fastClipOk)
                    if (fast) {
                        val packed = (packedAlpha shl 24) or (c.color.red shl 16) or
                            (c.color.green shl 8) or c.color.blue
                        val roundedClip = if (fastClipOk) fastClipRect else null
                        val clipRadii = if (roundedClip != null) fastClipRadii ?: CornerRadius.Zero else CornerRadius.Zero
                        val scale = transformFastScale
                        val tx = transform.tx
                        val ty = transform.ty
                        val unit = Rect(0f, 0f, 1f, 1f)
                        for (index in 0 until glyphs.size) {
                            val image = glyphs.imageAt(index)
                            val left = c.origin.x + glyphs.leftAt(index)
                            val top = c.origin.y + glyphs.topAt(index)
                            val destination = Rect(
                                left * scale + tx,
                                top * scale + ty,
                                (left + image.width) * scale + tx,
                                (top + image.height) * scale + ty,
                            )
                            val clipped = destination.intersect(visible)
                            if (!clipped.isEmpty) {
                                draws.add(DeviceDraw(0, clipped, null, false, imageFast = FastImage(
                                    bounds = clipped,
                                    rect = destination,
                                    uv = unit,
                                    color = packed,
                                    clip = roundedClip ?: EmptyClip,
                                    clipRadii = clipRadii,
                                    image = image,
                                    linear = true,
                                    blur = false,
                                    mask = true,
                                )))
                            }
                        }
                    } else {
                        for (index in 0 until glyphs.size) {
                            val image = glyphs.imageAt(index)
                            val left = glyphs.leftAt(index)
                            val top = glyphs.topAt(index)
                            val bounds = Rect.fromLTWH(
                                c.origin.x + left,
                                c.origin.y + top,
                                image.width.toFloat(),
                                image.height.toFloat(),
                            )
                            shape(TEXT_MASK, bounds, brush, c.alpha, image, true) {
                                table.rect(Rect(0f, 0f, 1f, 1f))
                            }
                        }
                    }
                } else {
                    val mask = c.layout.mask
                    val maskBounds = Rect.fromLTWH(c.origin.x, c.origin.y, mask.width.toFloat(), mask.height.toFloat())
                    shape(TEXT_MASK, maskBounds, brush, c.alpha, mask, true) {
                        table.rect(Rect(0f, 0f, 1f, 1f))
                    }
                }
                for (line in c.layout.lines) {
                    val y = c.origin.y + line.baseline + when (c.layout.decoration) {
                        TextDecoration.Underline -> 2f
                        TextDecoration.LineThrough -> -c.layout.lineHeight/3f
                        TextDecoration.None -> break
                    }
                    val decoration = Rect.fromLTWH(c.origin.x + line.left, y, line.width.toFloat(), maxOf(1f, c.layout.lineHeight / 14f))
                    shape(RECT, decoration, brush, c.alpha) {}
                }
            }
            is DrawCommand.DrawBackdropBlur -> draws.add(DeviceDraw(
                record = 0,
                bounds = c.bounds,
                image = null,
                linear = false,
                backdrop = c,
            ))
            is DrawCommand.DrawLayer -> { activeBlend = c.blendMode; encodeLayer(c) }
            is DrawCommand.DrawShadow -> {
                activeBlend = c.blendMode
                for (layer in 5 downTo 1) {
                val fraction = layer/6f
                val s = c.spread + c.blurRadius*fraction
                val r = c.cornerRadius
                rounded(c.rect.inflate(s,s).translate(c.offsetX,c.offsetY),
                    CornerRadius(r.topLeft+s,r.topRight+s,r.bottomRight+s,r.bottomLeft+s),
                    Brush.Solid(c.color),c.alpha*(1f-fraction)*0.35f)
                }
            }
        }
    }

    private fun mapRect(rect: Rect, matrix: Matrix): Rect {
        val a = matrix.map(Offset(rect.left, rect.top))
        val b = matrix.map(Offset(rect.right, rect.top))
        val c = matrix.map(Offset(rect.right, rect.bottom))
        val d = matrix.map(Offset(rect.left, rect.bottom))
        return Rect(
            min(min(a.x, b.x), min(c.x, d.x)),
            min(min(a.y, b.y), min(c.y, d.y)),
            max(max(a.x, b.x), max(c.x, d.x)),
            max(max(a.y, b.y), max(c.y, d.y)),
        )
    }

    private fun gpuBlurSupported(filter: ImageFilter.Blur): Boolean {
        val sigmaX = filter.sigmaX
        val sigmaY = filter.sigmaY
        if (sigmaX <= 0f && sigmaY <= 0f) return true
        // Each pass uses a step-scaled 3x3 kernel so anisotropic sigmas up
        // to the GPU budget are expressible; 32 passes bound the work.
        if (sigmaX > MAX_GPU_BLUR_SIGMA || sigmaY > MAX_GPU_BLUR_SIGMA) return false
        return true
    }

    private class LayerFilterPlan(
        val blur: ImageFilter.Blur?,
        val matrix: FloatArray?,
        val offsetX: Float,
        val offsetY: Float,
        val progressive: ImageFilter.ProgressiveBlur? = null,
    )

    private class GpuLayerPlan(
        val content: DisplayList,
        val blur: ImageFilter.Blur?,
        val matrix: FloatArray?,
        val offsetX: Float,
        val offsetY: Float,
        val progressive: ImageFilter.ProgressiveBlur? = null,
    )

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
     * Reduces a filter tree to the GPU pass order supported by the layer
     * composite shader: optional blur, then a color matrix, then a pixel
     * offset. Orders the shader cannot express return null for the CPU path.
     */
    private fun planLayerFilter(filter: ImageFilter?): LayerFilterPlan? {
        if (filter == null) return LayerFilterPlan(null, null, 0f, 0f)
        return when (filter) {
            is ImageFilter.Blur -> {
                if (!gpuBlurSupported(filter)) null
                else LayerFilterPlan(filter, null, 0f, 0f)
            }
            is ImageFilter.ProgressiveBlur -> {
                if (!gpuProgressiveBlurSupported(filter)) null
                else LayerFilterPlan(null, null, 0f, 0f, progressive = filter)
            }
            is ImageFilter.Color -> {
                val matrix = colorMatrixOf(filter.colorFilter) ?: return null
                LayerFilterPlan(null, matrix, 0f, 0f)
            }
            is ImageFilter.Offset -> LayerFilterPlan(null, null, filter.offsetX, filter.offsetY)
            is ImageFilter.Chain -> {
                val outer = planLayerFilter(filter.outer) ?: return null
                val inner = planLayerFilter(filter.inner) ?: return null
                val outerBlur = outer.blur != null || outer.progressive != null
                val innerBlur = inner.blur != null || inner.progressive != null
                if (innerBlur && outerBlur) return null
                if (outerBlur &&
                    (inner.matrix != null || inner.offsetX != 0f || inner.offsetY != 0f)
                ) return null
                LayerFilterPlan(
                    blur = outer.blur ?: inner.blur,
                    matrix = composeMatrices(outer.matrix, inner.matrix),
                    offsetX = inner.offsetX + outer.offsetX,
                    offsetY = inner.offsetY + outer.offsetY,
                    progressive = outer.progressive ?: inner.progressive,
                )
            }
            else -> null
        }
    }

    private fun gpuLayerPlan(command: DrawCommand.DrawLayer): GpuLayerPlan? {
        val plan = planLayerFilter(command.filter) ?: return null
        val content = command.content
        for (child in content.commands) {
            if (child is DrawCommand.DrawLayer && gpuLayerPlan(child) == null) return null
        }
        return GpuLayerPlan(content, plan.blur, plan.matrix, plan.offsetX, plan.offsetY, plan.progressive)
    }

    private fun encodeLayer(c: DrawCommand.DrawLayer) {
        val gpuPlan = if (enableGpuLayers) gpuLayerPlan(c) else null
        if (gpuPlan != null) {
            val blurFilter = gpuPlan.blur
                ?.takeIf { it.sigmaX > 0f || it.sigmaY > 0f }
            val progressiveFilter = gpuPlan.progressive
                ?.takeIf { progressiveMaxSigma(it) > 0f }
            val padding = layerPadding(c.filter)
            val inverse = transform.inverted()
            if (!visible.isEmpty && inverse != null) {
                val localVisible = mapRect(visible, inverse)
                val clippedBase = c.bounds.intersect(localVisible)
                if (!clippedBase.isEmpty) {
                    val renderRect = Rect(
                        floor(clippedBase.left).toFloat() - padding.left,
                        floor(clippedBase.top).toFloat() - padding.top,
                        ceil(clippedBase.right).toFloat() + padding.right,
                        ceil(clippedBase.bottom).toFloat() + padding.bottom,
                    )
                    val textureWidth = renderRect.width.toInt()
                    val textureHeight = renderRect.height.toInt()
                    val opacity = c.alpha * alpha
                    if (textureWidth > 0 && textureHeight > 0 && opacity > 0f) {
                        val device = bounds(renderRect).inflate(0.5f, 0.5f).intersect(visible.inflate(0.5f, 0.5f))
                        if (!device.isEmpty) {
                            val content = gpuPlan.content.withoutBackdropBlur()
                                .translated(-renderRect.left, -renderRect.top)
                            val passes = when {
                                blurFilter != null -> blurPassesFor(blurFilter)
                                progressiveFilter != null -> progressiveBlurPassesFor(progressiveFilter)
                                else -> 0
                            }
                            val blurParams = when {
                                blurFilter != null -> encodeBlurParams(blurFilter, passes)
                                progressiveFilter != null -> encodeBlurParams(
                                    progressiveFilter, passes, textureWidth, textureHeight,
                                )
                                else -> null
                            }
                            val white = Brush.Solid(Color.White)
                            val paint = (brushes ?: HashMap<Brush, Int>().also { brushes = it })
                                .getOrPut(white) { writeBrush(white) }
                            val clipIndex = materializeClip(clipRecord)
                            draws.add(DeviceDraw(table.size, device, null, false,
                                layer = DeviceLayer(
                                    content, renderRect, textureWidth, textureHeight, blurFilter, passes,
                                    progressive = progressiveFilter,
                                    blurParams = blurParams,
                                    blurSeparable = progressiveFilter != null &&
                                        progressiveBlurIsSeparable(progressiveFilter),
                                    colorMatrix = gpuPlan.matrix,
                                    offsetX = gpuPlan.offsetX,
                                    offsetY = gpuPlan.offsetY,
                                    blendMode = activeBlend,
                                ), blendMode = activeBlend))
                            table.word(LAYER_IMAGE)
                            table.word(clipIndex)
                            table.word(paint)
                            table.scalar(opacity)
                            table.matrix(inverse)
                            table.rect(renderRect)
                            table.rect(if (flipLayerV) Rect(0f, 1f, 1f, 0f) else Rect(0f, 0f, 1f, 1f))
                            table.word(if (gpuPlan.matrix != null) 1 else 0)
                            val matrix = gpuPlan.matrix
                            for (index in 0 until 20) table.scalar(matrix?.get(index) ?: 0f)
                            table.point(gpuPlan.offsetX, gpuPlan.offsetY)
                        }
                    }
                }
            }
            return
        }
        // A CPU-rasterized layer only needs the visible local region (plus
        // blur padding), not a full-target rasterizer. The previous fallback
        // allocated and filtered width * height pixels for every unsupported
        // layer, which made large lists with color/progressive filters or
        // nested layers quadratic in the viewport size.
        val blurFilter = c.filter as? ImageFilter.Blur
        val padding = layerPadding(c.filter)
        val inverse = transform.inverted() ?: return
        if (visible.isEmpty) return
        val localVisible = mapRect(visible, inverse)
        val clippedBase = c.bounds.intersect(localVisible)
        if (clippedBase.isEmpty) return
        val renderRect = Rect(
            floor(clippedBase.left).toFloat() - padding.left,
            floor(clippedBase.top).toFloat() - padding.top,
            ceil(clippedBase.right).toFloat() + padding.right,
            ceil(clippedBase.bottom).toFloat() + padding.bottom,
        )
        val layerWidth = renderRect.width.toInt()
        val layerHeight = renderRect.height.toInt()
        if (layerWidth <= 0 || layerHeight <= 0) return
        val raster = SoftwareRenderer(layerWidth, layerHeight, Color.Transparent)
        raster.render(c.content.withoutBackdropBlur().translated(-renderRect.left, -renderRect.top))
        val layerImage = ImageBitmap(layerWidth, layerHeight, raster.pixels)
        val blur = enableGpuBlur && blurFilter != null && gpuBlurSupported(blurFilter)
        val image = if (blur) layerImage else layerImage.filtered(c.filter)
        shape(IMAGE, renderRect, Brush.Solid(Color.White), c.alpha, image, false, blur = blur) {
            table.rect(Rect(0f, 0f, 1f, 1f))
        }
    }

    private class LayerPadding(val left: Int, val right: Int, val top: Int, val bottom: Int)

    private fun layerPadding(filter: ImageFilter?): LayerPadding {
        fun forBlur(sigmaX: Float, sigmaY: Float, tileMode: TileMode): LayerPadding {
            if (tileMode != TileMode.Decal) return LayerPadding(0, 0, 0, 0)
            fun reaches(sigma: Float): Int =
                if (sigma <= 0f) 0 else 2 * ceil(sigma * 1.5f).toInt().coerceAtLeast(1) + 1
            val x = reaches(sigmaX)
            val y = reaches(sigmaY)
            return LayerPadding(x, x, y, y)
        }
        return when (filter) {
            is ImageFilter.Blur -> forBlur(filter.sigmaX, filter.sigmaY, filter.tileMode)
            is ImageFilter.ProgressiveBlur -> {
                val sigma = progressiveMaxSigma(filter)
                forBlur(sigma, sigma, filter.tileMode)
            }
            is ImageFilter.Chain -> {
                val inner = layerPadding(filter.inner)
                val outer = layerPadding(filter.outer)
                LayerPadding(
                    inner.left + outer.left,
                    inner.right + outer.right,
                    inner.top + outer.top,
                    inner.bottom + outer.bottom,
                )
            }
            else -> LayerPadding(0, 0, 0, 0)
        }
    }

    private fun canUseGpuYuv(frame: ExternalFrame, handle: ExternalImageHandle.Yuv): Boolean {
        val format = frame.format
        if (!format.isYuv || handle.format != format) return false
        if (handle.width != frame.width || handle.height != frame.height) return false
        if (frame.info.rotationDegrees % 360 != 0) return false
        val width = handle.width
        val height = handle.height
        val planes = handle.planes
        val lumaRow = if (format == OffscreenPixelFormat.P010) width * 2 else width
        val lumaStride = handle.strides.getOrNull(0) ?: lumaRow
        if (lumaStride < lumaRow || planes.isEmpty() || planes[0].size < lumaStride.toLong() * height) return false
        val chromaWidth = (width + 1) / 2
        val chromaHeight = (height + 1) / 2
        return when (format) {
            OffscreenPixelFormat.NV12 -> {
                val stride = handle.strides.getOrNull(1) ?: width
                planes.size >= 2 && stride >= width && planes[1].size >= stride.toLong() * chromaHeight
            }
            OffscreenPixelFormat.P010 -> {
                val stride = handle.strides.getOrNull(1) ?: (width * 2)
                planes.size >= 2 && stride >= width * 2 && planes[1].size >= stride.toLong() * chromaHeight
            }
            OffscreenPixelFormat.I420 -> {
                val uStride = handle.strides.getOrNull(1) ?: chromaWidth
                val vStride = handle.strides.getOrNull(2) ?: chromaWidth
                planes.size >= 3 && uStride >= chromaWidth && vStride >= chromaWidth &&
                    planes[1].size >= uStride.toLong() * chromaHeight &&
                    planes[2].size >= vStride.toLong() * chromaHeight
            }
            else -> false
        }
    }

    private fun bounds(r: Rect): Rect {
        if (transform.isIdentity) return r
        if (transformTranslationOnly) {
            return Rect(r.left + transform.tx, r.top + transform.ty, r.right + transform.tx, r.bottom + transform.ty)
        }
        if (transformFastScale > 0f) {
            val scale = transformFastScale
            return Rect(
                r.left * scale + transform.tx,
                r.top * scale + transform.ty,
                r.right * scale + transform.tx,
                r.bottom * scale + transform.ty,
            )
        }
        val c = transform.map(r.center)
        val w = (abs(transform.a)*r.width + abs(transform.c)*r.height)/2
        val h = (abs(transform.b)*r.width + abs(transform.d)*r.height)/2
        return Rect(c.x-w,c.y-h,c.x+w,c.y+h)
    }

    private fun mapFastRect(r: Rect): Rect {
        val scale = transformFastScale
        if (scale == 1f) {
            return Rect(
                r.left + transform.tx,
                r.top + transform.ty,
                r.right + transform.tx,
                r.bottom + transform.ty,
            )
        }
        return Rect(
            r.left * scale + transform.tx,
            r.top * scale + transform.ty,
            r.right * scale + transform.tx,
            r.bottom * scale + transform.ty,
        )
    }

    private fun deviceBounds(rect: Rect): Rect =
        bounds(rect).inflate(0.5f, 0.5f).intersect(visible.inflate(0.5f, 0.5f))

    private inline fun shape(kind: Int, rect: Rect, brush: Brush, opacity: Float, image: ImageBitmap? = null,
                             linear: Boolean = false, corners: CornerRadius = CornerRadius.Zero,
                             source: Rect = Rect(0f, 0f, 1f, 1f), borderWidth: Float = 0f,
                             blur: Boolean = false, external: ExternalFrame? = null, params: () -> Unit) {
        if (rect.isEmpty || opacity * alpha <= 0f || visible.isEmpty) return
        val blend = activeBlend
        val resolved = if (brush is Brush.Shader) brush.toGradientBrush() else brush
        if (resolved is Brush.Shader) {
            encodeShaderShape(rect, resolved, opacity, Triple(kind, rect, corners)) {
                when (kind) {
                    RECT -> drawRect(rect, resolved, 1f)
                    ROUNDED_RECT -> drawRoundRect(rect, corners, resolved, 1f)
                    else -> error("Unsupported shader shape kind $kind")
                }
            }
            return
        }
        val factor = opacity * alpha
        val solid = resolved as? Brush.Solid
        val translationOnly = transformTranslationOnly
        val fastScale = transformFastScale
        val fastClipAllowed = clipRecord == null || fastClipOk
        val roundedClip = if (fastClipOk) fastClipRect else null
        val roundedClipRadii = fastClipRadii ?: CornerRadius.Zero
        if (solid != null) {
            val a = (solid.color.alpha * factor).roundToInt().coerceIn(0, 255)
            if (a == 0) return
            val packed = (a shl 24) or (solid.color.red shl 16) or (solid.color.green shl 8) or solid.color.blue
            val axisAlignedClip = clipRecord == null || (fastClipOk && roundedClip == null)
            if (blend == BlendMode.SrcOver && enableFastRects && kind == RECT && transform.isIdentity && axisAlignedClip) {
                val bounds = rect.intersect(visible)
                if (bounds.isEmpty) return
                val aligned = bounds.left == bounds.left.toInt().toFloat() &&
                    bounds.top == bounds.top.toInt().toFloat() &&
                    bounds.right == bounds.right.toInt().toFloat() &&
                    bounds.bottom == bounds.bottom.toInt().toFloat()
                draws.add(DeviceDraw(0, bounds, null, false, fast = FastRect(bounds, packed, a == 255 && aligned)))
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && (kind == ROUNDED_RECT || (kind == RECT && clipRecord != null)) && fastScale > 0f) {
                val device = deviceBounds(rect)
                if (device.isEmpty) return
                val shapeRect = mapFastRect(rect)
                val shapeRadii = corners.scaled(fastScale).clampedTo(shapeRect)
                val needsClip = roundedClip != null &&
                    !(roundedClip == shapeRect && roundedClipRadii == shapeRadii)
                draws.add(DeviceDraw(0, device, null, false, rounded = FastRoundRect(
                    bounds = device,
                    rect = shapeRect,
                    radii = shapeRadii,
                    color = packed,
                    clip = if (needsClip) roundedClip!! else EmptyClip,
                    clipRadii = if (needsClip) roundedClipRadii else CornerRadius.Zero,
                )))
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && (kind == IMAGE || kind == TEXT_MASK) && image != null && fastScale > 0f) {
                val destination = mapFastRect(rect)
                val clipped = destination.intersect(visible)
                if (clipped.isEmpty) return
                val needsClip = roundedClip != null
                draws.add(DeviceDraw(0, clipped, null, false, imageFast = FastImage(
                    bounds = clipped,
                    rect = destination,
                    uv = source,
                    color = packed,
                    clip = if (needsClip) roundedClip!! else EmptyClip,
                    clipRadii = if (needsClip) roundedClipRadii else CornerRadius.Zero,
                    image = image,
                    linear = linear,
                    blur = blur,
                    mask = kind == TEXT_MASK,
                )))
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && enableFastBorders && kind == BORDER && borderWidth > 0f && fastScale > 0f) {
                val out = mapFastRect(rect)
                val scaledCorners = corners.scaled(fastScale).clampedTo(out)
                val radius = maxOf(scaledCorners.topLeft, scaledCorners.topRight, scaledCorners.bottomRight, scaledCorners.bottomLeft)
                    .coerceIn(0f, minOf(out.width, out.height) * 0.5f)
                val clipRect = roundedClip ?: visible
                val clipRadii = if (roundedClip != null) roundedClipRadii else CornerRadius.Zero
                val edge = borderWidth * fastScale
                // The border shader evaluates the analytic ring; one quad avoids
                // splitting small controls into four or eight separate GPU draws.
                if (out.width * out.height <= 262144f) {
                    val clipped = out.intersect(visible)
                    if (!clipped.isEmpty) {
                        draws.add(DeviceDraw(0, clipped, null, false, border = FastBorder(
                            bounds = clipped, rect = out, radii = scaledCorners, color = packed,
                            clip = clipRect, clipRadii = clipRadii, width = edge,
                        )))
                    }
                } else {
                    val parts = if (radius > 0f) listOf(
                        Rect(out.left + radius, out.top, out.right - radius, out.top + edge),
                        Rect(out.left + radius, out.bottom - edge, out.right - radius, out.bottom),
                        Rect(out.left, out.top + radius, out.left + edge, out.bottom - radius),
                        Rect(out.right - edge, out.top + radius, out.right, out.bottom - radius),
                        Rect(out.left, out.top, out.left + radius, out.top + radius),
                        Rect(out.right - radius, out.top, out.right, out.top + radius),
                        Rect(out.left, out.bottom - radius, out.left + radius, out.bottom),
                        Rect(out.right - radius, out.bottom - radius, out.right, out.bottom),
                    ) else listOf(
                        Rect(out.left, out.top, out.right, out.top + edge),
                        Rect(out.left, out.bottom - edge, out.right, out.bottom),
                        Rect(out.left, out.top + edge, out.left + edge, out.bottom - edge),
                        Rect(out.right - edge, out.top + edge, out.right, out.bottom - edge),
                    )
                    for (part in parts) {
                        val clipped = part.intersect(visible)
                        if (!clipped.isEmpty) {
                            draws.add(DeviceDraw(0, clipped, null, false, border = FastBorder(
                                bounds = clipped, rect = out, radii = scaledCorners, color = packed,
                                clip = clipRect, clipRadii = clipRadii, width = edge,
                            )))
                        }
                    }
                }
                return
            }
        }
        val gradientFast = if (blend == BlendMode.SrcOver && enableFastGradients && fastClipAllowed && !pathClipActive && translationOnly &&
            (kind == RECT || kind == ROUNDED_RECT) && resolved is Brush.Linear && resolved.colors.size == 2 &&
            resolved.stops.isEmpty() && resolved.tileMode == TileMode.Clamp) {
            val device = deviceBounds(rect)
            if (device.isEmpty) return
            val shapeRect = rect.translate(transform.tx, transform.ty)
            val shapeRadii = corners.clampedTo(rect)
            val color0 = packGradientColor(resolved.colors[0], factor)
            val color1 = packGradientColor(resolved.colors[1], factor)
            if ((color0 ushr 24) == 0 && (color1 ushr 24) == 0) {
                null
            } else {
                val dx = resolved.end.x - resolved.start.x
                val dy = resolved.end.y - resolved.start.y
                val lengthSquared = dx * dx + dy * dy
                val dir = if (lengthSquared == 0f) Offset.Zero else Offset(dx / lengthSquared, dy / lengthSquared)
                val needsClip = roundedClip != null &&
                    !(roundedClip == shapeRect && roundedClipRadii == shapeRadii)
                FastLinearGradient(
                    bounds = device,
                    rect = shapeRect,
                    radii = shapeRadii,
                    color0 = color0,
                    color1 = color1,
                    start = resolved.start,
                    dir = dir,
                    clip = if (needsClip) roundedClip!! else EmptyClip,
                    clipRadii = if (needsClip) roundedClipRadii else CornerRadius.Zero,
                )
            }
        } else {
            null
        }
        if (gradientFast != null) {
            draws.add(DeviceDraw(0, gradientFast.bounds, null, false, gradient = gradientFast))
            return
        }
        val device = deviceBounds(rect)
        if (device.isEmpty) return
        val inverse = transform.inverted() ?: return
        val paint = (brushes ?: HashMap<Brush, Int>().also { brushes = it })
            .getOrPut(resolved) { writeBrush(resolved) }
        val clipIndex = materializeClip(clipRecord)
        draws.add(DeviceDraw(table.size, device, image, linear, external = external, blendMode = blend))
        table.word(kind)
        table.word(clipIndex)
        table.word(paint)
        table.scalar(factor)
        table.matrix(inverse)
        table.rect(rect)
        params()
    }

    private fun materializeClip(record: ClipRecord?): Int {
        if (record == null) return 0
        if (record.tableIndex >= 0) return record.tableIndex
        val parentIndex = materializeClip(record.parent)
        val inverse = record.transform.inverted()
        if (inverse == null) {
            record.tableIndex = parentIndex
            return parentIndex
        }
        val next = table.size
        record.tableIndex = next
        table.word(parentIndex)
        if (record.path == null) {
            table.word(0)
            table.matrix(inverse)
            table.rect(record.rect)
            table.radii(record.cornerRadius)
        } else {
            table.word(1)
            table.matrix(inverse)
            table.word(if (record.fillType == PathFillType.EvenOdd) 1 else 0)
            val transform = record.transform
            val scale = maxOf(abs(transform.a) + abs(transform.c), abs(transform.b) + abs(transform.d))
            val contours = record.path.flatten(0.25f / scale)
            var vertexPairs = 0
            for (contour in contours) if (contour.size >= 6) vertexPairs += contour.size / 2
            table.word(vertexPairs)
            for (contour in contours) {
                if (contour.size < 6) continue
                var previous = contour.size - 2
                var index = 0
                while (index < contour.size) {
                    table.point(contour[previous], contour[previous + 1])
                    table.point(contour[index], contour[index + 1])
                    previous = index
                    index += 2
                }
            }
        }
        return next
    }

    private fun rounded(r: Rect, corners: CornerRadius, brush: Brush, opacity: Float) =
        shape(ROUNDED_RECT, r, brush, opacity, corners = corners) { table.radii(corners.clampedTo(r)) }

    private fun path(path: Path, rule: PathFillType, brush: Brush, opacity: Float) {
        if (brush is Brush.Shader) {
            val resolved = brush.toGradientBrush()
            if (resolved is Brush.Shader) {
                encodeShaderShape(path.bounds(), resolved, opacity, Pair(path, rule)) {
                    drawPath(path, resolved, 1f, rule)
                }
                return
            }
            vectorPath(path, rule, resolved, opacity)
            return
        }
        if (brush is Brush.Solid) {
            val mask = pathMasks?.get(path, rule, transform)
            if (mask != null) {
                shape(TEXT_MASK, mask.rect, brush, opacity, image = mask.image, linear = true) {
                    table.rect(Rect(0f, 0f, 1f, 1f))
                }
                return
            }
        }
        vectorPath(path, rule, brush, opacity)
    }

    private fun vectorPath(path: Path, rule: PathFillType, brush: Brush, opacity: Float) {
        shape(PATH, path.bounds(), brush, opacity) {
            val scale = maxOf(abs(transform.a)+abs(transform.c),abs(transform.b)+abs(transform.d))
            val contours = path.flatten(0.25f/scale)
            var vertexPairs = 0
            for (contour in contours) if (contour.size >= 6) vertexPairs += contour.size / 2
            table.word(vertexPairs)
            table.word(if (rule == PathFillType.EvenOdd) 1 else 0)
            for (contour in contours) {
                if (contour.size < 6) continue
                var previous = contour.size-2
                for (i in contour.indices step 2) {
                    table.point(contour[previous], contour[previous + 1])
                    table.point(contour[i], contour[i + 1])
                    previous = i
                }
            }
        }
    }

    private fun packGradientColor(color: Color, factor: Float): Int {
        val a = (color.alpha * factor).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (color.red shl 16) or (color.green shl 8) or color.blue
    }

    private fun writeBrush(brush: Brush): Int {
        val start = table.size
        when (brush) {
            is Brush.Solid -> {
                table.word(0)
                table.color(brush.color)
            }
            is Brush.Linear -> {
                val d = brush.end-brush.start
                val lengthSquared = d.x*d.x+d.y*d.y
                table.word(1)
                table.point(brush.start.x, brush.start.y)
                if (lengthSquared == 0f) table.point(0f, 0f) else table.point(d.x / lengthSquared, d.y / lengthSquared)
                stops(brush.colors,brush.stops,brush.tileMode)
            }
            is Brush.Radial -> {
                table.word(2)
                table.point(brush.center.x, brush.center.y)
                table.point(if (brush.radius > 0f) 1f / brush.radius else 0f, 0f)
                stops(brush.colors,brush.stops,brush.tileMode)
            }
            is Brush.Sweep -> {
                table.word(3)
                table.point(brush.center.x, brush.center.y)
                table.point(brush.startAngleDegrees / 360f, 0f)
                stops(brush.colors,brush.stops,brush.tileMode)
            }
            is Brush.Shader -> {
                // Procedural brushes are rasterized by the CPU fallback above;
                // keep a valid paint record in case a nested command reaches here.
                table.word(0)
                table.color(sampleBrush(brush, 0f, 0f))
            }
        }
        return start
    }
    private fun stops(colors: List<Color>, stops: List<Float>, tile: TileMode) {
        table.word(when (tile) {
            TileMode.Repeat -> 1
            TileMode.Mirror -> 2
            TileMode.Clamp, TileMode.Decal -> 0
        })
        table.word(colors.size)
        for (i in colors.indices) {
            val position = if (stops.size == colors.size) stops[i] else i.toFloat() / maxOf(1, colors.lastIndex)
            table.scalar(position)
            table.color(colors[i])
        }
    }
}

/**
 * True when [inner] is completely inside the convex rounded rectangle [outer].
 * Checking the four corners of [inner] is sufficient: the rounded rectangle is
 * convex, so their convex hull (and therefore the whole inner rect) is inside.
 */
private fun roundedRectContains(outer: Rect, outerRadii: CornerRadius, inner: Rect): Boolean {
    if (inner.isEmpty) return true
    if (inner.left < outer.left || inner.top < outer.top ||
        inner.right > outer.right || inner.bottom > outer.bottom
    ) return false
    val radii = outerRadii.clampedTo(outer)
    return pointInRoundedRect(outer, radii, inner.left, inner.top) &&
        pointInRoundedRect(outer, radii, inner.right, inner.top) &&
        pointInRoundedRect(outer, radii, inner.left, inner.bottom) &&
        pointInRoundedRect(outer, radii, inner.right, inner.bottom)
}

private fun roundedClipContained(
    outer: Rect,
    outerRadii: CornerRadius,
    inner: Rect,
    innerRadii: CornerRadius,
): Boolean {
    val outerMin = minOf(outer.width, outer.height)
    if (outerMin <= 0f) return false
    val outerRadius = outerMin * 0.5f
    val outerFull = outerRadii.topLeft >= outerRadius && outerRadii.topRight >= outerRadius &&
        outerRadii.bottomRight >= outerRadius && outerRadii.bottomLeft >= outerRadius
    if (!outerFull) return false
    val innerMin = minOf(inner.width, inner.height)
    if (innerMin <= 0f) return false
    val innerRadius = innerMin * 0.5f
    val innerFull = innerRadii.topLeft >= innerRadius && innerRadii.topRight >= innerRadius &&
        innerRadii.bottomRight >= innerRadius && innerRadii.bottomLeft >= innerRadius
    if (!innerFull || inner.width != inner.height) return false
    val cx = inner.left + inner.width * 0.5f
    val cy = inner.top + inner.height * 0.5f
    if (outer.width >= outer.height) {
        val y = outer.top + outerRadius
        val x = cx.coerceIn(outer.left + outerRadius, outer.right - outerRadius)
        val dx = cx - x
        val dy = cy - y
        return sqrt(dx * dx + dy * dy) + innerRadius <= outerRadius + 1e-3f
    }
    val x = outer.left + outerRadius
    val y = cy.coerceIn(outer.top + outerRadius, outer.bottom - outerRadius)
    val dx = cx - x
    val dy = cy - y
    return sqrt(dx * dx + dy * dy) + innerRadius <= outerRadius + 1e-3f
}

private fun pointInRoundedRect(rect: Rect, radii: CornerRadius, x: Float, y: Float): Boolean {
    if (x < rect.left || x > rect.right || y < rect.top || y > rect.bottom) return false
    if (radii.topLeft > 0f && x < rect.left + radii.topLeft && y < rect.top + radii.topLeft) {
        val dx = x - (rect.left + radii.topLeft)
        val dy = y - (rect.top + radii.topLeft)
        if (dx * dx + dy * dy > radii.topLeft * radii.topLeft + 1e-4f) return false
    }
    if (radii.topRight > 0f && x > rect.right - radii.topRight && y < rect.top + radii.topRight) {
        val dx = x - (rect.right - radii.topRight)
        val dy = y - (rect.top + radii.topRight)
        if (dx * dx + dy * dy > radii.topRight * radii.topRight + 1e-4f) return false
    }
    if (radii.bottomRight > 0f && x > rect.right - radii.bottomRight && y > rect.bottom - radii.bottomRight) {
        val dx = x - (rect.right - radii.bottomRight)
        val dy = y - (rect.bottom - radii.bottomRight)
        if (dx * dx + dy * dy > radii.bottomRight * radii.bottomRight + 1e-4f) return false
    }
    if (radii.bottomLeft > 0f && x < rect.left + radii.bottomLeft && y > rect.bottom - radii.bottomLeft) {
        val dx = x - (rect.left + radii.bottomLeft)
        val dy = y - (rect.bottom - radii.bottomLeft)
        if (dx * dx + dy * dy > radii.bottomLeft * radii.bottomLeft + 1e-4f) return false
    }
    return true
}
