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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand

/**
 * Rewrites every draw using a blend mode outside fixed-function state into an
 * isolated [DrawCommand.DrawLayer] carrying the original mode. GPU renderers
 * pre-render the content into a premultiplied texture, then composite that
 * texture with the custom blend pass. The rewrite preserves transforms,
 * clips, alpha stacks, and painter order because the replacement occupies the
 * original command's slot.
 */
internal fun DisplayList.isolateSoftwareBlends(): DisplayList {
    if (!requiresSoftwareBlend()) return this
    val rewritten = ArrayList<DrawCommand>(commands.size)
    for (command in commands) {
        when (command) {
            is DrawCommand.DrawLayer -> {
                val nested = command.content.isolateSoftwareBlends()
                if (command.blendMode.requiresSoftwareBlend()) {
                    val inner = command.copy(content = nested, blendMode = BlendMode.SrcOver)
                    rewritten.add(
                        DrawCommand.DrawLayer(
                            bounds = command.bounds,
                            content = DisplayList.fromCommands(listOf(inner)),
                            filter = null,
                            alpha = 1f,
                            blendMode = command.blendMode,
                        ),
                    )
                } else {
                    rewritten.add(command.copy(content = nested))
                }
            }
            is DrawCommand.DrawRect -> rewriteIfNeeded(command, command.blendMode, command.rect, rewritten)
            is DrawCommand.DrawRoundRect ->
                rewriteIfNeeded(command, command.blendMode, command.rect, rewritten)
            is DrawCommand.DrawCircle -> rewriteIfNeeded(
                command,
                command.blendMode,
                Rect(
                    command.center.x - command.radius,
                    command.center.y - command.radius,
                    command.center.x + command.radius,
                    command.center.y + command.radius,
                ),
                rewritten,
            )
            is DrawCommand.DrawPath -> rewriteIfNeeded(
                command,
                command.blendMode,
                command.path.bounds(),
                rewritten,
            )
            is DrawCommand.DrawLine -> rewriteIfNeeded(
                command,
                command.blendMode,
                Rect(
                    minOf(command.from.x, command.to.x) - command.width * 0.5f,
                    minOf(command.from.y, command.to.y) - command.width * 0.5f,
                    maxOf(command.from.x, command.to.x) + command.width * 0.5f,
                    maxOf(command.from.y, command.to.y) + command.width * 0.5f,
                ),
                rewritten,
            )
            is DrawCommand.DrawBorder -> rewriteIfNeeded(command, command.blendMode, command.rect, rewritten)
            is DrawCommand.DrawText -> {
                val layout = command.layout
                val left = command.origin.x + minOf(0, layout.lines.minOfOrNull { it.left } ?: 0).toFloat()
                val top = command.origin.y
                val right = command.origin.x + layout.width
                val bottom = command.origin.y + layout.height
                rewriteIfNeeded(
                    command,
                    command.blendMode,
                    Rect(left, top, right, bottom),
                    rewritten,
                )
            }
            is DrawCommand.DrawImage ->
                rewriteIfNeeded(command, command.blendMode, command.destination, rewritten)
            is DrawCommand.DrawExternalFrame ->
                rewriteIfNeeded(command, command.blendMode, command.destination, rewritten)
            is DrawCommand.DrawShadow -> {
                if (command.alpha <= 0f || command.color.isTransparent) {
                    // Software drawShadow returns without drawing; do not leave
                    // a non-fixed shadow command for the GPU encoder.
                } else if (!command.blendMode.requiresSoftwareBlend()) {
                    rewritten.add(command)
                } else {
                    // DrawShadow lowers to five rounded passes; isolate each
                    // pass so the non-separable mode is applied in the same
                    // order and per-layer overlap as the software reference.
                    for (layer in 5 downTo 1) {
                        val fraction = layer / 6f
                        val inflate = command.spread + command.blurRadius * fraction
                        val weight = (command.alpha * (1f - fraction) * 0.35f).coerceIn(0f, 1f)
                        if (weight <= 0f) continue
                        val layerRect = command.rect
                            .inflate(inflate, inflate)
                            .translate(command.offsetX, command.offsetY)
                        val corners = command.cornerRadius
                        val radii = CornerRadius(
                            corners.topLeft + inflate,
                            corners.topRight + inflate,
                            corners.bottomRight + inflate,
                            corners.bottomLeft + inflate,
                        )
                        val source = DrawCommand.DrawRoundRect(
                            layerRect,
                            radii,
                            Brush.Solid(command.color),
                            weight,
                            BlendMode.SrcOver,
                        )
                        rewritten.add(
                            DrawCommand.DrawLayer(
                                bounds = layerRect,
                                content = DisplayList.fromCommands(listOf(source)),
                                blendMode = command.blendMode,
                            ),
                        )
                    }
                }
            }
            else -> rewritten.add(command)
        }
    }
    return DisplayList.fromCommands(rewritten)
}

private fun rewriteIfNeeded(
    command: DrawCommand,
    blendMode: BlendMode,
    bounds: Rect,
    destination: MutableList<DrawCommand>,
) {
    if (!blendMode.requiresSoftwareBlend()) {
        destination.add(command)
        return
    }
    val source = when (command) {
        is DrawCommand.DrawRect -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawRoundRect -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawCircle -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawPath -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawLine -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawBorder -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawText -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawImage -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawExternalFrame -> command.copy(blendMode = BlendMode.SrcOver)
        is DrawCommand.DrawShadow -> command.copy(blendMode = BlendMode.SrcOver)
        else -> error("Unsupported non-separable draw command: $command")
    }
    destination.add(
        DrawCommand.DrawLayer(
            bounds = bounds,
            content = DisplayList.fromCommands(listOf(source)),
            filter = null,
            alpha = 1f,
            blendMode = blendMode,
        ),
    )
}
