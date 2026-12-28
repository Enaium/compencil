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

package cn.enaium.compencil.benchmarks.scenarios

import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyListState
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.TimeSource

private const val WIDTH = 1280
private const val HEIGHT = 800
private const val SEED = 42
private const val BACKGROUND = 0xFF14181F.toInt()
private const val CARD = 0xFF252C38.toInt()
private const val CARD_ALT = 0xFF2A3342.toInt()
private const val CARD_BORDER = 0xFF465264.toInt()
private const val TEXT_PRIMARY = 0xFFE6EDF3.toInt()
private const val TEXT_SECONDARY = 0xFF9DACBE.toInt()
private const val ACCENT_A = 0xFF4EA1FF.toInt()
private const val ACCENT_B = 0xFFF5A623.toInt()
private const val ACCENT_C = 0xFF55D187.toInt()

private val monotonic = TimeSource.Monotonic.markNow()
private fun nanoTime(): Long = monotonic.elapsedNow().inWholeNanoseconds

private class Lcg(seed: Int) {
    private var state = seed

    fun next(): Int {
        state = state * 1664525 + 1013904223
        return state
    }

    fun nextFloat(): Float = (next().ushr(8) and 0xFFFFFF) / 16777216f
}

private fun hexColor(rgb: Int): Color = Color.fromArgb(0xFF000000.toInt() or (rgb and 0xFFFFFF))

private fun cardColor(index: Int): Color = hexColor(if (index % 2 == 0) CARD else CARD_ALT)

private fun accentColor(index: Int): Color = hexColor(
    when (index % 3) {
        0 -> 0x4EA1FF
        1 -> 0xF5A623
        else -> 0x55D187
    }
)

private fun collectCommands(command: DrawCommand, out: MutableList<DrawCommand>) {
    out.add(command)
    if (command is DrawCommand.DrawLayer) {
        for (child in command.content.commands) collectCommands(child, out)
    }
}

private fun flatten(list: DisplayList): List<DrawCommand> {
    val out = ArrayList<DrawCommand>()
    for (command in list.commands) collectCommands(command, out)
    return out
}

private fun execute(
    name: String,
    count: Int,
    warmup: Int,
    samples: Int,
    backend: SdlRendererPreference,
    engine: TextEngine? = null,
    content: @Composable () -> Unit,
    update: (Int, Density) -> Unit,
    verify: ((DisplayList) -> Unit)? = null,
) {
    val frames = LongArray(samples)
    val updates = LongArray(samples)
    val builds = LongArray(samples)
    val draws = LongArray(samples)
    UiComposition().use { ui ->
        if (engine != null) ui.textEngine = engine
        SdlOffscreenWindow(WIDTH, HEIGHT, backend).use { surface ->
            ui.density = Density(surface.width / WIDTH.toFloat(), 1f)
            ui.setContent(content)
            var frameTime = 0L
            repeat(warmup) { frame ->
                update(frame, ui.density)
                frameTime += 16_666_667L
                ui.sendFrame(frameTime)
                surface.draw(ui.render(surface.width, surface.height))
            }
            for (index in 0 until samples) {
                val logicalFrame = warmup + index
                val start = nanoTime()
                val updateStart = nanoTime()
                update(logicalFrame, ui.density)
                frameTime += 16_666_667L
                ui.sendFrame(frameTime)
                updates[index] = nanoTime() - updateStart
                val buildStart = nanoTime()
                val list = ui.render(surface.width, surface.height)
                builds[index] = nanoTime() - buildStart
                val drawStart = nanoTime()
                surface.draw(list)
                draws[index] = nanoTime() - drawStart
                frames[index] = nanoTime() - start
            }
            if (verify != null) verify(ui.render(surface.width, surface.height))
            surface.readPixels()
            println("configuration scenario $name $count $WIDTH $HEIGHT $SEED")
            println("renderer ${surface.rendererName}")
            println("framebuffer ${surface.width} ${surface.height}")
            for (index in 0 until samples) {
                println("frame_ns ${frames[index]}")
                println("update_ns ${updates[index]}")
                println("build_ns ${builds[index]}")
                println("draw_ns ${draws[index]}")
            }
        }
    }
}

