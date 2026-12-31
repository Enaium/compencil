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

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlin.math.ceil

/** Parsed command-line options shared by the JVM and Kotlin/Native benchmark executables. */
internal data class CliOptions(
    val scenarioIds: List<String> = listOf("SC-001"),
    val pageNames: List<String>? = null,
    val frames: Int? = null,
    val durationSeconds: Double? = null,
    val fullScenario: Boolean = false,
    val warmupFrames: Int = 30,
    val width: Int = 1080,
    val height: Int = 2400,
    val density: Float = 3f,
    val refreshRateHz: Double = 120.0,
    val darkTheme: Boolean = false,
    val rotationSeconds: Double = 60.0,
    val workloadOverride: WorkloadLevel? = null,
    val seedOverride: Long? = null,
    val scrollModeOverride: AutoScrollMode? = null,
    val speedOverride: Float? = null,
    val output: String = "build/benchmarks/material3",
    val gate: Boolean = false,
    val trace: Boolean = false,
    val printJson: Boolean = false,
    val list: Boolean = false,
    val help: Boolean = false,
    val rendererName: String = MaterialBenchmarkRunner.RENDERER_NAME,
) {
    fun parse(): BenchmarkRunOptions = BenchmarkRunOptions(
        width = width,
        height = height,
        density = density,
        refreshRateHz = refreshRateHz,
        warmupFrames = warmupFrames,
        includeFrameTrace = trace,
        rendererName = rendererName,
    )
}

/** Runs the headless Material 3 benchmark CLI. Shared by JVM and Kotlin/Native entry points. */
fun runMaterialBenchmarkCli(
    args: Array<String>,
    rendererName: String = MaterialBenchmarkRunner.RENDERER_NAME,
    memorySamplerFactory: () -> PlatformMemorySampler = { PlatformMemorySampler.None },
) {
    val cli = parseBenchmarkCli(args).copy(rendererName = rendererName)
    if (cli.help) {
        printBenchmarkUsage()
        return
    }
    if (cli.list) {
        for (scenario in BenchmarkScenarios.all) {
            println(
                "${scenario.id} ${scenario.name} pages=${scenario.pages.joinToString(",") { it.name }} " +
                    "duration=${scenario.durationSeconds}s workload=${scenario.workloadLevel} seed=${scenario.seed}",
            )
        }
        return
    }

    val scenarios = if (cli.pageNames != null) {
        val pages = if (cli.pageNames.size == 1 && cli.pageNames[0].equals("all", true)) {
            BenchmarkPage.entries.toList()
        } else {
            cli.pageNames.map { parseBenchmarkPage(it) }
        }
        pages.map { BenchmarkScenarios.smoke(it) }
    } else {
        val requested = cli.scenarioIds.flatMap { it.split(',') }.map { it.trim() }.filter { it.isNotEmpty() }
        if (requested.any { it.equals("all", true) }) {
            BenchmarkScenarios.all
        } else {
            requested.map { BenchmarkScenarios.require(it) }
        }
    }
    require(scenarios.isNotEmpty()) { "No scenarios selected" }

    val outputIsFile = cli.output.endsWith(".json", ignoreCase = true)
    if (outputIsFile && scenarios.size > 1) {
        error("--output with a .json file requires exactly one scenario")
    }

    for (original in scenarios) {
        val scenario = applyCliOverrides(original, cli)
        val options = cli.parse().copy(
            width = cli.width,
            height = cli.height,
            density = cli.density,
            refreshRateHz = cli.refreshRateHz,
            warmupFrames = cli.warmupFrames,
            measuredFrames = resolveCliFrames(scenario, cli),
            darkTheme = cli.darkTheme,
            rotationSeconds = cli.rotationSeconds,
            includeFrameTrace = cli.trace,
            memorySampler = memorySamplerFactory(),
        )
        val report = MaterialBenchmarkRunner.run(scenario, options)
        val json = report.toJson()
        if (cli.printJson) {
            println(json)
        } else {
            val target = if (outputIsFile) {
                cli.output
            } else {
                joinBenchmarkPath(cli.output, "${scenario.id}.json")
            }
            writeBenchmarkTextFile(target, json)
            println(report.summaryLine())
            println("report $target")
        }
        if (cli.gate && !report.budget.passed) {
            error(
                "${scenario.id} exceeded P95 budget: ${report.frameMetrics.p95FrameTimeMs}ms > " +
                    "${report.budget.p95BudgetMs}ms",
            )
        }
    }
}

