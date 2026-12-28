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

package cn.enaium.compencil.benchmarks.graphicsmodifiers

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.BlurEffect
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.platform.sdl.SdlOffscreenWindow
import cn.enaium.compencil.platform.sdl.SdlRendererPreference
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.key
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.backdropBlur
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.blur
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.currentUiScope
import cn.enaium.compencil.ui.drawBehind
import cn.enaium.compencil.ui.drawWithCache
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.rotate
import cn.enaium.compencil.ui.scale
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.TimeSource

private const val DefaultCount = 64
private const val Width = 1280f
private const val Height = 800f
private const val TileWidth = 64f
private const val TileHeight = 44f
private const val Margin = 48f
private const val Seed = 42
private const val Background = 0xFF14181F.toInt()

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

private class TileField(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val angle = FloatArray(count)
    val colors = Array(count) { Color.Black }

    init {
        val random = Lcg(Seed)
        val spanX = Width - TileWidth - Margin * 2f
        val spanY = Height - TileHeight - Margin * 2f
        for (index in 0 until count) {
            x[index] = Margin + random.nextFloat() * spanX
            y[index] = Margin + random.nextFloat() * spanY
            angle[index] = random.nextFloat() * 2f * PI.toFloat()
            val rgb = random.next()
            colors[index] = Color.fromArgb(0xFF000000.toInt() or (rgb and 0xFFFFFF))
        }
    }
}

/**
 * One tile exercising the graphics modifier surface: animated layer transforms,
 * clip shapes, shadows, blur layers, backdrop blur, draw callbacks, and cached
 * draw content. Layout positions stay fixed so only draw-phase work changes.
 * Variants rotate modifier families so every path is covered without stacking
 * every effect on every node.
 */
@Composable
private fun GraphicsTile(field: TileField, index: Int, phase: () -> Float) {
    val variant = index % 8
    val layered = variant == 1 || variant == 2 || variant == 4 || variant == 6 || variant == 7
    val tileShape = RoundedCornerShape((if (variant % 2 == 0) 14f else 22f).dp)
    val elevation = if (variant == 7) 3.dp else 0.dp
    val layerFilter: ImageFilter? = if (variant == 6) BlurEffect(0.75.dp) else null
    val color = field.colors[index]
    val borderColor = Color.White.withAlpha(0.28f)
    val accent = Color.White.withAlpha(0.3f)
    val highlight = Color.White.withAlpha(0.22f)
    val overlay = Color.White.withAlpha(0.16f)

    var modifier = Modifier
        .offset(field.x[index].dp, field.y[index].dp)
        .size(TileWidth.dp, TileHeight.dp)
        .graphicsLayer {
            val p = (phase() + field.angle[index]) * 2f
            val c = cos(p)
            val s = sin(p)
            translationX = c * 30f
            translationY = s * 20f
            if (!layered) {
                rotationZ = s * 18f
                scaleX = 0.85f + c * 0.12f
                scaleY = 0.85f + s * 0.12f
            }
            alpha = when (variant) {
                1, 6 -> 0.55f + 0.45f * (0.5f + 0.5f * c)
                7 -> 0.55f + 0.45f * (0.5f + 0.5f * s)
                else -> 1f
            }
            shadowElevation = elevation
            filter = layerFilter
            if (variant == 1 || variant == 6 || variant == 7) {
                shape = tileShape
                clip = true
            }
        }
    when (variant) {
        1 -> Unit // Clipped by the graphics layer above.
        2 -> modifier = modifier.clip(tileShape).alpha(0.75f)
        3 -> modifier = modifier.shadow(4.dp, tileShape).rotate(6f)
        4 -> modifier = modifier.blur(0.75.dp).scale(0.95f)
        5 -> modifier = modifier.backdropBlur(2.dp)
        else -> Unit
    }
    modifier = modifier
        .background(color, tileShape)
        .border(1.dp, borderColor, tileShape)
        .drawBehind {
            val y = size.height - 6f
            drawRoundRect(
                rect = Rect(5f, y, size.width - 5f, y + 2f),
                cornerRadius = 1f,
                color = highlight,
            )
        }
        .drawWithCache {
            onDrawWithContent {
                drawContent()
                drawCircle(Offset(size.width - 10f, 10f), 3f, accent)
            }
        }
    if (variant == 3 || variant == 6) {
        modifier = modifier.drawWithContent {
            drawContent()
            drawLine(
                from = Offset(5f, 7f),
                to = Offset(size.width - 5f, 7f),
                color = overlay,
                width = 1f,
            )
        }
    }
    Box(modifier) {}
}

@Composable
private fun GraphicsField(field: TileField, phase: () -> Float) {
    Box(Modifier.fillMaxSize().background(Color.fromArgb(Background))) {
        for (index in 0 until field.count) {
            key(index) { GraphicsTile(field, index, phase) }
        }
    }
}

private fun collectCommands(command: DrawCommand, out: MutableList<DrawCommand>) {
    out.add(command)
    if (command is DrawCommand.DrawLayer) {
        for (child in command.content.commands) collectCommands(child, out)
    }
}