private const val CARD_COLUMNS = 16
private const val CARD_ROWS = 10
private const val CARD_WIDTH = 72
private const val CARD_HEIGHT = 64

@Composable
private fun DashboardCard(index: Int, phase: Int) {
    val headerWidth = if ((index + phase) % 2 == 0) 40 else 28
    Column(
        modifier = Modifier
            .size(CARD_WIDTH.dp, CARD_HEIGHT.dp)
            .background(cardColor(index), RoundedCornerShape(8.dp))
            .border(1.dp, hexColor(CARD_BORDER), RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = VerticalArrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.width(headerWidth.dp).height(8.dp).background(accentColor(index), RoundedCornerShape(4.dp))) {}
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
            Box(Modifier.size(20.dp, 10.dp).background(hexColor(0x4EA1FF), RoundedCornerShape(5.dp))) {}
            Box(Modifier.size(18.dp, 10.dp).background(hexColor(0x55D187), RoundedCornerShape(5.dp))) {}
        }
    }
}

@Composable
private fun DashboardScene(phase: Int) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(BACKGROUND))) {
        Column(Modifier.padding(8.dp), verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
            repeat(CARD_ROWS) { row ->
                Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                    repeat(CARD_COLUMNS) { column ->
                        DashboardCard(row * CARD_COLUMNS + column, phase)
                    }
                }
            }
        }
    }
}

private fun runLayout(warmup: Int, samples: Int, backend: SdlRendererPreference) {
    val phase = mutableStateOf(0)
    execute(
        name = "layout",
        count = CARD_COLUMNS * CARD_ROWS,
        warmup = warmup,
        samples = samples,
        backend = backend,
        content = { DashboardScene(phase.value) },
        update = { frame, _ -> phase.value = frame },
        verify = { list ->
            val commands = flatten(list)
            check(commands.count { it is DrawCommand.DrawRoundRect } >= CARD_COLUMNS * CARD_ROWS) {
                "Dashboard did not emit card draws"
            }
        },
    )
}

private const val EFFECT_COLUMNS = 10
private const val EFFECT_ROWS = 8

@Composable
private fun EffectCard(index: Int, phase: Int) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .size(112.dp, 72.dp)
            .shadow(4.dp, shape)
            .background(cardColor(index), shape)
            .border(1.dp, hexColor(CARD_BORDER), shape)
            .alpha(if ((index + phase) % 5 == 0) 0.9f else 1f)
            .padding(8.dp),
        verticalArrangement = VerticalArrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .width(if ((index + phase) % 2 == 0) 52.dp else 36.dp)
                .height(8.dp)
                .background(accentColor(index), RoundedCornerShape(4.dp)),
        ) {}
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
            Box(Modifier.size(24.dp, 10.dp).background(accentColor(index + 1), RoundedCornerShape(5.dp))) {}
            Box(Modifier.size(16.dp, 10.dp).background(accentColor(index + 2), RoundedCornerShape(5.dp))) {}
        }
    }
}

@Composable
private fun EffectsScene(phase: Int) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(BACKGROUND))) {
        Column(Modifier.padding(12.dp), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            repeat(EFFECT_ROWS) { row ->
                Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                    repeat(EFFECT_COLUMNS) { column ->
                        EffectCard(row * EFFECT_COLUMNS + column, phase)
                    }
                }
            }
        }
    }
}

private fun runEffects(warmup: Int, samples: Int, backend: SdlRendererPreference) {
    val phase = mutableStateOf(0)
    execute(
        name = "effects",
        count = EFFECT_COLUMNS * EFFECT_ROWS,
        warmup = warmup,
        samples = samples,
        backend = backend,
        content = { EffectsScene(phase.value) },
        update = { frame, _ -> phase.value = frame },
        verify = { list ->
            val commands = flatten(list)
            check(commands.count { it is DrawCommand.DrawShadow } >= EFFECT_COLUMNS * EFFECT_ROWS) {
                "Effects scenario did not emit card shadows"
            }
        },
    )
}

