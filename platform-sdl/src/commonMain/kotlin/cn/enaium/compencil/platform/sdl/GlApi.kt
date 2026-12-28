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

/** OpenGL entry points resolved from the SDL context on its owning thread. */
internal interface GlApi {
    fun getError(): Int
    fun getString(parameter: Int): String?
    fun createShader(type: Int): Int
    fun shaderSource(shader: Int, text: String)
    fun compileShader(shader: Int)
    fun getShaderiv(shader: Int, param: Int, value: IntArray)
    fun getShaderInfoLog(shader: Int, size: Int, length: IntArray, log: ByteArray)
    fun deleteShader(shader: Int)
    fun createProgram(): Int
    fun attachShader(program: Int, shader: Int)
    fun linkProgram(program: Int)
    fun getProgramiv(program: Int, param: Int, value: IntArray)
    fun getProgramInfoLog(program: Int, size: Int, length: IntArray, log: ByteArray)
    fun deleteProgram(program: Int)
    fun useProgram(program: Int)
    fun getUniformLocation(program: Int, name: String): Int
    fun uniform1i(location: Int, value: Int)
    fun uniform4fv(location: Int, count: Int, values: FloatArray)
    fun genVertexArrays(count: Int, names: IntArray)
    fun deleteVertexArrays(count: Int, names: IntArray)
    fun bindVertexArray(name: Int)
    fun getIntegerv(param: Int, value: IntArray)
    fun genFramebuffers(count: Int, names: IntArray)
    fun deleteFramebuffers(count: Int, names: IntArray)
    fun bindFramebuffer(target: Int, name: Int)
    fun genRenderbuffers(count: Int, names: IntArray)
    fun deleteRenderbuffers(count: Int, names: IntArray)
    fun bindRenderbuffer(target: Int, name: Int)
    fun renderbufferStorage(target: Int, format: Int, width: Int, height: Int)
    fun framebufferRenderbuffer(target: Int, attachment: Int, renderbufferTarget: Int, name: Int)
    fun framebufferTexture2D(target: Int, attachment: Int, textureTarget: Int, texture: Int, level: Int)
    fun checkFramebufferStatus(target: Int): Int
    fun blitFramebuffer(sx0: Int, sy0: Int, sx1: Int, sy1: Int, dx0: Int, dy0: Int, dx1: Int, dy1: Int, mask: Int, filter: Int)
    fun genTextures(count: Int, names: IntArray)
    fun deleteTextures(count: Int, names: IntArray)
    fun activeTexture(unit: Int)
    fun bindTexture(target: Int, name: Int)
    fun texParameteri(target: Int, param: Int, value: Int)
    fun texImage2D(target: Int, level: Int, format: Int, width: Int, height: Int, border: Int, pixelFormat: Int, type: Int, pixels: ByteArray)
    fun texImage2DEmpty(target: Int, level: Int, format: Int, width: Int, height: Int, border: Int, pixelFormat: Int, type: Int)
    fun viewport(x: Int, y: Int, width: Int, height: Int)
    fun clearColor(r: Float, g: Float, b: Float, a: Float)
    fun clear(mask: Int)
    fun enable(cap: Int)
    fun blendFuncSeparate(src: Int, dst: Int, srcAlpha: Int, dstAlpha: Int)
    fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int)
    fun readPixels(x: Int, y: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteArray)
    fun flush()
    fun fenceSync(condition: Int, flags: Int): Long
    fun deleteSync(sync: Long)
    fun clientWaitSync(sync: Long, flags: Int, timeout: Long): Int
    fun waitSync(sync: Long, flags: Int, timeout: Long): Boolean
}

internal expect fun loadGl(): GlApi
