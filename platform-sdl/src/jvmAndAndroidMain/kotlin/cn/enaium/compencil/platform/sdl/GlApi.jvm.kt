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

internal actual fun loadGl(): GlApi = JniGl()

private class JniGl : GlApi {
    override fun getError(): Int = SdlJni.glGetError()
    override fun getString(parameter: Int): String? = SdlJni.glGetString(parameter)
    override fun createShader(type: Int): Int = SdlJni.glCreateShader(type)
    override fun shaderSource(shader: Int, text: String) = SdlJni.glShaderSource(shader, text)
    override fun compileShader(shader: Int) = SdlJni.glCompileShader(shader)
    override fun getShaderiv(shader: Int, param: Int, value: IntArray) =
        SdlJni.glGetShaderiv(shader, param, value)
    override fun getShaderInfoLog(shader: Int, size: Int, length: IntArray, log: ByteArray) =
        SdlJni.glGetShaderInfoLog(shader, size, length, log)
    override fun deleteShader(shader: Int) = SdlJni.glDeleteShader(shader)
    override fun createProgram(): Int = SdlJni.glCreateProgram()
    override fun attachShader(program: Int, shader: Int) = SdlJni.glAttachShader(program, shader)
    override fun linkProgram(program: Int) = SdlJni.glLinkProgram(program)
    override fun getProgramiv(program: Int, param: Int, value: IntArray) =
        SdlJni.glGetProgramiv(program, param, value)
    override fun getProgramInfoLog(program: Int, size: Int, length: IntArray, log: ByteArray) =
        SdlJni.glGetProgramInfoLog(program, size, length, log)
    override fun deleteProgram(program: Int) = SdlJni.glDeleteProgram(program)
    override fun useProgram(program: Int) = SdlJni.glUseProgram(program)
    override fun getUniformLocation(program: Int, name: String): Int =
        SdlJni.glGetUniformLocation(program, name)
    override fun uniform1i(location: Int, value: Int) = SdlJni.glUniform1i(location, value)
    override fun uniform4fv(location: Int, count: Int, values: FloatArray) =
        SdlJni.glUniform4fv(location, count, values)
    override fun genVertexArrays(count: Int, names: IntArray) = SdlJni.glGenVertexArrays(count, names)
    override fun deleteVertexArrays(count: Int, names: IntArray) = SdlJni.glDeleteVertexArrays(count, names)
    override fun bindVertexArray(name: Int) = SdlJni.glBindVertexArray(name)
    override fun getIntegerv(param: Int, value: IntArray) = SdlJni.glGetIntegerv(param, value)
    override fun genFramebuffers(count: Int, names: IntArray) = SdlJni.glGenFramebuffers(count, names)
    override fun deleteFramebuffers(count: Int, names: IntArray) = SdlJni.glDeleteFramebuffers(count, names)
    override fun bindFramebuffer(target: Int, name: Int) = SdlJni.glBindFramebuffer(target, name)
    override fun genRenderbuffers(count: Int, names: IntArray) = SdlJni.glGenRenderbuffers(count, names)
    override fun deleteRenderbuffers(count: Int, names: IntArray) = SdlJni.glDeleteRenderbuffers(count, names)
    override fun bindRenderbuffer(target: Int, name: Int) = SdlJni.glBindRenderbuffer(target, name)
    override fun renderbufferStorage(target: Int, format: Int, width: Int, height: Int) =
        SdlJni.glRenderbufferStorage(target, format, width, height)
    override fun framebufferRenderbuffer(target: Int, attachment: Int, renderbufferTarget: Int, name: Int) =
        SdlJni.glFramebufferRenderbuffer(target, attachment, renderbufferTarget, name)
    override fun framebufferTexture2D(target: Int, attachment: Int, textureTarget: Int, texture: Int, level: Int) =
        SdlJni.glFramebufferTexture2D(target, attachment, textureTarget, texture, level)
    override fun checkFramebufferStatus(target: Int): Int = SdlJni.glCheckFramebufferStatus(target)
    override fun blitFramebuffer(
        sx0: Int,
        sy0: Int,
        sx1: Int,
        sy1: Int,
        dx0: Int,
        dy0: Int,
        dx1: Int,
        dy1: Int,
        mask: Int,
        filter: Int,
    ) = SdlJni.glBlitFramebuffer(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1, mask, filter)
    override fun genTextures(count: Int, names: IntArray) = SdlJni.glGenTextures(count, names)
    override fun deleteTextures(count: Int, names: IntArray) = SdlJni.glDeleteTextures(count, names)
    override fun activeTexture(unit: Int) = SdlJni.glActiveTexture(unit)
    override fun bindTexture(target: Int, name: Int) = SdlJni.glBindTexture(target, name)
    override fun texParameteri(target: Int, param: Int, value: Int) = SdlJni.glTexParameteri(target, param, value)
    override fun texImage2D(
        target: Int,
        level: Int,
        format: Int,
        width: Int,
        height: Int,
        border: Int,
        pixelFormat: Int,
        type: Int,
        pixels: ByteArray,
    ) = SdlJni.glTexImage2D(target, level, format, width, height, border, pixelFormat, type, pixels)
    override fun texImage2DEmpty(
        target: Int,
        level: Int,
        format: Int,
        width: Int,
        height: Int,
        border: Int,
        pixelFormat: Int,
        type: Int,
    ) = SdlJni.glTexImage2DEmpty(target, level, format, width, height, border, pixelFormat, type)
    override fun viewport(x: Int, y: Int, width: Int, height: Int) = SdlJni.glViewport(x, y, width, height)
    override fun clearColor(r: Float, g: Float, b: Float, a: Float) = SdlJni.glClearColor(r, g, b, a)
    override fun clear(mask: Int) = SdlJni.glClear(mask)
    override fun enable(cap: Int) = SdlJni.glEnable(cap)
    override fun blendFuncSeparate(src: Int, dst: Int, srcAlpha: Int, dstAlpha: Int) =
        SdlJni.glBlendFuncSeparate(src, dst, srcAlpha, dstAlpha)
    override fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int) =
        SdlJni.glDrawArraysInstanced(mode, first, count, instances)
    override fun readPixels(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        format: Int,
        type: Int,
        pixels: ByteArray,
    ) = SdlJni.glReadPixels(x, y, width, height, format, type, pixels)
    override fun flush() = SdlJni.glFlush()
    override fun fenceSync(condition: Int, flags: Int): Long = SdlJni.glFenceSync(condition, flags)
    override fun deleteSync(sync: Long) = SdlJni.glDeleteSync(sync)
    override fun clientWaitSync(sync: Long, flags: Int, timeout: Long): Int =
        SdlJni.glClientWaitSync(sync, flags, timeout)
    override fun waitSync(sync: Long, flags: Int, timeout: Long): Boolean =
        SdlJni.glWaitSync(sync, flags, timeout)
}
