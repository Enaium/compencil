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

package cn.enaium.compencil.benchmarks.material3

import java.lang.management.ManagementFactory

/** Runtime and ThreadMXBean based memory sampler for JVM benchmark runs. */
class JvmMemorySampler : PlatformMemorySampler {
    private val runtime = Runtime.getRuntime()
    private val threadBean = (ManagementFactory.getThreadMXBean() as? com.sun.management.ThreadMXBean)
    private var heapStartBytes = 0L
    private var heapPeakBytes = 0L
    private var allocatedStartBytes = -1L
    private var allocatedEndBytes = -1L

    override fun start() {
        heapStartBytes = usedHeapBytes()
        heapPeakBytes = heapStartBytes
        allocatedStartBytes = currentThreadAllocatedBytes()
    }

    override fun sample() {
        val used = usedHeapBytes()
        if (used > heapPeakBytes) heapPeakBytes = used
    }

    override fun finish(): MemorySummary {
        allocatedEndBytes = currentThreadAllocatedBytes()
        val end = usedHeapBytes()
        if (end > heapPeakBytes) heapPeakBytes = end
        val allocatedMb = if (allocatedStartBytes >= 0L && allocatedEndBytes >= allocatedStartBytes) {
            (allocatedEndBytes - allocatedStartBytes) / MEGABYTE
        } else {
            null
        }
        return MemorySummary(
            heapStartMb = heapStartBytes / MEGABYTE,
            heapPeakMb = heapPeakBytes / MEGABYTE,
            heapEndMb = end / MEGABYTE,
            allocatedMb = allocatedMb,
        )
    }

    private fun usedHeapBytes(): Long = runtime.totalMemory() - runtime.freeMemory()

    private fun currentThreadAllocatedBytes(): Long = try {
        threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
    } catch (_: Throwable) {
        -1L
    }

    private companion object {
        const val MEGABYTE = 1024.0 * 1024.0
    }
}

fun main(args: Array<String>) = runMaterialBenchmarkCli(args, rendererName = "JVM_HEADLESS") { JvmMemorySampler() }
