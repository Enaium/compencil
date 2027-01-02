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

/** Direct JNI entry points for the host-only SDL and OpenGL calls. */
internal object SdlJni {
    init {
        SdlJniLoader.load()
    }

    @JvmStatic external fun glGetError(): Int
    @JvmStatic external fun gpuUploadFrameBegin(device: Long, slot: Int)
    @JvmStatic external fun gpuUploadBufferInCmd(
        device: Long,
        commandBuffer: Long,
        buffer: Long,
        data: ByteArray,
        offset: Int,
        slot: Int,
    ): Boolean
    @JvmStatic external fun gpuUploadTextureInCmd(
        device: Long,
        commandBuffer: Long,
        texture: Long,
        data: ByteArray,
        bytesPerRow: Int,
        pixelsPerRow: Int,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        slot: Int,
    ): Boolean
    @JvmStatic external fun gpuUploadReleaseDevice(device: Long)
    @JvmStatic external fun glGetString(parameter: Int): String?
    @JvmStatic external fun glCreateShader(type: Int): Int
    @JvmStatic external fun glShaderSource(shader: Int, source: String)
    @JvmStatic external fun glCompileShader(shader: Int)
    @JvmStatic external fun glGetShaderiv(shader: Int, parameter: Int, value: IntArray)
    @JvmStatic external fun glGetShaderInfoLog(shader: Int, size: Int, length: IntArray, log: ByteArray)
    @JvmStatic external fun glDeleteShader(shader: Int)
    @JvmStatic external fun glCreateProgram(): Int
    @JvmStatic external fun glAttachShader(program: Int, shader: Int)
    @JvmStatic external fun glLinkProgram(program: Int)
    @JvmStatic external fun glGetProgramiv(program: Int, parameter: Int, value: IntArray)
    @JvmStatic external fun glGetProgramInfoLog(program: Int, size: Int, length: IntArray, log: ByteArray)
    @JvmStatic external fun glDeleteProgram(program: Int)
    @JvmStatic external fun glUseProgram(program: Int)
    @JvmStatic external fun glGetUniformLocation(program: Int, name: String): Int
    @JvmStatic external fun glUniform1i(location: Int, value: Int)
    @JvmStatic external fun glUniform4fv(location: Int, count: Int, values: FloatArray)
    @JvmStatic external fun glGenVertexArrays(count: Int, names: IntArray)
    @JvmStatic external fun glDeleteVertexArrays(count: Int, names: IntArray)
    @JvmStatic external fun glBindVertexArray(name: Int)
    @JvmStatic external fun glGetIntegerv(parameter: Int, value: IntArray)
    @JvmStatic external fun glGenFramebuffers(count: Int, names: IntArray)
    @JvmStatic external fun glDeleteFramebuffers(count: Int, names: IntArray)
    @JvmStatic external fun glBindFramebuffer(target: Int, name: Int)
    @JvmStatic external fun glGenRenderbuffers(count: Int, names: IntArray)
    @JvmStatic external fun glDeleteRenderbuffers(count: Int, names: IntArray)
    @JvmStatic external fun glBindRenderbuffer(target: Int, name: Int)
    @JvmStatic external fun glRenderbufferStorage(target: Int, format: Int, width: Int, height: Int)
    @JvmStatic external fun glFramebufferRenderbuffer(
        target: Int,
        attachment: Int,
        renderbufferTarget: Int,
        name: Int,
    )
    @JvmStatic external fun glFramebufferTexture2D(
        target: Int,
        attachment: Int,
        textureTarget: Int,
        texture: Int,
        level: Int,
    )
    @JvmStatic external fun glCheckFramebufferStatus(target: Int): Int
    @JvmStatic external fun glBlitFramebuffer(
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
    )
    @JvmStatic external fun glGenTextures(count: Int, names: IntArray)
    @JvmStatic external fun glDeleteTextures(count: Int, names: IntArray)
    @JvmStatic external fun glActiveTexture(unit: Int)
    @JvmStatic external fun glBindTexture(target: Int, name: Int)
    @JvmStatic external fun glTexParameteri(target: Int, parameter: Int, value: Int)
    @JvmStatic external fun glTexImage2D(
        target: Int,
        level: Int,
        format: Int,
        width: Int,
        height: Int,
        border: Int,
        pixelFormat: Int,
        type: Int,
        pixels: ByteArray,
    )
    @JvmStatic external fun glTexImage2DEmpty(
        target: Int,
        level: Int,
        format: Int,
        width: Int,
        height: Int,
        border: Int,
        pixelFormat: Int,
        type: Int,
    )
    @JvmStatic external fun glViewport(x: Int, y: Int, width: Int, height: Int)
    @JvmStatic external fun glClearColor(r: Float, g: Float, b: Float, a: Float)
    @JvmStatic external fun glClear(mask: Int)
    @JvmStatic external fun glEnable(capability: Int)
    @JvmStatic external fun glBlendFuncSeparate(src: Int, dst: Int, srcAlpha: Int, dstAlpha: Int)
    @JvmStatic external fun glDrawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int)
    @JvmStatic external fun glReadPixels(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        format: Int,
        type: Int,
        pixels: ByteArray,
    )
    @JvmStatic external fun glFlush()
    @JvmStatic external fun glFenceSync(condition: Int, flags: Int): Long
    @JvmStatic external fun glDeleteSync(sync: Long)
    @JvmStatic external fun glClientWaitSync(sync: Long, flags: Int, timeout: Long): Int
    @JvmStatic external fun glWaitSync(sync: Long, flags: Int, timeout: Long): Boolean

    @JvmStatic external fun startTextInputWithProperties(window: Long, properties: Int): Boolean
    @JvmStatic external fun setTextInputArea(window: Long, area: IntArray?, cursor: Int): Boolean
    @JvmStatic external fun getTextInputArea(window: Long, area: IntArray, cursor: IntArray): Boolean
    @JvmStatic external fun delayPrecise(nanos: Long): Boolean
    @JvmStatic external fun hideMacApplication(): Boolean
    @JvmStatic external fun isMacApplicationHidden(): Boolean

    @JvmStatic external fun eventInt(event: Long, offset: Int): Int
    @JvmStatic external fun eventLong(event: Long, offset: Int): Long
    @JvmStatic external fun eventFloat(event: Long, offset: Int): Float
    @JvmStatic external fun eventByte(event: Long, offset: Int): Byte
    @JvmStatic external fun eventTextUtf8(event: Long): ByteArray?
    @JvmStatic external fun eventTextStart(event: Long): Int
    @JvmStatic external fun eventTextLength(event: Long): Int

    @JvmStatic external fun eventSetTextStart(event: Long, value: Int)
    @JvmStatic external fun eventSetTextLength(event: Long, value: Int)

    @JvmStatic external fun eventClear(event: Long, size: Int)
    @JvmStatic external fun eventSetInt(event: Long, offset: Int, value: Int)
    @JvmStatic external fun eventSetLong(event: Long, offset: Int, value: Long)
    @JvmStatic external fun eventSetFloat(event: Long, offset: Int, value: Float)
    @JvmStatic external fun eventSetByte(event: Long, offset: Int, value: Byte)
    @JvmStatic external fun eventSetTextUtf8(event: Long, text: ByteArray): Long
    @JvmStatic external fun freeNative(pointer: Long)
}