private const val TEXT_COLUMNS = 4
private const val TEXT_ROWS = 20

@Composable
private fun TextCell(index: Int, phase: Int) {
    Column(Modifier.size(320.dp, 40.dp).padding(4.dp)) {
        Text(
            text = "Item $index - phase $phase",
            style = TextStyle(fontSize = 14.sp),
            color = hexColor(TEXT_PRIMARY),
        )
        Text(
            text = "Secondary row $index",
            style = TextStyle(fontSize = 12.sp),
            color = hexColor(TEXT_SECONDARY),
        )
    }
}

@Composable
private fun TextScene(phase: Int) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(BACKGROUND))) {
        Column {
            repeat(TEXT_ROWS) { row ->
                Row {
                    repeat(TEXT_COLUMNS) { column ->
                        TextCell(row * TEXT_COLUMNS + column, phase)
                    }
                }
            }
        }
    }
}

private fun runText(warmup: Int, samples: Int, backend: SdlRendererPreference) {
    val engine = benchmarkDesktopTextEngine() ?: error("Desktop text engine unavailable")
    val phase = mutableStateOf(0)
    try {
        execute(
            name = "text",
            count = TEXT_COLUMNS * TEXT_ROWS,
            warmup = warmup,
            samples = samples,
            backend = backend,
            engine = engine,
            content = { TextScene(phase.value) },
            update = { frame, _ -> phase.value = frame },
            verify = { list ->
                val commands = flatten(list)
                check(commands.count { it is DrawCommand.DrawText } >= TEXT_COLUMNS * TEXT_ROWS * 2) {
                    "Text scenario did not emit both labels per cell"
                }
            },
        )
    } finally {
        (engine as? AutoCloseable)?.close()
    }
}

private const val SHAPE_COUNT = 3000

private class Shape(val baseX: Float, val baseY: Float, val speedX: Float, val speedY: Float, val side: Float, val color: Color, val corner: Float, val circle: Boolean)

private class ShapeField(count: Int) {
    val shapes = Array(count) { index ->
        val random = Lcg(SEED + index * 31)
        val side = 8f + random.nextFloat() * 40f
        val baseX = random.nextFloat() * (WIDTH - side)
        val baseY = random.nextFloat() * (HEIGHT - side)
        val speedX = (random.nextFloat() * 2f - 1f) * 180f
        val speedY = (random.nextFloat() * 2f - 1f) * 180f
        val rgb = random.next()
        val corner = 4f + random.nextFloat() * 12f
        Shape(
            baseX = baseX,
            baseY = baseY,
            speedX = speedX,
            speedY = speedY,
            side = side,
            color = hexColor(rgb),
            corner = corner,
            circle = index % 4 == 0,
        )
    }
}

@Composable
private fun ShapesScene(field: ShapeField, phase: Int) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(BACKGROUND))) {
        Canvas(Modifier.fillMaxSize()) {
            val scale = density.density
            val seconds = phase / 60f
            for (shape in field.shapes) {
                val travelX = WIDTH - shape.side
                val travelY = HEIGHT - shape.side
                val x = ((shape.baseX + shape.speedX * seconds) % travelX + travelX) % travelX
                val y = ((shape.baseY + shape.speedY * seconds) % travelY + travelY) % travelY
                val rectangle = Rect(
                    x * scale,
                    y * scale,
                    (x + shape.side) * scale,
                    (y + shape.side) * scale,
                )
                if (shape.circle) {
                    drawCircle(
                        Offset((x + shape.side / 2f) * scale, (y + shape.side / 2f) * scale),
                        shape.side / 2f * scale,
                        shape.color,
                    )
                } else {
                    drawRoundRect(rectangle, shape.corner * scale, shape.color)
                }
            }
        }
    }
}

