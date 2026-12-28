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
import cn.enaium.compencil.graphics.ExternalFrameLease
import cn.enaium.compencil.graphics.ExternalFrameListenerHandle
import cn.enaium.compencil.graphics.ExternalFrameSource
import cn.enaium.compencil.graphics.ExternalImageHandle
import cn.enaium.compencil.graphics.ExternalTextureSync
import cn.enaium.compencil.graphics.FramePoolConfig
import cn.enaium.compencil.graphics.OffscreenColorInfo
import cn.enaium.compencil.graphics.OffscreenFrameInfo
import cn.enaium.compencil.graphics.OffscreenFramePool
import cn.enaium.compencil.graphics.OffscreenFrameSize
import cn.enaium.compencil.graphics.OffscreenFrameWriter
import cn.enaium.compencil.graphics.OffscreenPixelFormat
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

/**
 * An OpenGL texture + framebuffer pool for external renderers such as libmpv.
 *
 * All resources are created on the caller's current OpenGL context. The
 * producer renders into the framebuffer id exposed by `openGlTarget` on the
 * acquired [OffscreenFrameWriter] and publishes the frame. Compencil's OpenGL
 * renderer then samples the published texture directly, without a CPU copy.
 *
 * The pool must be created, acquired, cleared, and closed while its OpenGL
 * context (or a context in the same share group for consumer-side fences) is
 * current. Publishing records a producer fence; sampling the frame waits on
 * that fence, and the producer waits on consumer fences before reusing a slot.
 * Pools tied to an OpenGL context are closed when the renderer context is
 * recovered or destroyed.
 */
