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

import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.sdl.*
import kotlin.io.encoding.Base64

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
    private val releases = ArrayList<() -> Unit>()
    fun releaseWith(action: () -> Unit) { releases.add(action) }
    fun <T : AutoCloseable> own(resource: T): T = resource.also { releaseWith(it::close) }
    override fun close() {
        var failure: Throwable? = null
        while (releases.isNotEmpty()) {
            try { releases.removeAt(releases.lastIndex).invoke() } catch (error: Throwable) {
                if (failure == null) failure = error else failure.addSuppressed(error)
            }
        }
        failure?.let { throw it }
    }
}

/** SDL_GPU manages the Vulkan or Metal device, transfer queue and swapchain. */
internal class SdlGpuRenderer private constructor(
    driverName: String,
    private val device: SDLGPUDevice,
    private val window: SDLWindow?,
    private val resources: DeviceResources,
    private val pipeline: SDLGPUGraphicsPipeline,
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
    private val table = ParameterTable()
    private val instances = ByteArray(MAX_BATCH_DRAWS * 32)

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

    private fun upload(width: Int, height: Int, bytes: ByteArray, frame: DeviceResources): SDLGPUTexture {
        val texture = frame.own(device.createTexture(SDLGPUTextureCreateInfo(
            format = SDLGPUTextureFormat.R8G8B8A8_UNORM, usage = SDLGPUTextureUsage.SAMPLE,
            width = width, height = height,
        )).gpu("SDL_GPU sampled texture"))
        gpuCheck(texture.upload(bytes,width*4,0,0,width,height),"SDL_GPU texture upload")
        return texture
    }

    override fun render(displayList: DisplayList) {
        check(!closed)
        val target = target ?: return
        val frame = DeviceFrame(displayList, width, height, table)
        DeviceResources().use { transient ->
            val parameters = upload(table.width,table.height,table.pixels(),transient)
            sourceTextures.beginFrame()
            for (draw in frame.draws) draw.image?.let(::sourceTexture)
            val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU command acquisition")
            var submitted = false
            try {
                cmd.beginRenderPass(listOf(SDLGPUColorTargetInfo(target,SDLColor(30,30,30,255)))).gpu("SDL_GPU render pass").use { pass ->
                    pass.bindGraphicsPipeline(pipeline)
                    frame.forEachBatch { first, count, bitmap, useLinear ->
                        frame.writeInstances(first, count) { offset, value ->
                            val bits = value.toBits()
                            for (i in 0..3) instances[offset * 4 + i] = (bits ushr (8 * i)).toByte()
                        }
                        cmd.pushVertexUniformData(0, instances)
                        val image = bitmap?.let(::sourceTexture) ?: parameters
                        pass.bindGraphicsTextureSamplers(0, parameters to nearest, image to if (useLinear) linear else nearest)
                        pass.drawPrimitives(4, count)
                    }
                }
                // SDL takes ownership when submit is called, including submission failures.
                submitted = true
                if (!device.submit(cmd)) deviceFailure("SDL_GPU render submission")
            } finally {
                if (!submitted) cmd.close()
            }
        }
        sourceTextures.endFrame()
    }

    override fun readPixels() = SdlFramePixels(width, height,
        target.gpu("SDL_GPU color target").download(width, height).gpu("SDL_GPU readback"))

    override fun present() {
        val window = window ?: return
        val source = target ?: return
        val cmd = device.beginCommandBuffer() ?: deviceFailure("SDL_GPU present command acquisition")
        val swap = try { device.acquireSwapchainTexture(cmd, window) ?: deviceFailure("SDL_GPU swapchain acquisition") }
            catch (error: Throwable) { cmd.close(); throw error }
        // SDL requires submission after acquisition, including minimized windows with a null texture.
        try {
            val texture = swap.texture
            if (texture != null) gpuCheck(cmd.blit(SDLGPUBlitInfo(
                SDLGPUBlitRegion(source, width = width, height = height),
                SDLGPUBlitRegion(texture, width = swap.srcRect.width, height = swap.srcRect.height),
            )), "SDL_GPU swapchain blit")
        } finally {
            if (!device.submit(cmd)) deviceFailure("SDL_GPU present submission")
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        device.waitForIdle()
        target?.close()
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
                fun shader(stage: Int, samplers: Int, uniforms: Int): SDLGPUShader {
                    val vertex = stage == SDLGPUShaderStage.VERTEX
                    val code = if (vulkan) Base64.decode(if (vertex) DeviceShaders.vertexSpirv else DeviceShaders.fragmentSpirv)
                        else (if (vertex) DeviceShaders.vertexMetal else DeviceShaders.fragmentMetal).encodeToByteArray()
                    return device.createShader(code,format,stage,if (vulkan) "main" else "main0",samplers,0,0,uniforms).gpu("$backend shader")
                }
                val pipeline = shader(SDLGPUShaderStage.VERTEX,0,1).use { vert ->
                    shader(SDLGPUShaderStage.FRAGMENT,2,0).use { frag ->
                        resources.own(device.createGraphicsPipeline(SDLGPUGraphicsPipelineCreateInfo(
                            vert,frag,primitiveType=SDLGPUPrimitiveType.TRIANGLESTRIP,
                            targetDescriptions=listOf(SDLGPUColorTargetDescription(SDLGPUTextureFormat.R8G8B8A8_UNORM,
                                SDLGPUBlendState(srcColorBlendFactor=SDLGPUBlendFactor.SRC_ALPHA,
                                    dstColorBlendFactor=SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA,
                                    dstAlphaBlendFactor=SDLGPUBlendFactor.ONE_MINUS_SRC_ALPHA))),
                        )).gpu("SDL_GPU pipeline"))
                    }
                }
                val nearest = resources.own(device.createSampler().gpu("SDL_GPU nearest sampler"))
                val linear = resources.own(device.createSampler(SDLGPUSamplerCreateInfo(
                    minFilter=SDLGPUFilter.LINEAR,magFilter=SDLGPUFilter.LINEAR,
                )).gpu("SDL_GPU linear sampler"))
                return SdlGpuRenderer(driver.name,device,window,resources,pipeline,nearest,linear)
            } catch (error: Throwable) {
                resources.close()
                throw error
            }
        }
    }
}
