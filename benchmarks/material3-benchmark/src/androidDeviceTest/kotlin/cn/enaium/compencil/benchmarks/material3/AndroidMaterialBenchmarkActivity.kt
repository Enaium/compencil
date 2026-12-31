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

import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.util.Log
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlApplicationActivity
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import java.io.File

/** Android-specific memory sampler; GPU memory is owned by the SDL renderer and is not exposed here. */
class AndroidMemorySampler : PlatformMemorySampler {
    private val runtime = Runtime.getRuntime()
    private var heapStartBytes = 0L
    private var heapPeakBytes = 0L
    private var nativePeakBytes = 0L
    private var lastSampleNanos = 0L

    override fun start() {
        heapStartBytes = usedHeapBytes()
        heapPeakBytes = heapStartBytes
        nativePeakBytes = nativeHeapBytes()
        lastSampleNanos = 0L
    }

    override fun sample() {
        val now = System.nanoTime()
        if (lastSampleNanos != 0L && now - lastSampleNanos < SAMPLE_INTERVAL_NANOS) return
        lastSampleNanos = now
        val heap = usedHeapBytes()
        if (heap > heapPeakBytes) heapPeakBytes = heap
        val native = nativeHeapBytes()
        if (native > nativePeakBytes) nativePeakBytes = native
    }

    override fun finish(): MemorySummary {
        val heapEnd = usedHeapBytes()
        if (heapEnd > heapPeakBytes) heapPeakBytes = heapEnd
        val nativeEnd = nativeHeapBytes()
        if (nativeEnd > nativePeakBytes) nativePeakBytes = nativeEnd
        return MemorySummary(
            heapStartMb = heapStartBytes / MEGABYTE,
            heapPeakMb = heapPeakBytes / MEGABYTE,
            heapEndMb = heapEnd / MEGABYTE,
            nativePeakMb = nativePeakBytes / MEGABYTE,
        )
    }

    private fun usedHeapBytes(): Long = runtime.totalMemory() - runtime.freeMemory()

    private fun nativeHeapBytes(): Long = Debug.getNativeHeapAllocatedSize()

    private companion object {
        const val MEGABYTE = 1024.0 * 1024.0
        const val SAMPLE_INTERVAL_NANOS = 100_000_000L
    }
}

/**
 * Hosts the Material 3 benchmark inside a real Android SDL window.
 *
 * Launch with:
 * `am start -n <package>/cn.enaium.compencil.benchmarks.material3.AndroidMaterialBenchmarkActivity
 * --es scenario SC-001 --ei warmup 30 --ef warmupSeconds 3.0 --ei frames 300`
 *
 * The report is written under the app's external files directory and logged
 * under the `CompencilBench` tag.
 */
class AndroidMaterialBenchmarkActivity : SdlApplicationActivity() {
    private var scenarioId = "SC-001"
    private var warmupFrames = 30
    private var warmupSeconds = 5.0
    private var measuredFrames = 300
    private var requestedRenderer = SdlRendererPreference.Vulkan
    private var refreshRateHz = 120.0
    private var density = 3f
    private var windowWidth = 480
    private var windowHeight = 900
    private var includeTrace = false
    private var darkTheme = false
    private var rotationSeconds = 60.0
    private var workloadOverride: WorkloadLevel? = null
    private var seedOverride: Long? = null
    private var scenario: BenchmarkScenario = BenchmarkScenarios.require("SC-001")

    @Volatile
    private var host: SdlApplication? = null
    @Volatile
    private var readyRenderer = ""

    override val rendererPreference: SdlRendererPreference
        get() = requestedRenderer

    override val windowConfig: WindowConfig
        get() = WindowConfig("Compencil Material Benchmark", windowWidth, windowHeight)

    override fun onCreate(savedInstanceState: Bundle?) {
        parseIntent(intent)
        super.onCreate(savedInstanceState)
        refreshRateHz = resolveRefreshRate()
        density = resources.displayMetrics.density
        var resolved = BenchmarkScenarios.require(scenarioId)
        workloadOverride?.let { resolved = resolved.copy(workloadLevel = it) }
        seedOverride?.let { resolved = resolved.copy(seed = it) }
        scenario = resolved
    }