internal fun parseBenchmarkCli(args: Array<String>): CliOptions {
    var scenarioIds = listOf("SC-001")
    var pageNames: List<String>? = null
    var frames: Int? = null
    var durationSeconds: Double? = null
    var fullScenario = false
    var warmup = 30
    var width = 1080
    var height = 2400
    var density = 3f
    var refreshRate = 120.0
    var dark = false
    var rotationSeconds = 60.0
    var workload: WorkloadLevel? = null
    var seed: Long? = null
    var scrollMode: AutoScrollMode? = null
    var speed: Float? = null
    var output = "build/benchmarks/material3"
    var gate = false
    var trace = false
    var json = false
    var list = false
    var help = false

    for (argument in args) {
        when {
            argument == "--help" || argument == "-h" -> help = true
            argument == "--list" -> list = true
            argument == "--gate" -> gate = true
            argument == "--trace" -> trace = true
            argument == "--json" -> json = true
            argument == "--dark" -> dark = true
            argument == "--full" -> fullScenario = true
            argument.startsWith("--scenario=") -> scenarioIds = argument.substringAfter("=").split(',')
            argument.startsWith("--page=") -> pageNames = argument.substringAfter("=").split(',')
            argument.startsWith("--frames=") -> frames = argument.substringAfter("=").toIntOrNull()
                ?: error("Invalid --frames value: $argument")
            argument.startsWith("--duration=") -> durationSeconds = argument.substringAfter("=").toDoubleOrNull()
                ?: error("Invalid --duration value: $argument")
            argument.startsWith("--warmup=") -> warmup = argument.substringAfter("=").toIntOrNull()
                ?: error("Invalid --warmup value: $argument")
            argument.startsWith("--width=") -> width = argument.substringAfter("=").toIntOrNull()
                ?: error("Invalid --width value: $argument")
            argument.startsWith("--height=") -> height = argument.substringAfter("=").toIntOrNull()
                ?: error("Invalid --height value: $argument")
            argument.startsWith("--density=") -> density = argument.substringAfter("=").toFloatOrNull()
                ?: error("Invalid --density value: $argument")
            argument.startsWith("--refresh-rate=") -> refreshRate = argument.substringAfter("=").toDoubleOrNull()
                ?: error("Invalid --refresh-rate value: $argument")
            argument.startsWith("--rotation-seconds=") -> rotationSeconds =
                argument.substringAfter("=").toDoubleOrNull()
                    ?: error("Invalid --rotation-seconds value: $argument")
            argument.startsWith("--workload=") -> workload = WorkloadLevel.parse(argument.substringAfter("="))
            argument.startsWith("--seed=") -> seed = argument.substringAfter("=").toLongOrNull()
                ?: error("Invalid --seed value: $argument")
            argument.startsWith("--scroll-mode=") -> scrollMode = parseBenchmarkScrollMode(argument.substringAfter("="))
            argument.startsWith("--speed=") -> speed = argument.substringAfter("=").toFloatOrNull()
                ?: error("Invalid --speed value: $argument")
            argument.startsWith("--output=") -> output = argument.substringAfter("=")
            else -> error("Unknown argument: $argument")
        }
    }
    if (scenarioIds.any { it.isBlank() }) error("Blank scenario id")
    return CliOptions(
        scenarioIds = scenarioIds,
        pageNames = pageNames,
        frames = frames,
        durationSeconds = durationSeconds,
        fullScenario = fullScenario,
        warmupFrames = warmup,
        width = width,
        height = height,
        density = density,
        refreshRateHz = refreshRate,
        darkTheme = dark,
        rotationSeconds = rotationSeconds,
        workloadOverride = workload,
        seedOverride = seed,
        scrollModeOverride = scrollMode,
        speedOverride = speed,
        output = output,
        gate = gate,
        trace = trace,
        printJson = json,
        list = list,
        help = help,
    )
}

