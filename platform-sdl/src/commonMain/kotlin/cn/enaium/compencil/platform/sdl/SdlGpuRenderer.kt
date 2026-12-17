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

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.SolidRectData
import cn.enaium.sdl.*
import kotlin.io.encoding.Base64
import kotlin.math.ceil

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
)

private class SolidRectBatch(val count: Int, val opaque: Boolean, val clear: SDLColor?)

private val ByteToFloat = FloatArray(256) { it / 255f }
private val DefaultClearColor = SDLColor(255, 255, 255, 255)

private inline fun writeFloat(bytes: ByteArray, offset: Int, value: Float) {
    val bits = value.toBits()
    bytes[offset * 4] = bits.toByte()
    bytes[offset * 4 + 1] = (bits ushr 8).toByte()
    bytes[offset * 4 + 2] = (bits ushr 16).toByte()
    bytes[offset * 4 + 3] = (bits ushr 24).toByte()
}

internal class SdlGpuRenderer private constructor(
    driverName: String,
    private val device: SDLGPUDevice,
    private val window: SDLWindow?,
    private val resources: DeviceResources,
    private val pipeline: SDLGPUGraphicsPipeline,
    private val fastPipeline: SDLGPUGraphicsPipeline,
    private val fastOpaquePipeline: SDLGPUGraphicsPipeline,
    private val roundPipeline: SDLGPUGraphicsPipeline,
    private val borderPipeline: SDLGPUGraphicsPipeline,
    private val imagePipeline: SDLGPUGraphicsPipeline,
    private val blurPipeline: SDLGPUGraphicsPipeline,
    private val backdropCompositePipeline: SDLGPUGraphicsPipeline,
    private val layerPipeline: SDLGPUGraphicsPipeline,
    private val layerBlurPipeline: SDLGPUGraphicsPipeline,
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
    private val sourceTextures = resources.own(SourceTextureCache<SDLGPUTexture>())
    private val instances = ByteArray(MAX_BATCH_DRAWS * 32)
    private var fastVertices = ByteArray(0)
    private var roundVertices = ByteArray(0)
    private var borderVertices = ByteArray(0)
    private var imageVertices = ByteArray(0)
    private var solidRectVertices = ByteArray(0)
    private var solidRectBatch: SolidRectBatch? = null
    private val viewport = ByteArray(16)
    private val layerViewport = ByteArray(16)
    private var frameSlot = 0
    internal var hasRendered = false
        private set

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
    }

    private val slotResources = Array(4) { SlotResources() }
    private val layerTextureSets = ArrayList<LayerTextureSet>()
    private var layerQuadBuffer: SDLGPUBuffer? = null
    private var backdropA: SDLGPUTexture? = null
    private var backdropB: SDLGPUTexture? = null
    private var backdropTextureWidth = 0
    private var backdropTextureHeight = 0
    private var backdropVertexBuffer: SDLGPUBuffer? = null
    private var backdropVertexBytes = 0

    private fun sourceTexture(image: ImageBitmap) = sourceTextures.get(image) { bitmap, owner ->
        upload(bitmap.width, bitmap.height, bitmap.rgba(), owner)
    }

    override fun resize(width: Int, height: Int) {
        check(!closed)
        if (width == this.width && height == this.height) return
        val next = if (width>0 && height>0) device.createTexture(SDLGPUTextureCreateInfo(
            format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
            usage = SDLGPUTextureUsage.COLOR_TARGET or SDLGPUTextureUsage.SAMPLE,
            width = width, height = height,
        )).gpu("SDL_GPU color target") else null
        target?.close()
        target = next
        this.width = width
        this.height = height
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
            entry.vertexBuffers.add(arrayOfNulls(4))
            entry.vertexBufferBytes.add(IntArray(4))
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
        if (previous != null) {
            device.waitForIdle()
            resources.release(previous)
        }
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
            if (current != null) {
                device.waitForIdle()
                resources.release(current)
            }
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
            if (set.a != null || set.b != null) device.waitForIdle()
            set.a?.close()
            set.b?.close()
            set.a = null
            set.b = null
            val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
            set.a = device.createTexture(SDLGPUTextureCreateInfo(
                format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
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
                    format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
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
    ): SDLGPUTexture {
        val a = checkNotNull(set.a) { "Missing layer texture" }
        if (passes <= 0) return a
        val b = checkNotNull(set.b) { "Missing layer blur texture" }
        val quad = ByteArray(96)
        writeBackdropQuad(quad, 0, Rect(0f, 0f, width.toFloat(), height.toFloat()),
            Rect(0f, 0f, 1f, 1f))
        val buffer = ensureLayerQuadBuffer()
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
        var submitted = false
        try {
            gpuCheck(cmd.uploadToBuffer(buffer, quad), "SDL_GPU layer blur vertex upload")
            var source = a
            var destination = b
            repeat(passes) {
                val pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(
                    destination, SDLColor(0, 0, 0, 0),
                ))).gpu("SDL_GPU layer blur pass")
                try {
                    writeViewport(layerViewport, width, height)
                    cmd.pushVertexUniformData(0, layerViewport)
                    pass.bindGraphicsPipeline(layerBlurPipeline)
                    pass.bindVertexBuffers(buffer to 0)
                    pass.bindGraphicsTextureSamplers(0, source to linear)
                    pass.drawPrimitives(4)
                } finally {
                    pass.end()
                }
                val previous = source
                source = destination
                destination = previous
            }
            submitted = true
            if (!device.submit(cmd)) deviceFailure("SDL_GPU render submission")
            return source
        } finally {
            if (!submitted) cmd.close()
        }
    }

    private fun upload(width: Int, height: Int, bytes: ByteArray, frame: DeviceResources): SDLGPUTexture {
        val texture = frame.own(device.createTexture(SDLGPUTextureCreateInfo(
            format = SDLGPUTextureFormat.R8G8B8A8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
            width = width, height = height,
        )).gpu("SDL_GPU sampled texture"))
        gpuCheck(texture.upload(bytes,width*4,0,0,width,height),"SDL_GPU texture upload")
        return texture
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
            if (!color.isOpaque) opaque = false
        }
        solidRectBatch = SolidRectBatch(count, opaque, clear)
        return true
    }

    private fun encodeCompactSolidRects(data: SolidRectData): Boolean {
        val capacity = data.count * 32
        if (solidRectVertices.size != capacity) solidRectVertices = ByteArray(capacity)
        val vertices = solidRectVertices
        var count = 0
        var opaque = true
        var clear: SDLColor? = null
        var offset = 0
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
            writeFloat(vertices, offset, left)
            writeFloat(vertices, offset + 1, top)
            writeFloat(vertices, offset + 2, right)
            writeFloat(vertices, offset + 3, bottom)
            writeFloat(vertices, offset + 4, ByteToFloat[(argb ushr 16) and 0xFF])
            writeFloat(vertices, offset + 5, ByteToFloat[(argb ushr 8) and 0xFF])
            writeFloat(vertices, offset + 6, ByteToFloat[argb and 0xFF])
            writeFloat(vertices, offset + 7, ByteToFloat[alpha])
            offset += 8
            count++
            if (alpha != 255) opaque = false
        }
        solidRectBatch = SolidRectBatch(count, opaque, clear)
        return true
    }

    private fun renderSolidRects(displayList: DisplayList): Boolean {
        val compact = displayList.solidRects
        if (compact != null) {
            if (!encodeCompactSolidRects(compact)) return false
        } else if (!encodeSolidRects(displayList)) return false
        val batch = solidRectBatch!!
        val slot = frameSlot
        frameSlot = (frameSlot + 1) % slotResources.size
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
        var submitted = false
        try {
            if (batch.count > 0) {
                gpuCheck(cmd.uploadToBuffer(vertexBuffer(slot, 0, 0, solidRectVertices.size), solidRectVertices),
                    "SDL_GPU solid rectangle upload")
            }
            cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(target!!, batch.clear ?: DefaultClearColor)))
                .gpu("SDL_GPU solid rectangle render pass").use { pass ->
                    if (batch.count > 0) {
                        writeViewport()
                        cmd.pushVertexUniformData(0, viewport)
                        pass.bindGraphicsPipeline(if (batch.opaque) fastOpaquePipeline else fastPipeline)
                        pass.bindVertexBuffers(vertexBuffer(slot, 0, 0, 0) to 0)
                        pass.drawPrimitives(4, batch.count)
                    }
                }
            submitted = true
            if (!device.submit(cmd)) deviceFailure("SDL_GPU render submission")
        } finally {
            if (!submitted) cmd.close()
        }
        hasRendered = true
        return true
    }

    override fun render(displayList: DisplayList) {
        check(!closed)
        val target = target ?: return
        if (renderSolidRects(displayList)) return
        val slot = frameSlot
        frameSlot = (frameSlot + 1) % slotResources.size
        sourceTextures.beginFrame()
        try {
            renderFrame(displayList, target, width, height, DefaultClearColor, FrameContext(slot), 0)
        } finally {
            sourceTextures.endFrame()
        }
        hasRendered = true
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
        val slot = context.slot
        val table = ParameterTable()
        val frame = DeviceFrame(displayList, frameWidth, frameHeight, table,
            enableFastBorders = true, enableGpuBlur = true, enableGpuLayers = true)
        val renderedLayers = HashMap<DeviceLayer, SDLGPUTexture>()
        for (draw in frame.draws) {
            val layer = draw.layer ?: continue
            val set = layerTextures(context.nextLayer++, layer.textureWidth, layer.textureHeight,
                layer.filter != null)
            val source = checkNotNull(set.a) { "Missing SDL_GPU layer texture" }
            renderFrame(layer.content, source, layer.textureWidth, layer.textureHeight,
                SDLColor(0, 0, 0, 0), context, context.nextInvocation++)
            val result = if (layer.filter != null && layer.blurPasses > 0) {
                blurLayerTextures(set, layer.blurPasses, layer.textureWidth, layer.textureHeight)
            } else source
            renderedLayers[layer] = result
        }
        var clear = clearColor
        while (frame.draws.isNotEmpty()) {
            val first = frame.draws.first()
            val fast = first.fast
            if (fast != null && fast.opaque && first.bounds.left <= 0f && first.bounds.top <= 0f &&
                first.bounds.right >= frameWidth && first.bounds.bottom >= frameHeight) {
                clear = SDLColor((fast.color ushr 16) and 0xFF, (fast.color ushr 8) and 0xFF,
                    fast.color and 0xFF, (fast.color ushr 24) and 0xFF)
                frame.draws.removeAt(0)
            } else break
        }

        // Build all vertex data first, then upload it through the same command
        // buffer. SDLGPUBuffer.setData creates and submits its own command
        // buffer, so using it per batch serializes the UI thread against the GPU.
        val batches = ArrayList<GpuBatch>(32)
        // Reusing these arrays across frames is intentional: growing them must copy the
        // batches already encoded for this frame, otherwise earlier draws become zeroed.
        var fastUsed = 0
        var roundUsed = 0
        var borderUsed = 0
        var imageUsed = 0
        var backdropUsed = 0
        frame.forEachOrderedBatch(
            maxSpecialized = Int.MAX_VALUE,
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
            border = { first, count ->
                val base = borderUsed
                borderUsed += count * 28
                if (borderVertices.size < borderUsed * 4) borderVertices = borderVertices.copyOf(borderUsed * 4)
                frame.writeBorderVertices(first, count, base) { offset, value ->
                    writeFloat(borderVertices, offset, value)
                }
                batches.add(GpuBatch(BORDER, base * 4, count))
            },
            fastImage = { first, count, bitmap, useLinear, blur ->
                val base = imageUsed
                imageUsed += count * 24
                if (imageVertices.size < imageUsed * 4) imageVertices = imageVertices.copyOf(imageUsed * 4)
                frame.writeImageVertices(first, count, base) { offset, value ->
                    writeFloat(imageVertices, offset, value)
                }
                batches.add(GpuBatch(IMAGE, base * 4, count, image = bitmap, linear = useLinear, blur = blur))
            },
            generic = { first, count, bitmap, useLinear ->
                batches.add(GpuBatch(GENERIC, 0, count, image = bitmap, linear = useLinear, first = first))
            },
            backdrop = { command ->
                batches.add(GpuBatch(BACKDROP, 0, 0, first = backdropUsed, backdrop = command))
                backdropUsed++
            },
            layer = { index ->
                val deviceLayer = checkNotNull(frame.draws[index].layer) { "Missing GPU layer" }
                val texture = checkNotNull(renderedLayers[deviceLayer]) { "Missing rendered GPU layer" }
                batches.add(GpuBatch(LAYER, 0, 1, first = index, layerTexture = texture))
            },
        )

        val fastBytes = if (fastUsed == 0) null else if (fastVertices.size == fastUsed * 4) fastVertices else fastVertices.copyOf(fastUsed * 4)
        val roundBytes = if (roundUsed == 0) null else if (roundVertices.size == roundUsed * 4) roundVertices else roundVertices.copyOf(roundUsed * 4)
        val borderBytes = if (borderUsed == 0) null else if (borderVertices.size == borderUsed * 4) borderVertices else borderVertices.copyOf(borderUsed * 4)
        val imageBytes = if (imageUsed == 0) null else if (imageVertices.size == imageUsed * 4) imageVertices else imageVertices.copyOf(imageUsed * 4)
        val backdropBytes = if (backdropUsed == 0) null else buildBackdropVertices(batches, backdropUsed)
        val backdropBuffer = if (backdropBytes != null) ensureBackdropBuffer(backdropBytes.size) else null
        val backdropTextures = if (backdropUsed == 0) null else ensureBackdropTextures()

        // Frames made only of the specialized pipelines do not sample the parameter table.
        val parameters = if (batches.any { it.kind == GENERIC || it.kind == LAYER }) {
            val texture = parameterTexture(slot, invocation, table.width, table.height)
            gpuCheck(texture.upload(table.pixels(), table.width * 4, 0, 0, table.width, table.height),
                "SDL_GPU parameter upload")
            texture
        } else null
        for (draw in frame.draws) draw.image?.let(::sourceTexture)

        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
        var submitted = false
        try {
            if (fastBytes != null) gpuCheck(cmd.uploadToBuffer(vertexBuffer(slot, invocation, 0, fastBytes.size), fastBytes), "SDL_GPU fast vertex upload")
            if (roundBytes != null) gpuCheck(cmd.uploadToBuffer(vertexBuffer(slot, invocation, 1, roundBytes.size), roundBytes), "SDL_GPU rounded vertex upload")
            if (borderBytes != null) gpuCheck(cmd.uploadToBuffer(vertexBuffer(slot, invocation, 2, borderBytes.size), borderBytes), "SDL_GPU border vertex upload")
            if (imageBytes != null) gpuCheck(cmd.uploadToBuffer(vertexBuffer(slot, invocation, 3, imageBytes.size), imageBytes), "SDL_GPU image vertex upload")
            if (backdropBytes != null && backdropBuffer != null) {
                gpuCheck(cmd.uploadToBuffer(backdropBuffer, backdropBytes), "SDL_GPU backdrop vertex upload")
            }
            var pass: SDLGPURenderPass? = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(target, clear)))
                .gpu("SDL_GPU render pass")
            try {
                for (batch in batches) {
                    if (batch.kind == BACKDROP) {
                        val open = checkNotNull(pass) { "Missing render pass before backdrop blur" }
                        open.end()
                        pass = null
                        val textures = checkNotNull(backdropTextures) { "Missing backdrop textures" }
                        val buffer = checkNotNull(backdropBuffer) { "Missing backdrop vertex buffer" }
                        applyBackdrop(cmd, batch.backdrop!!, batch.first, textures, buffer)
                        pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(target, loadOp = SDLGPULoadOp.LOAD)))
                            .gpu("SDL_GPU post-backdrop render pass")
                        continue
                    }
                    val open = checkNotNull(pass) { "Missing render pass" }
                    when (batch.kind) {
                        FAST -> {
                            writeViewport(viewport, frameWidth, frameHeight)
                            cmd.pushVertexUniformData(0, viewport)
                            // Offscreen layer targets are premultiplied; straight opaque writes
                            // corrupt anti-aliased edges on a transparent target.
                            open.bindGraphicsPipeline(
                                if (batch.opaque && invocation == 0) fastOpaquePipeline else fastPipeline,
                            )
                            open.bindVertexBuffers(vertexBuffer(slot, invocation, 0, 0) to batch.offset)
                            open.drawPrimitives(4, batch.count)
                        }
                        ROUND -> {
                            writeViewport(viewport, frameWidth, frameHeight)
                            cmd.pushVertexUniformData(0, viewport)
                            open.bindGraphicsPipeline(roundPipeline)
                            open.bindVertexBuffers(vertexBuffer(slot, invocation, 1, 0) to batch.offset)
                            open.drawPrimitives(4, batch.count)
                        }
                        BORDER -> {
                            writeViewport(viewport, frameWidth, frameHeight)
                            cmd.pushVertexUniformData(0, viewport)
                            open.bindGraphicsPipeline(borderPipeline)
                            open.bindVertexBuffers(vertexBuffer(slot, invocation, 2, 0) to batch.offset)
                            open.drawPrimitives(4, batch.count)
                        }
                        IMAGE -> {
                            writeViewport(viewport, frameWidth, frameHeight)
                            cmd.pushVertexUniformData(0, viewport)
                            open.bindGraphicsPipeline(if (batch.blur) blurPipeline else imagePipeline)
                            open.bindVertexBuffers(vertexBuffer(slot, invocation, 3, 0) to batch.offset)
                            open.bindGraphicsTextureSamplers(0, sourceTexture(batch.image!!) to if (batch.linear) linear else nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                        LAYER -> {
                            frame.writeInstances(batch.first, batch.count) { offset, value -> writeFloat(instances, offset, value) }
                            cmd.pushVertexUniformData(0, instances)
                            open.bindGraphicsPipeline(layerPipeline)
                            val parameterTexture = checkNotNull(parameters) { "parameter texture for a layer draw" }
                            val layerTexture = checkNotNull(batch.layerTexture) { "layer texture for a layer draw" }
                            open.bindGraphicsTextureSamplers(0, parameterTexture to nearest, layerTexture to nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                        else -> {
                            frame.writeInstances(batch.first, batch.count) { offset, value -> writeFloat(instances, offset, value) }
                            cmd.pushVertexUniformData(0, instances)
                            open.bindGraphicsPipeline(pipeline)
                            val parameterTexture = checkNotNull(parameters) { "parameter texture for a general draw" }
                            val image = batch.image?.let(::sourceTexture) ?: parameterTexture
                            open.bindGraphicsTextureSamplers(0, parameterTexture to nearest, image to if (batch.linear) linear else nearest)
                            open.drawPrimitives(4, batch.count)
                        }
                    }
                }
            } finally {
                pass?.end()
            }
            // SDL takes ownership when submit is called, including submission failures.
            submitted = true
            if (!device.submit(cmd)) deviceFailure("SDL_GPU render submission")
        } finally {
            if (!submitted) cmd.close()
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

    private fun writeBackdropQuad(bytes: ByteArray, offset: Int, bounds: Rect, uv: Rect) {
        val values = floatArrayOf(
            bounds.left, bounds.top, bounds.right, bounds.bottom,
            bounds.left, bounds.top, bounds.right, bounds.bottom,
            uv.left, uv.top, uv.right, uv.bottom,
            1f, 1f, 1f, 1f,
            1f, 1f, 0f, 0f,
            0f, 0f, 0f, 0f,
        )
        for (index in values.indices) writeFloat(bytes, offset + index, values[index])
    }

    private fun ensureBackdropBuffer(requiredBytes: Int): SDLGPUBuffer {
        val current = backdropVertexBuffer
        if (current != null && backdropVertexBytes >= requiredBytes) return current
        // Recreating a buffer while a previously submitted frame still samples
        // it would be a use-after-free. Growth is rare, so drain before reuse.
        if (current != null) device.waitForIdle()
        current?.close()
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
        if (currentA != null || currentB != null) device.waitForIdle()
        currentA?.close()
        currentB?.close()
        val usage = SDLGPUTextureUsage.SAMPLE or SDLGPUTextureUsage.COLOR_TARGET
        fun create(label: String): SDLGPUTexture = device.createTexture(SDLGPUTextureCreateInfo(
            format = SDLGPUTextureFormat.R8G8B8A8_UNORM,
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
    ) {
        val target = target ?: return
        val bounds = command.bounds.intersect(Rect(0f, 0f, width.toFloat(), height.toFloat()))
        if (bounds.isEmpty) return
        gpuCheck(cmd.copyTextureToTexture(target, textures.first, width, height, 1),
            "SDL_GPU backdrop capture")
        var source = textures.first
        var destination = textures.second
        val passes = ceil(maxOf(command.sigmaX, command.sigmaY)).toInt().coerceIn(1, 6)
        repeat(passes) {
            val pass = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(destination, SDLColor(0, 0, 0, 0))))
                .gpu("SDL_GPU backdrop blur pass")
            try {
                writeViewport()
                cmd.pushVertexUniformData(0, viewport)
                pass.bindGraphicsPipeline(blurPipeline)
                pass.bindVertexBuffers(quadBuffer to 0)
                pass.bindGraphicsTextureSamplers(0, source to linear)
                pass.drawPrimitives(4)
            } finally {
                pass.end()
            }
            val previous = source
            source = destination
            destination = previous
        }
        val composite = cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(target, loadOp = SDLGPULoadOp.LOAD)))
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

    override fun readPixels() = SdlFramePixels(width, height,
        target.gpu("SDL_GPU color target").download(width, height).gpu("SDL_GPU readback"))

    override fun present() {
        val window = window ?: return
        val source = target ?: return
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU present command acquisition")
        val swap = try { device.acquireSwapchainTexture(cmd, window) ?: deviceFailure("SDL_GPU swapchain acquisition") }
            catch (error: Throwable) { cmd.close(); throw error }
        // SDL takes ownership when submit is called, including submission failures.
        var submitted = false
        try {
            val texture = swap.texture
            if (texture != null) gpuCheck(cmd.blit(SDLGPUBlitInfo(
                SDLGPUBlitRegion(source, width = width, height = height),
                SDLGPUBlitRegion(texture, width = swap.srcRect.width, height = swap.srcRect.height),
            )), "SDL_GPU swapchain blit")
            submitted = true
            if (!device.submit(cmd)) deviceFailure("SDL_GPU present submission")
        } catch (error: Throwable) {
            if (!submitted) cmd.close()
            throw error
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        device.waitForIdle()
        target?.close()
        backdropA?.close()
        backdropB?.close()
        backdropVertexBuffer?.close()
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
                        targetDescriptions=listOf(SDLGPUColorTargetDescription(SDLGPUTextureFormat.R8G8B8A8_UNORM, blend)),
                    )).gpu(label))
                val pipeline = shader(SDLGPUShaderStage.VERTEX,0,1).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT,2,0).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU pipeline")
                    }
                }
                val premultipliedBlend = SDLGPUBlendState(
                    srcColorBlendFactor = SDLGPUBlendFactor.ONE,
                    dstColorBlendFactor = SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                    dstAlphaBlendFactor = SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                )
                val layerPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 2, 0).use { frag ->
                        createPipeline(vert, frag, "SDL_GPU layer pipeline", blend = premultipliedBlend)
                    }
                }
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
                val blurPipeline = shader(SDLGPUShaderStage.VERTEX, 0, 1,
                    DeviceShaders.imageVertexSpirv, DeviceShaders.imageVertexMetal).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT, 1, 0,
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
                    shader(SDLGPUShaderStage.FRAGMENT, 1, 0,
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
                return SdlGpuRenderer(driver.name,device,window,resources,pipeline,fastPipeline,fastOpaquePipeline,roundPipeline,borderPipeline,imagePipeline,blurPipeline,backdropCompositePipeline,layerPipeline,layerBlurPipeline,nearest,linear)
            } catch (error: Throwable) {
                resources.close()
                throw error
            }
        }
    }
}
