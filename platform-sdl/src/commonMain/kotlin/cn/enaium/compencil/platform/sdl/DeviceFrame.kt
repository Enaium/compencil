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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// These tags and record offsets are consumed by draw.frag on every device backend.
private const val RECT = 0
private const val ROUNDED_RECT = 1
private const val BORDER = 2
private const val PATH = 3
private const val IMAGE = 4
private const val TEXT_MASK = 5
private const val LAYER_IMAGE = 6

internal class FastRect {
                var left: Float = 0f
                var top: Float = 0f
                var right: Float = 0f
                var bottom: Float = 0f
                var color: Int = 0
                var opaque: Boolean = false
    val bounds: Rect get() = Rect(left, top, right, bottom)
}

/**
 * Solid axis-aligned rounded fills use an analytic distance field instead of the general
 * parameter-table shader. The clip keeps its device-space rounded shape; nested or rotated
 * clips fall back to their axis-aligned bounds.
 */
internal class FastRoundRect {
                var left: Float = 0f
                var top: Float = 0f
                var right: Float = 0f
                var bottom: Float = 0f
                var rectLeft: Float = 0f
                var rectTop: Float = 0f
                var rectRight: Float = 0f
                var rectBottom: Float = 0f
                var radiiTopLeft: Float = 0f
                var radiiTopRight: Float = 0f
                var radiiBottomRight: Float = 0f
                var radiiBottomLeft: Float = 0f
                var color: Int = 0
                var clipLeft: Float = 0f
                var clipTop: Float = 0f
                var clipRight: Float = 0f
                var clipBottom: Float = 0f
                var clipTopLeft: Float = 0f
                var clipTopRight: Float = 0f
                var clipBottomRight: Float = 0f
                var clipBottomLeft: Float = 0f
    val bounds: Rect get() = Rect(left, top, right, bottom)
    val rect: Rect get() = Rect(rectLeft, rectTop, rectRight, rectBottom)
    val radii: CornerRadius get() = CornerRadius(radiiTopLeft, radiiTopRight, radiiBottomRight, radiiBottomLeft)
    val clip: Rect get() = Rect(clipLeft, clipTop, clipRight, clipBottom)
    val clipRadii: CornerRadius get() = CornerRadius(clipTopLeft, clipTopRight, clipBottomRight, clipBottomLeft)
}
/** Two-stop linear gradient rounded fills bypass the parameter-table shader. */
internal class FastLinearGradient {
                var bounds: Rect = Rect.Empty
                var rect: Rect = Rect.Empty
                var radii: CornerRadius = CornerRadius.Zero
                var color0: Int = 0
                var color1: Int = 0
                var start: Offset = Offset.Zero
                var dir: Offset = Offset.Zero
                var clip: Rect = Rect.Empty
                var clipRadii: CornerRadius = CornerRadius.Zero
}

/** Thin rounded borders shade only their edge bands instead of the whole control. */
internal class FastBorder {
                var left: Float = 0f
                var top: Float = 0f
                var right: Float = 0f
                var bottom: Float = 0f
                var rectLeft: Float = 0f
                var rectTop: Float = 0f
                var rectRight: Float = 0f
                var rectBottom: Float = 0f
                var radiiTopLeft: Float = 0f
                var radiiTopRight: Float = 0f
                var radiiBottomRight: Float = 0f
                var radiiBottomLeft: Float = 0f
                var color: Int = 0
                var clipLeft: Float = 0f
                var clipTop: Float = 0f
                var clipRight: Float = 0f
                var clipBottom: Float = 0f
                var clipTopLeft: Float = 0f
                var clipTopRight: Float = 0f
                var clipBottomRight: Float = 0f
                var clipBottomLeft: Float = 0f
                var width: Float = 0f
    val bounds: Rect get() = Rect(left, top, right, bottom)
    val rect: Rect get() = Rect(rectLeft, rectTop, rectRight, rectBottom)
    val radii: CornerRadius get() = CornerRadius(radiiTopLeft, radiiTopRight, radiiBottomRight, radiiBottomLeft)
    val clip: Rect get() = Rect(clipLeft, clipTop, clipRight, clipBottom)
    val clipRadii: CornerRadius get() = CornerRadius(clipTopLeft, clipTopRight, clipBottomRight, clipBottomLeft)
}
/** Text masks and solid-colour image quads bypass the supersampled general shader. */
internal class FastImage {
                var left: Float = 0f
                var top: Float = 0f
                var right: Float = 0f
                var bottom: Float = 0f
                var rectLeft: Float = 0f
                var rectTop: Float = 0f
                var rectRight: Float = 0f
                var rectBottom: Float = 0f
                var uv: Rect = Rect.Empty
                var color: Int = 0
                var clipLeft: Float = 0f
                var clipTop: Float = 0f
                var clipRight: Float = 0f
                var clipBottom: Float = 0f
                var clipTopLeft: Float = 0f
                var clipTopRight: Float = 0f
                var clipBottomRight: Float = 0f
                var clipBottomLeft: Float = 0f
    lateinit var image: ImageBitmap
                var linear: Boolean = false
                var blur: Boolean = false
                var mask: Boolean = false
    val bounds: Rect get() = Rect(left, top, right, bottom)
    val rect: Rect get() = Rect(rectLeft, rectTop, rectRight, rectBottom)
    val clip: Rect get() = Rect(clipLeft, clipTop, clipRight, clipBottom)
    val clipRadii: CornerRadius get() = CornerRadius(clipTopLeft, clipTopRight, clipBottomRight, clipBottomLeft)
}
internal class DeviceDraw {
                var record: Int = 0
                var left: Float = 0f
                var top: Float = 0f
                var right: Float = 0f
                var bottom: Float = 0f
                var image: ImageBitmap? = null
                var linear: Boolean = false
                var fast: FastRect? = null
                var rounded: FastRoundRect? = null
                var gradient: FastLinearGradient? = null
                var border: FastBorder? = null
                var imageFast: FastImage? = null
                var backdrop: DrawCommand.DrawBackdropBlur? = null
                var layer: DeviceLayer? = null
                var external: ExternalFrame? = null
                var blendMode: BlendMode = BlendMode.SrcOver
    private var kind: Int = -1

    val bounds: Rect get() = Rect(left, top, right, bottom)

