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

import android.content.ComponentName
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Runs the Material 3 benchmark inside a real Android SDL window.
 *
 * Default run: `SC-001` with at least 30 warmup frames / 5 seconds warmup and
 * 300 measured frames at the device's display refresh rate. Instrumentation
 * arguments can override: `-e scenarios SC-001,SC-009 -e warmup 30 -e frames 300`.
 */
class AndroidMaterialBenchmarkTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun material3BenchmarkRunsOnDevice() {
        val arguments = InstrumentationRegistry.getArguments()
        val scenarios = (arguments.getString("scenarios") ?: "SC-001")
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        require(scenarios.isNotEmpty()) { "No Android benchmark scenarios requested" }
        val warmup = arguments.getString("warmup")?.toIntOrNull() ?: 30
        val frames = arguments.getString("frames")?.toIntOrNull() ?: 300
        for (scenario in scenarios) {
            runScenario(scenario, warmup, frames)
        }
    }

    private fun runScenario(scenarioId: String, warmup: Int, frames: Int) {
        AndroidMaterialBenchmarkActivity.resetResult()
        val context = instrumentation.targetContext
        val component = ComponentName(context, AndroidMaterialBenchmarkActivity::class.java)
        val command = "am start -W -n ${component.flattenToShortString()} " +
            "--es scenario $scenarioId --ei warmup $warmup --ei frames $frames"
        val launch = instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }
        Log.i(TAG, "launch $scenarioId: ${launch.trim().replace('\n', ' ')}")
        try {
            val deadline = SystemClock.uptimeMillis() + LAUNCH_TIMEOUT_MS
            while (SystemClock.uptimeMillis() < deadline && AndroidMaterialBenchmarkActivity.lastReport == null) {
                SystemClock.sleep(50)
            }
            val report = AndroidMaterialBenchmarkActivity.lastReport
            assertNotNull("Benchmark did not finish in time:\n$launch", report)
            report!!
            val reportPath = AndroidMaterialBenchmarkActivity.lastReportPath
            assertNotNull("Benchmark did not write a report path", reportPath)

            assertTrue("Expected real renderer, got ${report.renderer}", report.renderer.isNotBlank() &&
                report.renderer != "UNKNOWN" && report.renderer != "HEADLESS")
            assertTrue("Expected real surface size, got ${report.surfaceWidth}x${report.surfaceHeight}",
                report.surfaceWidth > 0 && report.surfaceHeight > 0)
            assertTrue("Expected ${frames} measured frames, got ${report.frameMetrics.sampleCount}",
                report.frameMetrics.sampleCount == frames)
            assertTrue("Expected positive frame rate, got ${report.frameMetrics.averageFps}",
                report.frameMetrics.averageFps > 0.0)
            assertTrue("Benchmark did not scroll: ${report.scrollMetrics.distancePixels}",
                report.scrollMetrics.distancePixels > 0.0)
            assertTrue("Benchmark did not compose items: ${report.compositionMetrics.itemCompositions}",
                report.compositionMetrics.itemCompositions > 0L)
            assertTrue("Real host should not claim display-list measurements", !report.displayListMeasured)
            assertNotNull("Android heap peak missing", report.memoryMetrics.heapPeakMb)
            assertNotNull("Android native heap peak missing", report.memoryMetrics.nativePeakMb)

            val file = File(reportPath!!)
            assertTrue("Report file missing: ${file.absolutePath}", file.isFile)
            val json = file.readText()
            assertTrue("Report missing renderer field", json.contains("\"renderer\""))
            assertTrue("Report missing frame metrics", json.contains("\"frameMetrics\""))
            assertTrue("Report missing composition metrics", json.contains("\"composition\""))

            Log.i(
                TAG,
                "verified scenario=${report.scenarioId} renderer=${report.renderer} " +
                    "surface=${report.surfaceWidth}x${report.surfaceHeight} " +
                    "fps=${report.frameMetrics.averageFps} " +
                    "p50=${report.frameMetrics.medianFrameTimeMs}ms " +
                    "p95=${report.frameMetrics.p95FrameTimeMs}ms " +
                    "p99=${report.frameMetrics.p99FrameTimeMs}ms " +
                    "jank=${report.frameMetrics.jankFrames} dropped=${report.frameMetrics.droppedFrames} " +
                    "report=$reportPath",
            )
            Log.i(TAG, "reportJson ${json.replace('\n', ' ')}")
        } finally {
            instrumentation.runOnMainSync {
                ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<AndroidMaterialBenchmarkActivity>()
                    .forEach { it.finish() }
            }
            waitForActivityTeardown()
            AndroidMaterialBenchmarkActivity.resetResult()
        }
    }

    private fun waitForActivityTeardown() {
        val deadline = SystemClock.uptimeMillis() + TEARDOWN_TIMEOUT_MS
        while (SystemClock.uptimeMillis() < deadline) {
            var resumed = false
            instrumentation.runOnMainSync {
                resumed = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .any { it is AndroidMaterialBenchmarkActivity }
            }
            if (!resumed) break
            SystemClock.sleep(50)
        }
        // SDL destroys its Android window on the native thread after the activity finishes.
        SystemClock.sleep(SDL_TEARDOWN_GRACE_MS)
    }

    private companion object {
        const val TAG = "CompencilBench"
        const val LAUNCH_TIMEOUT_MS = 60_000L
        const val TEARDOWN_TIMEOUT_MS = 5_000L
        const val SDL_TEARDOWN_GRACE_MS = 1_000L
    }
}
