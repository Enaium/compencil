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
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.OffscreenPixelFormat
import cn.enaium.compencil.graphics.SolidRectData
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.sdl.*
import kotlin.io.encoding.Base64
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal class SdlDeviceLost(message: String) : IllegalStateException(message)

// A failed swapchain acquisition or submission leaves this frame unpresentable. SDL may supply only a string.
internal fun deviceFailure(operation: String): Nothing = throw SdlDeviceLost("$operation failed: ${SDL.error()}")

internal fun sdlFailure(operation: String): Nothing {
    val detail = SDL.error().orEmpty()
    val message = "$operation failed: $detail"
    val normalized = detail.lowercase().replace('_', ' ')
    if (lossMessages.any { it in normalized }) throw SdlDeviceLost(message)
    throw IllegalStateException(message)
}

private val lossMessages = listOf("device lost", "device was lost", "device has been lost", "device removed",
    "device was removed", "surface lost", "surface was lost", "context lost", "egl bad surface", "out of date khr")

internal fun gpuCheck(ok: Boolean, operation: String) { if (!ok) sdlFailure(operation) }
private fun <T : Any> T?.gpu(operation: String): T = this ?: sdlFailure(operation)

/** Keeps partial device initialization and completed renderers on the same teardown path. */
internal class DeviceResources : AutoCloseable {
    private class Entry(val key: Any?, val action: () -> Unit)
    private val releases = ArrayList<Entry>()
    fun releaseWith(action: () -> Unit) { releases.add(Entry(null, action)) }
    fun <T : AutoCloseable> own(resource: T): T {
        releases.add(Entry(resource, resource::close))
        return resource
    }
    fun release(resource: AutoCloseable) {
        val index = releases.indexOfFirst { it.key === resource }
        if (index >= 0) releases.removeAt(index).action()
        else resource.close()
    }
    override fun close() {
        var failure: Throwable? = null
        while (releases.isNotEmpty()) {
            try { releases.removeAt(releases.lastIndex).action() } catch (error: Throwable) {
                if (failure == null) failure = error else failure.addSuppressed(error)
            }
        }
        failure?.let { throw it }
    }
}

/** SDL_GPU manages the Vulkan or Metal device, transfer queue and swapchain. */
private const val VERTEX_BUFFER_BYTES = 32 * 1024
private const val FAST = 0
private const val ROUND = 1
private const val BORDER = 2
private const val IMAGE = 3
private const val GENERIC = 4
private const val BACKDROP = 5
private const val LAYER = 6
private const val GRADIENT = 7
private const val YUV = 8

private class GpuBatch(
    val kind: Int,
    val offset: Int,
    val count: Int,
    val opaque: Boolean = false,
    val image: ImageBitmap? = null,
    val linear: Boolean = false,
    val blur: Boolean = false,
    val first: Int = 0,
    val backdrop: DrawCommand.DrawBackdropBlur? = null,
    val layerTexture: SDLGPUTexture? = null,
    val atlas: ImageAtlas? = null,
    val blendMode: BlendMode = BlendMode.SrcOver,
    val externalFrame: ExternalFrame? = null,
)

internal class AtlasRegion(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val image: ImageBitmap,
    val snapshot: IntArray,
    val sourcePixels: IntArray,
)

internal class AtlasUpload(val x: Int, val y: Int, val width: Int, val height: Int, val bytes: ByteArray)

internal class ImageAtlas(
    val texture: SDLGPUTexture?,
    val width: Int,
    val height: Int,
    private val padding: Int,
    val mask: Boolean = false,
) : AutoCloseable {
    val regions = HashMap<ImageBitmap, AtlasRegion>()
    val skipped = HashSet<ImageBitmap>()
    private val pending = ArrayList<AtlasRegion>()
    private val validation = HashMap<ImageBitmap, Boolean>()
    private var contentBottom = 0
    private var cursorX = padding
    private var cursorY = padding
    private var cursorRowHeight = 0

    fun beginFrame() {
        validation.clear()
    }

    fun contains(image: ImageBitmap): Boolean {
        val region = regions[image] ?: return false
        if (region.snapshot.isEmpty()) return true
        val cached = validation[image]
        if (cached != null) return cached
        val result = region.snapshot.contentEquals(image.pixels)
        validation[image] = result
        return result
    }

    /** True when [image] is either uploaded or intentionally excluded from this atlas. */
    fun isHandled(image: ImageBitmap): Boolean = contains(image) || skipped.contains(image)

    fun missing(images: List<ImageBitmap>): List<ImageBitmap> =
        images.filter { !contains(it) }

    fun uv(image: ImageBitmap, uv: Rect): Rect {
        val region = regions[image] ?: return uv
        val inverseWidth = 1f / width
        val inverseHeight = 1f / height
        return Rect(
            (region.x + uv.left * region.width) * inverseWidth,
            (region.y + uv.top * region.height) * inverseHeight,
            (region.x + uv.right * region.width) * inverseWidth,
            (region.y + uv.bottom * region.height) * inverseHeight,
        )
    }

    /**
     * Packs [images] into new shelf rows below existing content. Returns false
     * when the atlas cannot hold an image that would fit in a fresh atlas.
     */
    fun extend(images: List<ImageBitmap>, allowSkipOverflow: Boolean): Boolean {
        var x = cursorX
        var y = cursorY
        var rowHeight = cursorRowHeight
        val added = ArrayList<Pair<ImageBitmap, AtlasRegion>>()
        val skippedNow = ArrayList<ImageBitmap>()
        for (image in images) {
            val paddedWidth = image.width + padding * 2
            val paddedHeight = image.height + padding * 2
            if (paddedWidth > ATLAS_MAX_WIDTH || paddedHeight > height) {
                if (!allowSkipOverflow) return false
                skippedNow.add(image)
                continue
            }
            if (allowSkipOverflow && paddedWidth > width) {
                skippedNow.add(image)
                continue
            }
            if (paddedWidth > width) return false
            if (x + image.width + padding > width) {
                x = padding
                y += rowHeight + padding
                rowHeight = 0
            }
            if (y + image.height + padding > height) {
                if (!allowSkipOverflow) return false
                skippedNow.add(image)
                continue
            }
            val snapshot = if (image.isSealed) IntArray(0) else image.pixels.copyOf()
            val sourcePixels = if (image.premultiplied) image.toStraight().pixels else image.pixels
            val region = AtlasRegion(x, y, image.width, image.height, image, snapshot, sourcePixels)
            added.add(image to region)
            x += image.width + padding
            if (image.height > rowHeight) rowHeight = image.height
        }
        for ((image, region) in added) {
            regions[image] = region
            validation[image] = true
            pending.add(region)
            val bottom = region.y + region.height
            if (bottom > contentBottom) contentBottom = bottom
        }
        cursorX = x
        cursorY = y
        cursorRowHeight = rowHeight
        for (image in skippedNow) {
            skipped.add(image)
            validation[image] = false
        }
        return true
    }

    fun takeUpload(): AtlasUpload? {
        if (pending.isEmpty()) return null
        var top = height
        var bottom = 0
        var left = width
        var right = 0
        for (region in pending) {
            if (region.y - 1 < top) top = region.y - 1
            if (region.y + region.height + 1 > bottom) bottom = region.y + region.height + 1
            if (region.x - 1 < left) left = region.x - 1
            if (region.x + region.width + 1 > right) right = region.x + region.width + 1
        }
        top = top.coerceAtLeast(0)
        bottom = bottom.coerceAtMost(height)
        left = left.coerceAtLeast(0)
        right = right.coerceAtMost(width)
        val regions = pending.toTypedArray()
        pending.clear()
        if (right <= left || bottom <= top) return null
        val bandWidth = right - left
        val heightRows = bottom - top
        if (mask) {
            val band = ByteArray(bandWidth * heightRows)
            for (region in regions) {
                writeMaskRegion(region, top, bottom, left, right, band, bandWidth)
            }
            return AtlasUpload(left, top, bandWidth, heightRows, band)
        }
        val band = ByteArray(bandWidth * heightRows * 4)
        for (region in regions) {
            writeColorRegion(region, top, bottom, left, right, band, bandWidth)
        }
        return AtlasUpload(left, top, bandWidth, heightRows, band)
    }

    private fun writeMaskRegion(
        region: AtlasRegion,
        top: Int,
        bottom: Int,
        left: Int,
        right: Int,
        band: ByteArray,
        bandWidth: Int,
    ) {
        val x0 = maxOf(region.x - 1, left)
        val x1 = minOf(region.x + region.width + 1, right)
        val y0 = maxOf(region.y - 1, top)
        val y1 = minOf(region.y + region.height + 1, bottom)
        if (x0 >= x1 || y0 >= y1) return
        val source = region.image.pixels
        val regionX = region.x
        val regionY = region.y
        val width = region.width
        val height = region.height
        val interiorX0 = maxOf(x0, regionX)
        val interiorX1 = minOf(x1, regionX + width)
        val bandOffsetX = -left
        for (y in y0 until y1) {
            val sy = when {
                y < regionY -> 0
                y >= regionY + height -> height - 1
                else -> y - regionY
            }
            val sourceRow = sy * width
            val rowStart = (y - top) * bandWidth + bandOffsetX
            if (interiorX0 < interiorX1) {
                for (sx in interiorX0 - regionX until interiorX1 - regionX) {
                    band[rowStart + regionX + sx] = (source[sourceRow + sx] ushr 24).toByte()
                }
            }
            if (x0 < interiorX0) {
                val first = (source[sourceRow] ushr 24).toByte()
                for (x in x0 until interiorX0) band[rowStart + x] = first
            }
            if (interiorX1 < x1) {
                val last = (source[sourceRow + width - 1] ushr 24).toByte()
                for (x in interiorX1 until x1) band[rowStart + x] = last
            }
        }
    }

    private fun writeColorRegion(
        region: AtlasRegion,
        top: Int,
        bottom: Int,
        left: Int,
        right: Int,
        band: ByteArray,
        bandWidth: Int,
    ) {
        val x0 = maxOf(region.x - 1, left)
        val x1 = minOf(region.x + region.width + 1, right)
        val y0 = maxOf(region.y - 1, top)
        val y1 = minOf(region.y + region.height + 1, bottom)
        if (x0 >= x1 || y0 >= y1) return
        val source = region.sourcePixels
        val stride = bandWidth * 4
        for (y in y0 until y1) {
            val sy = (y - region.y).coerceIn(0, region.height - 1)
            val row = sy * region.width
            val bandRow = (y - top) * stride
            for (x in x0 until x1) {
                val sx = (x - region.x).coerceIn(0, region.width - 1)
                val argb = source[row + sx]
                val dst = bandRow + (x - left) * 4
                band[dst] = (argb ushr 16).toByte()
                band[dst + 1] = (argb ushr 8).toByte()
                band[dst + 2] = argb.toByte()
                band[dst + 3] = (argb ushr 24).toByte()
            }
        }
    }

    override fun close() {
        texture?.close()
    }

    companion object {
        const val ATLAS_MAX_WIDTH = 2048
        const val ATLAS_MAX_HEIGHT = 4096
        const val ATLAS_PADDING = 2
    }
}

private class SolidRectBatch(val count: Int, val opaque: Boolean, val clear: SDLColor?)

private val ByteToFloat = FloatArray(256) { it / 255f }
private val DefaultClearColor = SDLColor(255, 255, 255, 255)
private const val COMPACT_RECT_PITCH = 20

/** Outcome of drawing directly to an SDL window swapchain. */
internal enum class SdlGpuWindowFrame {
    /** The frame was submitted to the swapchain. */
    Presented,

    /** The surface/swapchain is being recreated; retry on the next frame. */
    Unavailable,

    /** The display list needs the offscreen target + [SdlGpuRenderer.presentToWindow] path. */
    Fallback,
}

private inline fun writeFloat(bytes: ByteArray, offset: Int, value: Float) {
    val bits = value.toBits()
    bytes[offset * 4] = bits.toByte()
    bytes[offset * 4 + 1] = (bits ushr 8).toByte()
    bytes[offset * 4 + 2] = (bits ushr 16).toByte()
    bytes[offset * 4 + 3] = (bits ushr 24).toByte()
}

private inline fun writeFloatBytes(bytes: ByteArray, offset: Int, value: Float) {
    val bits = value.toBits()
    bytes[offset] = bits.toByte()
    bytes[offset + 1] = (bits ushr 8).toByte()
    bytes[offset + 2] = (bits ushr 16).toByte()
    bytes[offset + 3] = (bits ushr 24).toByte()
}