class OpenGlOffscreenFramePool(
    val size: OffscreenFrameSize,
    val format: OffscreenPixelFormat = OffscreenPixelFormat.RGBA8,
    val config: FramePoolConfig = FramePoolConfig(),
    val colorInfo: OffscreenColorInfo = OffscreenColorInfo(),
    val flipY: Boolean = true,
) : ExternalFrameSource, AutoCloseable {

    private val gl = loadGl()
    private val contextId = OpenGlContextTracker.currentContext()
    private val pool: OffscreenFramePool

    init {
        require(format == OffscreenPixelFormat.RGBA8) {
            "OpenGL offscreen pool currently supports RGBA8 storage only: $format"
        }
        pool = OffscreenFramePool(
            size = size,
            format = format,
            config = config,
            colorInfo = colorInfo,
            createHandle = ::createSlot,
            releaseHandle = ::releaseSlot,
            beforeWrite = { handle ->
                (handle as? ExternalImageHandle.OpenGl)?.sync?.awaitProducerAvailable()
            },
            beforePublish = { handle ->
                (handle as? ExternalImageHandle.OpenGl)?.sync?.markProducerSubmitted()
            },
        )
        OpenGlContextTracker.register(this, contextId)
    }

    private fun createSlot(
        slotIndex: Int,
        frameSize: OffscreenFrameSize,
        @Suppress("UNUSED_PARAMETER") frameFormat: OffscreenPixelFormat,
    ): ExternalImageHandle {
        val previous = IntArray(1)
        gl.getIntegerv(GL_FRAMEBUFFER_BINDING, previous)
        val textures = IntArray(1)
        val framebuffers = IntArray(1)
        try {
            gl.genTextures(1, textures)
            val texture = textures[0]
            check(texture != 0) { "OpenGL offscreen texture allocation failed" }
            gl.bindTexture(GL_TEXTURE_2D, texture)
            gl.texParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
            gl.texParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            gl.texParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
            gl.texParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
            gl.texImage2DEmpty(
                GL_TEXTURE_2D,
                0,
                GL_RGBA8,
                frameSize.width,
                frameSize.height,
                0,
                GL_RGBA,
                GL_UNSIGNED_BYTE,
            )
            gl.genFramebuffers(1, framebuffers)
            val framebuffer = framebuffers[0]
            check(framebuffer != 0) { "OpenGL offscreen framebuffer allocation failed" }
            gl.bindFramebuffer(GL_FRAMEBUFFER, framebuffer)
            gl.framebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0)
            check(gl.checkFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) {
                "Incomplete OpenGL offscreen framebuffer for slot $slotIndex (${frameSize.width}x${frameSize.height})"
            }
            gl.bindFramebuffer(GL_FRAMEBUFFER, previous[0])
            return ExternalImageHandle.OpenGl(
                textureId = texture,
                target = ExternalImageHandle.OpenGl.GlTexture2D,
                framebufferId = framebuffer,
                flipY = flipY,
                sync = GlSlotSync(gl),
                contextId = contextId,
            )
        } catch (error: Throwable) {
            gl.bindFramebuffer(GL_FRAMEBUFFER, previous[0])
            if (framebuffers[0] != 0) gl.deleteFramebuffers(1, framebuffers)
            if (textures[0] != 0) gl.deleteTextures(1, textures)
            throw error
        }
    }

    private fun releaseSlot(handle: ExternalImageHandle) {
        if (handle !is ExternalImageHandle.OpenGl) return
        handle.sync?.close()
        if (handle.framebufferId != 0) gl.deleteFramebuffers(1, intArrayOf(handle.framebufferId))
        gl.deleteTextures(1, intArrayOf(handle.textureId))
    }

    /** Acquires a writable pool slot. Its handle contains the OpenGL texture and framebuffer ids. */
    fun acquireWriteFrame(): OffscreenFrameWriter? = pool.acquireWriteFrame()

    /**
     * Clears [writer]'s framebuffer. Convenient for tests and simple producers;
     * real producers render their own content after binding the framebuffer id.
     */
    fun clearTarget(writer: OffscreenFrameWriter, color: Color = Color.Black) {
        val handle = writer.handle as? ExternalImageHandle.OpenGl
            ?: error("Writer does not belong to an OpenGL offscreen pool")
        val framebuffer = handle.framebufferId
        check(framebuffer != 0) { "OpenGL writer has no framebuffer" }
        val previous = IntArray(1)
        gl.getIntegerv(GL_FRAMEBUFFER_BINDING, previous)
        try {
            gl.bindFramebuffer(GL_FRAMEBUFFER, framebuffer)
            gl.viewport(0, 0, size.width, size.height)
            gl.clearColor(color.redFloat, color.greenFloat, color.blueFloat, color.alphaFloat)
            gl.clear(GL_COLOR_BUFFER_BIT)
        } finally {
            gl.bindFramebuffer(GL_FRAMEBUFFER, previous[0])
        }
    }

    override val latestFrameInfo: OffscreenFrameInfo? get() = pool.latestFrameInfo
    override val frameSequence: Long get() = pool.frameSequence

    override fun acquireLatestFrame(): ExternalFrameLease? = pool.acquireLatestFrame()

    override fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle =
        pool.addFrameAvailableListener(listener)

    override fun close() {
        pool.close()
        OpenGlContextTracker.unregister(this)
    }

    private companion object {
        const val GL_TEXTURE_2D = 0x0DE1
        const val GL_TEXTURE_MIN_FILTER = 0x2801
        const val GL_TEXTURE_MAG_FILTER = 0x2800
        const val GL_TEXTURE_WRAP_S = 0x2802
        const val GL_TEXTURE_WRAP_T = 0x2803
        const val GL_LINEAR = 0x2601
        const val GL_CLAMP_TO_EDGE = 0x812F
        const val GL_RGBA = 0x1908
        const val GL_RGBA8 = 0x8058
        const val GL_UNSIGNED_BYTE = 0x1401
        const val GL_FRAMEBUFFER = 0x8D40
        const val GL_FRAMEBUFFER_BINDING = 0x8CA6
        const val GL_COLOR_ATTACHMENT0 = 0x8CE0
        const val GL_FRAMEBUFFER_COMPLETE = 0x8CD5
        const val GL_COLOR_BUFFER_BIT = 0x4000
        const val GL_SYNC_GPU_COMMANDS_COMPLETE = 0x9117
        const val GL_SYNC_FLUSH_COMMANDS_BIT = 0x00000001
        const val GL_ALREADY_SIGNALED = 0x911A
        const val GL_TIMEOUT_EXPIRED = 0x9112
        const val GL_CONDITION_SATISFIED = 0x911C
    }
}

/**
 * Per-slot GPU fence trail. Consumers record a fence on their context after
 * sampling the texture; producers wait for all recorded fences before reusing
 * the slot. Fence objects are shareable within an OpenGL share group.
 */