    override fun onApplicationCreated(application: SdlApplication) {
        host = application
    }

    override fun onRendererReady(name: String) {
        readyRenderer = name
        Log.i(TAG, "renderer $name scenario=$scenarioId")
    }

    @Composable
    override fun Content() {
        val session = remember {
            MaterialWindowBenchmarkSession(
                scenario = scenario,
                 options = MaterialWindowOptions(
                     warmupFrames = warmupFrames,
                     warmupMinDurationSeconds = warmupSeconds,
                     measuredFrames = measuredFrames,
                    refreshRateHz = refreshRateHz,
                    width = windowWidth,
                    height = windowHeight,
                    density = density,
                    darkTheme = darkTheme,
                    includeFrameTrace = includeTrace,
                    rotationSeconds = rotationSeconds,
                    memorySampler = AndroidMemorySampler(),
                ),
            )
        }
        MaterialWindowBenchmark(
            session = session,
            rendererName = { host?.activeRendererName?.takeIf { it.isNotBlank() } ?: readyRenderer },
            surfaceSize = {
                host?.let { application ->
                    runCatching { application.readPixels() }.getOrNull()?.let { pixels ->
                        pixels.width to pixels.height
                    }
                }
            },
            onFinished = ::publishReport,
        )
    }

    private fun parseIntent(intent: android.content.Intent?) {
        val extras = intent ?: return
        scenarioId = extras.getStringExtra("scenario") ?: scenarioId
        warmupFrames = extras.getIntExtra("warmup", warmupFrames).coerceAtLeast(0)
        warmupSeconds = extras.getDoubleExtra("warmupSeconds", warmupSeconds).coerceAtLeast(0.0)
        measuredFrames = extras.getIntExtra("frames", measuredFrames).coerceAtLeast(1)
        windowWidth = extras.getIntExtra("width", windowWidth).coerceAtLeast(1)
        windowHeight = extras.getIntExtra("height", windowHeight).coerceAtLeast(1)
        includeTrace = extras.getBooleanExtra("trace", includeTrace)
        darkTheme = extras.getBooleanExtra("dark", darkTheme)
        val rotation = extras.getDoubleExtra("rotationSeconds", rotationSeconds)
        if (rotation.isFinite() && rotation > 0.0) rotationSeconds = rotation
        extras.getStringExtra("workload")?.let { workloadOverride = WorkloadLevel.parse(it) }
        extras.getStringExtra("renderer")?.let { requestedRenderer = parseRenderer(it) }
        val seed = extras.getLongExtra("seed", Long.MIN_VALUE)
        if (seed != Long.MIN_VALUE) seedOverride = seed
    }

    private fun resolveRefreshRate(): Double {
        val rate = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.refreshRate
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.refreshRate
            }
        } catch (_: Throwable) {
            null
        }
        return rate?.takeIf { it.isFinite() && it > 0f }?.toDouble() ?: 120.0
    }

    private fun publishReport(report: BenchmarkReport) {
        val json = report.toJson()
        val directory = File(filesDir, "material3-benchmark")
        directory.mkdirs()
        val file = File(directory, "${report.scenarioId}.json")
        file.writeText(json)
        lastReport = report
        lastReportPath = file.absolutePath
        Log.i(TAG, "summary ${report.summaryLine()}")
        Log.i(TAG, "reportPath ${file.absolutePath}")
        runOnUiThread {
            if (!isFinishing) finish()
        }
    }

    companion object {
        private const val TAG = "CompencilBench"

        @Volatile
        var lastReport: BenchmarkReport? = null

        @Volatile
        var lastReportPath: String? = null

        fun resetResult() {
            lastReport = null
            lastReportPath = null
        }

        private fun parseRenderer(value: String): SdlRendererPreference =
            SdlRendererPreference.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                ?: error("Unknown renderer: $value (expected ${SdlRendererPreference.entries.joinToString { it.name }})")
    }
}