private fun runShapes(warmup: Int, samples: Int, backend: SdlRendererPreference) {
    val field = ShapeField(SHAPE_COUNT)
    val phase = mutableStateOf(0)
    execute(
        name = "shapes",
        count = SHAPE_COUNT,
        warmup = warmup,
        samples = samples,
        backend = backend,
        content = { ShapesScene(field, phase.value) },
        update = { frame, _ -> phase.value = frame },
        verify = { list ->
            val commands = flatten(list)
            check(commands.count { it is DrawCommand.DrawRoundRect || it is DrawCommand.DrawCircle } >= SHAPE_COUNT) {
                "Shapes scenario did not emit all shapes"
            }
        },
    )
}

private const val LAZY_COUNT = 10_000
private const val LAZY_ROW_HEIGHT = 48

@Composable
private fun LazyScene(state: LazyListState) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(BACKGROUND))) {
        LazyColumn(Modifier.fillMaxSize(), state = state) {
            items(LAZY_COUNT, key = { it }) { index ->
                Box(Modifier.fillMaxWidth().height(LAZY_ROW_HEIGHT.dp).padding(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(cardColor(index), RoundedCornerShape(8.dp))
                            .border(1.dp, hexColor(CARD_BORDER), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(72.dp, 8.dp).background(accentColor(index), RoundedCornerShape(4.dp))) {}
                        Text(
                            text = "Row $index",
                            style = TextStyle(fontSize = 14.sp),
                            color = hexColor(TEXT_PRIMARY),
                        )
                    }
                }
            }
        }
    }
}

private fun runLazy(warmup: Int, samples: Int, backend: SdlRendererPreference) {
    val engine = benchmarkDesktopTextEngine() ?: error("Desktop text engine unavailable")
    val state = LazyListState()
    try {
        execute(
            name = "lazy",
            count = LAZY_COUNT,
            warmup = warmup,
            samples = samples,
            backend = backend,
            engine = engine,
            content = { LazyScene(state) },
            update = { frame, density ->
                val scale = density.density
                val rowHeight = (LAZY_ROW_HEIGHT * scale).roundToInt()
                val viewport = (HEIGHT * scale).roundToInt()
                val maxOffset = (LAZY_COUNT * rowHeight - viewport).coerceAtLeast(1)
                val offset = ((frame * 4f * scale).roundToInt()) % maxOffset
                state.scrollToItem(offset / rowHeight, offset % rowHeight)
            },
            verify = { list ->
                val commands = flatten(list)
                check(commands.any { it is DrawCommand.DrawRoundRect }) { "Lazy list rendered no visible rows" }
                check(state.layoutInfo.visibleItems.isNotEmpty()) { "Lazy list has no visible items" }
                check(state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0) {
                    "Lazy scenario did not advance its scroll position"
                }
            },
        )
    } finally {
        (engine as? AutoCloseable)?.close()
    }
}

fun main(args: Array<String>) {
    require(args.size >= 3) { "Usage: ScenariosKt <layout|effects|text|shapes|lazy> <warmup> <samples> [count] [--backend=Metal]" }
    val scenario = args[0]
    val warmup = args[1].toInt()
    val samples = args[2].toInt()
    var backend = SdlRendererPreference.Metal
    var countOverride: Int? = null
    for (argument in args.drop(3)) {
        when {
            argument.startsWith("--backend=") -> {
                val value = argument.substringAfter('=')
                backend = SdlRendererPreference.entries.firstOrNull { it.name.equals(value, true) }
                    ?: error("Invalid backend: $value")
            }
            else -> countOverride = argument.toIntOrNull() ?: error("Invalid count: $argument")
        }
    }
    require(warmup >= 0 && samples > 0)
    if (countOverride != null) {
        // Counts are fixed per scenario so both frameworks execute identical geometry.
        error("Scenario counts are fixed; remove count argument: $countOverride")
    }
    when (scenario) {
        "layout" -> runLayout(warmup, samples, backend)
        "effects" -> runEffects(warmup, samples, backend)
        "text" -> runText(warmup, samples, backend)
        "shapes" -> runShapes(warmup, samples, backend)
        "lazy" -> runLazy(warmup, samples, backend)
        else -> error("Unknown scenario: $scenario")
    }
}
