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
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLGLAttribute
import cn.enaium.sdl.SDLGLProfile
import cn.enaium.sdl.SDLWindow

private const val TEXTURE_2D = 0x0DE1
private const val TEXTURE0 = 0x84C0
private const val MIN_FILTER = 0x2801
private const val MAG_FILTER = 0x2800
private const val NEAREST = 0x2600
private const val LINEAR = 0x2601
private const val RGBA = 0x1908
private const val UNSIGNED_BYTE = 0x1401
private const val FRAMEBUFFER = 0x8D40
private const val RENDERBUFFER = 0x8D41
private const val COLOR_BUFFER_BIT = 0x4000

internal class OpenGlRenderer private constructor(
    private val window: SDLWindow,
    private val gl: GlApi,
    private val resources: DeviceResources,
    override val name: String,
    private val program: Int,
    private val instancesLocation: Int,
    private val roundProgram: Int,
    private val imageProgram: Int,
    private val roundDataLocation: Int,
    private val imageDataLocation: Int,
    private val imageSamplerLocation: Int,
    private val framebuffer: Int,
    private val colorBuffer: Int,
    private val windowFramebuffer: Int,
) : SdlDeviceRenderer {
    override var width = 0
        private set
    override var height = 0
        private set
    private class Texture(val name: Int, var filter: Int)

    private val table = ParameterTable()
    private val instances = FloatArray(MAX_BATCH_DRAWS * 8)
    private val fastData = FloatArray(4 + MAX_BATCH_DRAWS * 24)
    private val parameters = createTexture(resources, NEAREST)
    private val sourceTextures = resources.own(SourceTextureCache<Texture>())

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

    override fun render(displayList: DisplayList) {
        if (width<=0 || height<=0) return
        gl.bindFramebuffer(FRAMEBUFFER, framebuffer)
        gl.clear(COLOR_BUFFER_BIT)
        val frame = DeviceFrame(displayList, width, height, table)
        gl.activeTexture(TEXTURE0)
        gl.bindTexture(TEXTURE_2D, parameters.name)
        upload(table.width, table.height, table.pixels())
        gl.activeTexture(TEXTURE0 + 1)
        sourceTextures.beginFrame()
        var bound = 0
        fastData[0] = width.toFloat()
        fastData[1] = height.toFloat()

        fun drawGeneric(first: Int, count: Int, image: ImageBitmap?, linear: Boolean) {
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

        frame.forEachOrderedBatch(
            fast = { first, count, _ -> drawGeneric(first, count, null, false) },
            rounded = ::drawRounded,
            fastImage = { first, count, image, linear, _ -> drawImage(first, count, image, linear) },
            generic = ::drawGeneric,
        )
        gl.checkError("display-list draw")
        sourceTextures.endFrame()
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
    override fun close() = resources.close()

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
                // The SDL host already paces frames. A display-link wait can block event dispatch on occluded Cocoa windows.
                SDL.glSetSwapInterval(0)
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
                val program = compile(DeviceShaders.vertexSource, DeviceShaders.fragmentSource, "display list")
                val roundProgram = compile(DeviceShaders.roundVertexSource, DeviceShaders.roundFragmentSource, "rounded rectangle")
                val imageProgram = compile(DeviceShaders.imageVertexSource, DeviceShaders.imageFragmentSource, "image")
                fun uniform(program: Int, name: String) =
                    gl.getUniformLocation(program,name).also { check(it>=0) { "Missing GL uniform $name" } }
                val instancesLocation = uniform(program,"instances[0]")
                val roundDataLocation = uniform(roundProgram,"data[0]")
                val imageDataLocation = uniform(imageProgram,"data[0]")
                val imageSamplerLocation = uniform(imageProgram,"image")
                gl.useProgram(program)
                gl.uniform1i(uniform(program,"parameters"),0)
                gl.uniform1i(uniform(program,"image"),1)
                gl.useProgram(imageProgram)
                gl.uniform1i(imageSamplerLocation,1)
                gl.useProgram(program)
                val vao = IntArray(1)
                gl.genVertexArrays(1,vao)
                resources.releaseWith { gl.deleteVertexArrays(1,vao) }
                gl.bindVertexArray(vao[0])
                gl.enable(0x0BE2) // GL_BLEND / straight-alpha source-over
                gl.blendFuncSeparate(0x0302,0x0303,1,0x0303)
                gl.clearColor(30f/255f,30f/255f,30f/255f,1f)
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
                return OpenGlRenderer(window, gl, resources, name,
                    program, instancesLocation, roundProgram, imageProgram, roundDataLocation,
                    imageDataLocation, imageSamplerLocation, framebuffer[0], colorBuffer[0], drawable[0])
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
