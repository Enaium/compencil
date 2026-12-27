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

import cn.enaium.compencil.geometry.Color
import kotlin.concurrent.Volatile

/**
 * Rewrites a display list for a [ColorFilter.Tint] with [BlendMode.SrcIn]:
 * every source color is replaced by [tint] while its source alpha is kept.
 *
 * Returns null when the list contains commands that cannot be tinted this way
 * (bitmap images, procedural shader brushes, backdrop blurs, filtered sublayers,
 * or color glyph masks). Callers should then use the CPU filter path.
 */
private data class TintCacheEntry(
    val source: DisplayList,
    val tint: Color,
    val result: DisplayList?,
)

@Volatile
private var tintCacheEntry: TintCacheEntry? = null

fun DisplayList.tintSrcIn(tint: Color): DisplayList? {
    tintCacheEntry?.let { cached ->
        if (cached.source === this && cached.tint == tint) return cached.result
    }
    val out = ArrayList<DrawCommand>(commands.size)
    fun tintColor(source: Color): Color = tint.withAlpha(
        ((tint.alpha * source.alpha + 127) / 255).coerceIn(0, 255),
    )
    fun tintBrush(brush: Brush): Brush? = when (brush) {
        is Brush.Solid -> Brush.Solid(tintColor(brush.color))
        is Brush.Linear -> Brush.Linear(
            brush.start, brush.end, brush.colors.map(::tintColor), brush.stops, brush.tileMode,
        )
        is Brush.Radial -> Brush.Radial(
            brush.center, brush.radius, brush.colors.map(::tintColor), brush.stops, brush.tileMode,
        )
        is Brush.Sweep -> Brush.Sweep(
            brush.center, brush.colors.map(::tintColor), brush.stops, brush.startAngleDegrees, brush.tileMode,
        )
        is Brush.Shader -> null
    }
    for (command in commands) {
        val next = when (command) {
            is DrawCommand.DrawRect -> tintBrush(command.brush)?.let { command.copy(brush = it) }
            is DrawCommand.DrawRoundRect -> tintBrush(command.brush)?.let { command.copy(brush = it) }
            is DrawCommand.DrawCircle -> tintBrush(command.brush)?.let { command.copy(brush = it) }
            is DrawCommand.DrawPath -> tintBrush(command.brush)?.let { command.copy(brush = it) }
            is DrawCommand.DrawLine -> command.copy(color = tintColor(command.color))
            is DrawCommand.DrawBorder -> command.copy(color = tintColor(command.color))
            is DrawCommand.DrawShadow -> command.copy(color = tintColor(command.color))
            is DrawCommand.DrawText ->
                if (command.layout.colorMask != null) null
                else command.copy(color = tintColor(command.color))
            is DrawCommand.DrawImage -> null
            is DrawCommand.DrawExternalFrame -> null
            is DrawCommand.DrawBackdropBlur -> null
            is DrawCommand.DrawLayer ->
                if (command.filter != null) null
                else command.content.tintSrcIn(tint)?.let { command.copy(content = it) }
            is DrawCommand.PushClip, is DrawCommand.PushClipPath, is DrawCommand.PushTransform,
            is DrawCommand.PushAlpha, DrawCommand.PopClip, DrawCommand.PopTransform,
            DrawCommand.PopAlpha,
            -> command
        } ?: run {
            tintCacheEntry = TintCacheEntry(this, tint, null)
            return null
        }
        out.add(next)
    }
    val result = DisplayList(out)
    tintCacheEntry = TintCacheEntry(this, tint, result)
    return result
}
