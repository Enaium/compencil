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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OffscreenFramePoolTest {

    @Test
    fun latestFrameWinsAndLeasesKeepSlotsAlive() {
        val released = ArrayList<ExternalImageHandle>()
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(64, 32),
            config = FramePoolConfig(initialBufferCount = 3, maxBufferCount = 3),
            createHandle = { index, size, _ ->
                ExternalImageHandle.Custom(
                    OffscreenGraphicsApi.CPU,
                    resourceId = (index + 1).toLong(),
                    payload = size,
                )
            },
            releaseHandle = { released.add(it) },
        )
        val notifications = ArrayList<Int>()
        val subscription = pool.addFrameAvailableListener { notifications.add(pool.frameSequence.toInt()) }

        val first = assertNotNull(pool.acquireWriteFrame())
        first.publish(OffscreenFrameInfo(OffscreenFrameSize(64, 32), presentationTimeNanos = 10L))
        val firstLease = assertNotNull(pool.acquireLatestFrame())
        assertEquals(1L, firstLease.frame.sequence)
        assertEquals(10L, firstLease.frame.info.presentationTimeNanos)
        assertEquals(1, notifications.size)

        val second = assertNotNull(pool.acquireWriteFrame())
        second.publish(OffscreenFrameInfo(OffscreenFrameSize(64, 32), presentationTimeNanos = 20L))
        val secondLease = assertNotNull(pool.acquireLatestFrame())
        assertEquals(2L, secondLease.frame.sequence)
        assertEquals(20L, secondLease.frame.info.presentationTimeNanos)
        assertFalse(firstLease.isReleased)
        assertEquals(2, notifications.size)

        // Old leased slots stay alive while the latest frame wins.
        assertEquals(3, pool.bufferCount)
        assertEquals(2, pool.stats.leasedSlots)
        firstLease.release()
        firstLease.release()
        assertTrue(firstLease.isReleased)
        secondLease.release()
        assertEquals(0, pool.stats.leasedSlots)
        subscription.cancel()
        assertEquals(2, notifications.size)

        pool.close()
        assertEquals(3, released.size)
        assertNull(pool.acquireLatestFrame())
    }

    @Test
    fun publishHookFailureLeavesPoolReusableWithoutPublishing() {
        var calls = 0
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(8, 8),
            config = FramePoolConfig(initialBufferCount = 1, maxBufferCount = 1),
            beforePublish = {
                calls++
                if (calls == 1) error("render fence failed")
            },
        )
        try {
            val failed = assertNotNull(pool.acquireWriteFrame())
            assertFailsWith<IllegalStateException> { failed.publish() }
            assertNull(pool.latestFrameInfo)
            val next = assertNotNull(pool.acquireWriteFrame())
            next.publish()
            assertEquals(1L, assertNotNull(pool.acquireLatestFrame()).frame.sequence)
            assertEquals(2, calls)
        } finally {
            pool.close()
        }
    }

    @Test
    fun producerCanOutrunConsumerByDroppingReadyFrames() {
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(16, 16),
            config = FramePoolConfig(initialBufferCount = 2, maxBufferCount = 2, dropOldFrames = true),
            createHandle = { index, _, _ -> ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, index.toLong() + 1) },
        )
        try {
            repeat(100) { index ->
                val writer = assertNotNull(pool.acquireWriteFrame())
                writer.publish(OffscreenFrameInfo(OffscreenFrameSize(16, 16), presentationTimeNanos = index.toLong()))
            }
            assertEquals(100L, pool.frameSequence)
            assertEquals(99L, assertNotNull(pool.latestFrameInfo).presentationTimeNanos)
            assertTrue(pool.stats.droppedFrames > 0)
            val lease = assertNotNull(pool.acquireLatestFrame())
            assertEquals(100L, lease.frame.sequence)
            lease.release()
        } finally {
            pool.close()
        }
    }

    @Test
    fun poolGrowsUpToMaxWhenAllSlotsAreLeased() {
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(8, 8),
            config = FramePoolConfig(initialBufferCount = 1, maxBufferCount = 3, dropOldFrames = true),
            createHandle = { index, _, _ -> ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, index.toLong() + 1) },
        )
        try {
            val leases = ArrayList<ExternalFrameLease>()
            repeat(3) { index ->
                val writer = assertNotNull(pool.acquireWriteFrame())
                writer.publish(OffscreenFrameInfo(OffscreenFrameSize(8, 8), presentationTimeNanos = index.toLong()))
                leases.add(assertNotNull(pool.acquireLatestFrame()))
            }
            assertEquals(3, pool.bufferCount)
            assertNull(pool.acquireWriteFrame())
            leases.forEach { it.release() }
            assertNotNull(pool.acquireWriteFrame())
        } finally {
            pool.close()
        }
    }

    @Test
    fun reuseHookRunsBeforeWriterAndRecoversAfterFailure() {
        val before = ArrayList<Long>()
        var fail = true
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(8, 8),
            config = FramePoolConfig(initialBufferCount = 1, maxBufferCount = 1),
            createHandle = { _, _, _ -> ExternalImageHandle.Custom(OffscreenGraphicsApi.OPEN_GL, 7L) },
            beforeWrite = { handle ->
                before.add(handle.resourceId)
                if (fail) {
                    fail = false
                    error("GPU fence wait failed")
                }
            },
        )
        try {
            assertFailsWith<IllegalStateException> { pool.acquireWriteFrame() }
            assertEquals(listOf(7L), before)
            val writer = assertNotNull(pool.acquireWriteFrame())
            writer.publish(OffscreenFrameInfo(OffscreenFrameSize(8, 8)))
            assertEquals(2, before.size)
        } finally {
            pool.close()
        }
    }

    @Test
    fun poolWithoutEagerDroppingRetainsFramesUntilSlotsAreNeeded() {
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(8, 8),
            config = FramePoolConfig(initialBufferCount = 2, maxBufferCount = 2, dropOldFrames = false),
            createHandle = { index, _, _ -> ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, index.toLong() + 1) },
        )
        try {
            repeat(2) { index ->
                val writer = assertNotNull(pool.acquireWriteFrame())
                writer.publish(OffscreenFrameInfo(OffscreenFrameSize(8, 8), presentationTimeNanos = index.toLong()))
            }
            assertEquals(2, pool.stats.readySlots)
            assertEquals(0, pool.stats.droppedFrames)
            val writer = assertNotNull(pool.acquireWriteFrame())
            writer.publish(OffscreenFrameInfo(OffscreenFrameSize(8, 8), presentationTimeNanos = 2L))
            assertEquals(1, pool.stats.droppedFrames)
            assertEquals(2, pool.bufferCount)
            assertEquals(2L, assertNotNull(pool.latestFrameInfo).presentationTimeNanos)
        } finally {
            pool.close()
        }
    }

    @Test
    fun slotAllocationFailurePropagatesWithoutLeavingSlotLocked() {
        var failGrowth = true
        val pool = OffscreenFramePool(
            size = OffscreenFrameSize(8, 8),
            config = FramePoolConfig(initialBufferCount = 1, maxBufferCount = 2),
            createHandle = { index, _, _ ->
                if (index == 1 && failGrowth) {
                    failGrowth = false
                    error("slot allocation failed")
                }
                ExternalImageHandle.Custom(OffscreenGraphicsApi.CPU, index.toLong() + 1)
            },
        )
        try {
            val writer = assertNotNull(pool.acquireWriteFrame())
            writer.publish(OffscreenFrameInfo(OffscreenFrameSize(8, 8)))
            val lease = assertNotNull(pool.acquireLatestFrame())
            assertFailsWith<IllegalStateException> { pool.acquireWriteFrame() }
            lease.release()
            val reused = assertNotNull(pool.acquireWriteFrame())
            assertEquals(0, reused.slotIndex)
            reused.cancel()
            assertEquals(1, pool.bufferCount)
        } finally {
            pool.close()
        }
    }

    @Test
    fun frameInfoValidatesMetadata() {
        val info = OffscreenFrameInfo(
            size = OffscreenFrameSize(1920, 1080),
            format = OffscreenPixelFormat.NV12,
            colorInfo = OffscreenColorInfo(
                primaries = OffscreenColorPrimaries.BT2020,
                transfer = OffscreenTransferFunction.PQ,
                range = OffscreenColorRange.LIMITED,
            ),
            presentationTimeNanos = 42L,
            rotationDegrees = 90,
        )
        assertTrue(info.isHdr)
        assertEquals(OffscreenFrameSize(1080, 1920), info.orientedSize)
        assertTrue(info.format.isYuv)
        assertTrue(
            runCatching {
                OffscreenFrameInfo(OffscreenFrameSize(1, 1), rotationDegrees = 360)
            }.isFailure,
        )
    }
}
