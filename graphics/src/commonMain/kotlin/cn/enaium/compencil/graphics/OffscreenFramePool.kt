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

package cn.enaium.compencil.graphics

import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

/** Configuration for [OffscreenFramePool]. */
data class FramePoolConfig(
    val initialBufferCount: Int = 3,
    val maxBufferCount: Int = 5,
    /** Drop superseded ready frames eagerly; when false they are reclaimed only when slots are needed. */
    val dropOldFrames: Boolean = true,
) {
    init {
        require(initialBufferCount >= 1) { "initialBufferCount must be >= 1: $initialBufferCount" }
        require(maxBufferCount >= initialBufferCount) {
            "maxBufferCount must be >= initialBufferCount: $maxBufferCount < $initialBufferCount"
        }
    }
}

/** Runtime counters for an [OffscreenFramePool]. */
data class OffscreenFramePoolStats(
    val bufferCount: Int,
    val leasedSlots: Int,
    val readySlots: Int,
    val publishedFrames: Long,
    val droppedFrames: Long,
)

/**
 * A reusable frame slot writable by an external renderer.
 *
 * Call [publish] once rendering into [handle] has completed, or [cancel] to
 * return the slot to the pool without publishing a frame.
 */
class OffscreenFrameWriter internal constructor(
    val slotIndex: Int,
    val handle: ExternalImageHandle,
    val defaultInfo: OffscreenFrameInfo,
    private val publishAction: (OffscreenFrameWriter, OffscreenFrameInfo) -> Unit,
    private val cancelAction: (OffscreenFrameWriter) -> Unit,
) : AutoCloseable {

    private var active = true

    val isActive: Boolean get() = active

    /**
     * Publishes the rendered contents of [handle] as the latest frame.
     * The frame size and format are normalized to the pool configuration.
     */
    fun publish(info: OffscreenFrameInfo = defaultInfo) {
        if (!active) return
        active = false
        val normalized = if (info.size == defaultInfo.size && info.format == defaultInfo.format) {
            info
        } else {
            info.copy(size = defaultInfo.size, format = defaultInfo.format)
        }
        publishAction(this, normalized)
    }

    /** Returns the slot to the pool without making it visible. */
    fun cancel() {
        if (!active) return
        active = false
        cancelAction(this)
    }

    override fun close() = cancel()
}

/**
 * A bounded latest-frame-wins ring of external frames.
 *
 * The default configuration keeps three slots so a producer can render the
 * next frame while the previous one is being consumed. Slots are allocated by
 * [createHandle]; the pool never copies pixels or converts the backing handle.
 *
 * The pool is thread-safe. Listeners are invoked outside the pool lock and
 * must only schedule UI work; they must not call back into the pool.
 */
