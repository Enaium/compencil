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

package cn.enaium.compencil.benchmarks

import java.lang.management.BufferPoolMXBean
import java.lang.management.GarbageCollectorMXBean
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.ceil

internal data class GcCounters(val count: Long, val timeMs: Long)

internal data class SoakMemorySample(
    val heapUsedBytes: Long,
    val heapCommittedBytes: Long,
    val directBytes: Long,
    val residentBytes: Long?,
)

internal fun gcCounters(): GcCounters {
    val beans = ManagementFactory.getGarbageCollectorMXBeans()
    return GcCounters(
        count = beans.sumOf { bean -> bean.collectionCount.coerceAtLeast(0).toLong() },
        timeMs = beans.sumOf { bean -> bean.collectionTime.coerceAtLeast(0).toLong() },
    )
}

internal fun collectGarbageForBaseline() {
    repeat(3) {
        System.gc()
        Thread.sleep(15)
    }
}

internal fun heapUsedBytes(): Long = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }

internal fun soakMemorySample(): SoakMemorySample {
    val heap = ManagementFactory.getMemoryMXBean().heapMemoryUsage
    return SoakMemorySample(
        heapUsedBytes = heapUsedBytes(),
        heapCommittedBytes = heap.committed,
        directBytes = ManagementFactory.getPlatformMXBeans(BufferPoolMXBean::class.java)
            .sumOf { pool -> pool.memoryUsed.coerceAtLeast(0L) },
        residentBytes = residentSetBytes(),
    )
}

private fun residentSetBytes(): Long? {
    try {
        val status = Path.of("/proc/self/status")
        if (Files.isRegularFile(status)) {
            for (line in Files.readAllLines(status)) {
                if (line.startsWith("VmRSS:")) {
                    val kb = line.substringAfter("VmRSS:").trim().substringBefore(' ').toLongOrNull()
                    if (kb != null) return kb * 1024L
                }
            }
        }
    } catch (_: Throwable) {
        // Fall through to ps for platforms without procfs.
    }
    try {
        val pid = ProcessHandle.current().pid()
        val process = ProcessBuilder("ps", "-o", "rss=", "-p", pid.toString())
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
        if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return null
        }
        val kb = output.lineSequence().firstOrNull()?.trim()?.substringBefore(' ')?.toLongOrNull()
        return kb?.times(1024L)
    } catch (_: Throwable) {
        return null
    }
}

internal fun percentileNanos(values: LongArray, percentile: Double): Double {
    if (values.isEmpty()) return 0.0
    val sorted = values.copyOf().also { it.sort() }
    val index = ceil(percentile * sorted.size).toInt().coerceIn(1, sorted.size) - 1
    return sorted[index] / 1_000_000.0
}

internal fun formatFrameMetrics(prefix: String, frameNanos: LongArray): String {
    if (frameNanos.isEmpty()) return "${prefix}MedianMs=0.000 ${prefix}P95Ms=0.000 ${prefix}P99Ms=0.000 ${prefix}MaxMs=0.000"
    val sorted = frameNanos.copyOf().also { it.sort() }
    val p50 = percentileNanos(sorted, 0.50)
    val p95 = percentileNanos(sorted, 0.95)
    val p99 = percentileNanos(sorted, 0.99)
    val max = sorted.last() / 1_000_000.0
    return "${prefix}MedianMs=${"%.3f".format(p50)} ${prefix}P95Ms=${"%.3f".format(p95)} " +
        "${prefix}P99Ms=${"%.3f".format(p99)} ${prefix}MaxMs=${"%.3f".format(max)}"
}

internal fun formatMemoryLine(
    prefix: String,
    sample: SoakMemorySample,
): String = buildString {
    append("${prefix}HeapUsedMb=${"%.2f".format(sample.heapUsedBytes / (1024.0 * 1024.0))} ")
    append("${prefix}HeapCommittedMb=${"%.2f".format(sample.heapCommittedBytes / (1024.0 * 1024.0))} ")
    append("${prefix}DirectMb=${"%.2f".format(sample.directBytes / (1024.0 * 1024.0))} ")
    val resident = sample.residentBytes
    append("${prefix}ResidentMb=${if (resident == null) "n/a" else "%.2f".format(resident / (1024.0 * 1024.0))}")
}
