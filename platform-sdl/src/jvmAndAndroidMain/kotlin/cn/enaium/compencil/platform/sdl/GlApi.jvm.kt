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
import com.sun.jna.Function
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer

internal actual fun loadGl(): GlApi = JnaGl()

private class JnaGl : GlApi {
    private fun resolve(name: String): Function {
        val address = SDL.glGetProcAddress(name)
        check(address != 0uL) { "OpenGL entry point $name is unavailable" }
        val convention = if (Platform.isWindows() && Native.POINTER_SIZE == 4) Function.ALT_CONVENTION else Function.C_CONVENTION
        return Function.getFunction(Pointer(address.toLong()), convention)
    }
    private val getErrorFn = resolve("glGetError")
    override fun getError(): Int = getErrorFn.invokeInt(emptyArray())
    private val getStringFn = resolve("glGetString")
    override fun getString(parameter: Int): String? = getStringFn.invokePointer(arrayOf(parameter))?.getString(0)
    private val createShaderFn = resolve("glCreateShader")
    override fun createShader(type: Int): Int = createShaderFn.invokeInt(arrayOf(type))
    private val shaderSourceFn = resolve("glShaderSource")
    override fun shaderSource(shader: Int, text: String) {
        val bytes = text.encodeToByteArray()
        Memory(bytes.size + 1L).use { string ->
            string.write(0,bytes,0,bytes.size)
            string.setByte(bytes.size.toLong(),0)
            Memory(Native.POINTER_SIZE.toLong()).use { pointer ->
                pointer.setPointer(0,string)
                shaderSourceFn.invokeVoid(arrayOf(shader,1,pointer,null))
            }
        }
    }
    private val compileShaderFn = resolve("glCompileShader")
    override fun compileShader(shader: Int) = compileShaderFn.invokeVoid(arrayOf(shader))
    private val getShaderivFn = resolve("glGetShaderiv")
    override fun getShaderiv(shader: Int, param: Int, value: IntArray) = getShaderivFn.invokeVoid(arrayOf(shader,param,value))
    private val getShaderInfoLogFn = resolve("glGetShaderInfoLog")
    override fun getShaderInfoLog(shader: Int, size: Int, length: IntArray, log: ByteArray) = getShaderInfoLogFn.invokeVoid(arrayOf(shader,size,length,log))
    private val deleteShaderFn = resolve("glDeleteShader")
    override fun deleteShader(shader: Int) = deleteShaderFn.invokeVoid(arrayOf(shader))
    private val createProgramFn = resolve("glCreateProgram")
    override fun createProgram(): Int = createProgramFn.invokeInt(emptyArray())
    private val attachShaderFn = resolve("glAttachShader")
    override fun attachShader(program: Int, shader: Int) = attachShaderFn.invokeVoid(arrayOf(program,shader))
    private val linkProgramFn = resolve("glLinkProgram")
    override fun linkProgram(program: Int) = linkProgramFn.invokeVoid(arrayOf(program))
    private val getProgramivFn = resolve("glGetProgramiv")
    override fun getProgramiv(program: Int, param: Int, value: IntArray) = getProgramivFn.invokeVoid(arrayOf(program,param,value))
    private val getProgramInfoLogFn = resolve("glGetProgramInfoLog")
    override fun getProgramInfoLog(program: Int, size: Int, length: IntArray, log: ByteArray) = getProgramInfoLogFn.invokeVoid(arrayOf(program,size,length,log))
    private val deleteProgramFn = resolve("glDeleteProgram")
    override fun deleteProgram(program: Int) = deleteProgramFn.invokeVoid(arrayOf(program))
    private val useProgramFn = resolve("glUseProgram")
    override fun useProgram(program: Int) = useProgramFn.invokeVoid(arrayOf(program))
    private val getUniformLocationFn = resolve("glGetUniformLocation")
    override fun getUniformLocation(program: Int, name: String): Int = getUniformLocationFn.invokeInt(arrayOf<Any>(program,name))
    private val uniform1iFn = resolve("glUniform1i")
    override fun uniform1i(location: Int, value: Int) = uniform1iFn.invokeVoid(arrayOf(location,value))
    private val uniform4fvFn = resolve("glUniform4fv")
    override fun uniform4fv(location: Int, count: Int, values: FloatArray) = uniform4fvFn.invokeVoid(arrayOf(location, count, values))
    private val genVertexArraysFn = resolve("glGenVertexArrays")
    override fun genVertexArrays(count: Int, names: IntArray) = genVertexArraysFn.invokeVoid(arrayOf(count,names))
    private val deleteVertexArraysFn = resolve("glDeleteVertexArrays")
    override fun deleteVertexArrays(count: Int, names: IntArray) = deleteVertexArraysFn.invokeVoid(arrayOf(count,names))
    private val bindVertexArrayFn = resolve("glBindVertexArray")
    override fun bindVertexArray(name: Int) = bindVertexArrayFn.invokeVoid(arrayOf(name))
    private val getIntegervFn = resolve("glGetIntegerv")
    override fun getIntegerv(param: Int, value: IntArray) = getIntegervFn.invokeVoid(arrayOf(param, value))
    private val genFramebuffersFn = resolve("glGenFramebuffers")
    override fun genFramebuffers(count: Int, names: IntArray) = genFramebuffersFn.invokeVoid(arrayOf(count, names))
    private val deleteFramebuffersFn = resolve("glDeleteFramebuffers")
    override fun deleteFramebuffers(count: Int, names: IntArray) = deleteFramebuffersFn.invokeVoid(arrayOf(count, names))
    private val bindFramebufferFn = resolve("glBindFramebuffer")
    override fun bindFramebuffer(target: Int, name: Int) = bindFramebufferFn.invokeVoid(arrayOf(target, name))
    private val genRenderbuffersFn = resolve("glGenRenderbuffers")
    override fun genRenderbuffers(count: Int, names: IntArray) = genRenderbuffersFn.invokeVoid(arrayOf(count, names))
    private val deleteRenderbuffersFn = resolve("glDeleteRenderbuffers")
    override fun deleteRenderbuffers(count: Int, names: IntArray) = deleteRenderbuffersFn.invokeVoid(arrayOf(count, names))
    private val bindRenderbufferFn = resolve("glBindRenderbuffer")
    override fun bindRenderbuffer(target: Int, name: Int) = bindRenderbufferFn.invokeVoid(arrayOf(target, name))
    private val renderbufferStorageFn = resolve("glRenderbufferStorage")
    override fun renderbufferStorage(target: Int, format: Int, width: Int, height: Int) = renderbufferStorageFn.invokeVoid(arrayOf(target, format, width, height))
    private val framebufferRenderbufferFn = resolve("glFramebufferRenderbuffer")
    override fun framebufferRenderbuffer(target: Int, attachment: Int, renderbufferTarget: Int, name: Int) = framebufferRenderbufferFn.invokeVoid(arrayOf(target, attachment, renderbufferTarget, name))
    private val checkFramebufferStatusFn = resolve("glCheckFramebufferStatus")
    override fun checkFramebufferStatus(target: Int): Int = checkFramebufferStatusFn.invokeInt(arrayOf(target))
    private val blitFramebufferFn = resolve("glBlitFramebuffer")
    override fun blitFramebuffer(sx0: Int, sy0: Int, sx1: Int, sy1: Int, dx0: Int, dy0: Int, dx1: Int, dy1: Int, mask: Int, filter: Int) = blitFramebufferFn.invokeVoid(arrayOf(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1, mask, filter))
    private val genTexturesFn = resolve("glGenTextures")
    override fun genTextures(count: Int, names: IntArray) = genTexturesFn.invokeVoid(arrayOf(count,names))
    private val deleteTexturesFn = resolve("glDeleteTextures")
    override fun deleteTextures(count: Int, names: IntArray) = deleteTexturesFn.invokeVoid(arrayOf(count,names))
    private val activeTextureFn = resolve("glActiveTexture")
    override fun activeTexture(unit: Int) = activeTextureFn.invokeVoid(arrayOf(unit))
    private val bindTextureFn = resolve("glBindTexture")
    override fun bindTexture(target: Int, name: Int) = bindTextureFn.invokeVoid(arrayOf(target,name))
    private val texParameteriFn = resolve("glTexParameteri")
    override fun texParameteri(target: Int, param: Int, value: Int) = texParameteriFn.invokeVoid(arrayOf(target,param,value))
    private val texImage2DFn = resolve("glTexImage2D")
    override fun texImage2D(target: Int, level: Int, format: Int, width: Int, height: Int, border: Int, pixelFormat: Int, type: Int, pixels: ByteArray) = texImage2DFn.invokeVoid(arrayOf(target,level,format,width,height,border,pixelFormat,type,pixels))
    private val viewportFn = resolve("glViewport")
    override fun viewport(x: Int, y: Int, width: Int, height: Int) = viewportFn.invokeVoid(arrayOf(x,y,width,height))
    private val clearColorFn = resolve("glClearColor")
    override fun clearColor(r: Float, g: Float, b: Float, a: Float) = clearColorFn.invokeVoid(arrayOf(r,g,b,a))
    private val clearFn = resolve("glClear")
    override fun clear(mask: Int) = clearFn.invokeVoid(arrayOf(mask))
    private val enableFn = resolve("glEnable")
    override fun enable(cap: Int) = enableFn.invokeVoid(arrayOf(cap))
    private val blendFuncSeparateFn = resolve("glBlendFuncSeparate")
    override fun blendFuncSeparate(src: Int, dst: Int, srcAlpha: Int, dstAlpha: Int) = blendFuncSeparateFn.invokeVoid(arrayOf(src,dst,srcAlpha,dstAlpha))
    private val drawArraysInstancedFn = resolve("glDrawArraysInstanced")
    override fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int) = drawArraysInstancedFn.invokeVoid(arrayOf(mode, first, count, instances))
    private val readPixelsFn = resolve("glReadPixels")
    override fun readPixels(x: Int, y: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteArray) = readPixelsFn.invokeVoid(arrayOf(x,y,width,height,format,type,pixels))
}