class OffscreenFramePool(
    val size: OffscreenFrameSize,
    val format: OffscreenPixelFormat = OffscreenPixelFormat.RGBA8,
    val config: FramePoolConfig = FramePoolConfig(),
    private val colorInfo: OffscreenColorInfo = OffscreenColorInfo(),
    private val createHandle: (slotIndex: Int, size: OffscreenFrameSize, format: OffscreenPixelFormat) -> ExternalImageHandle =
        { _, frameSize, _ -> ExternalImageHandle.Cpu(ImageBitmap(frameSize.width, frameSize.height)) },
    private val releaseHandle: (ExternalImageHandle) -> Unit = {},
    private val beforeWrite: (ExternalImageHandle) -> Unit = {},
    private val beforePublish: (ExternalImageHandle) -> Unit = {},
) : ExternalFrameSource, AutoCloseable {

    private class Slot(
        val index: Int,
        val handle: ExternalImageHandle,
    ) {
        var writing = false
        var ready = false
        var leaseCount = 0
        var frame: ExternalFrame? = null
    }

    private class ListenerEntry(val callback: () -> Unit)

    private val defaultFrameInfo = OffscreenFrameInfo(
        size = size,
        format = format,
        colorInfo = colorInfo,
    )
    private val lock = reentrantLock()
    private val slots = ArrayList<Slot>(config.initialBufferCount)
    private val listeners = ArrayList<ListenerEntry>()
    private var latestSlot: Slot? = null
    private var sequence = 0L
    private var published = 0L
    private var dropped = 0L
    private var closed = false

    init {
        try {
            repeat(config.initialBufferCount) { index ->
                slots.add(Slot(index, createHandle(index, size, format)))
            }
        } catch (error: Throwable) {
            for (slot in slots) releaseHandle(slot.handle)
            slots.clear()
            throw error
        }
    }

    override val latestFrameInfo: OffscreenFrameInfo?
        get() = lock.withLock { if (closed) null else latestSlot?.frame?.info }

    override val frameSequence: Long
        get() = lock.withLock { sequence }

    val bufferCount: Int
        get() = lock.withLock { slots.size }

    val stats: OffscreenFramePoolStats
        get() = lock.withLock {
            OffscreenFramePoolStats(
                bufferCount = slots.size,
                leasedSlots = slots.count { it.leaseCount > 0 },
                readySlots = slots.count { it.ready },
                publishedFrames = published,
                droppedFrames = dropped,
            )
        }

    /** Acquires a writable slot, or null when every slot is currently leased/in use. */
    fun acquireWriteFrame(): OffscreenFrameWriter? {
        val slot = lock.withLock {
            if (closed) return null
            var target = slots.firstOrNull { !it.writing && !it.ready && it.leaseCount == 0 }
            if (target == null && config.dropOldFrames) {
                target = slots.firstOrNull { !it.writing && it.ready && it.leaseCount == 0 }
            }
            if (target == null && slots.size < config.maxBufferCount) {
                val created = Slot(slots.size, createHandle(slots.size, size, format))
                slots.add(created)
                target = created
            }
            if (target == null) {
                // When eager dropping is disabled, keep ready frames until a
                // slot is actually needed, then reclaim the oldest available.
                target = slots.firstOrNull { !it.writing && it.ready && it.leaseCount == 0 && it !== latestSlot }
                    ?: slots.firstOrNull { !it.writing && it.ready && it.leaseCount == 0 }
            }
            if (target != null && target.ready) {
                if (target.frame != null) dropped++
                target.ready = false
                target.frame = null
                if (latestSlot === target) latestSlot = null
            }
            val selected = target ?: return null
            selected.writing = true
            selected
        }
        try {
            beforeWrite(slot.handle)
        } catch (error: Throwable) {
            lock.withLock { slot.writing = false }
            throw error
        }
        val stillOpen = lock.withLock {
            if (closed) {
                slot.writing = false
                false
            } else {
                true
            }
        }
        if (!stillOpen) return null
        return OffscreenFrameWriter(
            slotIndex = slot.index,
            handle = slot.handle,
            defaultInfo = defaultFrameInfo,
            publishAction = ::publish,
            cancelAction = ::cancelWrite,
        )
    }

    private fun publish(writer: OffscreenFrameWriter, info: OffscreenFrameInfo) {
        var notify: List<ListenerEntry> = emptyList()
        lock.withLock {
            if (closed) return
            val slot = slots.getOrNull(writer.slotIndex) ?: return
            if (!slot.writing) return
            try {
                beforePublish(slot.handle)
            } catch (error: Throwable) {
                slot.writing = false
                throw error
            }
            slot.writing = false
            sequence++
            published++
            slot.frame = ExternalFrame(info, slot.handle, sequence)
            slot.ready = true
            latestSlot = slot
            if (config.dropOldFrames) {
                for (candidate in slots) {
                    if (candidate === slot || !candidate.ready) continue
                    if (candidate.leaseCount == 0) {
                        candidate.ready = false
                        candidate.frame = null
                        dropped++
                    }
                }
            }
            notify = if (listeners.isEmpty()) emptyList() else ArrayList(listeners)
        }
        for (entry in notify) {
            runCatching { entry.callback() }
        }
    }

    private fun cancelWrite(writer: OffscreenFrameWriter) {
        lock.withLock {
            val slot = slots.getOrNull(writer.slotIndex) ?: return
            slot.writing = false
        }
    }

    override fun acquireLatestFrame(): ExternalFrameLease? {
        return lock.withLock {
            if (closed) return null
            val current = latestSlot ?: return null
            val frame = current.frame ?: return null
            current.leaseCount++
            ManagedExternalFrameLease(frame) {
                lock.withLock {
                    current.leaseCount = (current.leaseCount - 1).coerceAtLeast(0)
                    if (current.leaseCount == 0 && current !== latestSlot) {
                        current.ready = false
                        current.frame = null
                    }
                }
            }
        }
    }

    override fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle {
        val entry = ListenerEntry(listener)
        lock.withLock {
            if (!closed) listeners.add(entry)
        }
        return ExternalFrameListenerHandle {
            lock.withLock { listeners.remove(entry) }
        }
    }

    override fun close() {
        val handles = lock.withLock {
            if (closed) return
            closed = true
            listeners.clear()
            latestSlot = null
            slots.map { it.handle }.also { slots.clear() }
        }
        for (handle in handles) {
            runCatching { releaseHandle(handle) }
        }
    }
}