    fun prepare(nextKind: Int) {
        if (kind != nextKind) {
            fast = null
            rounded = null
            gradient = null
            border = null
            imageFast = null
            backdrop = null
            layer = null
            external = null
            image = null
            linear = false
            kind = nextKind
        }
        record = 0
        blendMode = BlendMode.SrcOver
    }
}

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
    val blurStops: ByteArray? = null,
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
private val UnitRect = Rect(0f, 0f, 1f, 1f)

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
    width: Int,
    height: Int,
    table: ParameterTable,
    private val enableFastRects: Boolean = true,
    private val enableFastBorders: Boolean = false,
    private val enableGpuBlur: Boolean = false,
    private val enableGpuLayers: Boolean = false,
    private val enableGpuYuv: Boolean = false,
    private val flipLayerV: Boolean = false,
    private val pathMasks: PathMaskCache? = null,
    private val enableFastGradients: Boolean = false,
    maskUploaded: ((ImageBitmap) -> Boolean)? = null,
) {
    internal var maskUploaded: ((ImageBitmap) -> Boolean)? = maskUploaded
    private var width: Int = width
    private var height: Int = height
    private var table: ParameterTable = table
    val draws = ArrayList<DeviceDraw>(list.commands.size.coerceAtLeast(8))
    private var drawCount = 0
    private val fastRectPool = ArrayList<FastRect>()
    private val fastRoundPool = ArrayList<FastRoundRect>()
    private val fastGradientPool = ArrayList<FastLinearGradient>()
    private val fastBorderPool = ArrayList<FastBorder>()
    private val fastImagePool = ArrayList<FastImage>()
    private var fastRectCount = 0
    private var fastRoundCount = 0
    private var fastGradientCount = 0
    private var fastBorderCount = 0
    private var fastImageCount = 0
    private val clipRecordPool = ArrayList<ClipRecord>()
    private val clipStatePool = ArrayList<ClipState>()
    private var clipRecordDepth = 0
    private var clipStateDepth = 0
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
    private class ClipRecord {
        var parent: ClipRecord? = null
        var rect: Rect = Rect.Empty
        var cornerRadius: CornerRadius = CornerRadius.Zero
        var path: Path? = null
        var fillType: PathFillType = PathFillType.NonZero
        var transform: Matrix = Matrix.Identity
        var tableIndex: Int = -1
    }
    private class ClipState {
        var record: ClipRecord? = null
        var visible: Rect = Rect.Empty
        var fastOk: Boolean = false
        var fastRect: Rect? = null
        var fastRadii: CornerRadius? = null
        var pathActive: Boolean = false
        var ownsRecord: Boolean = false
    }

    private fun pushClipState(): ClipState {
        val index = clipStateDepth++
        val state = if (index < clipStatePool.size) clipStatePool[index] else ClipState().also {
            clipStatePool.add(it)
        }
        state.record = clipRecord
        state.visible = visible
        state.fastOk = fastClipOk
        state.fastRect = fastClipRect
        state.fastRadii = fastClipRadii
        state.pathActive = pathClipActive
        state.ownsRecord = false
        (clips ?: ArrayList<ClipState>(4).also { clips = it }).add(state)
        return state
    }

    private fun acquireClipRecord(
        rect: Rect,
        cornerRadius: CornerRadius,
        path: Path?,
        fillType: PathFillType,
    ): ClipRecord {
        val index = clipRecordDepth++
        val record = if (index < clipRecordPool.size) clipRecordPool[index] else ClipRecord().also {
            clipRecordPool.add(it)
        }
        record.parent = clipRecord
        record.rect = rect
        record.cornerRadius = cornerRadius
        record.path = path
        record.fillType = fillType
        record.transform = transform
        record.tableIndex = -1
        return record
    }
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
        encodeCommands(list)
    }

    internal fun matches(width: Int, height: Int): Boolean =
        this.width == width && this.height == height

    internal fun reset(list: DisplayList, width: Int, height: Int, table: ParameterTable) {
        this.width = width
        this.height = height
        this.table = table
        encodeCommands(list)
    }

    private fun encodeCommands(list: DisplayList) {
        table.clear()
        table.word(0) // Null clip link.
        drawCount = 0
        fastRectCount = 0
        fastRoundCount = 0
        fastGradientCount = 0
        fastBorderCount = 0
        fastImageCount = 0
        clipRecordDepth = 0
        clipStateDepth = 0
        clipRecord = null
        fastClipRect = null
        fastClipRadii = null
        fastClipOk = true
        pathClipActive = false
        transform = Matrix.Identity
        updateTransformFlags()
        alpha = 1f
        visible = Rect(0f, 0f, width.toFloat(), height.toFloat())
        transforms?.clear()
        alphas?.clear()
        clips?.clear()
        brushes?.clear()
        activeBlend = BlendMode.SrcOver
        val commands = list.commands
        for (index in commands.indices) encode(commands[index])
        while (draws.size > drawCount) draws.removeAt(draws.lastIndex)
    }

    private inline fun DeviceDraw.setBounds(left: Float, top: Float, right: Float, bottom: Float) {
        this.left = left
        this.top = top
        this.right = right
        this.bottom = bottom
    }

    private fun nextDraw(kind: Int): DeviceDraw {
        val index = drawCount++
        if (index < draws.size) return draws[index].also { it.prepare(kind) }
        val created = DeviceDraw()
        created.prepare(kind)
        draws.add(created)
        return created
    }

    private fun fastRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        color: Int,
        opaque: Boolean,
    ): FastRect {
        val index = fastRectCount++
        val result = if (index < fastRectPool.size) fastRectPool[index] else FastRect().also {
            fastRectPool.add(it)
        }
        result.left = left
        result.top = top
        result.right = right
        result.bottom = bottom
        result.color = color
        result.opaque = opaque
        return result
    }

    private fun fastRound(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float,
        radiiTopLeft: Float,
        radiiTopRight: Float,
        radiiBottomRight: Float,
        radiiBottomLeft: Float,
        color: Int,
        clipLeft: Float,
        clipTop: Float,
        clipRight: Float,
        clipBottom: Float,
        clipTopLeft: Float,
        clipTopRight: Float,
        clipBottomRight: Float,
        clipBottomLeft: Float,
    ): FastRoundRect {
        val index = fastRoundCount++
        val result = if (index < fastRoundPool.size) fastRoundPool[index] else FastRoundRect().also {
            fastRoundPool.add(it)
        }
        result.left = left
        result.top = top
        result.right = right
        result.bottom = bottom
        result.rectLeft = rectLeft
        result.rectTop = rectTop
        result.rectRight = rectRight
        result.rectBottom = rectBottom
        result.radiiTopLeft = radiiTopLeft
        result.radiiTopRight = radiiTopRight
        result.radiiBottomRight = radiiBottomRight
        result.radiiBottomLeft = radiiBottomLeft
        result.color = color
        result.clipLeft = clipLeft
        result.clipTop = clipTop
        result.clipRight = clipRight
        result.clipBottom = clipBottom
        result.clipTopLeft = clipTopLeft
        result.clipTopRight = clipTopRight
        result.clipBottomRight = clipBottomRight
        result.clipBottomLeft = clipBottomLeft
        return result
    }

    private fun fastGradient(
        bounds: Rect,
        rect: Rect,
        radii: CornerRadius,
        color0: Int,
        color1: Int,
        start: Offset,
        dir: Offset,
        clip: Rect,
        clipRadii: CornerRadius,
    ): FastLinearGradient {
        val index = fastGradientCount++
        val result = if (index < fastGradientPool.size) fastGradientPool[index] else FastLinearGradient().also {
            fastGradientPool.add(it)
        }
        result.bounds = bounds
        result.rect = rect
        result.radii = radii
        result.color0 = color0
        result.color1 = color1
        result.start = start
        result.dir = dir
        result.clip = clip
        result.clipRadii = clipRadii
        return result
    }

    private fun fastBorder(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float,
        radiiTopLeft: Float,
        radiiTopRight: Float,
        radiiBottomRight: Float,
        radiiBottomLeft: Float,
        color: Int,
        clipLeft: Float,
        clipTop: Float,
        clipRight: Float,
        clipBottom: Float,
        clipTopLeft: Float,
        clipTopRight: Float,
        clipBottomRight: Float,
        clipBottomLeft: Float,
        width: Float,
    ): FastBorder {
        val index = fastBorderCount++
        val result = if (index < fastBorderPool.size) fastBorderPool[index] else FastBorder().also {
            fastBorderPool.add(it)
        }
        result.left = left
        result.top = top
        result.right = right
        result.bottom = bottom
        result.rectLeft = rectLeft
        result.rectTop = rectTop
        result.rectRight = rectRight
        result.rectBottom = rectBottom
        result.radiiTopLeft = radiiTopLeft
        result.radiiTopRight = radiiTopRight
        result.radiiBottomRight = radiiBottomRight
        result.radiiBottomLeft = radiiBottomLeft
        result.color = color
        result.clipLeft = clipLeft
        result.clipTop = clipTop
        result.clipRight = clipRight
        result.clipBottom = clipBottom
        result.clipTopLeft = clipTopLeft
        result.clipTopRight = clipTopRight
        result.clipBottomRight = clipBottomRight
        result.clipBottomLeft = clipBottomLeft
        result.width = width
        return result
    }

    private fun fastImage(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float,
        uv: Rect,
        color: Int,
        clipLeft: Float,
        clipTop: Float,
        clipRight: Float,
        clipBottom: Float,
        clipTopLeft: Float,
        clipTopRight: Float,
        clipBottomRight: Float,
        clipBottomLeft: Float,
        image: ImageBitmap,
        linear: Boolean,
        blur: Boolean,
        mask: Boolean,
    ): FastImage {
        val index = fastImageCount++
        val result = if (index < fastImagePool.size) fastImagePool[index] else FastImage().also {
            fastImagePool.add(it)
        }
        result.left = left
        result.top = top
        result.right = right
        result.bottom = bottom
        result.rectLeft = rectLeft
        result.rectTop = rectTop
        result.rectRight = rectRight
        result.rectBottom = rectBottom
        result.uv = uv
        result.color = color
        result.clipLeft = clipLeft
        result.clipTop = clipTop
        result.clipRight = clipRight
        result.clipBottom = clipBottom
        result.clipTopLeft = clipTopLeft
        result.clipTopRight = clipTopRight
        result.clipBottomRight = clipBottomRight
        result.clipBottomLeft = clipBottomLeft
        result.image = image
        result.linear = linear
        result.blur = blur
        result.mask = mask
        return result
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
            true,
            CornerRadius.Zero,
            UnitRect,
            0f,
            false,
            null,
            null,
        )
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
            val offset = i * 8
            scalar(offset, draw.left)
            scalar(offset + 1, draw.top)
            scalar(offset + 2, draw.right)
            scalar(offset + 3, draw.bottom)
            scalar(offset + 6, draw.record.toFloat())
        }
    }

    internal inline fun batchKind(draw: DeviceDraw): Int {
        val fast = draw.fast
        if (fast != null) return if (fast.opaque) 1 else 2
        if (draw.gradient != null) return 3
        if (draw.rounded != null) return 4
        if (draw.border != null) return 5
        val image = draw.imageFast
        if (image != null) {
            val base = if (image.mask) 6 else 9
            return base + (if (image.linear) 1 else 0) + (if (image.blur) 2 else 0)
        }
        return -1
    }

    internal inline fun crossesSafely(a: DeviceDraw, b: DeviceDraw): Boolean {
        if (a.blendMode != BlendMode.SrcOver || b.blendMode != BlendMode.SrcOver) return false
        if (a.backdrop != null || b.backdrop != null || a.layer != null || b.layer != null ||
            a.external != null || b.external != null
        ) return false
        return a.right + 1f <= b.left || b.right + 1f <= a.left ||
            a.bottom + 1f <= b.top || b.bottom + 1f <= a.top
    }

    /**
     * Reorders fast draws across geometrically disjoint draws so the renderer can
     * merge them into fewer pipeline batches. Overlapping draws keep painter order.
     */
    internal inline fun reorderForBatching() {
        val last = IntArray(16) { -1 }
        var index = 0
        val size = draws.size
        while (index < size) {
            val draw = draws[index]
            val kind = batchKind(draw)
            if (kind < 0) {
                index++
                continue
            }
            val previous = last[kind]
            val destination = previous + 1
            if (previous >= 0 && destination < index) {
                var safe = true
                var between = destination
                while (between < index) {
                    if (!crossesSafely(draw, draws[between])) {
                        safe = false
                        break
                    }
                    between++
                }
                if (safe) {
                    var move = index
                    while (move > destination) {
                        draws[move] = draws[move - 1]
                        move--
                    }
                    draws[destination] = draw
                    for (slot in 0 until 16) {
                        val value = last[slot]
                        if (value >= destination && value < index) last[slot] = value + 1
                    }
                    last[kind] = destination
                    index++
                    continue
                }
            }
            last[kind] = index
            index++
        }
    }

    /** Writes six vec4 attributes per fast rounded rectangle into an instance vertex buffer. */
    inline fun writeRoundVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val round = draws[first + i].rounded ?: continue
            val offset = base + i * 24
            write(offset, round.left)
            write(offset + 1, round.top)
            write(offset + 2, round.right)
            write(offset + 3, round.bottom)
            write(offset + 4, round.rectLeft)
            write(offset + 5, round.rectTop)
            write(offset + 6, round.rectRight)
            write(offset + 7, round.rectBottom)
            write(offset + 8, round.radiiTopLeft)
            write(offset + 9, round.radiiTopRight)
            write(offset + 10, round.radiiBottomRight)
            write(offset + 11, round.radiiBottomLeft)
            write(offset + 12, ((round.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((round.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (round.color and 0xFF) / 255f)
            write(offset + 15, ((round.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, round.clipLeft)
            write(offset + 17, round.clipTop)
            write(offset + 18, round.clipRight)
            write(offset + 19, round.clipBottom)
            write(offset + 20, round.clipTopLeft)
            write(offset + 21, round.clipTopRight)
            write(offset + 22, round.clipBottomRight)
            write(offset + 23, round.clipBottomLeft)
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
            val offset = base + i * 28
            write(offset, border.left)
            write(offset + 1, border.top)
            write(offset + 2, border.right)
            write(offset + 3, border.bottom)
            write(offset + 4, border.rectLeft)
            write(offset + 5, border.rectTop)
            write(offset + 6, border.rectRight)
            write(offset + 7, border.rectBottom)
            write(offset + 8, border.radiiTopLeft)
            write(offset + 9, border.radiiTopRight)
            write(offset + 10, border.radiiBottomRight)
            write(offset + 11, border.radiiBottomLeft)
            write(offset + 12, ((border.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((border.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (border.color and 0xFF) / 255f)
            write(offset + 15, ((border.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, border.clipLeft)
            write(offset + 17, border.clipTop)
            write(offset + 18, border.clipRight)
            write(offset + 19, border.clipBottom)
            write(offset + 20, border.clipTopLeft)
            write(offset + 21, border.clipTopRight)
            write(offset + 22, border.clipBottomRight)
            write(offset + 23, border.clipBottomLeft)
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
            val uv = uvTransform(image.image, image.uv)
            val offset = base + i * 24
            write(offset, image.left)
            write(offset + 1, image.top)
            write(offset + 2, image.right)
            write(offset + 3, image.bottom)
            write(offset + 4, image.rectLeft)
            write(offset + 5, image.rectTop)
            write(offset + 6, image.rectRight)
            write(offset + 7, image.rectBottom)
            write(offset + 8, uv.left)
            write(offset + 9, uv.top)
            write(offset + 10, uv.right)
            write(offset + 11, uv.bottom)
            write(offset + 12, ((image.color ushr 16) and 0xFF) / 255f)
            write(offset + 13, ((image.color ushr 8) and 0xFF) / 255f)
            write(offset + 14, (image.color and 0xFF) / 255f)
            write(offset + 15, ((image.color ushr 24) and 0xFF) / 255f)
            write(offset + 16, image.clipLeft)
            write(offset + 17, image.clipTop)
            write(offset + 18, image.clipRight)
            write(offset + 19, image.clipBottom)
            write(offset + 20, image.clipTopLeft)
            write(offset + 21, image.clipTopRight)
            write(offset + 22, image.clipBottomRight)
            write(offset + 23, image.clipBottomLeft)
        }
    }

    /** Writes two vec4 attributes per fast rectangle into an instance vertex buffer. */
    inline fun writeFastVertices(first: Int, count: Int, base: Int = 0, write: (Int, Float) -> Unit) {
        for (i in 0 until count) {
            val fast = draws[first + i].fast ?: continue
            val offset = base + i * 8
            write(offset, fast.left)
            write(offset + 1, fast.top)
            write(offset + 2, fast.right)
            write(offset + 3, fast.bottom)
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
    fun forEachOrderedBatch(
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
                val frame = draw.external!!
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
                val first = draw.imageFast!!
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
                val clipState = pushClipState()
                visible = visible.intersect(bounds(c.rect))
                val radii = c.cornerRadius.clampedTo(c.rect)
                val invertible = transform.a * transform.d - transform.b * transform.c != 0f
                if (!invertible) {
                    visible = Rect.Empty
                } else {
                    clipState.ownsRecord = true
                    clipRecord = acquireClipRecord(c.rect, radii, null, PathFillType.NonZero)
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
                val clipState = pushClipState()
                val pathBounds = c.path.bounds()
                visible = visible.intersect(bounds(pathBounds))
                val invertible = transform.a * transform.d - transform.b * transform.c != 0f
                if (!invertible) {
                    visible = Rect.Empty
                } else {
                    clipState.ownsRecord = true
                    clipRecord = acquireClipRecord(pathBounds, CornerRadius.Zero, c.path, c.fillType)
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
                    clipStateDepth--
                    if (previous.ownsRecord) clipRecordDepth--
                    clipRecord = previous.record
                    visible = previous.visible
                    fastClipOk = previous.fastOk
                    fastClipRect = previous.fastRect
                    fastClipRadii = previous.fastRadii
                    pathClipActive = previous.pathActive
                }
            }
            is DrawCommand.DrawRect -> { activeBlend = c.blendMode; rectShape(c.rect, c.brush, c.alpha) }
            is DrawCommand.DrawRoundRect -> { activeBlend = c.blendMode; roundedShape(c.rect, c.cornerRadius, c.brush, c.alpha) }
            is DrawCommand.DrawCircle -> {
                activeBlend = c.blendMode
                val r = c.radius
                rounded(Rect(c.center.x-r,c.center.y-r,c.center.x+r,c.center.y+r),CornerRadius.all(r),c.brush,c.alpha)
            }
            is DrawCommand.DrawBorder -> {
                activeBlend = c.blendMode
                borderShape(c.rect, c.cornerRadius, Brush.Solid(c.color), c.alpha, c.width)
            }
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
                    rectShape(Rect(left, c.from.y - half, right, c.from.y + half), Brush.Solid(c.color), c.alpha)
                } else if (abs(direction.x) <= 0.001f) {
                    val top = min(c.from.y, c.to.y)
                    val bottom = max(c.from.y, c.to.y)
                    rectShape(Rect(c.from.x - half, top, c.from.x + half, bottom), Brush.Solid(c.color), c.alpha)
                } else {
                    val previous = transform
                    transform *= Matrix.translation(c.from.x, c.from.y)
                    try {
                        val scale = sqrt(abs(transform.a * transform.d - transform.b * transform.c))
                            .coerceAtLeast(0.5f)
                        val mask = pathMasks?.lineMask(direction.x, direction.y, c.width, scale)
                        if (mask != null) {
                            maskShape(mask.rect, Brush.Solid(c.color), c.alpha, mask.image, true)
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
                if (!source.isEmpty) {
                    val uv = Rect(
                        source.left / whole.width,
                        source.top / whole.height,
                        source.right / whole.width,
                        source.bottom / whole.height,
                    )
                    imageShape(c.destination, Brush.Solid(Color.White), c.alpha, c.image,
                        c.filterQuality.isLinear, uv, false)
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
                            null,
                            c.filterQuality.isLinear,
                            CornerRadius.Zero,
                            uv,
                            0f,
                            false,
                            frame,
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
                if (glyphs != null && c.layout.colorMask == null &&
                    (!c.layout.isMaskReady || maskUploaded?.invoke(c.layout.mask) == false)
                ) {
                    val factor = c.alpha * alpha
                    val packedAlpha = (c.color.alpha * factor).roundToInt().coerceIn(0, 255)
                    val fast = c.blendMode == BlendMode.SrcOver && packedAlpha > 0 && !visible.isEmpty &&
                        transformFastScale > 0f && !pathClipActive && (clipRecord == null || fastClipOk)
                    if (fast) {
                        val packed = (packedAlpha shl 24) or (c.color.red shl 16) or
                            (c.color.green shl 8) or c.color.blue
                        val roundedClip = if (fastClipOk) fastClipRect else null
                        val hasClip = roundedClip != null
                        val clipRadii = if (hasClip) fastClipRadii ?: CornerRadius.Zero else CornerRadius.Zero
                        val clipLeft = if (hasClip) roundedClip!!.left else 1f
                        val clipTop = if (hasClip) roundedClip!!.top else 1f
                        val clipRight = if (hasClip) roundedClip!!.right else 0f
                        val clipBottom = if (hasClip) roundedClip!!.bottom else 0f
                        val clipTL = if (hasClip) clipRadii.topLeft else 0f
                        val clipTR = if (hasClip) clipRadii.topRight else 0f
                        val clipBR = if (hasClip) clipRadii.bottomRight else 0f
                        val clipBL = if (hasClip) clipRadii.bottomLeft else 0f
                        val scale = transformFastScale
                        val tx = transform.tx
                        val ty = transform.ty
                        val visL = visible.left
                        val visT = visible.top
                        val visR = visible.right
                        val visB = visible.bottom
                        for (index in 0 until glyphs.size) {
                            val image = glyphs.imageAt(index)
                            val left = c.origin.x + glyphs.leftAt(index)
                            val top = c.origin.y + glyphs.topAt(index)
                            val dstL = left * scale + tx
                            val dstT = top * scale + ty
                            val dstR = (left + image.width) * scale + tx
                            val dstB = (top + image.height) * scale + ty
                            val l = if (dstL > visL) dstL else visL
                            val t = if (dstT > visT) dstT else visT
                            val r = if (dstR < visR) dstR else visR
                            val b = if (dstB < visB) dstB else visB
                            if (l < r && t < b) {
                                val target = nextDraw(5)
                                target.setBounds(l, t, r, b)
                                target.imageFast = fastImage(
                                    l, t, r, b, dstL, dstT, dstR, dstB, UnitRect, packed,
                                    clipLeft, clipTop, clipRight, clipBottom,
                                    clipTL, clipTR, clipBR, clipBL,
                                    image, linear = true, blur = false, mask = true,
                                )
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
                            maskShape(bounds, brush, c.alpha, image, true)
                        }
                    }
                } else {
                    val mask = c.layout.mask
                    val maskBounds = Rect.fromLTWH(c.origin.x, c.origin.y, mask.width.toFloat(), mask.height.toFloat())
                    maskShape(maskBounds, brush, c.alpha, mask, true)
                }
                if (c.layout.decoration != TextDecoration.None) {
                    val decorationBrush = Brush.Solid(c.color)
                    val lines = c.layout.lines
                    for (lineIndex in lines.indices) {
                        val line = lines[lineIndex]
                        val y = c.origin.y + line.baseline + when (c.layout.decoration) {
                            TextDecoration.Underline -> 2f
                            TextDecoration.LineThrough -> -c.layout.lineHeight/3f
                            TextDecoration.None -> break
                        }
                        val decoration = Rect.fromLTWH(c.origin.x + line.left, y, line.width.toFloat(), maxOf(1f, c.layout.lineHeight / 14f))
                        rectShape(decoration, decorationBrush, c.alpha)
                    }
                }
            }
            is DrawCommand.DrawBackdropBlur -> {
                val target = nextDraw(6)
                target.setBounds(c.bounds.left, c.bounds.top, c.bounds.right, c.bounds.bottom)
                target.backdrop = c
            }
            is DrawCommand.DrawLayer -> { activeBlend = c.blendMode; encodeLayer(c) }
            is DrawCommand.DrawShadow -> {
                activeBlend = c.blendMode
                for (layer in 2 downTo 1) {
                    val fraction = when (layer) {
                        2 -> 0.68f
                        else -> 0.3f
                    }
                    val weight = when (layer) {
                        2 -> 0.22f
                        else -> 0.38f
                    }
                    val s = c.spread + c.blurRadius * fraction
                    val r = c.cornerRadius
                    rounded(
                        c.rect.inflate(s, s).translate(c.offsetX, c.offsetY),
                        CornerRadius(r.topLeft + s, r.topRight + s, r.bottomRight + s, r.bottomLeft + s),
                        Brush.Solid(c.color),
                        c.alpha * weight,
                    )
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
        val commands = content.commands
        for (commandIndex in commands.indices) {
            val child = commands[commandIndex]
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
                            val encodedProgressive = progressiveFilter?.let {
                                encodeProgressiveBlurLayer(it, passes, textureWidth, textureHeight)
                            }
                            val blurParams = when {
                                blurFilter != null -> encodeBlurParams(blurFilter, passes)
                                encodedProgressive != null -> encodedProgressive.params
                                else -> null
                            }
                            val white = Brush.Solid(Color.White)
                            val paint = (brushes ?: HashMap<Brush, Int>().also { brushes = it })
                                .getOrPut(white) { writeBrush(white) }
                            val clipIndex = materializeClip(clipRecord)
                            val target = nextDraw(7)
                            target.record = table.size
                            target.setBounds(device.left, device.top, device.right, device.bottom)
                            target.layer = DeviceLayer(
                                content, renderRect, textureWidth, textureHeight, blurFilter, passes,
                                progressive = progressiveFilter,
                                blurParams = blurParams,
                                blurStops = encodedProgressive?.stops,
                                blurSeparable = progressiveFilter != null &&
                                    progressiveBlurIsSeparable(progressiveFilter),
                                colorMatrix = gpuPlan.matrix,
                                offsetX = gpuPlan.offsetX,
                                offsetY = gpuPlan.offsetY,
                                blendMode = activeBlend,
                            )
                            target.blendMode = activeBlend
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
        if (activeBlend.requiresSoftwareBlend() && enableGpuLayers) {
            // Preserve the non-separable composite contract even when the
            // layer's filter itself must run on the CPU.
            val content = DisplayList.fromCommands(listOf(
                DrawCommand.DrawImage(
                    image = image,
                    destination = renderRect,
                    filterQuality = FilterQuality.Nearest,
                ),
            ))
            encodeLayer(
                DrawCommand.DrawLayer(
                    bounds = renderRect,
                    content = content,
                    filter = null,
                    alpha = c.alpha,
                    blendMode = activeBlend,
                ),
            )
            return
        }
        shape(IMAGE, renderRect, Brush.Solid(Color.White), c.alpha, image, false,
            CornerRadius.Zero, UnitRect, 0f, blur, null, null)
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

    private inline fun rectShape(rect: Rect, brush: Brush, opacity: Float) =
        shape(RECT, rect, brush, opacity, null, false, CornerRadius.Zero, UnitRect, 0f, false, null, null)

    private inline fun roundedShape(rect: Rect, corners: CornerRadius, brush: Brush, opacity: Float) =
        shape(ROUNDED_RECT, rect, brush, opacity, null, false, corners, UnitRect, 0f, false, null, null)

    private inline fun borderShape(rect: Rect, corners: CornerRadius, brush: Brush, opacity: Float, width: Float) =
        shape(BORDER, rect, brush, opacity, null, false, corners, UnitRect, width, false, null, null)

    private inline fun maskShape(
        rect: Rect,
        brush: Brush,
        opacity: Float,
        image: ImageBitmap,
        linear: Boolean,
    ) = shape(TEXT_MASK, rect, brush, opacity, image, linear, CornerRadius.Zero, UnitRect, 0f, false, null, null)

    private inline fun imageShape(
        rect: Rect,
        brush: Brush,
        opacity: Float,
        image: ImageBitmap,
        linear: Boolean,
        source: Rect,
        blur: Boolean,
    ) = shape(IMAGE, rect, brush, opacity, image, linear, CornerRadius.Zero, source, 0f, blur, null, null)

    private fun shape(kind: Int, rect: Rect, brush: Brush, opacity: Float, image: ImageBitmap?,
                      linear: Boolean, corners: CornerRadius, source: Rect,
                      borderWidth: Float, blur: Boolean, external: ExternalFrame?,
                      params: (() -> Unit)?) {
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
                val l = if (rect.left > visible.left) rect.left else visible.left
                val t = if (rect.top > visible.top) rect.top else visible.top
                val r = if (rect.right < visible.right) rect.right else visible.right
                val b = if (rect.bottom < visible.bottom) rect.bottom else visible.bottom
                if (l >= r || t >= b) return
                val aligned = l == l.toInt().toFloat() &&
                    t == t.toInt().toFloat() &&
                    r == r.toInt().toFloat() &&
                    b == b.toInt().toFloat()
                val target = nextDraw(1)
                target.setBounds(l, t, r, b)
                target.fast = fastRect(l, t, r, b, packed, a == 255 && aligned)
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && (kind == ROUNDED_RECT || (kind == RECT && clipRecord != null)) && fastScale > 0f) {
                val scale = fastScale
                val tx = transform.tx
                val ty = transform.ty
                val rl = rect.left * scale + tx
                val rt = rect.top * scale + ty
                val rr = rect.right * scale + tx
                val rb = rect.bottom * scale + ty
                val l = maxOf(rl - 0.5f, visible.left - 0.5f)
                val t = maxOf(rt - 0.5f, visible.top - 0.5f)
                val r = minOf(rr + 0.5f, visible.right + 0.5f)
                val b = minOf(rb + 0.5f, visible.bottom + 0.5f)
                if (l >= r || t >= b) return
                val maxRadius = minOf(rr - rl, rb - rt) * 0.5f
                val rTL: Float
                val rTR: Float
                val rBR: Float
                val rBL: Float
                if (maxRadius <= 0f) {
                    rTL = 0f; rTR = 0f; rBR = 0f; rBL = 0f
                } else {
                    rTL = (corners.topLeft * scale).coerceIn(0f, maxRadius)
                    rTR = (corners.topRight * scale).coerceIn(0f, maxRadius)
                    rBR = (corners.bottomRight * scale).coerceIn(0f, maxRadius)
                    rBL = (corners.bottomLeft * scale).coerceIn(0f, maxRadius)
                }
                val clip = roundedClip
                val needsClip = clip != null && !(clip.left == rl && clip.top == rt &&
                    clip.right == rr && clip.bottom == rb &&
                    roundedClipRadii.topLeft == rTL && roundedClipRadii.topRight == rTR &&
                    roundedClipRadii.bottomRight == rBR && roundedClipRadii.bottomLeft == rBL)
                val target = nextDraw(2)
                target.setBounds(l, t, r, b)
                if (needsClip) {
                    target.rounded = fastRound(
                        l, t, r, b, rl, rt, rr, rb, rTL, rTR, rBR, rBL, packed,
                        clip!!.left, clip.top, clip.right, clip.bottom,
                        roundedClipRadii.topLeft, roundedClipRadii.topRight,
                        roundedClipRadii.bottomRight, roundedClipRadii.bottomLeft,
                    )
                } else {
                    target.rounded = fastRound(
                        l, t, r, b, rl, rt, rr, rb, rTL, rTR, rBR, rBL, packed,
                        1f, 1f, 0f, 0f, 0f, 0f, 0f, 0f,
                    )
                }
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && (kind == IMAGE || kind == TEXT_MASK) && image != null && fastScale > 0f) {
                val scale = fastScale
                val tx = transform.tx
                val ty = transform.ty
                val dl = rect.left * scale + tx
                val dt = rect.top * scale + ty
                val dr = rect.right * scale + tx
                val db = rect.bottom * scale + ty
                val l = if (dl > visible.left) dl else visible.left
                val t = if (dt > visible.top) dt else visible.top
                val r = if (dr < visible.right) dr else visible.right
                val b = if (db < visible.bottom) db else visible.bottom
                if (l >= r || t >= b) return
                val clip = roundedClip
                val target = nextDraw(5)
                target.setBounds(l, t, r, b)
                target.imageFast = if (clip != null) {
                    fastImage(
                        l, t, r, b, dl, dt, dr, db, source, packed,
                        clip.left, clip.top, clip.right, clip.bottom,
                        roundedClipRadii.topLeft, roundedClipRadii.topRight,
                        roundedClipRadii.bottomRight, roundedClipRadii.bottomLeft,
                        image, linear, blur, kind == TEXT_MASK,
                    )
                } else {
                    fastImage(
                        l, t, r, b, dl, dt, dr, db, source, packed,
                        1f, 1f, 0f, 0f, 0f, 0f, 0f, 0f,
                        image, linear, blur, kind == TEXT_MASK,
                    )
                }
                return
            }
            if (blend == BlendMode.SrcOver && fastClipAllowed && !pathClipActive && enableFastBorders && kind == BORDER && borderWidth > 0f && fastScale > 0f) {
                val scale = fastScale
                val tx = transform.tx
                val ty = transform.ty
                val ol = rect.left * scale + tx
                val ot = rect.top * scale + ty
                val or = rect.right * scale + tx
                val ob = rect.bottom * scale + ty
                val outWidth = or - ol
                val outHeight = ob - ot
                val maxRadius = minOf(outWidth, outHeight) * 0.5f
                val rTL: Float
                val rTR: Float
                val rBR: Float
                val rBL: Float
                if (maxRadius <= 0f) {
                    rTL = 0f; rTR = 0f; rBR = 0f; rBL = 0f
                } else {
                    rTL = (corners.topLeft * scale).coerceIn(0f, maxRadius)
                    rTR = (corners.topRight * scale).coerceIn(0f, maxRadius)
                    rBR = (corners.bottomRight * scale).coerceIn(0f, maxRadius)
                    rBL = (corners.bottomLeft * scale).coerceIn(0f, maxRadius)
                }
                val radius = maxOf(rTL, rTR, rBR, rBL).coerceIn(0f, minOf(outWidth, outHeight) * 0.5f)
                val clip = roundedClip ?: visible
                val clipRadii = if (roundedClip != null) roundedClipRadii else CornerRadius.Zero
                val edge = borderWidth * scale
                // The border shader evaluates the analytic ring; one quad avoids
                // splitting small controls into four or eight separate GPU draws.
                if (outWidth * outHeight <= 262144f) {
                    val l = maxOf(ol, visible.left)
                    val t = maxOf(ot, visible.top)
                    val r = minOf(or, visible.right)
                    val b = minOf(ob, visible.bottom)
                    if (l < r && t < b) {
                        val target = nextDraw(4)
                        target.setBounds(l, t, r, b)
                        target.border = fastBorder(
                            l, t, r, b, ol, ot, or, ob, rTL, rTR, rBR, rBL, packed,
                            clip.left, clip.top, clip.right, clip.bottom,
                            clipRadii.topLeft, clipRadii.topRight,
                            clipRadii.bottomRight, clipRadii.bottomLeft, edge,
                        )
                    }
                } else {
                    val out = Rect(ol, ot, or, ob)
                    val parts = if (radius > 0f) listOf(
                        Rect(ol + radius, ot, or - radius, ot + edge),
                        Rect(ol + radius, ob - edge, or - radius, ob),
                        Rect(ol, ot + radius, ol + edge, ob - radius),
                        Rect(or - edge, ot + radius, or, ob - radius),
                        Rect(ol, ot, ol + radius, ot + radius),
                        Rect(or - radius, ot, or, ot + radius),
                        Rect(ol, ob - radius, ol + radius, ob),
                        Rect(or - radius, ob - radius, or, ob),
                    ) else listOf(
                        Rect(ol, ot, or, ot + edge),
                        Rect(ol, ob - edge, or, ob),
                        Rect(ol, ot + edge, ol + edge, ob - edge),
                        Rect(or - edge, ot + edge, or, ob - edge),
                    )
                    for (part in parts) {
                        val l = maxOf(part.left, visible.left)
                        val t = maxOf(part.top, visible.top)
                        val r = minOf(part.right, visible.right)
                        val b = minOf(part.bottom, visible.bottom)
                        if (l < r && t < b) {
                            val target = nextDraw(4)
                            target.setBounds(l, t, r, b)
                            target.border = fastBorder(
                                l, t, r, b, ol, ot, or, ob, rTL, rTR, rBR, rBL, packed,
                                clip.left, clip.top, clip.right, clip.bottom,
                                clipRadii.topLeft, clipRadii.topRight,
                                clipRadii.bottomRight, clipRadii.bottomLeft, edge,
                            )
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
                fastGradient(
                    device, shapeRect, shapeRadii, color0, color1,
                    resolved.start, dir,
                    if (needsClip) roundedClip!! else EmptyClip,
                    if (needsClip) roundedClipRadii else CornerRadius.Zero,
                )
            }
        } else {
            null
        }
        if (gradientFast != null) {
            val target = nextDraw(3)
            target.setBounds(
                gradientFast.bounds.left, gradientFast.bounds.top,
                gradientFast.bounds.right, gradientFast.bounds.bottom,
            )
            target.gradient = gradientFast
            return
        }
        val device = deviceBounds(rect)
        if (device.isEmpty) return
        val inverse = transform.inverted() ?: return
        val paint = (brushes ?: HashMap<Brush, Int>().also { brushes = it })
            .getOrPut(resolved) { writeBrush(resolved) }
        val clipIndex = materializeClip(clipRecord)
        val target = nextDraw(0)
        target.record = table.size
        target.setBounds(device.left, device.top, device.right, device.bottom)
        target.image = image
        target.linear = linear
        target.external = external
        target.blendMode = blend
        table.word(kind)
        table.word(clipIndex)
        table.word(paint)
        table.scalar(factor)
        table.matrix(inverse)
        table.rect(rect)
        if (params != null) {
            params()
        } else when (kind) {
            ROUNDED_RECT -> table.radii(corners.clampedTo(rect))
            BORDER -> {
                table.radii(corners.clampedTo(rect))
                table.scalar(borderWidth)
            }
            IMAGE, TEXT_MASK -> table.rect(source)
        }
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
        val clipPath = record.path
        if (clipPath == null) {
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
            val contours = clipPath.flatten(0.25f / scale)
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

    private inline fun rounded(r: Rect, corners: CornerRadius, brush: Brush, opacity: Float) =
        roundedShape(r, corners, brush, opacity)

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
                maskShape(mask.rect, brush, opacity, mask.image, true)
                return
            }
        }
        vectorPath(path, rule, brush, opacity)
    }

    private fun vectorPath(path: Path, rule: PathFillType, brush: Brush, opacity: Float) {
        val scale = maxOf(abs(transform.a)+abs(transform.c),abs(transform.b)+abs(transform.d))
        val contours = path.flatten(0.5f / scale)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var vertexPairs = 0
        for (contour in contours) {
            if (contour.size < 6) continue
            vertexPairs += contour.size / 2
            var index = 0
            while (index < contour.size) {
                val x = contour[index]
                val y = contour[index + 1]
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                index += 2
            }
        }
        if (vertexPairs == 0) return
        shape(PATH, Rect(minX, minY, maxX, maxY), brush, opacity, null, false,
            CornerRadius.Zero, UnitRect, 0f, false, null) {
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
    if (inner.isEmpty) return true
    if (outer.width <= 0f || outer.height <= 0f) return false
    if (inner.left < outer.left || inner.top < outer.top ||
        inner.right > outer.right || inner.bottom > outer.bottom
    ) return false
    val outerRadius = outerRadii.clampedTo(outer)
    val innerRadius = innerRadii.clampedTo(inner)
    val width = outer.width
    val height = outer.height
    val left = inner.left - outer.left
    val top = inner.top - outer.top
    val right = inner.right - outer.left
    val bottom = inner.bottom - outer.top
    return cornerClipContained(width, height, outerRadius.topLeft, left, top, innerRadius.topLeft) &&
        cornerClipContained(width, height, outerRadius.topRight, width - right, top, innerRadius.topRight) &&
        cornerClipContained(width, height, outerRadius.bottomRight, width - right, height - bottom,
            innerRadius.bottomRight) &&
        cornerClipContained(width, height, outerRadius.bottomLeft, left, height - bottom,
            innerRadius.bottomLeft)
}

/**
 * Checks whether a rounded inner corner stays inside the corresponding outer
 * corner. Coordinates are mirrored so the tested corner is always top-left.
 */
private fun cornerClipContained(
    outerWidth: Float,
    outerHeight: Float,
    outerRadius: Float,
    innerLeft: Float,
    innerTop: Float,
    innerRadius: Float,
): Boolean {
    val limit = minOf(outerWidth, outerHeight) * 0.5f
    val radius = outerRadius.coerceIn(0f, limit)
    if (radius <= 0f) return true
    if (innerLeft >= radius || innerTop >= radius) return true
    val cornerX = radius
    val cornerY = radius
    val maxRadiusSquared = radius * radius + 1e-3f
    if (innerRadius <= 0f) {
        val dx = innerLeft - cornerX
        val dy = innerTop - cornerY
        return dx * dx + dy * dy <= maxRadiusSquared
    }
    val innerWidth = outerWidth - innerLeft
    val innerHeight = outerHeight - innerTop
    val rb = innerRadius.coerceAtMost(minOf(innerWidth, innerHeight) * 0.5f)
    if (rb <= 0f) {
        val dx = innerLeft - cornerX
        val dy = innerTop - cornerY
        return dx * dx + dy * dy <= maxRadiusSquared
    }
    val centerX = innerLeft + rb
    val centerY = innerTop + rb
    val twoPi = PI * 2.0
    val start = PI
    val end = PI * 1.5
    fun normalize(angle: Double): Double {
        var result = angle % twoPi
        if (result < 0.0) result += twoPi
        return result
    }
    fun check(angle: Double): Boolean {
        var normalized = normalize(angle)
        if (normalized < start - 1e-4 || normalized > end + 1e-4) return true
        normalized = normalized.coerceIn(start, end)
        val x = centerX + rb * cos(normalized).toFloat()
        val y = centerY + rb * sin(normalized).toFloat()
        if (x > cornerX + 1e-3f || y > cornerY + 1e-3f) return true
        val dx = x - cornerX
        val dy = y - cornerY
        return dx * dx + dy * dy <= maxRadiusSquared
    }
    if (!check(start) || !check(end)) return false
    val dx = centerX - cornerX
    val dy = centerY - cornerY
    if (dx != 0f || dy != 0f) {
        if (!check(atan2(dy.toDouble(), dx.toDouble()))) return false
    }
    val vertical = ((cornerX - centerX) / rb).toDouble()
    if (vertical in -1.0..1.0) {
        val base = acos(vertical)
        if (!check(base) || !check(twoPi - base)) return false
    }
    val horizontal = ((cornerY - centerY) / rb).toDouble()
    if (horizontal in -1.0..1.0) {
        val base = asin(horizontal)
        if (!check(base) || !check(PI - base)) return false
    }
    return true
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
