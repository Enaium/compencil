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

import cn.enaium.sdl.SDL
import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
internal actual fun loadGl(): GlApi = NativeGl()

@OptIn(ExperimentalForeignApi::class)
private class NativeGl : GlApi {
    private inline fun <reified T : CPointed> resolve(name: String): CPointer<T> =
        checkNotNull(SDL.glGetProcAddress(name).toLong().toCPointer<T>()) { "OpenGL entry point $name is unavailable" }
    private val getErrorFn = resolve<CFunction<() -> Int>>("glGetError")
    override fun getError(): Int = getErrorFn()
    private val getStringFn = resolve<CFunction<(Int) -> CPointer<ByteVar>?>>("glGetString")
    override fun getString(parameter: Int): String? = getStringFn(parameter)?.toKString()
    private val createShaderFn = SDL.glGetProcAddress("glCreateShader").toLong()
        .toCPointer<CFunction<(Int) -> Int>>()
        ?: error(
            "OpenGL glCreateShader is unavailable (version=${getStringFn(0x1F02)?.toKString()}, " +
                "renderer=${getStringFn(0x1F01)?.toKString()}, error=${SDL.error()})",
        )
    override fun createShader(type: Int): Int = createShaderFn(type)
    private val shaderSourceFn = resolve<CFunction<(Int, Int, CPointer<CPointerVar<ByteVar>>?, CPointer<IntVar>?) -> Unit>>("glShaderSource")
    override fun shaderSource(shader: Int, text: String) = memScoped {
        val string = alloc<CPointerVar<ByteVar>>()
        string.value = text.cstr.ptr
        shaderSourceFn(shader,1,string.ptr,null)
    }
    private val compileShaderFn = resolve<CFunction<(Int) -> Unit>>("glCompileShader")
    override fun compileShader(shader: Int) = compileShaderFn(shader)
    private val getShaderivFn = resolve<CFunction<(Int, Int, CPointer<IntVar>?) -> Unit>>("glGetShaderiv")
    override fun getShaderiv(shader: Int, param: Int, value: IntArray) = value.usePinned { valuePin -> getShaderivFn(shader, param, valuePin.addressOf(0)) }
    private val getShaderInfoLogFn = resolve<CFunction<(Int, Int, CPointer<IntVar>?, CPointer<ByteVar>?) -> Unit>>("glGetShaderInfoLog")
    override fun getShaderInfoLog(shader: Int, size: Int, length: IntArray, log: ByteArray) = length.usePinned { lengthPin -> log.usePinned { logPin -> getShaderInfoLogFn(shader, size, lengthPin.addressOf(0), logPin.addressOf(0)) } }
    private val deleteShaderFn = resolve<CFunction<(Int) -> Unit>>("glDeleteShader")
    override fun deleteShader(shader: Int) = deleteShaderFn(shader)
    private val createProgramFn = resolve<CFunction<() -> Int>>("glCreateProgram")
    override fun createProgram(): Int = createProgramFn()
    private val attachShaderFn = resolve<CFunction<(Int, Int) -> Unit>>("glAttachShader")
    override fun attachShader(program: Int, shader: Int) = attachShaderFn(program, shader)
    private val linkProgramFn = resolve<CFunction<(Int) -> Unit>>("glLinkProgram")
    override fun linkProgram(program: Int) = linkProgramFn(program)
    private val getProgramivFn = resolve<CFunction<(Int, Int, CPointer<IntVar>?) -> Unit>>("glGetProgramiv")
    override fun getProgramiv(program: Int, param: Int, value: IntArray) = value.usePinned { valuePin -> getProgramivFn(program, param, valuePin.addressOf(0)) }
    private val getProgramInfoLogFn = resolve<CFunction<(Int, Int, CPointer<IntVar>?, CPointer<ByteVar>?) -> Unit>>("glGetProgramInfoLog")
    override fun getProgramInfoLog(program: Int, size: Int, length: IntArray, log: ByteArray) = length.usePinned { lengthPin -> log.usePinned { logPin -> getProgramInfoLogFn(program, size, lengthPin.addressOf(0), logPin.addressOf(0)) } }
    private val deleteProgramFn = resolve<CFunction<(Int) -> Unit>>("glDeleteProgram")
    override fun deleteProgram(program: Int) = deleteProgramFn(program)
    private val useProgramFn = resolve<CFunction<(Int) -> Unit>>("glUseProgram")
    override fun useProgram(program: Int) = useProgramFn(program)
    private val getUniformLocationFn = resolve<CFunction<(Int, CPointer<ByteVar>?) -> Int>>("glGetUniformLocation")
    override fun getUniformLocation(program: Int, name: String): Int = memScoped { getUniformLocationFn(program, name.cstr.ptr) }
    private val uniform1iFn = resolve<CFunction<(Int, Int) -> Unit>>("glUniform1i")
    override fun uniform1i(location: Int, value: Int) = uniform1iFn(location, value)
    private val uniform4fvFn = resolve<CFunction<(Int, Int, CPointer<FloatVar>?) -> Unit>>("glUniform4fv")
    override fun uniform4fv(location: Int, count: Int, values: FloatArray) = values.usePinned { uniform4fvFn(location, count, it.addressOf(0)) }
    private val genVertexArraysFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glGenVertexArrays")
    override fun genVertexArrays(count: Int, names: IntArray) = names.usePinned { namesPin -> genVertexArraysFn(count, namesPin.addressOf(0)) }
    private val deleteVertexArraysFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glDeleteVertexArrays")
    override fun deleteVertexArrays(count: Int, names: IntArray) = names.usePinned { namesPin -> deleteVertexArraysFn(count, namesPin.addressOf(0)) }
    private val bindVertexArrayFn = resolve<CFunction<(Int) -> Unit>>("glBindVertexArray")
    override fun bindVertexArray(name: Int) = bindVertexArrayFn(name)
    private val getIntegervFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glGetIntegerv")
    override fun getIntegerv(param: Int, value: IntArray) = value.usePinned { pinned -> getIntegervFn(param, pinned.addressOf(0)) }
    private val genFramebuffersFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glGenFramebuffers")
    override fun genFramebuffers(count: Int, names: IntArray) = names.usePinned { pinned -> genFramebuffersFn(count, pinned.addressOf(0)) }
    private val deleteFramebuffersFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glDeleteFramebuffers")
    override fun deleteFramebuffers(count: Int, names: IntArray) = names.usePinned { pinned -> deleteFramebuffersFn(count, pinned.addressOf(0)) }
    private val bindFramebufferFn = resolve<CFunction<(Int, Int) -> Unit>>("glBindFramebuffer")
    override fun bindFramebuffer(target: Int, name: Int) = bindFramebufferFn(target, name)
    private val genRenderbuffersFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glGenRenderbuffers")
    override fun genRenderbuffers(count: Int, names: IntArray) = names.usePinned { pinned -> genRenderbuffersFn(count, pinned.addressOf(0)) }
    private val deleteRenderbuffersFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glDeleteRenderbuffers")
    override fun deleteRenderbuffers(count: Int, names: IntArray) = names.usePinned { pinned -> deleteRenderbuffersFn(count, pinned.addressOf(0)) }
    private val bindRenderbufferFn = resolve<CFunction<(Int, Int) -> Unit>>("glBindRenderbuffer")
    override fun bindRenderbuffer(target: Int, name: Int) = bindRenderbufferFn(target, name)
    private val renderbufferStorageFn = resolve<CFunction<(Int, Int, Int, Int) -> Unit>>("glRenderbufferStorage")
    override fun renderbufferStorage(target: Int, format: Int, width: Int, height: Int) = renderbufferStorageFn(target, format, width, height)
    private val framebufferRenderbufferFn = resolve<CFunction<(Int, Int, Int, Int) -> Unit>>("glFramebufferRenderbuffer")
    override fun framebufferRenderbuffer(target: Int, attachment: Int, renderbufferTarget: Int, name: Int) = framebufferRenderbufferFn(target, attachment, renderbufferTarget, name)
    private val framebufferTexture2DFn = resolve<CFunction<(Int, Int, Int, Int, Int) -> Unit>>("glFramebufferTexture2D")
    override fun framebufferTexture2D(target: Int, attachment: Int, textureTarget: Int, texture: Int, level: Int) =
        framebufferTexture2DFn(target, attachment, textureTarget, texture, level)
    private val checkFramebufferStatusFn = resolve<CFunction<(Int) -> Int>>("glCheckFramebufferStatus")
    override fun checkFramebufferStatus(target: Int): Int = checkFramebufferStatusFn(target)
    private val blitFramebufferFn = resolve<CFunction<(Int, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit>>("glBlitFramebuffer")
    override fun blitFramebuffer(sx0: Int, sy0: Int, sx1: Int, sy1: Int, dx0: Int, dy0: Int, dx1: Int, dy1: Int, mask: Int, filter: Int) = blitFramebufferFn(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1, mask, filter)
    private val genTexturesFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glGenTextures")
    override fun genTextures(count: Int, names: IntArray) = names.usePinned { namesPin -> genTexturesFn(count, namesPin.addressOf(0)) }
    private val deleteTexturesFn = resolve<CFunction<(Int, CPointer<IntVar>?) -> Unit>>("glDeleteTextures")
    override fun deleteTextures(count: Int, names: IntArray) = names.usePinned { namesPin -> deleteTexturesFn(count, namesPin.addressOf(0)) }
    private val activeTextureFn = resolve<CFunction<(Int) -> Unit>>("glActiveTexture")
    override fun activeTexture(unit: Int) = activeTextureFn(unit)
    private val bindTextureFn = resolve<CFunction<(Int, Int) -> Unit>>("glBindTexture")
    override fun bindTexture(target: Int, name: Int) = bindTextureFn(target, name)
    private val texParameteriFn = resolve<CFunction<(Int, Int, Int) -> Unit>>("glTexParameteri")
    override fun texParameteri(target: Int, param: Int, value: Int) = texParameteriFn(target, param, value)
    private val texImage2DFn = resolve<CFunction<(Int, Int, Int, Int, Int, Int, Int, Int, CPointer<ByteVar>?) -> Unit>>("glTexImage2D")
    override fun texImage2D(target: Int, level: Int, format: Int, width: Int, height: Int, border: Int, pixelFormat: Int, type: Int, pixels: ByteArray) = pixels.usePinned { pixelsPin -> texImage2DFn(target, level, format, width, height, border, pixelFormat, type, pixelsPin.addressOf(0)) }
    override fun texImage2DEmpty(target: Int, level: Int, format: Int, width: Int, height: Int, border: Int, pixelFormat: Int, type: Int) =
        texImage2DFn(target, level, format, width, height, border, pixelFormat, type, null)
    private val viewportFn = resolve<CFunction<(Int, Int, Int, Int) -> Unit>>("glViewport")
    override fun viewport(x: Int, y: Int, width: Int, height: Int) = viewportFn(x, y, width, height)
    private val clearColorFn = resolve<CFunction<(Float, Float, Float, Float) -> Unit>>("glClearColor")
    override fun clearColor(r: Float, g: Float, b: Float, a: Float) = clearColorFn(r, g, b, a)
    private val clearFn = resolve<CFunction<(Int) -> Unit>>("glClear")
    override fun clear(mask: Int) = clearFn(mask)
    private val enableFn = resolve<CFunction<(Int) -> Unit>>("glEnable")
    override fun enable(cap: Int) = enableFn(cap)
    private val blendFuncSeparateFn = resolve<CFunction<(Int, Int, Int, Int) -> Unit>>("glBlendFuncSeparate")
    override fun blendFuncSeparate(src: Int, dst: Int, srcAlpha: Int, dstAlpha: Int) = blendFuncSeparateFn(src, dst, srcAlpha, dstAlpha)
    private val drawArraysInstancedFn = resolve<CFunction<(Int, Int, Int, Int) -> Unit>>("glDrawArraysInstanced")
    override fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int) = drawArraysInstancedFn(mode, first, count, instances)
    private val readPixelsFn = resolve<CFunction<(Int, Int, Int, Int, Int, Int, CPointer<ByteVar>?) -> Unit>>("glReadPixels")
    override fun readPixels(x: Int, y: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteArray) = pixels.usePinned { pixelsPin -> readPixelsFn(x, y, width, height, format, type, pixelsPin.addressOf(0)) }
    private val flushFn = resolve<CFunction<() -> Unit>>("glFlush")
    override fun flush() = flushFn()
    private val fenceSyncFn = resolve<CFunction<(Int, Int) -> COpaquePointer?>>("glFenceSync")
    override fun fenceSync(condition: Int, flags: Int): Long = fenceSyncFn(condition, flags)?.rawValue?.toLong() ?: 0L
    private val deleteSyncFn = resolve<CFunction<(COpaquePointer?) -> Unit>>("glDeleteSync")
    override fun deleteSync(sync: Long) {
        if (sync != 0L) deleteSyncFn(sync.toCPointer())
    }
    private val clientWaitSyncFn = resolve<CFunction<(COpaquePointer?, Int, Long) -> Int>>("glClientWaitSync")
    override fun clientWaitSync(sync: Long, flags: Int, timeout: Long): Int =
        clientWaitSyncFn(sync.toCPointer(), flags, timeout)
    private val waitSyncFn = runCatching {
        resolve<CFunction<(COpaquePointer?, Int, Long) -> Unit>>("glWaitSync")
    }.getOrNull()
    override fun waitSync(sync: Long, flags: Int, timeout: Long): Boolean {
        val function = waitSyncFn ?: return false
        function(sync.toCPointer(), flags, timeout)
        return true
    }
}