private class GlSlotSync(private val gl: GlApi) : ExternalTextureSync {
    private val lock = reentrantLock()
    private val fences = ArrayList<Long>(2)
    private val producerFences = ArrayList<Long>(1)

    override fun markConsumerSubmitted() {
        val fence = gl.fenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0)
        if (fence == 0L) return
        val stale = lock.withLock {
            val completed = ArrayList<Long>(0)
            pruneLocked(fences, completed)
            fences.add(fence)
            completed
        }
        for (existing in stale) gl.deleteSync(existing)
    }

    override fun markProducerSubmitted() {
        val fence = gl.fenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0)
        // Fence completion is observed by a consumer context in the same
        // share group; flush so the producer's commands are actually queued.
        gl.flush()
        if (fence == 0L) return
        val stale = lock.withLock {
            val completed = ArrayList<Long>(0)
            pruneLocked(producerFences, completed)
            producerFences.add(fence)
            completed
        }
        for (existing in stale) gl.deleteSync(existing)
    }

    override fun awaitProducerReady() {
        val pending = lock.withLock {
            if (producerFences.isEmpty()) return
            val copy = producerFences.toLongArray()
            producerFences.clear()
            copy
        }
        waitFor(pending)
    }

    override fun awaitProducerAvailable() {
        val pending = lock.withLock {
            if (fences.isEmpty() && producerFences.isEmpty()) return
            val copy = LongArray(fences.size + producerFences.size)
            var index = 0
            for (fence in fences) copy[index++] = fence
            for (fence in producerFences) copy[index++] = fence
            fences.clear()
            producerFences.clear()
            copy
        }
        waitFor(pending)
    }

    private fun pruneLocked(list: ArrayList<Long>, completed: ArrayList<Long>) {
        val iterator = list.iterator()
        while (iterator.hasNext()) {
            val existing = iterator.next()
            val status = gl.clientWaitSync(existing, 0, 0L)
            if (status == GL_ALREADY_SIGNALED || status == GL_CONDITION_SATISFIED ||
                status == GL_WAIT_FAILED
            ) {
                iterator.remove()
                completed.add(existing)
            }
        }
    }

    private fun waitFor(pending: LongArray) {
        var failure: Throwable? = null
        for (fence in pending) {
            try {
                // Prefer a GPU-side wait so the host thread does not stall on
                // producer/consumer completion; fall back to client waiting on
                // drivers without glWaitSync.
                if (!gl.waitSync(fence, 0, GL_TIMEOUT_IGNORED)) {
                    while (true) {
                        when (gl.clientWaitSync(fence, GL_SYNC_FLUSH_COMMANDS_BIT, 10_000_000L)) {
                            GL_ALREADY_SIGNALED, GL_CONDITION_SATISFIED -> break
                            GL_TIMEOUT_EXPIRED -> continue
                            else -> error("OpenGL fence wait failed")
                        }
                    }
                }
            } catch (error: Throwable) {
                if (failure == null) failure = error
            } finally {
                runCatching { gl.deleteSync(fence) }
            }
        }
        failure?.let { throw it }
    }

    override fun close() {
        val pending = lock.withLock {
            if (fences.isEmpty() && producerFences.isEmpty()) return
            val copy = LongArray(fences.size + producerFences.size)
            var index = 0
            for (fence in fences) copy[index++] = fence
            for (fence in producerFences) copy[index++] = fence
            fences.clear()
            producerFences.clear()
            copy
        }
        for (fence in pending) runCatching { gl.deleteSync(fence) }
    }

    private companion object {
        const val GL_SYNC_GPU_COMMANDS_COMPLETE = 0x9117
        const val GL_SYNC_FLUSH_COMMANDS_BIT = 0x00000001
        const val GL_ALREADY_SIGNALED = 0x911A
        const val GL_TIMEOUT_EXPIRED = 0x9112
        const val GL_CONDITION_SATISFIED = 0x911C
        const val GL_WAIT_FAILED = 0x911B
        const val GL_TIMEOUT_IGNORED = -1L
    }
}

/** Returns the OpenGL framebuffer id of an offscreen writer. */
val OffscreenFrameWriter.openGlTarget: ExternalImageHandle.OpenGl
    get() = handle as? ExternalImageHandle.OpenGl
        ?: error("Writer is not backed by an OpenGL offscreen target")
