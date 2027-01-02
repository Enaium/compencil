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
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.ExternalFrame
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.OffscreenPixelFormat
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLGLAttribute
import cn.enaium.sdl.SDLGLProfile
import cn.enaium.sdl.SDLWindow
import kotlin.math.sqrt

private const val TEXTURE_2D = 0x0DE1
private const val TEXTURE0 = 0x84C0
private const val MIN_FILTER = 0x2801
private const val MAG_FILTER = 0x2800
private const val NEAREST = 0x2600
private const val LINEAR = 0x2601
private const val RGBA = 0x1908
private const val RED = 0x1903
private const val RG = 0x8227
private const val R8 = 0x8229
private const val RG8 = 0x822B
private const val UNSIGNED_BYTE = 0x1401
private const val FRAMEBUFFER = 0x8D40
private const val READ_FRAMEBUFFER = 0x8CA8
private const val DRAW_FRAMEBUFFER = 0x8CA9
private const val RENDERBUFFER = 0x8D41
private const val COLOR_ATTACHMENT0 = 0x8CE0
private const val COLOR_BUFFER_BIT = 0x4000
private const val ONE = 1
private const val ZERO = 0
private const val GENERIC_BATCH_DRAWS = 96

private const val SRC_ALPHA = 0x0302
private const val ONE_MINUS_SRC_ALPHA = 0x0303
private const val DST_ALPHA = 0x0304
private const val ONE_MINUS_DST_ALPHA = 0x0305
private const val DST_COLOR = 0x0306
private const val SRC_COLOR = 0x0300
private const val ONE_MINUS_SRC_COLOR = 0x0301