private fun applyCliOverrides(scenario: BenchmarkScenario, cli: CliOptions): BenchmarkScenario {
    var result = scenario
    if (cli.workloadOverride != null) result = result.copy(workloadLevel = cli.workloadOverride)
    if (cli.seedOverride != null) result = result.copy(seed = cli.seedOverride)
    if (cli.scrollModeOverride != null) result = result.copy(scrollMode = cli.scrollModeOverride)
    if (cli.speedOverride != null) {
        result = result.copy(
            minSpeedPxPerSecond = cli.speedOverride,
            maxSpeedPxPerSecond = cli.speedOverride,
        )
    }
    return result
}

private fun resolveCliFrames(scenario: BenchmarkScenario, cli: CliOptions): Int {
    if (cli.frames != null) {
        require(cli.frames > 0) { "--frames must be positive" }
        return cli.frames
    }
    if (cli.durationSeconds != null) {
        require(cli.durationSeconds > 0.0) { "--duration must be positive" }
        return ceil(cli.durationSeconds * cli.refreshRateHz).toInt().coerceAtLeast(1)
    }
    if (cli.fullScenario) {
        return ceil(scenario.durationSeconds * cli.refreshRateHz).toInt().coerceAtLeast(1)
    }
    // Keep the default invocation short; pass --duration or --full for the full scenario table.
    return ceil(2.5 * cli.refreshRateHz).toInt().coerceAtLeast(1)
}

private fun parseBenchmarkPage(value: String): BenchmarkPage =
    BenchmarkPage.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: error("Unknown page: $value (expected ${BenchmarkPage.entries.joinToString { it.name }})")

private fun parseBenchmarkScrollMode(value: String): AutoScrollMode =
    AutoScrollMode.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: error("Unknown scroll mode: $value")

private fun joinBenchmarkPath(directory: String, name: String): String {
    if (directory.isEmpty()) return name
    return if (directory.endsWith('/') || directory.endsWith('\\')) {
        "$directory$name"
    } else {
        "$directory/$name"
    }
}

/** Writes a report using kotlinx-io so JVM, Android, and Native share one implementation. */
internal fun writeBenchmarkTextFile(path: String, content: String) {
    val slash = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
    if (slash > 0) {
        SystemFileSystem.createDirectories(Path(path.substring(0, slash)))
    }
    val sink = SystemFileSystem.sink(Path(path)).buffered()
    try {
        sink.write(content.encodeToByteArray())
        sink.flush()
    } finally {
        sink.close()
    }
}

private fun printBenchmarkUsage() {
    println(
        """
        Compencil Material 3 benchmark

        Usage:
          benchmark [--scenario=SC-001[,SC-002...]|all] [options]
          benchmark --page=SOCIAL_FEED[,PRODUCT_CATALOG...] [options]

        Options:
          --frames=N             Measured frame count (default: 2.5 seconds at refresh rate)
          --duration=SECONDS     Simulated measured duration (overrides default frames)
          --full                 Use the scenario's full configured duration (SC-012 is 24h)
          --warmup=N             Warmup frames before measurement (default 30)
          --refresh-rate=HZ      60/90/120/144/165/240 (default 120)
          --width=PX --height=PX --density=D (default 1080x2400 @ 3x)
          --workload=L0..L4      Override scenario workload level
          --scroll-mode=MODE     CONTINUOUS/PING_PONG/VARIABLE_SPEED/FLING/RANDOM/STRESS
          --speed=PX_PER_SECOND  Override the scenario scroll speed
          --seed=LONG            Override deterministic data seed
          --rotation-seconds=S   Page rotation interval for multi-page scenarios
          --dark                 Use dark color scheme
          --trace                Include per-frame frame times in the JSON report
          --json                 Print JSON instead of writing files
          --output=PATH          Output directory or single .json file
          --gate                 Exit non-zero when the P95 budget is exceeded
          --list                 List built-in scenarios
          --help                 Show this message
        """.trimIndent(),
    )
}