private fun verifyDisplayList(list: DisplayList, count: Int) {
    val commands = ArrayList<DrawCommand>()
    for (command in list.commands) collectCommands(command, commands)
    check(commands.count { it is DrawCommand.DrawRoundRect } >= count) { "Expected one background per tile" }
    check(commands.count { it is DrawCommand.DrawBorder } >= count) { "Expected one border per tile" }
    check(commands.any { it is DrawCommand.DrawCircle }) { "Expected cached draw content" }
    check(commands.any { it is DrawCommand.PushTransform }) { "Expected animated layer transforms" }
    if (count > 1) {
        check(commands.any { it is DrawCommand.DrawLayer }) { "Expected graphics layer commands" }
        check(commands.any { it is DrawCommand.PushClip }) { "Expected clip commands" }
    }
    if (count > 3) check(commands.any { it is DrawCommand.DrawShadow }) { "Expected shadow commands" }
    if (count > 5) check(commands.any { it is DrawCommand.DrawBackdropBlur }) { "Expected backdrop blur commands" }
    if (count > 6) check(commands.any { it is DrawCommand.DrawLine }) { "Expected drawWithContent output" }
}

/**
 * Offscreen render path: updates the draw-only phase, builds the display list
 * through [UiComposition.render], and submits it through the selected renderer.
 */
private fun headless(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference) {
    val field = TileField(count)
    var phase = 0f
    val frames = LongArray(samples)
    val updates = LongArray(samples)
    val builds = LongArray(samples)
    val draws = LongArray(samples)
    UiComposition().use { ui ->
        SdlOffscreenWindow(Width.toInt(), Height.toInt(), preference).use { surface ->
            ui.density = Density(surface.width / Width, 1f)
            ui.setContent {
                GraphicsField(field) { phase }
            }
            repeat(warmup) {
                phase += 1f / 60f
                ui.requestFrame()
                surface.draw(ui.render(surface.width, surface.height))
            }
            val initial = ui.render(surface.width, surface.height)
            verifyDisplayList(initial, count)
            val initialTransform = initial.commands.filterIsInstance<DrawCommand.PushTransform>().first().matrix
            phase += 1f / 60f
            ui.requestFrame()
            val next = ui.render(surface.width, surface.height)
            val nextTransform = next.commands.filterIsInstance<DrawCommand.PushTransform>().first().matrix
            check(initialTransform != nextTransform) { "Expected graphics layer transforms to animate" }
            for (index in 0 until samples) {
                val start = nanoTime()
                val updateStart = nanoTime()
                phase += 1f / 60f
                ui.requestFrame()
                updates[index] = nanoTime() - updateStart
                val buildStart = nanoTime()
                val list = ui.render(surface.width, surface.height)
                builds[index] = nanoTime() - buildStart
                val drawStart = nanoTime()
                surface.draw(list)
                draws[index] = nanoTime() - drawStart
                frames[index] = nanoTime() - start
            }
            surface.readPixels()
            println("configuration graphics-modifiers $count ${Width.toInt()} ${Height.toInt()} $Seed")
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

/**
 * Real-window path: frame callbacks drive the draw-only phase and the host
 * renders through the selected SDL backend. The callback interval is recorded
 * separately from the phase update work.
 */
private fun windowed(warmup: Int, samples: Int, count: Int, preference: SdlRendererPreference, unfocusedRefreshRate: Float) {
    val field = TileField(count)
    val intervals = LongArray(samples)
    val updates = LongArray(samples)
    var phase = 0f
    var previous = 0L
    var completed = false
    var failure: Throwable? = null
    val host = SdlApplication(preference, unfocusedRefreshRate = unfocusedRefreshRate)
    host.run(WindowConfig("Compencil $count graphics modifiers", Width.toInt(), Height.toInt(), resizable = false)) {
        val ui = currentUiScope.composition
        GraphicsField(field) { phase }
        LaunchedEffect(Unit) {
            try {
                val end = warmup + samples
                for (frame in 0..end + 1) {
                    withFrameNanos { now ->
                        val sample = if (frame in (warmup + 1)..end) frame - warmup - 1 else -1
                        val delta = if (previous == 0L) 0f else ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        if (sample >= 0 && previous != 0L) intervals[sample] = now - previous
                        previous = now
                        val start = nanoTime()
                        phase += delta
                        ui.requestFrame()
                        if (sample >= 0) updates[sample] = nanoTime() - start
                    }
                }
                completed = true
            } catch (error: Throwable) {
                failure = error
            } finally {
                host.requestExit()
            }
        }
    }
    failure?.let { throw it }
    check(completed) { "Window closed before the benchmark completed" }
    println("configuration graphics-modifiers $count ${Width.toInt()} ${Height.toInt()} $Seed")
    println("renderer ${host.activeRendererName}")
    for (index in 0 until samples) {
        println("sample_ns ${intervals[index]}")
        println("update_ns ${updates[index]}")
    }
}

fun main(args: Array<String>) {
    require(args.size >= 2) { "Usage: GraphicsModifiersKt <warmup> <samples> [headless] [count]" }
    val warmup = args[0].toInt()
    val samples = args[1].toInt()
    var headlessMode = false
    var count = DefaultCount
    var preference = SdlRendererPreference.Metal
    var unfocusedRefreshRate = 30f
    for (argument in args.drop(2)) {
        when {
            argument == "headless" -> headlessMode = true
            argument.startsWith("--backend=") -> {
                val value = argument.substringAfter('=')
                preference = SdlRendererPreference.entries.firstOrNull { it.name.equals(value, true) }
                    ?: error("Invalid backend: $value")
            }
            argument.startsWith("--unfocused=") -> {
                unfocusedRefreshRate = argument.substringAfter('=').toFloatOrNull()
                    ?: error("Invalid unfocused refresh rate: $argument")
            }
            else -> count = argument.toIntOrNull() ?: error("Invalid count: $argument")
        }
    }
    require(warmup >= 0 && samples > 0 && count > 0)
    if (headlessMode) {
        headless(warmup, samples, count, preference)
    } else {
        windowed(warmup, samples, count, preference, unfocusedRefreshRate)
    }
}