internal class OpenGlRenderer private constructor(
    private val window: SDLWindow,
    private val gl: GlApi,
    private val resources: DeviceResources,
    override val name: String,
    private val program: Int,
    private val instancesLocation: Int,
    private val roundProgram: Int,
    private val imageProgram: Int,
    private val blurProgram: Int,
    private val roundDataLocation: Int,
    private val imageDataLocation: Int,
    private val imageSamplerLocation: Int,
    private val blurDataLocation: Int,
    private val blurSamplerLocation: Int,
    private val blurStopsLocation: Int,
    private val blendProgram: Int,
    private val blendParamsLocation: Int,
    private val yuvProgram: Int,
    private val yuvDataLocation: Int,
    private val yuvParametersLocation: Int,
    private val yuvSamplerLocation: Int,
    private val yuvChromaLocation: Int,
    private val framebuffer: Int,
    private val colorBuffer: Int,
    private val windowFramebuffer: Int,
    private val contextId: Long,
) : SdlDeviceRenderer {
    override var width = 0
        private set
    override var height = 0
        private set
    private class Texture(val name: Int, var filter: Int)

    private class LayerTarget {
        var width = 0
        var height = 0
        var texture: Texture? = null
        var framebuffer = 0
        var scratch: Texture? = null
        var scratchFramebuffer = 0
    }

    private class FrameContext {
        var nextLayer = 0
    }

    private val instances = FloatArray(GENERIC_BATCH_DRAWS * 8)
    private val fastData = FloatArray(4 + MAX_BATCH_DRAWS * 24)
    private val parameters = createTexture(resources, NEAREST)
    private val blurStops = createTexture(resources, NEAREST)
    init {
        gl.activeTexture(TEXTURE0 + 2)
        gl.bindTexture(TEXTURE_2D, blurStops.name)
        upload(1, 1, byteArrayOf(-1, -1, -1, -1))
        gl.activeTexture(TEXTURE0)
    }
    private var blurStopsWidth = 1
    private var parameterWidth = 0
    private var parameterHeight = 0
    private var parameterBytes: ByteArray? = null
    private val sourceTextures = resources.own(SourceTextureCache<Texture>())
    private val pathMasks = PathMaskCache()
    private val layerTargets = ArrayList<LayerTarget>()
    private var backdropTextureA: Texture? = null
    private var backdropTextureB: Texture? = null
    private var backdropFramebufferA = 0
    private var backdropFramebufferB = 0
    private var backdropWidth = 0
    private var backdropHeight = 0
    private val backdropData = FloatArray(4 + 24)
    private val layerData = FloatArray(4 + 24)
    private val blendParams = FloatArray(4)
    private var blendTextureA: Texture? = null
    private var blendTextureB: Texture? = null
    private var blendTextureSource: Texture? = null
    private var blendFramebufferA = 0
    private var blendFramebufferB = 0
    private var blendFramebufferSource = 0
    private var blendTargetWidth = 0
    private var blendTargetHeight = 0
    private var yuvYTexture = 0
    private var yuvChromaTexture = 0
    private var yuvFrame: ExternalFrame? = null
    private var yuvHandle: ExternalImageHandle.Yuv? = null
    private var yuvSequence = Long.MIN_VALUE

    override fun resize(width: Int, height: Int) {
        if (width == this.width && height == this.height) return
        if (width > 0 && height > 0) {
            // EGL updates its window buffer at swap time. Keep the frame's pixel extent stable during resize.
            gl.bindFramebuffer(FRAMEBUFFER, framebuffer)
            // UIKit presents the bound drawable renderbuffer. Preserve it across offscreen allocation.
            val previous = IntArray(1)
            gl.getIntegerv(0x8CA7, previous) // GL_RENDERBUFFER_BINDING
            gl.bindRenderbuffer(RENDERBUFFER, colorBuffer)
            gl.renderbufferStorage(RENDERBUFFER, 0x8058, width, height) // GL_RGBA8
            gl.bindRenderbuffer(RENDERBUFFER, previous[0])
            gl.framebufferRenderbuffer(FRAMEBUFFER, 0x8CE0, RENDERBUFFER, colorBuffer)
            gl.checkError("color buffer resize")
            check(gl.checkFramebufferStatus(FRAMEBUFFER) == 0x8CD5) { "Incomplete OpenGL color framebuffer" }
        }
        gl.viewport(0,0,width,height)
        this.width = width
        this.height = height
    }

    private fun createTexture(owner: DeviceResources, sampling: Int): Texture {
        val names = IntArray(1)
        gl.genTextures(1,names)
        check(names[0] != 0) { "OpenGL texture allocation failed" }
        owner.releaseWith { gl.deleteTextures(1,names) }
        gl.bindTexture(TEXTURE_2D,names[0])
        gl.texParameteri(TEXTURE_2D,0x2802,0x812F) // GL_TEXTURE_WRAP_S / GL_CLAMP_TO_EDGE
        gl.texParameteri(TEXTURE_2D,0x2803,0x812F)
        filter(sampling)
        return Texture(names[0], sampling)
    }

    private fun upload(width: Int, height: Int, bytes: ByteArray) {
        gl.texImage2D(TEXTURE_2D,0,0x8058,width,height,0,RGBA,UNSIGNED_BYTE,bytes)
        gl.checkError("texture upload ${width}x$height")
    }

    private fun filter(value: Int) {
        gl.texParameteri(TEXTURE_2D,MIN_FILTER,value)
        gl.texParameteri(TEXTURE_2D,MAG_FILTER,value)
    }

    private fun align4(value: Int): Int = (value + 3) and 3.inv()

    private fun tenBit(sample: ByteArray, offset: Int): Int {
        val low = sample[offset].toInt() and 0xFF
        val high = if (offset + 1 < sample.size) sample[offset + 1].toInt() and 0x03 else 0
        return ((high shl 8) or low) * 255 / 1023
    }

    private fun packYuvPlanes(frame: ExternalFrame, handle: ExternalImageHandle.Yuv): Pair<ByteArray, ByteArray>? {
        val format = frame.format
        val width = handle.width
        val height = handle.height
        val chromaWidth = (width + 1) / 2
        val chromaHeight = (height + 1) / 2
        val p010 = format == OffscreenPixelFormat.P010
        val sampleBytes = if (p010) 2 else 1
        val lumaRow = width * sampleBytes
        val lumaStride = handle.strides.getOrNull(0) ?: lumaRow
        if (lumaStride < lumaRow || handle.planes[0].size < lumaStride * height) return null
        val lumaPaddedRow = align4(width)
        val luma = ByteArray(lumaPaddedRow * height)
        for (y in 0 until height) for (x in 0 until width) {
            val value = if (p010) tenBit(handle.planes[0], y * lumaStride + x * 2)
            else handle.planes[0][y * lumaStride + x].toInt() and 0xFF
            luma[y * lumaPaddedRow + x] = value.toByte()
        }
        val chromaPaddedRow = align4(chromaWidth * 2)
        val chroma = ByteArray(chromaPaddedRow * chromaHeight)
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
                    val dst = y * chromaPaddedRow + x * 2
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
                    val dst = y * chromaPaddedRow + x * 2
                    chroma[dst] = handle.planes[1][y * uStride + x]
                    chroma[dst + 1] = handle.planes[2][y * vStride + x]
                }
            }
            else -> return null
        }
        return luma to chroma
    }

    private fun uploadYuvPlane(
        name: Int,
        width: Int,
        height: Int,
        internalFormat: Int,
        format: Int,
        bytes: ByteArray,
        label: String,
        sampling: Int,
    ): Int {
        var texture = name
        if (texture == 0) {
            val names = IntArray(1)
            gl.genTextures(1, names)
            if (names[0] == 0) return 0
            texture = names[0]
            gl.bindTexture(TEXTURE_2D, texture)
            gl.texParameteri(TEXTURE_2D, 0x2802, 0x812F)
            gl.texParameteri(TEXTURE_2D, 0x2803, 0x812F)
        } else {
            gl.bindTexture(TEXTURE_2D, texture)
        }
        filter(sampling)
        gl.texImage2D(TEXTURE_2D, 0, internalFormat, width, height, 0, format, UNSIGNED_BYTE, bytes)
        gl.checkError("YUV $label upload ${width}x$height")
        return texture
    }

    private fun ensureYuvTextures(frame: ExternalFrame, handle: ExternalImageHandle.Yuv): Boolean {
        if (yuvYTexture != 0 && yuvChromaTexture != 0 &&
            yuvFrame === frame && yuvHandle === handle && yuvSequence == frame.sequence
        ) return true
        val planes = packYuvPlanes(frame, handle) ?: return false
        val width = handle.width
        val height = handle.height
        val chromaWidth = (width + 1) / 2
        val chromaHeight = (height + 1) / 2
        val y = uploadYuvPlane(yuvYTexture, width, height, R8, RED, planes.first, "luma", LINEAR)
        if (y == 0) return false
        val chroma = uploadYuvPlane(
            yuvChromaTexture, chromaWidth, chromaHeight, RG8, RG, planes.second, "chroma", NEAREST,
        )
        if (chroma == 0) {
            if (yuvYTexture == 0) gl.deleteTextures(1, intArrayOf(y))
            return false
        }
        yuvYTexture = y
        yuvChromaTexture = chroma
        yuvFrame = frame
        yuvHandle = handle
        yuvSequence = frame.sequence
        return true
    }

    private fun releaseYuvTextures() {
        if (yuvYTexture != 0) {
            gl.deleteTextures(1, intArrayOf(yuvYTexture))
            yuvYTexture = 0
        }
        if (yuvChromaTexture != 0) {
            gl.deleteTextures(1, intArrayOf(yuvChromaTexture))
            yuvChromaTexture = 0
        }
        yuvFrame = null
        yuvHandle = null
        yuvSequence = Long.MIN_VALUE
    }

    private fun createFramebufferTexture(width: Int, height: Int, label: String): Pair<Texture, Int> {
        val names = IntArray(1)
        val framebuffers = IntArray(1)
        try {
            gl.activeTexture(TEXTURE0 + 1)
            gl.genTextures(1, names)
            gl.bindTexture(TEXTURE_2D, names[0])
            gl.texParameteri(TEXTURE_2D, 0x2802, 0x812F)
            gl.texParameteri(TEXTURE_2D, 0x2803, 0x812F)
            filter(NEAREST)
            gl.texImage2D(TEXTURE_2D, 0, 0x8058, width, height, 0, RGBA, UNSIGNED_BYTE,
                ByteArray(width * height * 4))
            gl.genFramebuffers(1, framebuffers)
            gl.bindFramebuffer(FRAMEBUFFER, framebuffers[0])
            gl.framebufferTexture2D(FRAMEBUFFER, COLOR_ATTACHMENT0, TEXTURE_2D, names[0], 0)
            check(gl.checkFramebufferStatus(FRAMEBUFFER) == 0x8CD5) {
                "Incomplete OpenGL $label framebuffer"
            }
            return Texture(names[0], NEAREST) to framebuffers[0]
        } catch (error: Throwable) {
            if (framebuffers[0] != 0) gl.deleteFramebuffers(1, framebuffers)
            if (names[0] != 0) gl.deleteTextures(1, names)
            throw error
        }
    }

    private fun releaseLayerTarget(target: LayerTarget) {
        target.texture?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        target.scratch?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        if (target.framebuffer != 0) gl.deleteFramebuffers(1, intArrayOf(target.framebuffer))
        if (target.scratchFramebuffer != 0) gl.deleteFramebuffers(1, intArrayOf(target.scratchFramebuffer))
        target.texture = null
        target.scratch = null
        target.framebuffer = 0
        target.scratchFramebuffer = 0
        target.width = 0
        target.height = 0
    }

    private fun releaseLayerTargets() {
        layerTargets.forEach(::releaseLayerTarget)
        layerTargets.clear()
    }

    private fun releaseBlendTargets() {
        blendTextureA?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        blendTextureB?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        blendTextureSource?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        if (blendFramebufferA != 0) gl.deleteFramebuffers(1, intArrayOf(blendFramebufferA))
        if (blendFramebufferB != 0) gl.deleteFramebuffers(1, intArrayOf(blendFramebufferB))
        if (blendFramebufferSource != 0) gl.deleteFramebuffers(1, intArrayOf(blendFramebufferSource))
        blendTextureA = null
        blendTextureB = null
        blendTextureSource = null
        blendFramebufferA = 0
        blendFramebufferB = 0
        blendFramebufferSource = 0
        blendTargetWidth = 0
        blendTargetHeight = 0
    }

    private fun ensureBlendTargets(targetWidth: Int, targetHeight: Int) {
        if (blendTargetWidth == targetWidth && blendTargetHeight == targetHeight &&
            blendTextureA != null && blendTextureB != null && blendTextureSource != null
        ) return
        releaseBlendTargets()
        val a = createFramebufferTexture(targetWidth, targetHeight, "blend destination")
        val b = try {
            createFramebufferTexture(targetWidth, targetHeight, "blend result")
        } catch (error: Throwable) {
            gl.deleteTextures(1, intArrayOf(a.first.name))
            gl.deleteFramebuffers(1, intArrayOf(a.second))
            throw error
        }
        val source = try {
            createFramebufferTexture(targetWidth, targetHeight, "blend source")
        } catch (error: Throwable) {
            gl.deleteTextures(1, intArrayOf(a.first.name, b.first.name))
            gl.deleteFramebuffers(1, intArrayOf(a.second, b.second))
            throw error
        }
        blendTextureA = a.first
        blendFramebufferA = a.second
        blendTextureB = b.first
        blendFramebufferB = b.second
        blendTextureSource = source.first
        blendFramebufferSource = source.second
        blendTargetWidth = targetWidth
        blendTargetHeight = targetHeight
    }

    private fun ensureLayerTarget(index: Int, width: Int, height: Int, blur: Boolean): LayerTarget {
        while (layerTargets.size <= index) layerTargets.add(LayerTarget())
        val target = layerTargets[index]
        if (target.texture == null || target.width != width || target.height != height) {
            releaseLayerTarget(target)
            val created = createFramebufferTexture(width, height, "layer")
            target.texture = created.first
            target.framebuffer = created.second
            target.width = width
            target.height = height
        }
        if (blur && target.scratch == null) {
            val created = createFramebufferTexture(width, height, "layer blur")
            target.scratch = created.first
            target.scratchFramebuffer = created.second
        }
        return target
    }

    private fun writeLayerQuad(width: Int, height: Int, params: FloatArray, vertical: Boolean) {
        layerData[0] = width.toFloat()
        layerData[1] = height.toFloat()
        val values = floatArrayOf(
            0f, 0f, width.toFloat(), height.toFloat(),
            0f, 0f, width.toFloat(), height.toFloat(),
            0f, 1f, 1f, 0f,
            1f, 1f, 1f, 1f,
            if (vertical) params[0] + BLUR_AXIS_VERTICAL else params[0],
            params[1], params[2], params[3],
            params[4], params[5], params[6], params[7],
        )
        values.copyInto(layerData, 4)
    }

    private fun applyBlend(mode: BlendMode) {
        when (mode) {
            BlendMode.SrcOver -> gl.blendFuncSeparate(SRC_ALPHA, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA)
            BlendMode.Clear -> gl.blendFuncSeparate(ZERO, ZERO, ZERO, ZERO)
            BlendMode.Src -> gl.blendFuncSeparate(ONE, ZERO, ONE, ZERO)
            BlendMode.Dst -> gl.blendFuncSeparate(ZERO, ONE, ZERO, ONE)
            BlendMode.DstOver -> gl.blendFuncSeparate(ONE_MINUS_DST_ALPHA, ONE, ONE_MINUS_DST_ALPHA, ONE)
            BlendMode.SrcIn -> gl.blendFuncSeparate(DST_ALPHA, ZERO, DST_ALPHA, ZERO)
            BlendMode.DstIn -> gl.blendFuncSeparate(ZERO, SRC_ALPHA, ZERO, SRC_ALPHA)
            BlendMode.SrcOut -> gl.blendFuncSeparate(ONE_MINUS_DST_ALPHA, ZERO, ONE_MINUS_DST_ALPHA, ZERO)
            BlendMode.DstOut -> gl.blendFuncSeparate(ZERO, ONE_MINUS_SRC_ALPHA, ZERO, ONE_MINUS_SRC_ALPHA)
            BlendMode.SrcAtop -> gl.blendFuncSeparate(DST_ALPHA, ONE_MINUS_SRC_ALPHA, DST_ALPHA, ONE_MINUS_SRC_ALPHA)
            BlendMode.DstAtop -> gl.blendFuncSeparate(ONE_MINUS_DST_ALPHA, SRC_ALPHA, ONE_MINUS_DST_ALPHA, SRC_ALPHA)
            BlendMode.Xor -> gl.blendFuncSeparate(ONE_MINUS_DST_ALPHA, ONE_MINUS_SRC_ALPHA, ONE_MINUS_DST_ALPHA, ONE_MINUS_SRC_ALPHA)
            BlendMode.Plus -> gl.blendFuncSeparate(ONE, ONE, ONE, ONE)
            BlendMode.Modulate -> gl.blendFuncSeparate(DST_COLOR, ZERO, DST_ALPHA, ZERO)
            BlendMode.Multiply -> gl.blendFuncSeparate(DST_COLOR, ONE_MINUS_SRC_ALPHA, DST_ALPHA, ONE_MINUS_SRC_ALPHA)
            BlendMode.Screen -> gl.blendFuncSeparate(ONE, ONE_MINUS_SRC_COLOR, ONE, ONE_MINUS_SRC_ALPHA)
            else -> gl.blendFuncSeparate(SRC_ALPHA, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA)
        }
    }

    private fun blurLayerTarget(
        target: LayerTarget,
        passes: Int,
        width: Int,
        height: Int,
        params: FloatArray,
        separable: Boolean,
        stops: ByteArray?,
    ): Texture {
        val a = checkNotNull(target.texture) { "Missing OpenGL layer texture" }
        if (passes <= 0) return a
        val b = checkNotNull(target.scratch) { "Missing OpenGL layer blur texture" }
        if (stops != null) {
            gl.activeTexture(TEXTURE0 + 2)
            gl.bindTexture(TEXTURE_2D, blurStops.name)
            upload(BLUR_LUT_SIZE, 1, stops)
        }
        var source = a
        var destination = b
        var destinationFramebuffer = target.scratchFramebuffer
        repeat(passes) { pass ->
            gl.bindFramebuffer(FRAMEBUFFER, destinationFramebuffer)
            gl.viewport(0, 0, width, height)
            gl.blendFuncSeparate(ONE, ZERO, ONE, ZERO)
            gl.activeTexture(TEXTURE0 + 1)
            gl.bindTexture(TEXTURE_2D, source.name)
            filter(LINEAR)
            source.filter = LINEAR
            gl.useProgram(blurProgram)
            gl.uniform1i(blurSamplerLocation, 1)
            gl.uniform1i(blurStopsLocation, 2)
            val passParams = if (stops != null && pass == passes - 1) {
                params.copyOf().also { it[0] += BLUR_GRAIN_FINAL }
            } else {
                params
            }
            writeLayerQuad(width, height, passParams, vertical = separable && pass % 2 == 1)
            gl.uniform4fv(blurDataLocation, 1 + 6, layerData)
            gl.drawArraysInstanced(0x0005, 0, 4, 1)
            val previous = source
            source = destination
            destination = previous
            destinationFramebuffer = if (destinationFramebuffer == target.scratchFramebuffer) {
                target.framebuffer
            } else {
                target.scratchFramebuffer
            }
        }
        return source
    }

    override fun render(displayList: DisplayList) {
        if (width<=0 || height<=0) return
        val effective = displayList.isolateSoftwareBlends()
        sourceTextures.beginFrame()
        try {
            renderFrame(effective, framebuffer, width, height, Color.White, FrameContext())
        } finally {
            gl.checkError("display-list draw")
            gl.flush()
            sourceTextures.endFrame()
        }
    }

    private fun renderFrame(
        displayList: DisplayList,
        targetFramebuffer: Int,
        frameWidth: Int,
        frameHeight: Int,
        clearColor: Color,
        context: FrameContext,
    ) {
        if (frameWidth <= 0 || frameHeight <= 0) return
        val table = ParameterTable()
        val frame = DeviceFrame(displayList, frameWidth, frameHeight, table,
            enableFastRects = false, enableGpuLayers = true, enableGpuYuv = true,
            flipLayerV = true, pathMasks = pathMasks)
        val renderedLayers = HashMap<DeviceLayer, Texture>()
        for (draw in frame.draws) {
            val layer = draw.layer ?: continue
            val target = ensureLayerTarget(context.nextLayer++, layer.textureWidth, layer.textureHeight,
                layer.blurPasses > 0)
            val source = checkNotNull(target.texture) { "Missing OpenGL layer texture" }
            renderFrame(layer.content, target.framebuffer, layer.textureWidth, layer.textureHeight,
                Color.Transparent, context)
            val result = if (layer.blurPasses > 0) {
                blurLayerTarget(
                    target,
                    layer.blurPasses,
                    layer.textureWidth,
                    layer.textureHeight,
                    checkNotNull(layer.blurParams) { "Missing OpenGL layer blur encoding" },
                    layer.blurSeparable,
                    layer.blurStops,
                )
            } else source
            renderedLayers[layer] = result
        }
        gl.bindFramebuffer(FRAMEBUFFER, targetFramebuffer)
        gl.viewport(0, 0, frameWidth, frameHeight)
        gl.clearColor(clearColor.redFloat, clearColor.greenFloat, clearColor.blueFloat, clearColor.alphaFloat)
        gl.clear(COLOR_BUFFER_BIT)
        gl.enable(0x0BE2) // GL_BLEND
        gl.blendFuncSeparate(SRC_ALPHA, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA)
        gl.activeTexture(TEXTURE0)
        gl.bindTexture(TEXTURE_2D, parameters.name)
        val parameterPixels = table.pixels()
        val cachedParameters = parameterBytes
        if (cachedParameters == null || parameterWidth != table.width || parameterHeight != table.height ||
            !cachedParameters.contentEquals(parameterPixels)) {
            upload(table.width, table.height, parameterPixels)
            parameterWidth = table.width
            parameterHeight = table.height
            parameterBytes = parameterPixels
        }
        gl.activeTexture(TEXTURE0 + 1)
        var bound = 0
        fastData[0] = frameWidth.toFloat()
        fastData[1] = frameHeight.toFloat()

        fun drawGeneric(first: Int, count: Int, image: ImageBitmap?, linear: Boolean) {
            val mode = frame.draws[first].blendMode
            applyBlend(mode)
            val sampling = if (linear) LINEAR else NEAREST
            val texture = if (image == null) parameters else sourceTextures.get(image) { bitmap, owner ->
                createTexture(owner, sampling).also {
                    upload(bitmap.width, bitmap.height, bitmap.rgba())
                }
            }
            gl.useProgram(program)
            if (texture.name != bound) {
                gl.bindTexture(TEXTURE_2D, texture.name)
                bound = texture.name
            }
            if (texture.filter != sampling) {
                filter(sampling)
                texture.filter = sampling
            }
            frame.writeInstances(first, count) { offset, value -> instances[offset] = value }
            gl.uniform4fv(instancesLocation, count * 2, instances)
            gl.drawArraysInstanced(0x0005, 0, 4, count) // GL_TRIANGLE_STRIP
            if (mode != BlendMode.SrcOver) applyBlend(BlendMode.SrcOver)
        }

        fun drawRounded(first: Int, count: Int) {
            frame.writeRoundVertices(first, count) { offset, value -> fastData[4 + offset] = value }
            gl.useProgram(roundProgram)
            gl.uniform4fv(roundDataLocation, 1 + count * 6, fastData)
            gl.drawArraysInstanced(0x0005, 0, 4, count)
        }

        fun drawImage(first: Int, count: Int, image: ImageBitmap, linear: Boolean) {
            val sampling = if (linear) LINEAR else NEAREST
            val texture = sourceTextures.get(image) { bitmap, owner ->
                createTexture(owner, sampling).also {
                    upload(bitmap.width, bitmap.height, bitmap.rgba())
                }
            }
            if (texture.name != bound) {
                gl.bindTexture(TEXTURE_2D, texture.name)
                bound = texture.name
            }
            if (texture.filter != sampling) {
                filter(sampling)
                texture.filter = sampling
            }
            frame.writeImageVertices(first, count) { offset, value -> fastData[4 + offset] = value }
            gl.useProgram(imageProgram)
            gl.uniform1i(imageSamplerLocation, 1)
            gl.uniform4fv(imageDataLocation, 1 + count * 6, fastData)
            gl.drawArraysInstanced(0x0005, 0, 4, count)
        }

        fun drawExternalYuv(first: Int, count: Int, externalFrame: ExternalFrame, handle: ExternalImageHandle.Yuv) {
            if (!ensureYuvTextures(externalFrame, handle)) return
            val mode = frame.draws[first].blendMode
            applyBlend(mode)
            gl.useProgram(yuvProgram)
            gl.activeTexture(TEXTURE0)
            gl.bindTexture(TEXTURE_2D, parameters.name)
            gl.activeTexture(TEXTURE0 + 1)
            gl.bindTexture(TEXTURE_2D, yuvYTexture)
            filter(LINEAR)
            gl.activeTexture(TEXTURE0 + 2)
            gl.bindTexture(TEXTURE_2D, yuvChromaTexture)
            filter(NEAREST)
            gl.uniform1i(yuvParametersLocation, 0)
            gl.uniform1i(yuvSamplerLocation, 1)
            gl.uniform1i(yuvChromaLocation, 2)
            frame.writeInstances(first, count) { offset, value -> instances[offset] = value }
            gl.uniform4fv(yuvDataLocation, count * 2, instances)
            gl.drawArraysInstanced(0x0005, 0, 4, count)
            gl.activeTexture(TEXTURE0 + 1)
            bound = 0
            if (mode != BlendMode.SrcOver) applyBlend(BlendMode.SrcOver)
        }

        fun drawExternal(first: Int, count: Int, externalFrame: ExternalFrame, linear: Boolean) {
            val handle = externalFrame.handle
            if (handle is ExternalImageHandle.Yuv) {
                drawExternalYuv(first, count, externalFrame, handle)
                return
            }
            if (handle !is ExternalImageHandle.OpenGl) return
            if (handle.target != TEXTURE_2D) return
            if (handle.contextId != 0L && handle.contextId != contextId) return
            val mode = frame.draws[first].blendMode
            applyBlend(mode)
            handle.sync?.awaitProducerReady()
            val sampling = if (linear) LINEAR else NEAREST
            gl.useProgram(program)
            gl.activeTexture(TEXTURE0 + 1)
            if (bound != handle.textureId) {
                gl.bindTexture(TEXTURE_2D, handle.textureId)
                bound = handle.textureId
            }
            filter(sampling)
            frame.writeInstances(first, count) { offset, value -> instances[offset] = value }
            gl.uniform4fv(instancesLocation, count * 2, instances)
            gl.drawArraysInstanced(0x0005, 0, 4, count)
            handle.sync?.markConsumerSubmitted()
            if (mode != BlendMode.SrcOver) applyBlend(BlendMode.SrcOver)
        }

        fun drawBlendedLayer(index: Int, layer: DeviceLayer, texture: Texture) {
            ensureBlendTargets(frameWidth, frameHeight)
            val dest = checkNotNull(blendTextureA) { "Missing OpenGL blend destination" }
            val result = checkNotNull(blendTextureB) { "Missing OpenGL blend result" }
            val source = checkNotNull(blendTextureSource) { "Missing OpenGL blend source" }
            val destFramebuffer = blendFramebufferA
            val resultFramebuffer = blendFramebufferB
            val sourceFramebuffer = blendFramebufferSource
            // Capture the current target before switching render targets.
            gl.bindFramebuffer(0x8CA8, targetFramebuffer) // GL_READ_FRAMEBUFFER
            gl.bindFramebuffer(0x8CA9, destFramebuffer) // GL_DRAW_FRAMEBUFFER
            gl.blitFramebuffer(
                0, 0, frameWidth, frameHeight,
                0, 0, frameWidth, frameHeight,
                COLOR_BUFFER_BIT, NEAREST,
            )
            // Render only this layer composite over transparent as premultiplied source.
            gl.bindFramebuffer(FRAMEBUFFER, sourceFramebuffer)
            gl.viewport(0, 0, frameWidth, frameHeight)
            gl.clearColor(0f, 0f, 0f, 0f)
            gl.clear(COLOR_BUFFER_BIT)
            gl.useProgram(program)
            gl.activeTexture(TEXTURE0 + 1)
            gl.bindTexture(TEXTURE_2D, texture.name)
            if (texture.filter != NEAREST) {
                filter(NEAREST)
                texture.filter = NEAREST
            }
            frame.writeInstances(index, 1) { offset, value -> instances[offset] = value }
            gl.uniform4fv(instancesLocation, 2, instances)
            gl.blendFuncSeparate(ONE, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA)
            gl.drawArraysInstanced(0x0005, 0, 4, 1)
            // Blend premultiplied source and destination into a separate texture.
            gl.bindFramebuffer(FRAMEBUFFER, resultFramebuffer)
            gl.viewport(0, 0, frameWidth, frameHeight)
            gl.blendFuncSeparate(ONE, ZERO, ONE, ZERO)
            gl.useProgram(blendProgram)
            gl.activeTexture(TEXTURE0 + 1)
            gl.bindTexture(TEXTURE_2D, source.name)
            gl.activeTexture(TEXTURE0 + 2)
            gl.bindTexture(TEXTURE_2D, dest.name)
            blendParams[0] = layer.blendMode.ordinal.toFloat()
            gl.uniform4fv(blendParamsLocation, 1, blendParams)
            gl.drawArraysInstanced(0x0005, 0, 4, 1)
            // Copy the result back into the active target.
            gl.bindFramebuffer(0x8CA8, resultFramebuffer)
            gl.bindFramebuffer(0x8CA9, targetFramebuffer)
            gl.blitFramebuffer(
                0, 0, frameWidth, frameHeight,
                0, 0, frameWidth, frameHeight,
                COLOR_BUFFER_BIT, NEAREST,
            )
            gl.bindFramebuffer(FRAMEBUFFER, targetFramebuffer)
            gl.viewport(0, 0, frameWidth, frameHeight)
            gl.activeTexture(TEXTURE0)
            gl.bindTexture(TEXTURE_2D, parameters.name)
            // Generic draws assume texture unit 1 is active for their image sampler.
            gl.activeTexture(TEXTURE0 + 1)
            bound = 0
            applyBlend(BlendMode.SrcOver)
        }

        fun drawLayer(index: Int) {
            val layer = frame.draws[index].layer ?: return
            val texture = renderedLayers[layer] ?: return
            if (layer.blendMode.requiresSoftwareBlend()) {
                drawBlendedLayer(index, layer, texture)
                return
            }
            gl.useProgram(program)
            gl.activeTexture(TEXTURE0 + 1)
            if (texture.name != bound) {
                gl.bindTexture(TEXTURE_2D, texture.name)
                bound = texture.name
            }
            if (texture.filter != NEAREST) {
                filter(NEAREST)
                texture.filter = NEAREST
            }
            frame.writeInstances(index, 1) { offset, value -> instances[offset] = value }
            gl.uniform4fv(instancesLocation, 2, instances)
            if (layer.blendMode == BlendMode.SrcOver) {
                gl.blendFuncSeparate(ONE, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA)
            } else {
                applyBlend(layer.blendMode)
            }
            gl.drawArraysInstanced(0x0005, 0, 4, 1)
            applyBlend(BlendMode.SrcOver)
        }

        fun ensureBackdropTargets() {
            if (backdropWidth == width && backdropHeight == height &&
                backdropTextureA != null && backdropTextureB != null &&
                backdropFramebufferA != 0 && backdropFramebufferB != 0) return
            releaseBackdropTargets()
            fun createTarget(): Pair<Texture, Int> {
                val names = IntArray(1)
                val framebuffers = IntArray(1)
                try {
                    gl.genTextures(1, names)
                    gl.bindTexture(TEXTURE_2D, names[0])
                    gl.texParameteri(TEXTURE_2D, 0x2802, 0x812F)
                    gl.texParameteri(TEXTURE_2D, 0x2803, 0x812F)
                    filter(LINEAR)
                    gl.texImage2D(TEXTURE_2D, 0, 0x8058, width, height, 0, RGBA, UNSIGNED_BYTE,
                        ByteArray(width * height * 4))
                    gl.genFramebuffers(1, framebuffers)
                    gl.bindFramebuffer(FRAMEBUFFER, framebuffers[0])
                    gl.framebufferTexture2D(FRAMEBUFFER, COLOR_ATTACHMENT0, TEXTURE_2D, names[0], 0)
                    check(gl.checkFramebufferStatus(FRAMEBUFFER) == 0x8CD5) {
                        "Incomplete OpenGL backdrop framebuffer"
                    }
                    return Texture(names[0], LINEAR) to framebuffers[0]
                } catch (error: Throwable) {
                    if (framebuffers[0] != 0) gl.deleteFramebuffers(1, framebuffers)
                    if (names[0] != 0) gl.deleteTextures(1, names)
                    throw error
                }
            }
            val a = createTarget()
            val b = try {
                createTarget()
            } catch (error: Throwable) {
                gl.deleteFramebuffers(1, intArrayOf(a.second))
                gl.deleteTextures(1, intArrayOf(a.first.name))
                throw error
            }
            backdropTextureA = a.first
            backdropFramebufferA = a.second
            backdropTextureB = b.first
            backdropFramebufferB = b.second
            backdropWidth = width
            backdropHeight = height
            gl.bindFramebuffer(FRAMEBUFFER, framebuffer)
        }

        fun setBackdropQuad(bounds: Rect, uv: Rect, blurParams: FloatArray? = null) {
            backdropData[0] = width.toFloat()
            backdropData[1] = height.toFloat()
            val values = floatArrayOf(
                bounds.left, bounds.top, bounds.right, bounds.bottom,
                bounds.left, bounds.top, bounds.right, bounds.bottom,
                uv.left, uv.top, uv.right, uv.bottom,
                1f, 1f, 1f, 1f,
                blurParams?.get(0) ?: 1f, blurParams?.get(1) ?: 1f,
                blurParams?.get(2) ?: 0f, blurParams?.get(3) ?: 0f,
                blurParams?.get(4) ?: 0f, blurParams?.get(5) ?: 0f,
                blurParams?.get(6) ?: 0f, blurParams?.get(7) ?: 0f,
            )
            values.copyInto(backdropData, 4)
        }

        fun drawBackdropQuad(texture: Texture, program: Int, dataLocation: Int, samplerLocation: Int) {
            gl.useProgram(program)
            gl.activeTexture(TEXTURE0 + 1)
            gl.bindTexture(TEXTURE_2D, texture.name)
            filter(LINEAR)
            gl.uniform1i(samplerLocation, 1)
            gl.uniform4fv(dataLocation, 1 + 6, backdropData)
            gl.drawArraysInstanced(0x0005, 0, 4, 1)
        }

        // Copy only the blurred region into a texture FBO, run ping-pong blur
        // passes over that region, and composite the result back on the GPU.
        fun drawBackdrop(command: cn.enaium.compencil.graphics.DrawCommand.DrawBackdropBlur) {
            val surface = Rect(0f, 0f, width.toFloat(), height.toFloat())
            val bounds = command.bounds.intersect(surface)
            if (bounds.isEmpty) return
            val maxSigma = maxOf(command.sigmaX, command.sigmaY)
            val passes = kotlin.math.ceil(2f * maxSigma * maxSigma).toInt().coerceIn(1, 32)
            val blurParams = encodeBackdropBlurParams(
                command.sigmaX, command.sigmaY, passes, command.tileMode,
            )
            val padding = (passes + 2).toFloat()
            val region = Rect(
                (bounds.left - padding).coerceAtLeast(0f),
                (bounds.top - padding).coerceAtLeast(0f),
                (bounds.right + padding).coerceAtMost(surface.right),
                (bounds.bottom + padding).coerceAtMost(surface.bottom),
            )
            ensureBackdropTargets()
            val a = checkNotNull(backdropTextureA)
            val b = checkNotNull(backdropTextureB)
            val left = kotlin.math.floor(region.left).toInt().coerceIn(0, width)
            val top = kotlin.math.floor(region.top).toInt().coerceIn(0, height)
            val right = kotlin.math.ceil(region.right).toInt().coerceIn(left, width)
            val bottom = kotlin.math.ceil(region.bottom).toInt().coerceIn(top, height)
            if (left >= right || top >= bottom) return
            val glBottom = height - bottom
            val glTop = height - top
            gl.bindFramebuffer(READ_FRAMEBUFFER, framebuffer)
            gl.bindFramebuffer(DRAW_FRAMEBUFFER, backdropFramebufferA)
            gl.blitFramebuffer(left, glBottom, right, glTop, left, glBottom, right, glTop, COLOR_BUFFER_BIT, NEAREST)
            var source = a
            var destination = b
            var destinationFramebuffer = backdropFramebufferB
            repeat(passes) {
                gl.bindFramebuffer(FRAMEBUFFER, destinationFramebuffer)
                gl.viewport(0, 0, width, height)
                gl.blendFuncSeparate(ONE, ZERO, ONE, ZERO)
                setBackdropQuad(
                    region,
                    Rect(
                        region.left / width,
                        (height - region.top) / height,
                        region.right / width,
                        (height - region.bottom) / height,
                    ),
                    blurParams,
                )
                drawBackdropQuad(source, blurProgram, blurDataLocation, blurSamplerLocation)
                val previous = source
                source = destination
                destination = previous
                destinationFramebuffer = if (destinationFramebuffer == backdropFramebufferA) backdropFramebufferB
                else backdropFramebufferA
            }
            gl.bindFramebuffer(FRAMEBUFFER, framebuffer)
            gl.viewport(0, 0, width, height)
            gl.blendFuncSeparate(ONE, ZERO, ONE, ZERO)
            setBackdropQuad(
                bounds,
                Rect(
                    bounds.left / width,
                    (height - bounds.top) / height,
                    bounds.right / width,
                    (height - bounds.bottom) / height,
                ),
            )
            drawBackdropQuad(source, imageProgram, imageDataLocation, imageSamplerLocation)
            gl.blendFuncSeparate(0x0302, 0x0303, 1, 0x0303)
            gl.activeTexture(TEXTURE0 + 1)
        }

        frame.forEachOrderedBatch(
            maxGenericBatch = GENERIC_BATCH_DRAWS,
            fast = { first, count, _ -> drawGeneric(first, count, null, false) },
            rounded = ::drawRounded,
            fastImage = { first, count, image, linear, _, _ -> drawImage(first, count, image, linear) },
            generic = ::drawGeneric,
            backdrop = { command ->
                bound = 0
                drawBackdrop(command)
            },
            layer = ::drawLayer,
            external = { first, count, frame, linear -> drawExternal(first, count, frame, linear) },
        )
    }

    override fun readPixels(): SdlFramePixels {
        val bytes = ByteArray(width * height * 4)
        gl.bindFramebuffer(0x8CA8, framebuffer) // GL_READ_FRAMEBUFFER
        gl.readPixels(0, 0, width, height, RGBA, UNSIGNED_BYTE, bytes)
        gl.checkError("readback")
        val stride = width * 4
        for (y in 0 until height / 2) {
            var bottom = (height - y - 1) * stride
            for (top in y * stride until (y + 1) * stride) {
                val byte = bytes[top]
                bytes[top] = bytes[bottom]
                bytes[bottom++] = byte
            }
        }
        return SdlFramePixels(width, height, bytes)
    }

    override fun present() {
        gl.bindFramebuffer(0x8CA8, framebuffer)
        gl.bindFramebuffer(0x8CA9, windowFramebuffer) // GL_DRAW_FRAMEBUFFER
        gl.blitFramebuffer(0, 0, width, height, 0, 0, width, height, COLOR_BUFFER_BIT, NEAREST)
        gl.checkError("window blit")
        if (!SDL.glSwapWindow(window.id)) deviceFailure("OpenGL window swap")
    }
    private fun releaseBackdropTargets() {
        backdropTextureA?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        backdropTextureB?.let { gl.deleteTextures(1, intArrayOf(it.name)) }
        if (backdropFramebufferA != 0) gl.deleteFramebuffers(1, intArrayOf(backdropFramebufferA))
        if (backdropFramebufferB != 0) gl.deleteFramebuffers(1, intArrayOf(backdropFramebufferB))
        backdropTextureA = null
        backdropTextureB = null
        backdropFramebufferA = 0
        backdropFramebufferB = 0
        backdropWidth = 0
        backdropHeight = 0
    }

    override fun close() {
        OpenGlContextTracker.invalidate(contextId)
        releaseLayerTargets()
        releaseBackdropTargets()
        releaseBlendTargets()
        releaseYuvTextures()
        resources.close()
    }

    companion object {
        fun configure(es: Boolean) {
            SDL.glResetAttributes()
            gpuCheck(SDL.glSetAttribute(SDLGLAttribute.CONTEXT_PROFILE_MASK,if (es) SDLGLProfile.ES else SDLGLProfile.CORE),"GL profile")
            gpuCheck(SDL.glSetAttribute(SDLGLAttribute.CONTEXT_MAJOR_VERSION,3),"GL major version")
            gpuCheck(SDL.glSetAttribute(SDLGLAttribute.CONTEXT_MINOR_VERSION,if (es) 0 else 3),"GL minor version")
            gpuCheck(SDL.glSetAttribute(SDLGLAttribute.DOUBLEBUFFER,1),"GL double buffering")
        }

        fun open(window: SDLWindow, es: Boolean): OpenGlRenderer {
            val resources = DeviceResources()
            try {
                val context = SDL.glCreateContext(window.id)
                gpuCheck(context != 0uL,"OpenGL context creation")
                resources.releaseWith { SDL.glDestroyContext(context) }
                gpuCheck(SDL.glMakeCurrent(window.id,context),"OpenGL make current")
                // A display-link wait on macOS Cocoa can block event dispatch while the window is occluded.
                // Every other OpenGL/GLES host presents on VSync; the SDL loop skips its own sleep when present blocks.
                val videoDriver = SDL.getCurrentVideoDriver()
                val vsync = videoDriver != null && videoDriver != "cocoa" && videoDriver != "dummy"
                SDL.glSetSwapInterval(if (vsync) 1 else 0)
                val gl = loadGl()
                val prefix = if (es) "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n" else "#version 330 core\n"
                fun compile(vertex: String, fragment: String, label: String): Int {
                    val program = gl.createProgram()
                    check(program != 0) { "OpenGL $label program allocation failed" }
                    resources.releaseWith { gl.deleteProgram(program) }
                    DeviceResources().use { shaders ->
                        fun attach(type: Int, shaderBody: String) {
                            val shader = gl.createShader(type)
                            check(shader != 0) { "OpenGL $label shader allocation failed" }
                            shaders.releaseWith { gl.deleteShader(shader) }
                            gl.shaderSource(shader,prefix+shaderBody)
                            gl.compileShader(shader)
                            val value = IntArray(1)
                            gl.getShaderiv(shader,0x8B81,value) // GL_COMPILE_STATUS
                            check(value[0] != 0) {
                                gl.getShaderiv(shader,0x8B84,value)
                                val log = ByteArray(maxOf(value[0],1))
                                gl.getShaderInfoLog(shader,log.size,value,log)
                                "OpenGL $label shader compilation: ${log.decodeToString(0,value[0])}"
                            }
                            gl.attachShader(program,shader)
                        }
                        attach(0x8B31,vertex)
                        attach(0x8B30,fragment)
                        gl.linkProgram(program)
                        val value = IntArray(1)
                        gl.getProgramiv(program,0x8B82,value) // GL_LINK_STATUS
                        check(value[0] != 0) {
                            gl.getProgramiv(program,0x8B84,value)
                            val log = ByteArray(maxOf(value[0],1))
                            gl.getProgramInfoLog(program,log.size,value,log)
                            "OpenGL $label program link: ${log.decodeToString(0,value[0])}"
                        }
                    }
                    return program
                }
                val genericVertexSource = DeviceShaders.vertexSource.replace(
                    "instances[64]",
                    "instances[${GENERIC_BATCH_DRAWS * 2}]",
                )
                val program = compile(genericVertexSource, DeviceShaders.fragmentSource, "display list")
                val roundProgram = compile(DeviceShaders.roundVertexSource, DeviceShaders.roundFragmentSource, "rounded rectangle")
                val imageProgram = compile(DeviceShaders.imageVertexSource, DeviceShaders.imageFragmentSource, "image")
                val blurProgram = compile(DeviceShaders.imageVertexSource, DeviceShaders.blurFragmentSource, "blur")
                val yuvProgram = compile(
                    genericVertexSource,
                    "#define COMPENCIL_YUV 1\n" + DeviceShaders.fragmentSource,
                    "yuv display list",
                )
                fun uniform(program: Int, name: String) =
                    gl.getUniformLocation(program,name).also { check(it>=0) { "Missing GL uniform $name" } }
                val instancesLocation = uniform(program,"instances[0]")
                val roundDataLocation = uniform(roundProgram,"data[0]")
                val imageDataLocation = uniform(imageProgram,"data[0]")
                val imageSamplerLocation = uniform(imageProgram,"image")
                val blurDataLocation = uniform(blurProgram,"data[0]")
                val blurSamplerLocation = uniform(blurProgram,"image")
                val blurStopsLocation = uniform(blurProgram,"stops")
                val blendProgram = compile(
                    DeviceShaders.blendVertexSource,
                    DeviceShaders.blendFragmentSource,
                    "blend",
                )
                val blendParamsLocation = uniform(blendProgram, "params")
                val yuvDataLocation = uniform(yuvProgram, "instances[0]")
                val yuvParametersLocation = uniform(yuvProgram, "parameters")
                val yuvSamplerLocation = uniform(yuvProgram, "image")
                val yuvChromaLocation = uniform(yuvProgram, "yuvChroma")
                gl.useProgram(yuvProgram)
                gl.uniform1i(yuvParametersLocation, 0)
                gl.uniform1i(yuvSamplerLocation, 1)
                gl.uniform1i(yuvChromaLocation, 2)
                gl.useProgram(program)
                gl.uniform1i(uniform(program,"parameters"),0)
                gl.uniform1i(uniform(program,"image"),1)
                gl.useProgram(imageProgram)
                gl.uniform1i(imageSamplerLocation,1)
                gl.useProgram(blurProgram)
                gl.uniform1i(blurSamplerLocation, 1)
                gl.uniform1i(blurStopsLocation, 2)
                gl.useProgram(blendProgram)
                gl.uniform1i(uniform(blendProgram, "sourceTexture"), 1)
                gl.uniform1i(uniform(blendProgram, "destinationTexture"), 2)
                gl.useProgram(program)
                val vao = IntArray(1)
                gl.genVertexArrays(1,vao)
                resources.releaseWith { gl.deleteVertexArrays(1,vao) }
                gl.bindVertexArray(vao[0])
                gl.enable(0x0BE2) // GL_BLEND / straight-alpha source-over
                gl.blendFuncSeparate(0x0302,0x0303,1,0x0303)
                gl.clearColor(1f,1f,1f,1f)
                val drawable = IntArray(1)
                gl.getIntegerv(0x8CA6, drawable) // SDL may own a nonzero GL_DRAW_FRAMEBUFFER_BINDING on mobile devices.
                val framebuffer = IntArray(1)
                gl.genFramebuffers(1, framebuffer)
                resources.releaseWith { gl.deleteFramebuffers(1, framebuffer) }
                val colorBuffer = IntArray(1)
                gl.genRenderbuffers(1, colorBuffer)
                resources.releaseWith { gl.deleteRenderbuffers(1, colorBuffer) }
                gl.checkError("pipeline setup")
                val version = checkNotNull(gl.getString(0x1F02)) { "Missing GL_VERSION" }
                check(version.startsWith("OpenGL ES") == es) { "Unexpected GL context version $version" }
                val driver = checkNotNull(gl.getString(0x1F01)) { "Missing GL_RENDERER" }
                val name = if (es) "$version ($driver)" else "OpenGL $version ($driver)"
                val contextId = OpenGlContextTracker.newContext()
                return OpenGlRenderer(window, gl, resources, name,
                    program, instancesLocation, roundProgram, imageProgram, blurProgram, roundDataLocation,
                    imageDataLocation, imageSamplerLocation, blurDataLocation, blurSamplerLocation,
                    blurStopsLocation, blendProgram, blendParamsLocation,
                    yuvProgram, yuvDataLocation, yuvParametersLocation, yuvSamplerLocation,
                    yuvChromaLocation, framebuffer[0], colorBuffer[0], drawable[0], contextId)
            } catch (error: Throwable) {
                resources.close()
                throw error
            }
        }
    }
}

private fun GlApi.checkError(operation: String) {
    val error = getError()
    if (error == 0x0507) throw SdlDeviceLost("OpenGL context lost during $operation")
    check(error == 0) { "OpenGL $operation failed (0x${error.toString(16)})" }
}
