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
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.text.TextLayout

enum class FilterQuality {
    None,
    Low,
    Medium,
    High,
    Nearest,
    Bilinear,
    ;

    /** Renderers without mipmaps use linear sampling for every non-None tier. */
    val isLinear: Boolean get() = this == Low || this == Medium || this == High || this == Bilinear
}

/** A single immutable drawing instruction. */
sealed interface DrawCommand {

    data class DrawRect(
        val rect: Rect,
        val brush: Brush,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawRoundRect(
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val brush: Brush,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawCircle(
        val center: Offset,
        val radius: Float,
        val brush: Brush,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawPath(
        val path: Path,
        val brush: Brush,
        val alpha: Float = 1f,
        val fillType: PathFillType = PathFillType.NonZero,
    ) : DrawCommand

    data class DrawLine(
        val from: Offset,
        val to: Offset,
        val color: Color,
        val width: Float = 1f,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawBorder(
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val color: Color,
        val width: Float = 1f,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawText(
        val origin: Offset,
        val layout: TextLayout,
        val color: Color,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class DrawImage(
        val image: ImageBitmap,
        val source: Rect? = null,
        val destination: Rect,
        val alpha: Float = 1f,
        val filterQuality: FilterQuality = FilterQuality.Bilinear,
    ) : DrawCommand

    data class DrawShadow(
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val color: Color,
        val blurRadius: Float,
        val spread: Float = 0f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
        val alpha: Float = 1f,
    ) : DrawCommand

    data class PushClip(
        val rect: Rect,
        val cornerRadius: CornerRadius = CornerRadius.Zero,
    ) : DrawCommand

    /** Clips child commands to an arbitrary path. */
    data class PushClipPath(
        val path: Path,
        val fillType: PathFillType = PathFillType.NonZero,
    ) : DrawCommand

    data object PopClip : DrawCommand

    data class PushTransform(val matrix: Matrix) : DrawCommand

    data object PopTransform : DrawCommand

    data class PushAlpha(val alpha: Float) : DrawCommand

    data object PopAlpha : DrawCommand

    /** An offscreen layer: [content] is composited through [filter] and [alpha]. */
    data class DrawLayer(
        val bounds: Rect,
        val content: DisplayList,
        val filter: ImageFilter? = null,
        val alpha: Float = 1f,
    ) : DrawCommand
}

/**
 * An immutable, retained list of drawing instructions.
 */
class DisplayList internal constructor(
    val commands: List<DrawCommand>,
) {

    val isEmpty: Boolean get() = commands.isEmpty()

    companion object {
        val Empty = DisplayList(emptyList())
    }
}

/**
 * Collects drawing instructions. The UI layer owns one builder and reuses it
 * every frame to avoid allocations.
 */
class DisplayListBuilder {

    private val commands = ArrayList<DrawCommand>(128)

    private var clipDepth = 0

    private var transformDepth = 0

    private var alphaDepth = 0

    fun clear(): DisplayListBuilder {
        commands.clear()
        clipDepth = 0
        transformDepth = 0
        alphaDepth = 0
        return this
    }

    fun build(): DisplayList = if (commands.isEmpty()) DisplayList.Empty else DisplayList(commands.toList())

    fun drawRect(rect: Rect, brush: Brush, alpha: Float = 1f) {
        if (alpha > 0f && rect.width > 0f && rect.height > 0f) {
            commands.add(DrawCommand.DrawRect(rect, brush, alpha.coerceIn(0f, 1f)))
        }
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: CornerRadius,
        brush: Brush,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0f || rect.width <= 0f || rect.height <= 0f) return
        if (cornerRadius.isZero) {
            drawRect(rect, brush, alpha)
        } else {
            commands.add(DrawCommand.DrawRoundRect(rect, cornerRadius, brush, alpha.coerceIn(0f, 1f)))
        }
    }

    fun drawCircle(center: Offset, radius: Float, brush: Brush, alpha: Float = 1f) {
        if (alpha <= 0f || radius <= 0f) return
        commands.add(DrawCommand.DrawCircle(center, radius, brush, alpha.coerceIn(0f, 1f)))
    }

    fun drawPath(
        path: Path,
        brush: Brush,
        alpha: Float = 1f,
        fillType: PathFillType = PathFillType.NonZero,
    ) {
        if (alpha <= 0f || path.isEmpty) return
        commands.add(DrawCommand.DrawPath(path, brush, alpha.coerceIn(0f, 1f), fillType))
    }

    fun drawLine(
        from: Offset,
        to: Offset,
        color: Color,
        width: Float = 1f,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0f || width <= 0f) return
        commands.add(DrawCommand.DrawLine(from, to, color, width, alpha.coerceIn(0f, 1f)))
    }

    fun drawBorder(
        rect: Rect,
        cornerRadius: CornerRadius,
        color: Color,
        width: Float = 1f,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0f || width <= 0f || rect.width <= 0f || rect.height <= 0f) return
        commands.add(DrawCommand.DrawBorder(rect, cornerRadius, color, width, alpha.coerceIn(0f, 1f)))
    }

    fun drawText(
        origin: Offset,
        layout: TextLayout,
        color: Color,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0f || layout.isEmpty) return
        commands.add(DrawCommand.DrawText(origin, layout, color, alpha.coerceIn(0f, 1f)))
    }

    fun drawImage(
        image: ImageBitmap,
        destination: Rect,
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
    ) {
        if (alpha <= 0f || destination.width <= 0f || destination.height <= 0f) return
        commands.add(DrawCommand.DrawImage(image, source, destination, alpha.coerceIn(0f, 1f), filterQuality))
    }

    fun drawLayer(
        bounds: Rect,
        content: DisplayList,
        filter: ImageFilter? = null,
        alpha: Float = 1f,
    ) {
        if (content.isEmpty || alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        commands.add(DrawCommand.DrawLayer(bounds, content, filter, alpha.coerceIn(0f, 1f)))
    }

    fun drawShadow(
        rect: Rect,
        cornerRadius: CornerRadius,
        color: Color,
        blurRadius: Float,
        spread: Float = 0f,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0f || rect.width <= 0f || rect.height <= 0f) return
        commands.add(
            DrawCommand.DrawShadow(
                rect, cornerRadius, color, blurRadius, spread, offsetX, offsetY, alpha.coerceIn(0f, 1f),
            ),
        )
    }

    fun pushClip(rect: Rect, cornerRadius: CornerRadius = CornerRadius.Zero) {
        if (rect.width <= 0f || rect.height <= 0f) return
        commands.add(DrawCommand.PushClip(rect, cornerRadius))
        clipDepth++
    }

    fun pushClipPath(path: Path, fillType: PathFillType = PathFillType.NonZero) {
        if (path.isEmpty) return
        commands.add(DrawCommand.PushClipPath(path, fillType))
        clipDepth++
    }

    fun popClip() {
        if (clipDepth == 0) return
        clipDepth--
        commands.add(DrawCommand.PopClip)
    }

    fun pushTransform(matrix: Matrix) {
        if (matrix.isIdentity) return
        commands.add(DrawCommand.PushTransform(matrix))
        transformDepth++
    }

    fun popTransform() {
        if (transformDepth == 0) return
        transformDepth--
        commands.add(DrawCommand.PopTransform)
    }

    fun pushAlpha(alpha: Float) {
        if (alpha >= 1f) return
        commands.add(DrawCommand.PushAlpha(alpha.coerceIn(0f, 1f)))
        alphaDepth++
    }

    fun popAlpha() {
        if (alphaDepth == 0) return
        alphaDepth--
        commands.add(DrawCommand.PopAlpha)
    }
}