internal class SdlGpuRenderer private constructor(
    driverName: String,
    private val targetFormat: Int,
    private val device: SDLGPUDevice,
    private val window: SDLWindow?,
    private val resources: DeviceResources,
    private val fastPipeline: SDLGPUGraphicsPipeline,
    private val fastOpaquePipeline: SDLGPUGraphicsPipeline,
    private val compactRectPipeline: SDLGPUGraphicsPipeline,
    private val compactOpaqueRectPipeline: SDLGPUGraphicsPipeline,
    private val roundPipeline: SDLGPUGraphicsPipeline,
    private val gradientPipeline: SDLGPUGraphicsPipeline,
    private val borderPipeline: SDLGPUGraphicsPipeline,
    private val imagePipeline: SDLGPUGraphicsPipeline,
    private val maskPipeline: SDLGPUGraphicsPipeline,
    private val blurPipeline: SDLGPUGraphicsPipeline,
    private val backdropCompositePipeline: SDLGPUGraphicsPipeline,
    private val layerBlurPipeline: SDLGPUGraphicsPipeline,
    private val blendPipeline: SDLGPUGraphicsPipeline,
    private val blurStopsFallback: SDLGPUTexture,
    private val nearest: SDLGPUSampler,
    private val linear: SDLGPUSampler,
) : SdlDeviceRenderer {
    override val name = "$driverName (SDL_GPU)"
    override var width = 0
        private set
    override var height = 0
        private set
    private var target: SDLGPUTexture? = null
    private var closed = false
    private val vulkan = driverName == SdlRendererPreference.Vulkan.name
    private val genericPipelines = HashMap<BlendMode, SDLGPUGraphicsPipeline>()
    private val layerPipelines = HashMap<BlendMode, SDLGPUGraphicsPipeline>()
    private val yuvPipelines = HashMap<BlendMode, SDLGPUGraphicsPipeline>()
    private val sourceTextures = resources.own(SourceTextureCache<SDLGPUTexture> { retire(it::close) })
    private val instances = ByteArray(MAX_BATCH_DRAWS * 32)
    private var fastVertices = ByteArray(0)
    private var roundVertices = ByteArray(0)
    private var gradientVertices = ByteArray(0)
    private var borderVertices = ByteArray(0)
    private var imageVertices = ByteArray(0)
    private var combinedVertices = ByteArray(0)
    private val gpuBatches = ArrayList<GpuBatch>(64)
    private var solidRectVertices = ByteArray(0)
    private val pendingSourceImages = ArrayList<ImageBitmap>(8)
    private var solidRectBatch: SolidRectBatch? = null
    private val viewport = ByteArray(16)
    private val layerViewport = ByteArray(16)
    private var frameSlot = 0
    internal var hasRendered = false
        private set
    private var lastWindowDisplayList: DisplayList? = null
    private var offscreenValid = false
    private var frameAtlas: ImageAtlas? = null
    private var frameMaskAtlas: ImageAtlas? = null
    private class FrameSubmission(val fence: SDLGPUFence) {
        var closers: ArrayList<() -> Unit>? = null
    }
    private val pendingFrames = ArrayDeque<FrameSubmission>()
    private var frameRetirements: ArrayList<() -> Unit>? = null

    init {
        prepareTextMaskWarmup()
    }

    private fun generalPipeline(
        layer: Boolean,
        blendMode: BlendMode = BlendMode.SrcOver,
    ): SDLGPUGraphicsPipeline {
        val cache = if (layer) layerPipelines else genericPipelines
        cache[blendMode]?.let { return it }
        val format = if (vulkan) SDLGPUShaderFormat.SPIRV else SDLGPUShaderFormat.MSL
        val vertexCode = if (vulkan) Base64.decode(DeviceShaders.vertexSpirv) else DeviceShaders.vertexMetal.encodeToByteArray()
        val fragmentCode = if (vulkan) Base64.decode(DeviceShaders.fragmentSpirv) else DeviceShaders.fragmentMetal.encodeToByteArray()
        val entryPoint = if (vulkan) "main" else "main0"
        val vertexShader = device.createShader(
            vertexCode, format, SDLGPUShaderStage.VERTEX, entryPoint, 0, 0, 0, 1,
        ).gpu("SDL_GPU vertex shader")
        val created = try {
            val fragmentShader = device.createShader(
                fragmentCode, format, SDLGPUShaderStage.FRAGMENT, entryPoint, 2, 0, 0, 0,
            ).gpu("SDL_GPU fragment shader")
            try {
                val blend = sdlGpuBlendState(blendMode, layer)
                device.createGraphicsPipeline(SDLGPUGraphicsPipelineCreateInfo(
                    vertexShader, fragmentShader, primitiveType = SDLGPUPrimitiveType.TRIANGLESTRIP,
                    vertexInputState = SDLGPUVertexInputState(),
                    targetDescriptions = listOf(SDLGPUColorTargetDescription(targetFormat, blend)),
                )).gpu(if (layer) "SDL_GPU layer pipeline" else "SDL_GPU pipeline")
            } finally {
                fragmentShader.close()
            }
        } finally {
            vertexShader.close()
        }
        val owned = resources.own(created)
        cache[blendMode] = owned
        return owned
    }

    private fun yuvPipeline(blendMode: BlendMode): SDLGPUGraphicsPipeline {
        yuvPipelines[blendMode]?.let { return it }
        val format = if (vulkan) SDLGPUShaderFormat.SPIRV else SDLGPUShaderFormat.MSL
        val vertexCode = if (vulkan) Base64.decode(DeviceShaders.vertexSpirv) else DeviceShaders.vertexMetal.encodeToByteArray()
        val fragmentCode = if (vulkan) Base64.decode(DeviceShaders.yuvFragmentSpirv) else DeviceShaders.yuvFragmentMetal.encodeToByteArray()
        val entryPoint = if (vulkan) "main" else "main0"
        val vertexShader = device.createShader(
            vertexCode, format, SDLGPUShaderStage.VERTEX, entryPoint, 0, 0, 0, 1,
        ).gpu("SDL_GPU YUV vertex shader")
        val created = try {
            val fragmentShader = device.createShader(
                fragmentCode, format, SDLGPUShaderStage.FRAGMENT, entryPoint, 3, 0, 0, 0,
            ).gpu("SDL_GPU YUV fragment shader")
            try {
                val blend = sdlGpuBlendState(blendMode, false)
                device.createGraphicsPipeline(SDLGPUGraphicsPipelineCreateInfo(
                    vertexShader, fragmentShader, primitiveType = SDLGPUPrimitiveType.TRIANGLESTRIP,
                    vertexInputState = SDLGPUVertexInputState(),
                    targetDescriptions = listOf(SDLGPUColorTargetDescription(targetFormat, blend)),
                )).gpu("SDL_GPU YUV pipeline")
            } finally {
                fragmentShader.close()
            }
        } finally {
            vertexShader.close()
        }
        val owned = resources.own(created)
        yuvPipelines[blendMode] = owned
        return owned
    }

    private class SlotResources {
        val vertexBuffers = ArrayList<Array<SDLGPUBuffer?>>()
        val vertexBufferBytes = ArrayList<IntArray>()
        val parameterTextures = ArrayList<SDLGPUTexture?>()
        val parameterTextureHeights = ArrayList<Int>()
    }

    private class LayerTextureSet {
        var width = 0
        var height = 0
        var a: SDLGPUTexture? = null
        var b: SDLGPUTexture? = null
    }

    private class FrameContext(val slot: Int) {
        var nextInvocation = 1
        var nextLayer = 0
        var commandBuffer: SDLGPUCommandBuffer? = null
    }

    private val slotResources = Array(4) { SlotResources() }
    private val layerTextureSets = ArrayList<LayerTextureSet>()
    private val pathMasks = PathMaskCache(firstSightingMaxArea = 24_000)
    private val parameterTablePool = ArrayList<ParameterTable>(4)
    private var reusableDeviceFrame: DeviceFrame? = null
    private val textMaskWarmupRequested = HashSet<TextLayout>()
    private val pendingMaskImages = ArrayList<ImageBitmap>()
    private val pendingMaskSet = HashSet<ImageBitmap>()
    private var maskUploadCooldown = 0
    private var layerQuadBuffer: SDLGPUBuffer? = null
    private var backdropA: SDLGPUTexture? = null
    private var backdropB: SDLGPUTexture? = null
    private var backdropTextureWidth = 0
    private var backdropTextureHeight = 0
    private var backdropVertexBuffer: SDLGPUBuffer? = null
    private var backdropVertexBytes = 0
    private var backdropRegionBuffer: SDLGPUBuffer? = null
    private var backdropRegionCapacity = 0

    private class BlendWorkSet(
        val width: Int,
        val height: Int,
        val a: SDLGPUTexture,
        val b: SDLGPUTexture,
        val source: SDLGPUTexture,
    ) {
        fun close() {
            a.close()
            b.close()
            source.close()
        }
    }

    private val blendWorkSets = LinkedHashMap<Long, BlendWorkSet>()
    private val blendParamBytes = ByteArray(16)

    private fun sourceTexture(image: ImageBitmap) = sourceTextures.get(image) { bitmap, owner ->
        upload(bitmap.width, bitmap.height, bitmap.rgba(), owner)
    }

    private fun blendWorkSet(width: Int, height: Int): BlendWorkSet {
        val key = (width.toLong() shl 32) xor (height.toLong() and 0xffffffffL)
        blendWorkSets[key]?.let { return it }
        val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
        fun create(label: String): SDLGPUTexture = device.createTexture(SDLGPUTextureCreateInfo(
            format = targetFormat,
            usage = usage,
            width = width,
            height = height,
        )).gpu(label)
        val a = create("SDL_GPU blend work A")
        val b = try {
            create("SDL_GPU blend work B")
        } catch (error: Throwable) {
            a.close()
            throw error
        }
        val source = try {
            create("SDL_GPU blend source")
        } catch (error: Throwable) {
            a.close()
            b.close()
            throw error
        }
        val set = BlendWorkSet(width, height, a, b, source)
        if (blendWorkSets.size >= 8) {
            val oldest = blendWorkSets.entries.first().value
            blendWorkSets.remove(blendWorkSets.keys.first())
            retire { oldest.close() }
        }
        blendWorkSets[key] = set
        return set
    }

    private fun writeBlendMode(mode: Float) {
        val bits = mode.toBits()
        for (byte in 0..3) blendParamBytes[byte] = (bits ushr (8 * byte)).toByte()
    }

    private fun retire(action: () -> Unit) {
        frameRetirements?.let {
            it.add(action)
            return
        }
        val last = pendingFrames.lastOrNull()
        if (last == null) {
            // Every submitted frame is fenced, so with no pending frame the
            // device is idle with respect to tracked resources. This branch is
            // only reachable outside a render call.
            device.waitForIdle()
            action()
            return
        }
        val closers = last.closers ?: ArrayList<() -> Unit>().also { last.closers = it }
        closers.add(action)
    }

    private fun attachRetirements(retirements: List<() -> Unit>, previousLast: FrameSubmission?) {
        if (retirements.isEmpty()) return
        val last = pendingFrames.lastOrNull()
        if (last == null || last === previousLast) {
            // No top-level submission was recorded for this frame. Do not
            // attach current-frame resources to an older fence.
            device.waitForIdle()
            retirements.forEach { it() }
            return
        }
        val closers = last.closers ?: ArrayList<() -> Unit>().also { last.closers = it }
        closers.addAll(retirements)
    }

    private fun releaseFrame(frame: FrameSubmission) {
        frame.fence.close()
        frame.closers?.forEach { it() }
    }

    private fun flushCompletedFrames() {
        while (pendingFrames.isNotEmpty()) {
            val first = pendingFrames.first()
            if (!first.fence.signaled) break
            pendingFrames.removeFirst()
            releaseFrame(first)
        }
    }

    private fun waitOldestFrame() {
        val first = pendingFrames.firstOrNull() ?: return
        first.fence.wait(0)
        pendingFrames.removeFirst()
        releaseFrame(first)
    }

    override fun resize(width: Int, height: Int) {
        check(!closed)
        if (width == this.width && height == this.height) return
        val next = if (width>0 && height>0) device.createTexture(SDLGPUTextureCreateInfo(
            format = targetFormat,
            usage = SDLGPUTextureUsage.COLOR_TARGET or SDLGPUTextureUsage.SAMPLE,
            width = width, height = height,
        )).gpu("SDL_GPU color target") else null
        val previous = target
        target = next
        if (previous != null) retire(previous::close)
        this.width = width
        this.height = height
        lastWindowDisplayList = null
        offscreenValid = false
    }

    private fun writeViewport(bytes: ByteArray, viewportWidth: Int, viewportHeight: Int) {
        for (i in 0..1) {
            val value = if (i == 0) viewportWidth.toFloat() else viewportHeight.toFloat()
            val bits = value.toBits()
            for (byte in 0..3) bytes[i * 4 + byte] = (bits ushr (8 * byte)).toByte()
        }
    }

    private fun writeViewport() = writeViewport(viewport, width, height)

    private fun slotResources(slot: Int, invocation: Int): SlotResources {
        val entry = slotResources[slot]
        while (entry.vertexBuffers.size <= invocation) {
            entry.vertexBuffers.add(arrayOfNulls(5))
            entry.vertexBufferBytes.add(IntArray(5))
            entry.parameterTextures.add(null)
            entry.parameterTextureHeights.add(0)
        }
        return entry
    }

    private fun vertexBuffer(slot: Int, invocation: Int, kind: Int, requiredBytes: Int): SDLGPUBuffer {
        val entry = slotResources(slot, invocation)
        entry.vertexBuffers[invocation][kind]?.let { current ->
            if (entry.vertexBufferBytes[invocation][kind] >= requiredBytes) return current
        }
        var capacity = VERTEX_BUFFER_BYTES
        while (capacity < requiredBytes) capacity *= 2
        val next = resources.own(device.createBuffer(SDLGPUBufferCreateInfo(
            SDLGPUBufferUsage.VERTEX, capacity,
        )).gpu("SDL_GPU reusable vertex buffer"))
        val previous = entry.vertexBuffers[invocation][kind]
        if (previous != null) retire { resources.release(previous) }
        entry.vertexBuffers[invocation][kind] = next
        entry.vertexBufferBytes[invocation][kind] = capacity
        return next
    }

    private fun parameterTexture(slot: Int, invocation: Int, width: Int, height: Int): SDLGPUTexture {
        val entry = slotResources(slot, invocation)
        val current = entry.parameterTextures[invocation]
        if (current == null || entry.parameterTextureHeights[invocation] < height) {
            val nextHeight = maxOf(height, 256)
            val next = resources.own(device.createTexture(SDLGPUTextureCreateInfo(
                format = SDLGPUTextureFormat.R8G8B8A8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
                width = width, height = nextHeight,
            )).gpu("SDL_GPU parameter texture"))
            if (current != null) retire { resources.release(current) }
            entry.parameterTextures[invocation] = next
            entry.parameterTextureHeights[invocation] = nextHeight
            return next
        }
        return current
    }

    private fun layerTextures(index: Int, width: Int, height: Int, blur: Boolean): LayerTextureSet {
        while (layerTextureSets.size <= index) layerTextureSets.add(LayerTextureSet())
        val set = layerTextureSets[index]
        if (set.a == null || set.width != width || set.height != height) {
            val previousA = set.a
            val previousB = set.b
            set.a = null
            set.b = null
            set.width = 0
            set.height = 0
            if (previousA != null || previousB != null) {
                // Resizing an animated layer is common. Retire the previous
                // textures behind the last submitted frame fence instead of
                // stalling the UI thread with SDL_GPU device.waitForIdle().
                retire {
                    previousA?.close()
                    previousB?.close()
                }
            }
            val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
            set.a = device.createTexture(SDLGPUTextureCreateInfo(
                format = targetFormat,
                usage = usage,
                width = width,
                height = height,
            )).gpu("SDL_GPU layer texture")
            set.width = width
            set.height = height
        }
        if (blur && set.b == null) {
            val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
            set.b = try {
                device.createTexture(SDLGPUTextureCreateInfo(
                    format = targetFormat,
                    usage = usage,
                    width = width,
                    height = height,
                )).gpu("SDL_GPU layer blur texture")
            } catch (error: Throwable) {
                set.a?.close()
                set.a = null
                set.b = null
                set.width = 0
                set.height = 0
                throw error
            }
        }
        return set
    }

    private fun ensureLayerQuadBuffer(): SDLGPUBuffer {
        layerQuadBuffer?.let { return it }
        val next = device.createBuffer(SDLGPUBufferCreateInfo(
            SDLGPUBufferUsage.VERTEX, 96,
        )).gpu("SDL_GPU layer blur vertex buffer")
        layerQuadBuffer = next
        return next
    }

    private fun blurLayerTextures(
        set: LayerTextureSet,
        passes: Int,
        width: Int,
        height: Int,
        params: FloatArray,
        separable: Boolean,
        stops: ByteArray?,
        cmd: SDLGPUCommandBuffer,
    ): SDLGPUTexture {
        val a = checkNotNull(set.a) { "Missing layer texture" }
        if (passes <= 0) return a
        val b = checkNotNull(set.b) { "Missing layer blur texture" }
        val quad = ByteArray(96)
        val buffer = ensureLayerQuadBuffer()
        val stopsTexture = if (stops != null) {
            val texture = device.createTexture(SDLGPUTextureCreateInfo(
                format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
                usage = SDLGPUTextureUsage.SAMPLE,
                width = BLUR_LUT_SIZE,
                height = 1,
            )).gpu("SDL_GPU blur stops texture")
            retire(texture::close)
            gpuCheck(
                texture.upload(stops, BLUR_LUT_SIZE * 4, 0, 0, BLUR_LUT_SIZE, 1),
                "SDL_GPU blur stops upload",
            )
            texture
        } else {
            blurStopsFallback
        }
        var source = a
        var destination = b
        repeat(passes) { passIndex ->
            val finalGrain = stops != null && passIndex == passes - 1
            if (passIndex == 0 || separable || finalGrain) {
                val passParams = if (finalGrain) {
                    params.copyOf().also { it[0] += BLUR_GRAIN_FINAL }
                } else {
                    params
                }
                writeBackdropQuad(
                    quad, 0, Rect(0f, 0f, width.toFloat(), height.toFloat()),
                    Rect(0f, 0f, 1f, 1f), passParams, vertical = separable && passIndex % 2 == 1,
                )
                gpuCheck(cmd.uploadToBuffer(buffer, quad), "SDL_GPU layer blur vertex upload")
            }
            val pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(
                destination, SDLColor(0, 0, 0, 0),
            ))).gpu("SDL_GPU layer blur pass")
            try {
                writeViewport(layerViewport, width, height)
                cmd.pushVertexUniformData(0, layerViewport)
                pass.bindGraphicsPipeline(layerBlurPipeline)
                pass.bindVertexBuffers(buffer to 0)
                pass.bindGraphicsTextureSamplers(0, source to linear, stopsTexture to nearest)
                pass.drawPrimitives(4)
            } finally {
                pass.end()
            }
            val previous = source
            source = destination
            destination = previous
        }
        return source
    }

    private fun upload(width: Int, height: Int, bytes: ByteArray, frame: DeviceResources): SDLGPUTexture {
        val texture = frame.own(device.createTexture(SDLGPUTextureCreateInfo(
            format = SDLGPUTextureFormat.R8G8B8A8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
            width = width, height = height,
        )).gpu("SDL_GPU sampled texture"))
        gpuCheck(texture.upload(bytes,width*4,0,0,width,height),"SDL_GPU texture upload")
        return texture
    }

    private class YuvPlaneData(
        val luma: ByteArray,
        val chroma: ByteArray,
        val lumaWidth: Int,
        val lumaHeight: Int,
        val chromaWidth: Int,
        val chromaHeight: Int,
    )

    private fun packYuv(frame: ExternalFrame, handle: ExternalImageHandle.Yuv): YuvPlaneData? {
        val format = frame.format
        if (!format.isYuv || handle.format != format) return null
        val width = handle.width
        val height = handle.height
        val chromaWidth = (width + 1) / 2
        val chromaHeight = (height + 1) / 2
        val p010 = format == OffscreenPixelFormat.P010
        val sampleBytes = if (p010) 2 else 1
        val lumaRow = width * sampleBytes
        val lumaStride = handle.strides.getOrNull(0) ?: lumaRow
        if (lumaStride < lumaRow || handle.planes.isEmpty() || handle.planes[0].size < lumaStride * height) return null
        fun tenBit(sample: ByteArray, offset: Int): Int {
            val low = sample[offset].toInt() and 0xFF
            val high = if (offset + 1 < sample.size) sample[offset + 1].toInt() and 0x03 else 0
            return ((high shl 8) or low) * 255 / 1023
        }
        val luma = ByteArray(width * height)
        if (p010) {
            for (y in 0 until height) for (x in 0 until width) {
                luma[y * width + x] = tenBit(handle.planes[0], y * lumaStride + x * 2).toByte()
            }
        } else {
            for (y in 0 until height) {
                handle.planes[0].copyInto(luma, y * width, y * lumaStride, y * lumaStride + width)
            }
        }
        val chroma = ByteArray(chromaWidth * chromaHeight * 2)
        when (format) {
            OffscreenPixelFormat.NV12, OffscreenPixelFormat.P010 -> {
                if (handle.planes.size < 2) return null
                val rowBytes = width * sampleBytes
                val stride = handle.strides.getOrNull(1) ?: rowBytes
                if (stride < rowBytes || handle.planes[1].size < stride * chromaHeight) return null
                for (y in 0 until chromaHeight) for (x in 0 until chromaWidth) {
                    val src = y * stride + x * sampleBytes * 2
                    val u = if (p010) tenBit(handle.planes[1], src) else handle.planes[1][src].toInt() and 0xFF
                    val v = if (p010) tenBit(handle.planes[1], src + sampleBytes) else handle.planes[1][src + 1].toInt() and 0xFF
                    val dst = (y * chromaWidth + x) * 2
                    chroma[dst] = u.toByte()
                    chroma[dst + 1] = v.toByte()
                }
            }
            OffscreenPixelFormat.I420 -> {
                if (handle.planes.size < 3) return null
                val uStride = handle.strides.getOrNull(1) ?: chromaWidth
                val vStride = handle.strides.getOrNull(2) ?: chromaWidth
                if (uStride < chromaWidth || vStride < chromaWidth ||
                    handle.planes[1].size < uStride * chromaHeight ||
                    handle.planes[2].size < vStride * chromaHeight
                ) return null
                for (y in 0 until chromaHeight) for (x in 0 until chromaWidth) {
                    val dst = (y * chromaWidth + x) * 2
                    chroma[dst] = handle.planes[1][y * uStride + x]
                    chroma[dst + 1] = handle.planes[2][y * vStride + x]
                }
            }
            else -> return null
        }
        return YuvPlaneData(luma, chroma, width, height, chromaWidth, chromaHeight)
    }

    /**
     * Packs all fast-path images and text masks used by a frame into one
     * texture. Uploading each mask through its own immediate command buffer
     * stalls mobile Vulkan drivers for milliseconds per mask; one atlas upload
     * and one sampler bind per batch keeps page changes within a frame budget.
     */
    private fun prepareAtlas(
        frame: DeviceFrame,
        forMasks: Boolean,
        extraMasks: List<ImageBitmap>? = null,
        context: FrameContext,
    ): ImageAtlas? {
        val current = if (forMasks) frameMaskAtlas else frameAtlas
        val padding = ImageAtlas.ATLAS_PADDING
        fun canAtlas(image: ImageBitmap): Boolean =
            image.width + padding * 2 <= ImageAtlas.ATLAS_MAX_WIDTH &&
                image.height + padding * 2 <= ImageAtlas.ATLAS_MAX_HEIGHT
        if (current != null) {
            current.beginFrame()
            var hasEligible = false
            var allPresent = true
            val draws = frame.draws
            for (drawIndex in draws.indices) {
                val draw = draws[drawIndex]
                val fast = draw.imageFast ?: continue
                if (fast.blur || fast.mask != forMasks || !canAtlas(fast.image)) continue
                hasEligible = true
                if (!current.isHandled(fast.image)) {
                    allPresent = false
                    break
                }
            }
            if (allPresent && forMasks && extraMasks != null) {
                for (maskIndex in extraMasks.indices) {
                    val image = extraMasks[maskIndex]
                    if (!canAtlas(image)) continue
                    hasEligible = true
                    if (!current.isHandled(image)) {
                        allPresent = false
                        break
                    }
                }
            }
            if (!hasEligible) return null
            if (allPresent) return current
            val missing = ArrayList<ImageBitmap>()
            val missingSeen = HashSet<ImageBitmap>()
            for (drawIndex in draws.indices) {
                val draw = draws[drawIndex]
                val fast = draw.imageFast ?: continue
                if (fast.blur || fast.mask != forMasks || !canAtlas(fast.image)) continue
                val image = fast.image
                if (!current.isHandled(image) && missingSeen.add(image)) missing.add(image)
            }
            if (forMasks && extraMasks != null) {
                for (maskIndex in extraMasks.indices) {
                    val image = extraMasks[maskIndex]
                    if (!canAtlas(image)) continue
                    if (!current.isHandled(image) && missingSeen.add(image)) missing.add(image)
                }
            }
            val ordered = missing.sortedWith(
                compareByDescending<ImageBitmap> { it.height }.thenByDescending { it.width },
            )
            if (current.extend(ordered, allowSkipOverflow = false)) {
                uploadAtlasBand(current, context)
                return current
            }
            if (forMasks) frameMaskAtlas = null else frameAtlas = null
            retire(current::close)
        }
        val images = ArrayList<ImageBitmap>()
        val seen = HashSet<ImageBitmap>()
        val draws = frame.draws
        for (drawIndex in draws.indices) {
            val draw = draws[drawIndex]
            val fast = draw.imageFast ?: continue
            if (fast.blur || fast.mask != forMasks || !canAtlas(fast.image)) continue
            val image = fast.image
            if (seen.add(image)) images.add(image)
        }
        if (forMasks && extraMasks != null) {
            for (maskIndex in extraMasks.indices) {
                val image = extraMasks[maskIndex]
                if (!canAtlas(image)) continue
                if (seen.add(image)) images.add(image)
            }
        }
        if (images.isEmpty()) return null
        val next = buildAtlas(images, forMasks, context)
        if (forMasks) frameMaskAtlas = next else frameAtlas = next
        return next
    }

    private fun uploadAtlasBand(atlas: ImageAtlas, context: FrameContext) {
        val pending = atlas.takeUpload() ?: return
        val texture = atlas.texture ?: return
        val bandStride = pending.width * (if (atlas.mask) 1 else 4)
        val cmd = context.commandBuffer
        val uploaded = if (cmd != null) {
            fastUploadToTexture(
                device, cmd, texture, pending.bytes, bandStride,
                pixelsPerRow = pending.width,
                x = pending.x, y = pending.y, width = pending.width, height = pending.height,
                slot = context.slot,
            )
        } else {
            texture.upload(
                pending.bytes,
                bandStride,
                pending.x,
                pending.y,
                pending.width,
                pending.height,
            )
        }
        gpuCheck(uploaded, "SDL_GPU atlas upload")
    }

    private fun buildAtlas(images: List<ImageBitmap>, mask: Boolean, context: FrameContext): ImageAtlas? {
        val padding = ImageAtlas.ATLAS_PADDING
        val maxHeight = ImageAtlas.ATLAS_MAX_HEIGHT
        val atlasWidth = ImageAtlas.ATLAS_MAX_WIDTH
        val eligible = images.filter {
            it.width + padding * 2 <= atlasWidth && it.height + padding * 2 <= maxHeight
        }
        if (eligible.isEmpty()) return null
        val ordered = eligible.sortedWith(
            compareByDescending<ImageBitmap> { it.height }.thenByDescending { it.width },
        )
        var x = padding
        var y = padding
        var rowHeight = 0
        var bottom = padding
        for (image in ordered) {
            if (x + image.width + padding > atlasWidth) {
                x = padding
                y += rowHeight + padding
                rowHeight = 0
            }
            val imageBottom = y + image.height
            if (imageBottom > bottom) bottom = imageBottom
            x += image.width + padding
            if (image.height > rowHeight) rowHeight = image.height
        }
        var capacityHeight = if (mask) maxHeight else 256
        val requiredHeight = (bottom + padding).coerceAtMost(maxHeight)
        while (capacityHeight < requiredHeight && capacityHeight < maxHeight) capacityHeight *= 2
        val texture = device.createTexture(SDLGPUTextureCreateInfo(
            format = if (mask) SDLGPUTextureFormat.R8_UNORM else SDLGPUTextureFormat.R8G8B8A8_UNORM,
            usage = SDLGPUTextureUsage.SAMPLE,
            width = atlasWidth,
            height = capacityHeight,
        )).gpu("SDL_GPU atlas texture")
        val atlas = ImageAtlas(texture, atlasWidth, capacityHeight, padding, mask)
        if (!atlas.extend(ordered, allowSkipOverflow = true) || atlas.regions.isEmpty()) {
            texture.close()
            return null
        }
        uploadAtlasBand(atlas, context)
        return atlas
    }

    /**
     * A display list made only of unclipped solid rectangles needs no parameter
     * table, brush map, draw records or per-shape objects. Encode the whole
     * frame directly into the specialized rect vertex format and submit one
     * instanced draw. This is the hot path for charts, grids and backgrounds.
     */
    private fun encodeSolidRects(displayList: DisplayList): Boolean {
        val commands = displayList.commands
        if (commands.isEmpty()) return false
        val capacity = commands.size * 32
        if (solidRectVertices.size != capacity) solidRectVertices = ByteArray(capacity)
        val vertices = solidRectVertices
        var count = 0
        var opaque = true
        var clear: SDLColor? = null
        var offset = 0
        for ((index, command) in commands.withIndex()) {
            if (command !is DrawCommand.DrawRect) return false
            val color = (command.brush as? Brush.Solid)?.color ?: return false
            if (command.alpha != 1f) return false
            val rect = command.rect
            if (index == 0 && color.isOpaque && rect.left <= 0f && rect.top <= 0f &&
                rect.right >= width && rect.bottom >= height) {
                clear = SDLColor(color.red, color.green, color.blue, color.alpha)
                continue
            }
            writeFloat(vertices, offset, rect.left)
            writeFloat(vertices, offset + 1, rect.top)
            writeFloat(vertices, offset + 2, rect.right)
            writeFloat(vertices, offset + 3, rect.bottom)
            writeFloat(vertices, offset + 4, color.redFloat)
            writeFloat(vertices, offset + 5, color.greenFloat)
            writeFloat(vertices, offset + 6, color.blueFloat)
            writeFloat(vertices, offset + 7, color.alphaFloat)
            offset += 8
            count++
            if (!color.isOpaque ||
                rect.left != rect.left.toInt().toFloat() ||
                rect.top != rect.top.toInt().toFloat() ||
                rect.right != rect.right.toInt().toFloat() ||
                rect.bottom != rect.bottom.toInt().toFloat()
            ) opaque = false
        }
        solidRectBatch = SolidRectBatch(count, opaque, clear)
        return true
    }

    private fun encodeCompactSolidRects(data: SolidRectData): Boolean {
        val capacity = data.count * COMPACT_RECT_PITCH
        if (solidRectVertices.size != capacity) solidRectVertices = ByteArray(capacity)
        val vertices = solidRectVertices
        var count = 0
        var opaque = true
        var clear: SDLColor? = null
        val bounds = data.bounds
        val colors = data.colors
        for (index in 0 until data.count) {
            val at = index * 4
            val left = bounds[at]
            val top = bounds[at + 1]
            val right = bounds[at + 2]
            val bottom = bounds[at + 3]
            val argb = colors[index]
            val alpha = (argb ushr 24) and 0xFF
            if (index == 0 && alpha == 255 && left <= 0f && top <= 0f && right >= width && bottom >= height) {
                clear = SDLColor((argb ushr 16) and 0xFF, (argb ushr 8) and 0xFF, argb and 0xFF, alpha)
                continue
            }
            // writeFloat takes a float index; bounds occupy the first 4 floats
            // and the normalized RGBA color shares the fifth 4-byte slot.
            val floatBase = count * 5
            writeFloat(vertices, floatBase, left)
            writeFloat(vertices, floatBase + 1, top)
            writeFloat(vertices, floatBase + 2, right)
            writeFloat(vertices, floatBase + 3, bottom)
            val colorByte = count * COMPACT_RECT_PITCH + 16
            // UBYTE4_NORM supplies the normalized RGBA color directly without
            // float conversion or 16 bytes of redundant vertex storage.
            vertices[colorByte] = ((argb ushr 16) and 0xFF).toByte()
            vertices[colorByte + 1] = ((argb ushr 8) and 0xFF).toByte()
            vertices[colorByte + 2] = (argb and 0xFF).toByte()
            vertices[colorByte + 3] = alpha.toByte()
            count++
            if (alpha != 255 ||
                left != left.toInt().toFloat() ||
                top != top.toInt().toFloat() ||
                right != right.toInt().toFloat() ||
                bottom != bottom.toInt().toFloat()
            ) opaque = false
        }
        solidRectBatch = SolidRectBatch(count, opaque, clear)
        return true
    }

    private fun encodeSolidBatch(displayList: DisplayList): Boolean {
        val compact = displayList.solidRects
        return if (compact != null) encodeCompactSolidRects(compact) else encodeSolidRects(displayList)
    }

    private fun drawSolidRects(
        cmd: SDLGPUCommandBuffer,
        targetTexture: SDLGPUTexture,
        slot: Int,
        batch: SolidRectBatch,
        compact: Boolean,
    ) {
        if (batch.count > 0) {
            val buffer = vertexBuffer(slot, 0, 0, solidRectVertices.size)
            gpuCheck(
                fastUploadToBuffer(device, cmd, buffer, solidRectVertices, 0, slot),
                "SDL_GPU solid rectangle upload",
            )
        }
        cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(targetTexture, batch.clear ?: DefaultClearColor)))
            .gpu("SDL_GPU solid rectangle render pass").use { pass ->
                if (batch.count > 0) {
                    writeViewport()
                    cmd.pushVertexUniformData(0, viewport)
                    pass.bindGraphicsPipeline(
                        if (compact) {
                            if (batch.opaque) compactOpaqueRectPipeline else compactRectPipeline
                        } else {
                            if (batch.opaque) fastOpaquePipeline else fastPipeline
                        },
                    )
                    pass.bindVertexBuffers(vertexBuffer(slot, 0, 0, 0) to 0)
                    pass.drawPrimitives(4, batch.count)
                }
            }
    }

    private fun renderSolidRects(displayList: DisplayList): Boolean {
        val compact = displayList.solidRects != null
        if (!encodeSolidBatch(displayList)) return false
        val batch = solidRectBatch!!
        val slot = frameSlot
        frameSlot = (frameSlot + 1) % slotResources.size
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
        var submitted = false
        try {
            fastUploadFrameBegin(device, slot)
            drawSolidRects(cmd, checkNotNull(target) { "Missing SDL_GPU color target" }, slot, batch, compact)
            submitted = true
            val fence = device.submitAndAcquireFence(cmd)
                ?: deviceFailure("SDL_GPU solid rectangle submission")
            pendingFrames.addLast(FrameSubmission(fence))
            while (pendingFrames.size > 3) waitOldestFrame()
        } finally {
            if (!submitted) cmd.close()
        }
        hasRendered = true
        return true
    }

    private fun containsBackdrop(displayList: DisplayList): Boolean {
        val commands = displayList.commands
        for (commandIndex in commands.indices) {
            val command = commands[commandIndex]
            if (command is DrawCommand.DrawBackdropBlur) return true
            if (command is DrawCommand.DrawLayer && containsBackdrop(command.content)) return true
        }
        return false
    }

    /**
     * Renders and presents in one command buffer directly to the window
     * swapchain when supported.
     *
     * SDL reports a temporarily unavailable swapchain (for example while an
     * Android Activity surface is being recreated after resume) by returning
     * no texture, not as a device loss. Those frames are cancelled and retried
     * on the next loop iteration so SDL_GPU can recreate its surface itself.
     */
    internal fun renderToWindow(displayList: DisplayList, frameWidth: Int, frameHeight: Int): SdlGpuWindowFrame {
        check(!closed)
        val win = window ?: return SdlGpuWindowFrame.Fallback
        if (frameWidth <= 0 || frameHeight <= 0) return SdlGpuWindowFrame.Fallback
        // Vulkan/Metal swapchain textures are valid render targets but are not
        // guaranteed to be copy sources. Keep backdrop capture and non-fixed
        // blend capture on the offscreen target path.
        if (displayList.requiresSoftwareBlend() || containsBackdrop(displayList)) return SdlGpuWindowFrame.Fallback
        val effective = displayList
        flushCompletedFrames()
        val previousLast = pendingFrames.lastOrNull()
        val retirements = ArrayList<() -> Unit>()
        frameRetirements = retirements
        try {
            val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
            var owned = true
            try {
                val swap = try {
                    device.acquireSwapchainTexture(cmd, win)
                } catch (error: Throwable) {
                    runCatching { cmd.close() }
                    owned = false
                    throw error
                }
                if (swap == null) {
                    runCatching { cmd.close() }
                    owned = false
                    return SdlGpuWindowFrame.Unavailable
                }
                val swapTexture = swap.texture
                if (swapTexture == null) {
                    runCatching { cmd.close() }
                    owned = false
                    return SdlGpuWindowFrame.Unavailable
                }
                val compact = effective.solidRects != null
                val solid = if (compact) encodeCompactSolidRects(effective.solidRects!!) else encodeSolidRects(effective)
                if (solid) {
                    val batch = solidRectBatch!!
                    val slot = frameSlot
                    frameSlot = (frameSlot + 1) % slotResources.size
                    fastUploadFrameBegin(device, slot)
                    drawSolidRects(cmd, swapTexture, slot, batch, compact)
                    owned = false
                    val fence = device.submitAndAcquireFence(cmd)
                        ?: deviceFailure("SDL_GPU swapchain submission")
                    pendingFrames.addLast(FrameSubmission(fence))
                    while (pendingFrames.size > 3) waitOldestFrame()
                } else {
                    val slot = frameSlot
                    frameSlot = (frameSlot + 1) % slotResources.size
                    sourceTextures.beginFrame()
                    fastUploadFrameBegin(device, slot)
                    val context = FrameContext(slot)
                    context.commandBuffer = cmd
                    try {
                        renderFrame(effective, swapTexture, frameWidth, frameHeight, DefaultClearColor, context, 0)
                    } finally {
                        sourceTextures.endFrame()
                        val pending = context.commandBuffer
                        context.commandBuffer = null
                        if (pending != null) runCatching { pending.close() }
                        owned = false
                    }
                }
                attachRetirements(retirements, previousLast)
                hasRendered = true
                lastWindowDisplayList = effective
                offscreenValid = false
                frameRetirements = null
                return SdlGpuWindowFrame.Presented
            } finally {
                if (owned) runCatching { cmd.close() }
            }
        } catch (error: Throwable) {
            frameRetirements = null
            if (retirements.isNotEmpty()) {
                runCatching { device.waitForIdle() }
                retirements.forEach { runCatching(it).getOrNull() }
            }
            throw error
        } finally {
            frameRetirements = null
        }
    }

    override fun render(displayList: DisplayList) {
        check(!closed)
        flushCompletedFrames()
        val target = target ?: return
        val effective = displayList.isolateSoftwareBlends()
        val previousLast = pendingFrames.lastOrNull()
        val retirements = ArrayList<() -> Unit>()
        frameRetirements = retirements
        try {
            if (renderSolidRects(effective)) {
                attachRetirements(retirements, previousLast)
                lastWindowDisplayList = null
                offscreenValid = true
                return
            }
            val slot = frameSlot
            frameSlot = (frameSlot + 1) % slotResources.size
            sourceTextures.beginFrame()
            fastUploadFrameBegin(device, slot)
            val context = FrameContext(slot)
            context.commandBuffer = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
            try {
                try {
                    renderFrame(effective, target, width, height, DefaultClearColor, context, 0)
                } finally {
                    sourceTextures.endFrame()
                }
            } finally {
                val cmd = context.commandBuffer
                context.commandBuffer = null
                if (cmd != null) runCatching { cmd.close() }
            }
            attachRetirements(retirements, previousLast)
            hasRendered = true
            lastWindowDisplayList = null
            offscreenValid = true
        } catch (error: Throwable) {
            frameRetirements = null
            if (retirements.isNotEmpty()) {
                runCatching { device.waitForIdle() }
                retirements.forEach { runCatching(it).getOrNull() }
            }
            throw error
        } finally {
            frameRetirements = null
        }
    }

    private inline fun writeFastImageVertices(
        frame: DeviceFrame,
        first: Int,
        count: Int,
        base: Int,
        atlas: ImageAtlas?,
    ) {
        var at = base * 4
        var index = first
        val end = first + count
        while (index < end) {
            val image = frame.draws[index].imageFast
            index++
            if (image == null) {
                at += 96
                continue
            }
            val region = if (atlas != null) atlas.regions[image.image] else null
            val uv = image.uv
            val uvLeft: Float
            val uvTop: Float
            val uvRight: Float
            val uvBottom: Float
            if (region != null) {
                val inverseWidth = 1f / atlas!!.width
                val inverseHeight = 1f / atlas.height
                uvLeft = (region.x + uv.left * region.width) * inverseWidth
                uvTop = (region.y + uv.top * region.height) * inverseHeight
                uvRight = (region.x + uv.right * region.width) * inverseWidth
                uvBottom = (region.y + uv.bottom * region.height) * inverseHeight
            } else {
                uvLeft = uv.left
                uvTop = uv.top
                uvRight = uv.right
                uvBottom = uv.bottom
            }
            writeFloatBytes(imageVertices, at, image.left)
            writeFloatBytes(imageVertices, at + 4, image.top)
            writeFloatBytes(imageVertices, at + 8, image.right)
            writeFloatBytes(imageVertices, at + 12, image.bottom)
            writeFloatBytes(imageVertices, at + 16, image.rectLeft)
            writeFloatBytes(imageVertices, at + 20, image.rectTop)
            writeFloatBytes(imageVertices, at + 24, image.rectRight)
            writeFloatBytes(imageVertices, at + 28, image.rectBottom)
            writeFloatBytes(imageVertices, at + 32, uvLeft)
            writeFloatBytes(imageVertices, at + 36, uvTop)
            writeFloatBytes(imageVertices, at + 40, uvRight)
            writeFloatBytes(imageVertices, at + 44, uvBottom)
            val color = image.color
            writeFloatBytes(imageVertices, at + 48, ((color ushr 16) and 0xFF) / 255f)
            writeFloatBytes(imageVertices, at + 52, ((color ushr 8) and 0xFF) / 255f)
            writeFloatBytes(imageVertices, at + 56, (color and 0xFF) / 255f)
            writeFloatBytes(imageVertices, at + 60, ((color ushr 24) and 0xFF) / 255f)
            writeFloatBytes(imageVertices, at + 64, image.clipLeft)
            writeFloatBytes(imageVertices, at + 68, image.clipTop)
            writeFloatBytes(imageVertices, at + 72, image.clipRight)
            writeFloatBytes(imageVertices, at + 76, image.clipBottom)
            writeFloatBytes(imageVertices, at + 80, image.clipTopLeft)
            writeFloatBytes(imageVertices, at + 84, image.clipTopRight)
            writeFloatBytes(imageVertices, at + 88, image.clipBottomRight)
            writeFloatBytes(imageVertices, at + 92, image.clipBottomLeft)
            at += 96
        }
    }

    private fun renderFrame(
        displayList: DisplayList,
        target: SDLGPUTexture,
        frameWidth: Int,
        frameHeight: Int,
        clearColor: SDLColor,
        context: FrameContext,
        invocation: Int,
    ) {
        if (frameWidth <= 0 || frameHeight <= 0) return
        var blockingMasks: ArrayList<TextLayout>? = null
        var asyncMasks: ArrayList<TextLayout>? = null
        if (invocation == 0) {
            val commands = displayList.commands
            for (commandIndex in commands.indices) {
                val command = commands[commandIndex]
                if (command !is DrawCommand.DrawText) continue
                val layout = command.layout
                val glyphs = layout.glyphs
                if (glyphs == null) {
                    if (layout.needsMaskWarmup) {
                        (blockingMasks ?: ArrayList<TextLayout>().also { blockingMasks = it }).add(layout)
                    }
                } else if (!layout.isMaskReady) {
                    if (textMaskWarmupRequested.add(layout)) {
                        (asyncMasks ?: ArrayList<TextLayout>().also { asyncMasks = it }).add(layout)
                    }
                } else {
                    textMaskWarmupRequested.remove(layout)
                    val mask = layout.mask
                    if (frameMaskAtlas?.contains(mask) != true && pendingMaskSet.add(mask)) {
                        pendingMaskImages.add(mask)
                    }
                }
            }
            blockingMasks?.let(::warmTextMasks)
            asyncMasks?.let(::enqueueTextMaskWarmup)
            if (textMaskWarmupRequested.size > 1024) {
                textMaskWarmupRequested.removeAll { it.isMaskReady }
            }
        }
        if (maskUploadCooldown > 0) maskUploadCooldown--
        val slot = context.slot
        val table = if (parameterTablePool.isNotEmpty()) parameterTablePool.removeAt(parameterTablePool.lastIndex)
            else ParameterTable()
        try {
        pathMasks.beginFrame()
        val maskUploaded: (ImageBitmap) -> Boolean = { image -> frameMaskAtlas?.contains(image) == true }
        val frame = if (invocation == 0 && reusableDeviceFrame?.matches(frameWidth, frameHeight) == true) {
            reusableDeviceFrame!!.also {
                it.maskUploaded = maskUploaded
                it.reset(displayList, frameWidth, frameHeight, table)
            }
        } else {
            DeviceFrame(displayList, frameWidth, frameHeight, table,
                enableFastBorders = true, enableGpuBlur = true, enableGpuLayers = true,
                enableGpuYuv = true, pathMasks = pathMasks, enableFastGradients = true,
                maskUploaded = maskUploaded).also {
                if (invocation == 0) reusableDeviceFrame = it
            }
        }
        var renderedLayers: HashMap<DeviceLayer, SDLGPUTexture>? = null
        val draws = frame.draws
        for (drawIndex in draws.indices) {
            val draw = draws[drawIndex]
            val layer = draw.layer ?: continue
            val set = layerTextures(context.nextLayer++, layer.textureWidth, layer.textureHeight,
                layer.blurPasses > 0)
            val source = checkNotNull(set.a) { "Missing SDL_GPU layer texture" }
            renderFrame(layer.content, source, layer.textureWidth, layer.textureHeight,
                SDLColor(0, 0, 0, 0), context, context.nextInvocation++)
            val result = if (layer.blurPasses > 0) {
                blurLayerTextures(
                    set, layer.blurPasses, layer.textureWidth, layer.textureHeight,
                    checkNotNull(layer.blurParams) { "Missing SDL_GPU layer blur encoding" },
                    layer.blurSeparable,
                    layer.blurStops,
                    checkNotNull(context.commandBuffer) { "Missing frame command buffer" },
                )
            } else source
            (renderedLayers ?: HashMap<DeviceLayer, SDLGPUTexture>().also { renderedLayers = it })[layer] = result
        }
        val flushPendingMasks = invocation == 0 && pendingMaskImages.isNotEmpty() && (maskUploadCooldown <= 0 || pendingMaskImages.size >= 16)
        val extraMasks = if (flushPendingMasks) pendingMaskImages.toList() else null
        val colorAtlas = if (invocation == 0) prepareAtlas(frame, false, null, context) else null
        val maskAtlas = if (invocation == 0) prepareAtlas(frame, true, extraMasks, context) else null
        if (flushPendingMasks) {
            pendingMaskImages.clear()
            pendingMaskSet.clear()
            maskUploadCooldown = 8
        }
        var clear = clearColor
        while (frame.draws.isNotEmpty()) {
            val first = frame.draws.first()
            val fast = first.fast
            if (fast != null && fast.opaque && first.left <= 0f && first.top <= 0f &&
                first.right >= frameWidth && first.bottom >= frameHeight) {
                clear = SDLColor((fast.color ushr 16) and 0xFF, (fast.color ushr 8) and 0xFF,
                    fast.color and 0xFF, (fast.color ushr 24) and 0xFF)
                frame.draws.removeAt(0)
            } else break
        }
        frame.reorderForBatching()

        // Build all vertex data first, then upload it through the same command
        // buffer. SDLGPUBuffer.setData creates and submits its own command
        // buffer, so using it per batch serializes the UI thread against the GPU.
        val batches = gpuBatches
        batches.clear()
        pendingSourceImages.clear()
        // Reusing these arrays across frames is intentional: growing them must copy the
        // batches already encoded for this frame, otherwise earlier draws become zeroed.
        var fastUsed = 0
        var roundUsed = 0
        var gradientUsed = 0
        var borderUsed = 0
        var imageUsed = 0
        var backdropUsed = 0
        frame.forEachOrderedBatch(
            maxSpecialized = Int.MAX_VALUE,
            maxGenericBatch = MAX_BATCH_DRAWS,
            fast = { first, count, opaque ->
                val base = fastUsed
                fastUsed += count * 8
                if (fastVertices.size < fastUsed * 4) fastVertices = fastVertices.copyOf(fastUsed * 4)
                frame.writeFastVertices(first, count, base) { offset, value ->
                    writeFloat(fastVertices, offset, value)
                }
                batches.add(GpuBatch(FAST, base * 4, count, opaque = opaque))
            },
            rounded = { first, count ->
                val base = roundUsed
                roundUsed += count * 24
                if (roundVertices.size < roundUsed * 4) roundVertices = roundVertices.copyOf(roundUsed * 4)
                frame.writeRoundVertices(first, count, base) { offset, value ->
                    writeFloat(roundVertices, offset, value)
                }
                batches.add(GpuBatch(ROUND, base * 4, count))
            },
            gradient = { first, count ->
                val base = gradientUsed
                gradientUsed += count * 32
                if (gradientVertices.size < gradientUsed * 4) gradientVertices = gradientVertices.copyOf(gradientUsed * 4)
                frame.writeGradientVertices(first, count, base) { offset, value ->
                    writeFloat(gradientVertices, offset, value)
                }
                batches.add(GpuBatch(GRADIENT, base * 4, count))
            },
            border = { first, count ->
                val base = borderUsed
                borderUsed += count * 28
                if (borderVertices.size < borderUsed * 4) borderVertices = borderVertices.copyOf(borderUsed * 4)
                frame.writeBorderVertices(first, count, base) { offset, value ->
                    writeFloat(borderVertices, offset, value)
                }
                batches.add(GpuBatch(BORDER, base * 4, count))
            },
            fastImage = { first, count, bitmap, useLinear, blur, isMask ->
                val base = imageUsed
                imageUsed += count * 24
                if (imageVertices.size < imageUsed * 4) imageVertices = imageVertices.copyOf(imageUsed * 4)
                val candidates = if (isMask) maskAtlas else colorAtlas
                val atlas = if (blur) null else candidates?.takeIf { it.contains(bitmap) }
                writeFastImageVertices(frame, first, count, base, atlas)
                if (atlas != null) {
                    batches.add(GpuBatch(IMAGE, base * 4, count, linear = useLinear, blur = blur, atlas = atlas))
                } else {
                    pendingSourceImages.add(bitmap)
                    batches.add(GpuBatch(IMAGE, base * 4, count, image = bitmap, linear = useLinear, blur = blur))
                }
            },
            generic = { first, count, bitmap, useLinear ->
                if (bitmap != null) pendingSourceImages.add(bitmap)
                batches.add(GpuBatch(GENERIC, 0, count, image = bitmap, linear = useLinear, first = first,
                    blendMode = frame.draws[first].blendMode))
            },
            backdrop = { command ->
                batches.add(GpuBatch(BACKDROP, 0, 0, first = backdropUsed, backdrop = command))
                backdropUsed++
            },
            layer = { index ->
                val deviceLayer = checkNotNull(frame.draws[index].layer) { "Missing GPU layer" }
                val texture = checkNotNull(renderedLayers?.get(deviceLayer)) { "Missing rendered GPU layer" }
                batches.add(GpuBatch(LAYER, 0, 1, first = index, layerTexture = texture,
                    blendMode = deviceLayer.blendMode))
            },
            external = { first, count, externalFrame, linear ->
                if (externalFrame.handle is ExternalImageHandle.Yuv) {
                    batches.add(GpuBatch(
                        YUV, 0, count, linear = linear, first = first,
                        blendMode = frame.draws[first].blendMode, externalFrame = externalFrame,
                    ))
                }
            },
            fastImageGroup = { image, isMask, blur ->
                val atlas = if (isMask) maskAtlas else colorAtlas
                if (!blur && atlas != null && atlas.contains(image)) atlas else image
            },
        )

        val fastSize = fastUsed * 4
        val roundSize = roundUsed * 4
        val gradientSize = gradientUsed * 4
        val borderSize = borderUsed * 4
        val imageSize = imageUsed * 4
        val fastOffset = 0
        val roundOffset = fastOffset + fastSize
        val gradientOffset = roundOffset + roundSize
        val borderOffset = gradientOffset + gradientSize
        val imageOffset = borderOffset + borderSize
        val combinedSize = imageOffset + imageSize
        val combinedBytes = if (combinedSize == 0) null else {
            if (combinedVertices.size < combinedSize) {
                val aligned = ((combinedSize + 4095) / 4096) * 4096
                combinedVertices = ByteArray(maxOf(aligned, combinedVertices.size * 2))
            }
            val combined = combinedVertices
            if (fastSize > 0) fastVertices.copyInto(combined, fastOffset, 0, fastSize)
            if (roundSize > 0) roundVertices.copyInto(combined, roundOffset, 0, roundSize)
            if (gradientSize > 0) gradientVertices.copyInto(combined, gradientOffset, 0, gradientSize)
            if (borderSize > 0) borderVertices.copyInto(combined, borderOffset, 0, borderSize)
            if (imageSize > 0) imageVertices.copyInto(combined, imageOffset, 0, imageSize)
            combined
        }
        val backdropBytes = if (backdropUsed == 0) null else buildBackdropVertices(batches, backdropUsed)
        val backdropBuffer = if (backdropBytes != null) ensureBackdropBuffer(backdropBytes.size) else null
        val backdropRegionData = if (backdropUsed == 0) null else buildBackdropRegions(batches, backdropUsed)
        val backdropRegionBuffer = if (backdropRegionData != null) {
            ensureBackdropRegionBuffer(backdropRegionData.size)
        } else null
        val backdropTextures = if (backdropUsed == 0) null else ensureBackdropTextures()

        // Frames made only of the specialized pipelines do not sample the parameter table.
        val parameters = if (batches.any { it.kind == GENERIC || it.kind == LAYER || it.kind == YUV }) {
            val texture = parameterTexture(slot, invocation, table.width, table.height)
            gpuCheck(texture.upload(table.pixels(), table.width * 4, 0, 0, table.width, table.height),
                "SDL_GPU parameter upload")
            texture
        } else null
        val yuvTextures = HashMap<GpuBatch, Pair<SDLGPUTexture, SDLGPUTexture>>()
        for (batch in batches) {
            if (batch.kind != YUV) continue
            val externalFrame = batch.externalFrame ?: continue
            val handle = externalFrame.handle as? ExternalImageHandle.Yuv ?: continue
            val data = packYuv(externalFrame, handle) ?: continue
            val luma = device.createTexture(SDLGPUTextureCreateInfo(
                format = SDLGPUTextureFormat.R8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
                width = data.lumaWidth, height = data.lumaHeight,
            )).gpu("SDL_GPU YUV luma texture")
            retire(luma::close)
            val chroma = device.createTexture(SDLGPUTextureCreateInfo(
                format = SDLGPUTextureFormat.R8G8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
                width = data.chromaWidth, height = data.chromaHeight,
            )).gpu("SDL_GPU YUV chroma texture")
            retire(chroma::close)
            gpuCheck(luma.upload(data.luma, data.lumaWidth, 0, 0, data.lumaWidth, data.lumaHeight),
                "SDL_GPU YUV luma upload")
            gpuCheck(chroma.upload(data.chroma, data.chromaWidth * 2, 0, 0, data.chromaWidth, data.chromaHeight),
                "SDL_GPU YUV chroma upload")
            yuvTextures[batch] = luma to chroma
        }
        for (image in pendingSourceImages) sourceTexture(image)
        val cmd = checkNotNull(context.commandBuffer) { "Missing frame command buffer" }
        var sharedVertexBuffer: SDLGPUBuffer? = null
            if (combinedBytes != null) {
                sharedVertexBuffer = vertexBuffer(slot, invocation, 0, combinedBytes.size)
                gpuCheck(
                    fastUploadToBuffer(device, cmd, sharedVertexBuffer!!, combinedBytes, 0, context.slot),
                    "SDL_GPU combined vertex upload",
                )
            }
            if (backdropBytes != null && backdropBuffer != null) {
                gpuCheck(cmd.uploadToBuffer(backdropBuffer, backdropBytes), "SDL_GPU backdrop vertex upload")
            }
            if (backdropRegionData != null && backdropRegionBuffer != null) {
                gpuCheck(cmd.uploadToBuffer(backdropRegionBuffer, backdropRegionData),
                    "SDL_GPU backdrop region vertex upload")
            }
            val hasNonSeparable = batches.any { it.kind == LAYER && it.blendMode.requiresSoftwareBlend() }
            val blendWork = if (hasNonSeparable) blendWorkSet(frameWidth, frameHeight) else null
            var currentColor = if (blendWork != null) blendWork.a else target
            var otherColor = if (blendWork != null) blendWork.b else target
            var pass: SDLGPURenderPass? = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(currentColor, clear)))
                .gpu("SDL_GPU render pass")
            var uniformKind = 0
            var boundPipeline: SDLGPUGraphicsPipeline? = null
            fun ensureViewport() {
                if (uniformKind != 1) {
                    writeViewport(viewport, frameWidth, frameHeight)
                    cmd.pushVertexUniformData(0, viewport)
                    uniformKind = 1
                }
            }
            fun bindPipeline(open: SDLGPURenderPass, targetPipeline: SDLGPUGraphicsPipeline) {
                if (boundPipeline !== targetPipeline) {
                    open.bindGraphicsPipeline(targetPipeline)
                    boundPipeline = targetPipeline
                }
            }
            try {
                for (batch in batches) {
                    if (batch.kind == BACKDROP) {
                        val open = checkNotNull(pass) { "Missing render pass before backdrop blur" }
                        open.end()
                        pass = null
                        val textures = checkNotNull(backdropTextures) { "Missing backdrop textures" }
                        val buffer = checkNotNull(backdropBuffer) { "Missing backdrop vertex buffer" }
                        val regionBuffer = checkNotNull(backdropRegionBuffer) { "Missing backdrop region vertex buffer" }
                        applyBackdrop(cmd, batch.backdrop!!, batch.first, textures, buffer, regionBuffer, currentColor)
                        pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(currentColor, loadOp = SDLGPULoadOp.LOAD)))
                            .gpu("SDL_GPU post-backdrop render pass")
                        uniformKind = 0
                        boundPipeline = null
                        continue
                    }
                    if (batch.kind == LAYER && blendWork != null &&
                        batch.blendMode.requiresSoftwareBlend()
                    ) {
                        val open = checkNotNull(pass) { "Missing render pass before blend" }
                        open.end()
                        pass = null
                        uniformKind = 0
                        boundPipeline = null
                        val parameterTexture = checkNotNull(parameters) { "parameter texture for a blend layer" }
                        val layerTexture = checkNotNull(batch.layerTexture) { "layer texture for a blend layer" }
                        // Render only the isolated layer composite into a transparent full-size source.
                        val sourcePass = cmd.beginRenderPass(listOf(
                            SDLGPUColorTargetInfo(blendWork.source, SDLColor(0, 0, 0, 0)),
                        )).gpu("SDL_GPU blend source render pass")
                        try {
                            frame.writeInstances(batch.first, batch.count) { offset, value ->
                                writeFloat(instances, offset, value)
                            }
                            cmd.pushVertexUniformData(0, instances)
                            sourcePass.bindGraphicsPipeline(generalPipeline(layer = true, blendMode = BlendMode.SrcOver))
                            sourcePass.bindGraphicsTextureSamplers(
                                0, parameterTexture to nearest, layerTexture to nearest,
                            )
                            sourcePass.drawPrimitives(4, batch.count)
                        } finally {
                            sourcePass.end()
                        }
                        // Combine the premultiplied source with the current destination.
                        val blendPass = cmd.beginRenderPass(listOf(
                            SDLGPUColorTargetInfo(otherColor, SDLColor(0, 0, 0, 0)),
                        )).gpu("SDL_GPU blend composite pass")
                        try {
                            writeBlendMode(batch.blendMode.ordinal.toFloat())
                            cmd.pushFragmentUniformData(0, blendParamBytes)
                            blendPass.bindGraphicsPipeline(blendPipeline)
                            blendPass.bindGraphicsTextureSamplers(
                                0, blendWork.source to linear, currentColor to linear,
                            )
                            blendPass.drawPrimitives(4)
                        } finally {
                            blendPass.end()
                        }
                        val previous = currentColor
                        currentColor = otherColor
                        otherColor = previous
                        pass = cmd.beginRenderPass(listOf(
                            SDLGPUColorTargetInfo(currentColor, loadOp = SDLGPULoadOp.LOAD),
                        )).gpu("SDL_GPU post-blend render pass")
                        uniformKind = 0
                        boundPipeline = null
                        continue
                    }
                    val open = checkNotNull(pass) { "Missing render pass" }
                    when (batch.kind) {
                        FAST -> {
                            ensureViewport()
                            // Offscreen layer targets are premultiplied; straight opaque writes
                            // corrupt anti-aliased edges on a transparent target.
                            bindPipeline(
                                open,
                                if (batch.opaque && invocation == 0) fastOpaquePipeline else fastPipeline,
                            )
                            open.bindVertexBuffers(checkNotNull(sharedVertexBuffer) to (fastOffset + batch.offset))
                            open.drawPrimitives(4, batch.count)
                        }
                        ROUND -> {
                            ensureViewport()
                            bindPipeline(open, roundPipeline)
                            open.bindVertexBuffers(checkNotNull(sharedVertexBuffer) to (roundOffset + batch.offset))
                            open.drawPrimitives(4, batch.count)
                        }
                        GRADIENT -> {
                            ensureViewport()
                            bindPipeline(open, gradientPipeline)
                            open.bindVertexBuffers(checkNotNull(sharedVertexBuffer) to (gradientOffset + batch.offset))
                            open.drawPrimitives(4, batch.count)
                        }
                        BORDER -> {
                            ensureViewport()
                            bindPipeline(open, borderPipeline)
                            open.bindVertexBuffers(checkNotNull(sharedVertexBuffer) to (borderOffset + batch.offset))
                            open.drawPrimitives(4, batch.count)
                        }
                        IMAGE -> {
                            ensureViewport()
                            val useMaskPipeline = batch.atlas?.mask == true
                            bindPipeline(
                                open,
                                when {
                                    batch.blur -> blurPipeline
                                    useMaskPipeline -> maskPipeline
                                    else -> imagePipeline
                                },
                            )
                            open.bindVertexBuffers(checkNotNull(sharedVertexBuffer) to (imageOffset + batch.offset))
                            val source = batch.atlas?.texture ?: sourceTexture(batch.image!!)
                            open.bindGraphicsTextureSamplers(0, source to if (batch.linear) linear else nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                        LAYER -> {
                            frame.writeInstances(batch.first, batch.count) { offset, value -> writeFloat(instances, offset, value) }
                            cmd.pushVertexUniformData(0, instances)
                            uniformKind = 2
                            bindPipeline(open, generalPipeline(layer = true, blendMode = batch.blendMode))
                            val parameterTexture = checkNotNull(parameters) { "parameter texture for a layer draw" }
                            val layerTexture = checkNotNull(batch.layerTexture) { "layer texture for a layer draw" }
                            open.bindGraphicsTextureSamplers(0, parameterTexture to nearest, layerTexture to nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                        YUV -> {
                            val textures = yuvTextures[batch] ?: continue
                            frame.writeInstances(batch.first, batch.count) { offset, value -> writeFloat(instances, offset, value) }
                            cmd.pushVertexUniformData(0, instances)
                            uniformKind = 2
                            bindPipeline(open, yuvPipeline(batch.blendMode))
                            val parameterTexture = checkNotNull(parameters) { "parameter texture for a YUV draw" }
                            open.bindGraphicsTextureSamplers(
                                0,
                                parameterTexture to nearest,
                                textures.first to if (batch.linear) linear else nearest,
                                textures.second to nearest,
                            )
                            open.drawPrimitives(4, batch.count)
                        }
                        else -> {
                            frame.writeInstances(batch.first, batch.count) { offset, value -> writeFloat(instances, offset, value) }
                            cmd.pushVertexUniformData(0, instances)
                            uniformKind = 2
                            bindPipeline(open, generalPipeline(layer = false, blendMode = batch.blendMode))
                            val parameterTexture = checkNotNull(parameters) { "parameter texture for a general draw" }
                            val image = batch.image?.let(::sourceTexture) ?: parameterTexture
                            open.bindGraphicsTextureSamplers(0, parameterTexture to nearest, image to if (batch.linear) linear else nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                    }
                }
                pass?.end()
                pass = null
                if (blendWork != null) {
                    val copyPass = cmd.beginRenderPass(listOf(
                        SDLGPUColorTargetInfo(target, clearColor),
                    )).gpu("SDL_GPU blend copy render pass")
                    try {
                        writeBlendMode(-1f)
                        cmd.pushFragmentUniformData(0, blendParamBytes)
                        copyPass.bindGraphicsPipeline(blendPipeline)
                        copyPass.bindGraphicsTextureSamplers(
                            0, currentColor to linear, blendWork.source to linear,
                        )
                        copyPass.drawPrimitives(4)
                    } finally {
                        copyPass.end()
                    }
                }
            } finally {
                pass?.end()
            }
            if (invocation == 0) {
                // SDL takes ownership when submit is called, including submission failures.
                context.commandBuffer = null
                val fence = device.submitAndAcquireFence(cmd) ?: deviceFailure("SDL_GPU render submission")
                pendingFrames.addLast(FrameSubmission(fence))
                while (pendingFrames.size > 3) waitOldestFrame()
            }
        } finally {
            if (parameterTablePool.size < 8) parameterTablePool.add(table)
        }
    }

    private fun sdlGpuBlendState(mode: BlendMode, layer: Boolean): SDLGPUBlendState {
        fun state(src: Int, dst: Int, alphaSrc: Int = src, alphaDst: Int = dst) =
            SDLGPUBlendState(
                srcColorBlendFactor = src,
                dstColorBlendFactor = dst,
                srcAlphaBlendFactor = alphaSrc,
                dstAlphaBlendFactor = alphaDst,
            )
        if (layer && mode == BlendMode.SrcOver) {
            return state(SDLGPUBlendFactor.ONE, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
        }
        return when (mode) {
            BlendMode.SrcOver -> state(SDLGPUBlendFactor.SRC_ALPHA, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                SDLGPUBlendFactor.ONE, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
            BlendMode.Clear -> state(SDLGPUBlendFactor.ZERO, SDLGPUBlendFactor.ZERO)
            BlendMode.Src -> state(SDLGPUBlendFactor.ONE, SDLGPUBlendFactor.ZERO)
            BlendMode.Dst -> state(SDLGPUBlendFactor.ZERO, SDLGPUBlendFactor.ONE)
            BlendMode.DstOver -> state(SDLGPUBlendFactor.ONE_MINUS_DST_ALPHA, SDLGPUBlendFactor.ONE)
            BlendMode.SrcIn -> state(SDLGPUBlendFactor.DST_ALPHA, SDLGPUBlendFactor.ZERO)
            BlendMode.DstIn -> state(SDLGPUBlendFactor.ZERO, SDLGPUBlendFactor.SRC_ALPHA)
            BlendMode.SrcOut -> state(SDLGPUBlendFactor.ONE_MINUS_DST_ALPHA, SDLGPUBlendFactor.ZERO)
            BlendMode.DstOut -> state(SDLGPUBlendFactor.ZERO, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
            BlendMode.SrcAtop -> state(SDLGPUBlendFactor.DST_ALPHA, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
            BlendMode.DstAtop -> state(SDLGPUBlendFactor.ONE_MINUS_DST_ALPHA, SDLGPUBlendFactor.SRC_ALPHA)
            BlendMode.Xor -> state(SDLGPUBlendFactor.ONE_MINUS_DST_ALPHA, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
            BlendMode.Plus -> state(SDLGPUBlendFactor.ONE, SDLGPUBlendFactor.ONE)
            BlendMode.Modulate -> state(SDLGPUBlendFactor.DST_COLOR, SDLGPUBlendFactor.ZERO)
            BlendMode.Multiply -> state(SDLGPUBlendFactor.DST_COLOR, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
            BlendMode.Screen -> state(SDLGPUBlendFactor.ONE, SDLGPUBlendFactor.ONE_MINUS_SRC_COLOR)
            else -> state(SDLGPUBlendFactor.SRC_ALPHA, SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)
        }
    }

    private fun buildBackdropVertices(batches: List<GpuBatch>, count: Int): ByteArray {
        val bytes = ByteArray((count + 1) * 96)
        writeBackdropQuad(bytes, 0, Rect(0f, 0f, width.toFloat(), height.toFloat()),
            Rect(0f, 0f, 1f, 1f))
        var index = 0
        val surface = Rect(0f, 0f, width.toFloat(), height.toFloat())
        for (batch in batches) {
            val command = batch.backdrop ?: continue
            val bounds = command.bounds.intersect(surface)
            writeBackdropQuad(bytes, (index + 1) * 24, bounds,
                Rect(bounds.left / width, bounds.top / height, bounds.right / width, bounds.bottom / height))
            index++
        }
        return bytes
    }

    private data class BackdropRegion(
        val passes: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val blurParams: FloatArray,
    )

    private fun backdropRegion(command: DrawCommand.DrawBackdropBlur): BackdropRegion? {
        val bounds = command.bounds.intersect(Rect(0f, 0f, width.toFloat(), height.toFloat()))
        if (bounds.isEmpty) return null
        val maxSigma = maxOf(command.sigmaX, command.sigmaY)
        val passes = ceil(2f * maxSigma * maxSigma).toInt().coerceIn(1, 32)
        val blurParams = encodeBackdropBlurParams(
            command.sigmaX, command.sigmaY, passes, command.tileMode,
        )
        // Only copy and blur the destination plus the kernel support instead
        // of the whole target. A 3x3 separable pass expands support by one
        // screen pixel, so two extra pixels keep bilinear sampling exact.
        val padding = passes + 2
        val left = max(0, floor(bounds.left).toInt() - padding)
        val top = max(0, floor(bounds.top).toInt() - padding)
        val right = min(width, ceil(bounds.right).toInt() + padding)
        val bottom = min(height, ceil(bounds.bottom).toInt() + padding)
        if (right <= left || bottom <= top) return null
        return BackdropRegion(
            passes, left, top, right, bottom, blurParams,
        )
    }

    private fun buildBackdropRegions(batches: List<GpuBatch>, count: Int): ByteArray {
        val bytes = ByteArray(count * 96)
        var index = 0
        for (batch in batches) {
            val command = batch.backdrop ?: continue
            val region = backdropRegion(command)
            if (region != null) {
                writeBackdropQuad(
                    bytes,
                    index * 24,
                    Rect(region.left.toFloat(), region.top.toFloat(), region.right.toFloat(), region.bottom.toFloat()),
                    Rect(
                        region.left.toFloat() / width,
                        region.top.toFloat() / height,
                        region.right.toFloat() / width,
                        region.bottom.toFloat() / height,
                    ),
                    region.blurParams,
                )
            }
            index++
        }
        return bytes
    }

    private fun writeBackdropQuad(
        bytes: ByteArray,
        offset: Int,
        bounds: Rect,
        uv: Rect,
        blurParams: FloatArray? = null,
        vertical: Boolean = false,
    ) {
        val values = floatArrayOf(
            bounds.left, bounds.top, bounds.right, bounds.bottom,
            bounds.left, bounds.top, bounds.right, bounds.bottom,
            uv.left, uv.top, uv.right, uv.bottom,
            1f, 1f, 1f, 1f,
            if (blurParams == null) 1f else if (vertical) blurParams[0] + BLUR_AXIS_VERTICAL else blurParams[0],
            blurParams?.get(1) ?: 1f,
            blurParams?.get(2) ?: 0f, blurParams?.get(3) ?: 0f,
            blurParams?.get(4) ?: 0f, blurParams?.get(5) ?: 0f,
            blurParams?.get(6) ?: 0f, blurParams?.get(7) ?: 0f,
        )
        for (index in values.indices) writeFloat(bytes, offset + index, values[index])
    }

    private fun ensureBackdropRegionBuffer(requiredBytes: Int): SDLGPUBuffer {
        val current = backdropRegionBuffer
        if (current != null && backdropRegionCapacity >= requiredBytes) return current
        if (current != null) retire { current.close() }
        val capacity = maxOf(requiredBytes, 1024)
        val next = device.createBuffer(SDLGPUBufferCreateInfo(
            SDLGPUBufferUsage.VERTEX, capacity,
        )).gpu("SDL_GPU backdrop region vertex buffer")
        backdropRegionBuffer = next
        backdropRegionCapacity = capacity
        return next
    }

    private fun ensureBackdropBuffer(requiredBytes: Int): SDLGPUBuffer {
        val current = backdropVertexBuffer
        if (current != null && backdropVertexBytes >= requiredBytes) return current
        // Recreating a buffer while a previously submitted frame still samples
        // it would be a use-after-free. Retire it behind the pending frame
        // fence so growth does not stall the UI thread.
        if (current != null) retire { current.close() }
        val capacity = maxOf(requiredBytes, 1024)
        val next = device.createBuffer(SDLGPUBufferCreateInfo(
            SDLGPUBufferUsage.VERTEX, capacity,
        )).gpu("SDL_GPU backdrop vertex buffer")
        backdropVertexBuffer = next
        backdropVertexBytes = capacity
        return next
    }

    private fun ensureBackdropTextures(): Pair<SDLGPUTexture, SDLGPUTexture> {
        val currentA = backdropA
        val currentB = backdropB
        if (currentA != null && currentB != null && backdropTextureWidth == width && backdropTextureHeight == height) {
            return currentA to currentB
        }
        if (currentA != null || currentB != null) {
            retire {
                currentA?.close()
                currentB?.close()
            }
        }
        val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
        fun create(label: String): SDLGPUTexture = device.createTexture(SDLGPUTextureCreateInfo(
            format = targetFormat,
            usage = usage,
            width = width,
            height = height,
        )).gpu(label)
        val a = create("SDL_GPU backdrop capture texture")
        val b = try {
            create("SDL_GPU backdrop blur texture")
        } catch (error: Throwable) {
            a.close()
            throw error
        }
        backdropA = a
        backdropB = b
        backdropTextureWidth = width
        backdropTextureHeight = height
        return a to b
    }

    /**
     * GPU-only backdrop effect: copy the current color target to a scratch
     * texture, ping-pong the blur pipeline without leaving the GPU, then
     * composite the result back through the no-blend pipeline.
     */
    private fun applyBackdrop(
        cmd: SDLGPUCommandBuffer,
        command: DrawCommand.DrawBackdropBlur,
        quadIndex: Int,
        textures: Pair<SDLGPUTexture, SDLGPUTexture>,
        quadBuffer: SDLGPUBuffer,
        regionBuffer: SDLGPUBuffer,
        targetTexture: SDLGPUTexture,
    ) {
        val region = backdropRegion(command) ?: return
        val x0 = region.left
        val y0 = region.top
        val regionWidth = region.right - x0
        val regionHeight = region.bottom - y0
        val passes = region.passes
        gpuCheck(cmd.copyTextureToTexture(
            source = targetTexture,
            destination = textures.first,
            width = regionWidth,
            height = regionHeight,
            depth = 1,
            sourceX = x0,
            sourceY = y0,
            destinationX = x0,
            destinationY = y0,
        ), "SDL_GPU backdrop capture")
        var source = textures.first
        var destination = textures.second
        repeat(passes) {
            // LOAD avoids clearing the full target while the region quad only
            // rasterizes the requested backdrop rectangle.
            val pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(
                texture = destination,
                loadOp = SDLGPULoadOp.LOAD,
            ))).gpu("SDL_GPU backdrop blur pass")
            try {
                writeViewport()
                cmd.pushVertexUniformData(0, viewport)
                pass.bindGraphicsPipeline(blurPipeline)
                pass.bindVertexBuffers(regionBuffer to (quadIndex * 96))
                pass.bindGraphicsTextureSamplers(0, source to linear, blurStopsFallback to nearest)
                pass.drawPrimitives(4)
            } finally {
                pass.end()
            }
            val previous = source
            source = destination
            destination = previous
        }
        val composite = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(targetTexture, loadOp = SDLGPULoadOp.LOAD)))
            .gpu("SDL_GPU backdrop composite pass")
        try {
            writeViewport()
            cmd.pushVertexUniformData(0, viewport)
            composite.bindGraphicsPipeline(backdropCompositePipeline)
            composite.bindVertexBuffers(quadBuffer to ((quadIndex + 1) * 96))
            composite.bindGraphicsTextureSamplers(0, source to linear)
            composite.drawPrimitives(4)
        } finally {
            composite.end()
        }
    }

    override fun readPixels(): SdlFramePixels {
        if (!offscreenValid) {
            lastWindowDisplayList?.let { pending ->
                lastWindowDisplayList = null
                render(pending)
            }
        }
        val bytes = target.gpu("SDL_GPU color target").download(width, height).gpu("SDL_GPU readback")
        if (targetFormat == SDLGPUTextureFormat.B8G8R8A8_UNORM) {
            for (index in 0 until width * height) {
                val at = index * 4
                val red = bytes[at]
                bytes[at] = bytes[at + 2]
                bytes[at + 2] = red
            }
        }
        return SdlFramePixels(width, height, bytes)
    }

    override fun present() {
        presentToWindow()
    }

    /** Blits the offscreen target to the window swapchain; false means it is temporarily unavailable. */
    internal fun presentToWindow(): Boolean {
        val window = window ?: return false
        val source = target ?: return false
        flushCompletedFrames()
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU present command acquisition")
        val swap = try { device.acquireSwapchainTexture(cmd, window) }
            catch (error: Throwable) { cmd.close(); throw error }
        if (swap == null) {
            runCatching { cmd.close() }
            return false
        }
        val texture = swap.texture
        if (texture == null) {
            runCatching { cmd.close() }
            return false
        }
        // SDL takes ownership when submit is called, including submission failures.
        var submitted = false
        try {
            gpuCheck(cmd.blit(SDLGPUBlitInfo(
                SDLGPUBlitRegion(source, width = width, height = height),
                SDLGPUBlitRegion(texture, width = swap.srcRect.width, height = swap.srcRect.height),
            )), "SDL_GPU swapchain blit")
            submitted = true
            val fence = device.submitAndAcquireFence(cmd)
                ?: deviceFailure("SDL_GPU present submission")
            pendingFrames.addLast(FrameSubmission(fence))
            while (pendingFrames.size > 3) waitOldestFrame()
            return true
        } catch (error: Throwable) {
            if (!submitted) cmd.close()
            throw error
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        device.waitForIdle()
        fastUploadRelease(device)
        while (pendingFrames.isNotEmpty()) {
            val frame = pendingFrames.removeFirst()
            releaseFrame(frame)
        }
        frameAtlas?.close()
        frameAtlas = null
        frameMaskAtlas?.close()
        frameMaskAtlas = null
        target?.close()
        backdropA?.close()
        backdropB?.close()
        for (set in blendWorkSets.values) set.close()
        blendWorkSets.clear()
        backdropVertexBuffer?.close()
        backdropRegionBuffer?.close()
        layerQuadBuffer?.close()
        for (set in layerTextureSets) {
            set.a?.close()
            set.b?.close()
        }
        layerTextureSets.clear()
        resources.close()
    }

    companion object {
        fun open(driver: SdlRendererPreference, window: SDLWindow? = null): SdlGpuRenderer {
            require(driver == SdlRendererPreference.Vulkan || driver == SdlRendererPreference.Metal)
            val vulkan = driver == SdlRendererPreference.Vulkan
            val backend = driver.name.lowercase()
            val format = if (vulkan) SDLGPUShaderFormat.SPIRV else SDLGPUShaderFormat.MSL
            check(backend in SDLGPU.drivers) { "This SDL_GPU build has no $backend driver" }
            val hint = SDL.getHint("SDL_GPU_DRIVER")
            check(hint.isNullOrEmpty() || hint.equals(backend,true)) { "SDL_GPU_DRIVER selects $hint" }
            val resources = DeviceResources()
            try {
                gpuCheck(SDL.setHint("SDL_GPU_DRIVER",backend),"$backend driver selection")
                val device = try { resources.own(SDLGPU.createDevice().gpu("$backend device")) }
                    finally { SDL.setHint("SDL_GPU_DRIVER",hint.orEmpty()) }
                check(device.shaderFormats and format != 0) { "$backend device does not accept its required shader format" }
                if (window != null) {
                    gpuCheck(device.claimWindow(window),"SDL_GPU window claim")
                    resources.releaseWith { device.releaseDrawable(window) }
                }
                val targetFormat = if (window != null) {
                    device.getWindowFormat(window) ?: SDLGPUTextureFormat.R8G8B8A8_UNORM
                } else {
                    SDLGPUTextureFormat.R8G8B8A8_UNORM
                }
                fun shader(stage: Int, samplers: Int, uniforms: Int,
                           spirv: String = if (stage == SDLGPUShaderStage.VERTEX) DeviceShaders.vertexSpirv else DeviceShaders.fragmentSpirv,
                           metal: String = if (stage == SDLGPUShaderStage.VERTEX) DeviceShaders.vertexMetal else DeviceShaders.fragmentMetal): SDLGPUShader {
                    val code = if (vulkan) Base64.decode(spirv) else metal.encodeToByteArray()
                    return device.createShader(code,format,stage,if (vulkan) "main" else "main0",samplers,0,0,uniforms).gpu("$backend shader")
                }
                fun createPipeline(vert: SDLGPUShader, frag: SDLGPUShader, label: String,
                                   vertexInput: SDLGPUVertexInputState = SDLGPUVertexInputState(),
                                   blend: SDLGPUBlendState = SDLGPUBlendState(
                                       srcColorBlendFactor=SDLGPUBlendFactor.SRC_ALPHA,
                                       dstColorBlendFactor=SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                                       dstAlphaBlendFactor=SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA)) =
                    resources.own(device.createGraphicsPipeline(SDLGPUGraphicsPipelineCreateInfo(
                        vert,frag,primitiveType=SDLGPUPrimitiveType.TRIANGLESTRIP,
                        vertexInputState = vertexInput,
                        targetDescriptions=listOf(SDLGPUColorTargetDescription(targetFormat, blend)),
                    )).gpu(label))
                val fastPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.rectVertexSpirv, DeviceShaders.rectVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                        DeviceShaders.rectFragmentSpirv, DeviceShaders.rectFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU fast rectangle pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 32, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                ),
                            ))
                    }
                }
                val fastOpaquePipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.rectVertexSpirv, DeviceShaders.rectVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                        DeviceShaders.rectFragmentSpirv, DeviceShaders.rectFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU opaque fast rectangle pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 32, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                ),
                            ),
                            SDLGPUBlendState())
                    }
                }
                fun createCompactPipeline(label: String, opaque: Boolean): SDLGPUGraphicsPipeline {
                    val vert = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                        DeviceShaders.rectVertexSpirv, DeviceShaders.rectVertexMetal)
                    val frag = try {
                        shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                            DeviceShaders.rectFragmentSpirv, DeviceShaders.rectFragmentMetal)
                    } catch (error: Throwable) {
                        vert.close()
                        throw error
                    }
                    return try {
                        createPipeline(vert, frag, label,
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = COMPACT_RECT_PITCH,
                                    inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.UBYTE4_NORM, 16),
                                ),
                            ),
                            blend = if (opaque) SDLGPUBlendState() else SDLGPUBlendState(
                                srcColorBlendFactor = SDLGPUBlendFactor.SRC_ALPHA,
                                dstColorBlendFactor = SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                                dstAlphaBlendFactor = SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                            ))
                    } finally {
                        vert.close()
                        frag.close()
                    }
                }
                val compactRectPipeline = createCompactPipeline("SDL_GPU compact rectangle pipeline", opaque = false)
                val compactOpaqueRectPipeline =
                    createCompactPipeline("SDL_GPU compact opaque rectangle pipeline", opaque = true)
                val roundPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.roundVertexSpirv, DeviceShaders.roundVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                        DeviceShaders.roundFragmentSpirv, DeviceShaders.roundFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU rounded rectangle pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ))
                    }
                }
                val gradientPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.gradientVertexSpirv, DeviceShaders.gradientVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                        DeviceShaders.gradientFragmentSpirv, DeviceShaders.gradientFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU gradient rectangle pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 128, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                    SDLGPUVertexAttribute(6, 0, SDLGPUVertexElementFormat.FLOAT4, 96),
                                    SDLGPUVertexAttribute(7, 0, SDLGPUVertexElementFormat.FLOAT4, 112),
                                ),
                            ))
                    }
                }
                val borderPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.borderVertexSpirv, DeviceShaders.borderVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 0, 0,
                        DeviceShaders.borderFragmentSpirv, DeviceShaders.borderFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU rounded border pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 112, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                    SDLGPUVertexAttribute(6, 0, SDLGPUVertexElementFormat.FLOAT4, 96),
                                ),
                            ))
                    }
                }
                val imagePipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 1, 0,
                        DeviceShaders.imageFragmentSpirv, DeviceShaders.imageFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU image pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ))
                    }
                }
                val maskPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 1, 0,
                        DeviceShaders.maskFragmentSpirv, DeviceShaders.maskFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU mask pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ))
                    }
                }
                val blurPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 2, 0,
                        DeviceShaders.blurFragmentSpirv, DeviceShaders.blurFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU blur pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ))
                    }
                }
                val layerBlurPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 2, 0,
                        DeviceShaders.blurFragmentSpirv, DeviceShaders.blurFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU layer blur pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ),
                            blend = SDLGPUBlendState())
                    }
                }
                val nearest = resources.own(device.createSampler().gpu("SDL_GPU nearest sampler"))
                val linear = resources.own(device.createSampler(SDLGPUSamplerCreateInfo(
                    minFilter=SDLGPUFilter.LINEAR,magFilter=SDLGPUFilter.LINEAR,
                )).gpu("SDL_GPU linear sampler"))
                val blurStopsFallback = resources.own(device.createTexture(SDLGPUTextureCreateInfo(
                    format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
                    usage = SDLGPUTextureUsage.SAMPLE,
                    width = 1,
                    height = 1,
                )).gpu("SDL_GPU blur stops fallback"))
                gpuCheck(
                    blurStopsFallback.upload(byteArrayOf(-1, -1, -1, -1), 4, 0, 0, 1, 1),
                    "SDL_GPU blur stops fallback upload",
                )
                val backdropCompositePipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 1, 0,
                        DeviceShaders.imageFragmentSpirv, DeviceShaders.imageFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU backdrop composite pipeline",
                            SDLGPUVertexInputState(
                                vertexBufferDescriptions = listOf(SDLGPUVertexBufferDescription(
                                    slot = 0, pitch = 96, inputRate = SDLGPUVertexInputRate.INSTANCE, instanceStepRate = 1,
                                )),
                                vertexAttributes = listOf(
                                    SDLGPUVertexAttribute(0, 0, SDLGPUVertexElementFormat.FLOAT4, 0),
                                    SDLGPUVertexAttribute(1, 0, SDLGPUVertexElementFormat.FLOAT4, 16),
                                    SDLGPUVertexAttribute(2, 0, SDLGPUVertexElementFormat.FLOAT4, 32),
                                    SDLGPUVertexAttribute(3, 0, SDLGPUVertexElementFormat.FLOAT4, 48),
                                    SDLGPUVertexAttribute(4, 0, SDLGPUVertexElementFormat.FLOAT4, 64),
                                    SDLGPUVertexAttribute(5, 0, SDLGPUVertexElementFormat.FLOAT4, 80),
                                ),
                            ),
                            SDLGPUBlendState())
                    }
                }
                val blendPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 0,
                    DeviceShaders.blendVertexSpirv, DeviceShaders.blendVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 2, 1,
                        DeviceShaders.blendFragmentSpirv, DeviceShaders.blendFragmentMetal).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU blend pipeline",
                            SDLGPUVertexInputState(), SDLGPUBlendState())
                    }
                }
                return SdlGpuRenderer(driver.name,targetFormat,device,window,resources,fastPipeline,fastOpaquePipeline,compactRectPipeline,compactOpaqueRectPipeline,roundPipeline,gradientPipeline,borderPipeline,imagePipeline,maskPipeline,blurPipeline,backdropCompositePipeline,layerBlurPipeline,blendPipeline,blurStopsFallback,nearest,linear)
            } catch (error: Throwable) {
                resources.close()
                throw error
            }
        }
    }
}
