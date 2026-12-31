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

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class MaterialBenchmarkCliTest {
    @Test
    fun pageInvocationWritesJsonReportWithHeapMetrics() {
        val directory = Files.createTempDirectory("compencil-material3-benchmark").toFile()
        try {
            main(
                arrayOf(
                    "--page=DASHBOARD",
                    "--frames=2",
                    "--warmup=1",
                    "--workload=L0",
                    "--width=360",
                    "--height=800",
                    "--density=1",
                    "--refresh-rate=60",
                    "--output=${directory.path}",
                ),
            )
            val report = File(directory, "SMOKE-DASHBOARD.json")
            assertTrue(report.isFile, "CLI did not write ${report.path}")
            val text = report.readText()
            assertTrue(text.contains("\"page\": \"DASHBOARD\""))
            assertTrue(text.contains("\"measuredFrames\": 2"))
            assertTrue(text.contains("\"renderer\": \"JVM_HEADLESS\""))
            assertTrue(text.contains("\"heapPeakMb\""))
            assertTrue(text.contains("\"frameMetrics\""))
            assertTrue(text.contains("\"budget\""))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun scenarioListContainsThirteenScenarios() {
        val scenarios = BenchmarkScenarios.all
        assertTrue(scenarios.size == 13)
        assertTrue(scenarios.any { it.id == "SC-010" && it.workloadLevel == WorkloadLevel.L4 })
        assertTrue(scenarios.any { it.id == "SC-012" && it.pages.size == BenchmarkPage.entries.size })
        assertTrue(scenarios.any { it.id == "SC-013" && it.pages == listOf(BenchmarkPage.OVERLAYS) })
    }
}
