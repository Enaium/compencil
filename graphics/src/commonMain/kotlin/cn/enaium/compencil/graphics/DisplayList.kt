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
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawRoundRect(
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val brush: Brush,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawCircle(
        val center: Offset,
        val radius: Float,
        val brush: Brush,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawPath(
        val path: Path,
        val brush: Brush,
        val alpha: Float = 1f,
        val fillType: PathFillType = PathFillType.NonZero,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawLine(
        val from: Offset,
        val to: Offset,
        val color: Color,
        val width: Float = 1f,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawBorder(
        val rect: Rect,
        val cornerRadius: CornerRadius,
        val color: Color,
        val width: Float = 1f,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawText(
        val origin: Offset,
        val layout: TextLayout,
        val color: Color,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    data class DrawImage(
        val image: ImageBitmap,
        val source: Rect? = null,
        val destination: Rect,
        val alpha: Float = 1f,
        val filterQuality: FilterQuality = FilterQuality.Bilinear,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand

    /**
     * Draws an externally rendered frame directly from its GPU or CPU resource.
     *
     * Renderers must prefer the native handle (for example an OpenGL texture)
     * over any CPU readback or bitmap conversion.
     */
    data class DrawExternalFrame(
        val frame: ExternalFrame,
        val source: Rect? = null,
        val destination: Rect,
        val alpha: Float = 1f,
        val filterQuality: FilterQuality = FilterQuality.Bilinear,
        val blendMode: BlendMode = BlendMode.SrcOver,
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
        val blendMode: BlendMode = BlendMode.SrcOver,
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

    /** Blurs the pixels already rendered inside [bounds]. */
    data class DrawBackdropBlur(
        val bounds: Rect,
        val sigmaX: Float,
        val sigmaY: Float = sigmaX,
        val tileMode: TileMode = TileMode.Clamp,
    ) : DrawCommand

    /** An offscreen layer: [content] is composited through [filter], [alpha], and [blendMode]. */
    data class DrawLayer(
        val bounds: Rect,
        val content: DisplayList,
        val filter: ImageFilter? = null,
        val alpha: Float = 1f,
        val blendMode: BlendMode = BlendMode.SrcOver,
    ) : DrawCommand
}

/**
 * A compact, immutable batch of solid axis-aligned rectangles.
 *
 * A pure solid-rect display list stores its geometry in primitive arrays and
 * materializes [DrawCommand.DrawRect] wrappers only when a consumer asks for
 * the generic command list. Renderers with a specialized rect pipeline can
 * consume the arrays directly, avoiding thousands of temporary Rect, Brush and
 * command objects per frame.
 */
class SolidRectData internal constructor(
    val bounds: FloatArray,
    val colors: IntArray,
    val count: Int,
)

private class SolidRectCommands(private val data: SolidRectData) : AbstractList<DrawCommand>(), RandomAccess {
    override val size: Int get() = data.count
    override fun get(index: Int): DrawCommand {
        val at = index * 4
        return DrawCommand.DrawRect(
            Rect(data.bounds[at], data.bounds[at + 1], data.bounds[at + 2], data.bounds[at + 3]),
            Brush.Solid(Color.fromArgb(data.colors[index])),
        )
    }
}

/**
 * An immutable, retained list of drawing instructions.
 */
class DisplayList internal constructor(
    val commands: List<DrawCommand>,
    val solidRects: SolidRectData? = null,
) {

    val isEmpty: Boolean get() = commands.isEmpty() && solidRects == null

    /** Returns an equivalent list whose commands are translated by the given delta. */
    fun translated(dx: Float, dy: Float): DisplayList = transformed(Matrix.translation(dx, dy))

    /** Drops backdrop blur commands when a list is rasterized into a local layer. */
    fun withoutBackdropBlur(): DisplayList =
        if (commands.none { it is DrawCommand.DrawBackdropBlur }) this
        else DisplayList(commands.filterNot { it is DrawCommand.DrawBackdropBlur })

    /** Returns an equivalent list whose commands are transformed by [matrix]. */
    fun transformed(matrix: Matrix): DisplayList {
        if (matrix.isIdentity || isEmpty) return this
        val out = ArrayList<DrawCommand>(commands.size + 2)
        out.add(DrawCommand.PushTransform(matrix))
        out.addAll(commands)
        out.add(DrawCommand.PopTransform)
        return DisplayList(out)
    }

    companion object {
        val Empty = DisplayList(emptyList())

        /** Wraps an ordered command list, for renderers that rewrite or partition a frame. */
        fun fromCommands(commands: List<DrawCommand>): DisplayList =
            if (commands.isEmpty()) Empty else DisplayList(commands)
    }
}

/**
 * Collects drawing instructions. The UI layer owns one builder and reuses it
 * every frame to avoid allocations.
 */
class DisplayListBuilder {

    private val commands = ArrayList<DrawCommand>(128)
    private var solidBounds = FloatArray(512)
    private var solidColors = IntArray(128)
    private var solidCount = 0
    private var compact = true

    private var clipDepth = 0

    private var transformDepth = 0

    private var alphaDepth = 0

    fun clear(): DisplayListBuilder {
        commands.clear()
        solidCount = 0
        compact = true
        clipDepth = 0
        transformDepth = 0
        alphaDepth = 0
        return this
    }

    fun build(): DisplayList {
        if (compact && solidCount > 0) {
            val data = SolidRectData(
                solidBounds.copyOf(solidCount * 4),
                solidColors.copyOf(solidCount),
                solidCount,
            )
            return DisplayList(SolidRectCommands(data), data)
        }
        return if (commands.isEmpty()) DisplayList.Empty else DisplayList(commands.toList())
    }

    private fun Brush.isInvisible(): Boolean = this is Brush.Solid && color.isTransparent

    private fun addSolid(rect: Rect, color: Color) {
        val required = solidCount * 4 + 4
        if (solidBounds.size < required) solidBounds = solidBounds.copyOf(maxOf(required, solidBounds.size * 2))
        if (solidColors.size <= solidCount) solidColors = solidColors.copyOf(maxOf(solidCount + 1, solidColors.size * 2))
        val at = solidCount * 4
        solidBounds[at] = rect.left
        solidBounds[at + 1] = rect.top
        solidBounds[at + 2] = rect.right
        solidBounds[at + 3] = rect.bottom
        solidColors[solidCount] = color.toArgb()
        solidCount++
    }

    /** Materializes buffered solid rects before an ordered non-rect command is appended. */
    private fun endCompact() {
        if (!compact) return
        if (solidCount > 0) {
            for (index in 0 until solidCount) {
                val at = index * 4
                commands.add(DrawCommand.DrawRect(
                    Rect(solidBounds[at], solidBounds[at + 1], solidBounds[at + 2], solidBounds[at + 3]),
                    Brush.Solid(Color.fromArgb(solidColors[index])),
                ))
            }
            solidCount = 0
        }
        compact = false
    }

    fun drawRect(
        rect: Rect,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (rect.width <= 0f || rect.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        if (blendMode == BlendMode.SrcOver && brush.isInvisible()) return
        if (compact && alpha == 1f && blendMode == BlendMode.SrcOver && brush is Brush.Solid) {
            addSolid(rect, brush.color)
        } else {
            endCompact()
            commands.add(DrawCommand.DrawRect(rect, brush, alpha.coerceIn(0f, 1f), blendMode))
        }
    }

    fun drawRect(
        rect: Rect,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (rect.width <= 0f || rect.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        if (blendMode == BlendMode.SrcOver && color.isTransparent) return
        if (compact && alpha == 1f && blendMode == BlendMode.SrcOver) {
            addSolid(rect, color)
        } else {
            endCompact()
            commands.add(DrawCommand.DrawRect(rect, Brush.Solid(color), alpha.coerceIn(0f, 1f), blendMode))
        }
    }

    fun drawRoundRect(
        rect: Rect,
        cornerRadius: CornerRadius,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (rect.width <= 0f || rect.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        if (blendMode == BlendMode.SrcOver && brush.isInvisible()) return
        if (cornerRadius.isZero) {
            drawRect(rect, brush, alpha, blendMode)
        } else {
            endCompact()
            commands.add(
                DrawCommand.DrawRoundRect(rect, cornerRadius, brush, alpha.coerceIn(0f, 1f), blendMode),
            )
        }
    }

    fun drawCircle(
        center: Offset,
        radius: Float,
        brush: Brush,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || radius <= 0f) return
        endCompact()
        commands.add(DrawCommand.DrawCircle(center, radius, brush, alpha.coerceIn(0f, 1f), blendMode))
    }

    fun drawPath(
        path: Path,
        brush: Brush,
        alpha: Float = 1f,
        fillType: PathFillType = PathFillType.NonZero,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || path.isEmpty) return
        endCompact()
        commands.add(DrawCommand.DrawPath(path, brush, alpha.coerceIn(0f, 1f), fillType, blendMode))
    }

    fun drawLine(
        from: Offset,
        to: Offset,
        color: Color,
        width: Float = 1f,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || width <= 0f) return
        endCompact()
        commands.add(DrawCommand.DrawLine(from, to, color, width, alpha.coerceIn(0f, 1f), blendMode))
    }

    fun drawBorder(
        rect: Rect,
        cornerRadius: CornerRadius,
        color: Color,
        width: Float = 1f,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (width <= 0f || rect.width <= 0f || rect.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        if (blendMode == BlendMode.SrcOver && color.isTransparent) return
        endCompact()
        commands.add(DrawCommand.DrawBorder(rect, cornerRadius, color, width, alpha.coerceIn(0f, 1f), blendMode))
    }

    fun drawText(
        origin: Offset,
        layout: TextLayout,
        color: Color,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || layout.isEmpty) return
        endCompact()
        commands.add(DrawCommand.DrawText(origin, layout, color, alpha.coerceIn(0f, 1f), blendMode))
    }

    fun drawImage(
        image: ImageBitmap,
        destination: Rect,
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (destination.width <= 0f || destination.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        endCompact()
        commands.add(
            DrawCommand.DrawImage(image, source, destination, alpha.coerceIn(0f, 1f), filterQuality, blendMode),
        )
    }

    fun drawExternalFrame(
        frame: ExternalFrame,
        destination: Rect,
        source: Rect? = null,
        alpha: Float = 1f,
        filterQuality: FilterQuality = FilterQuality.Bilinear,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (destination.width <= 0f || destination.height <= 0f) return
        if (alpha <= 0f && blendMode == BlendMode.SrcOver) return
        endCompact()
        commands.add(
            DrawCommand.DrawExternalFrame(
                frame,
                source,
                destination,
                alpha.coerceIn(0f, 1f),
                filterQuality,
                blendMode,
            ),
        )
    }

    fun drawBackdropBlur(
        bounds: Rect,
        sigmaX: Float,
        sigmaY: Float = sigmaX,
        tileMode: TileMode = TileMode.Clamp,
    ) {
        if (sigmaX <= 0f && sigmaY <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        endCompact()
        commands.add(DrawCommand.DrawBackdropBlur(bounds, sigmaX.coerceAtLeast(0f), sigmaY.coerceAtLeast(0f), tileMode))
    }

    fun drawLayer(
        bounds: Rect,
        content: DisplayList,
        filter: ImageFilter? = null,
        alpha: Float = 1f,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (content.isEmpty || alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        endCompact()
        commands.add(DrawCommand.DrawLayer(bounds, content, filter, alpha.coerceIn(0f, 1f), blendMode))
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
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        if (alpha <= 0f || rect.width <= 0f || rect.height <= 0f) return
        endCompact()
        commands.add(
            DrawCommand.DrawShadow(
                rect, cornerRadius, color, blurRadius, spread, offsetX, offsetY, alpha.coerceIn(0f, 1f), blendMode,
            ),
        )
    }

    fun pushClip(rect: Rect, cornerRadius: CornerRadius = CornerRadius.Zero) {
        if (rect.width <= 0f || rect.height <= 0f) return
        endCompact()
        commands.add(DrawCommand.PushClip(rect, cornerRadius))
        clipDepth++
    }

    fun pushClipPath(path: Path, fillType: PathFillType = PathFillType.NonZero) {
        if (path.isEmpty) return
        endCompact()
        commands.add(DrawCommand.PushClipPath(path, fillType))
        clipDepth++
    }

    fun popClip() {
        if (clipDepth == 0) return
        endCompact()
        clipDepth--
        commands.add(DrawCommand.PopClip)
    }

    fun pushTransform(matrix: Matrix) {
        if (matrix.isIdentity) return
        endCompact()
        commands.add(DrawCommand.PushTransform(matrix))
        transformDepth++
    }

    fun popTransform() {
        if (transformDepth == 0) return
        endCompact()
        transformDepth--
        commands.add(DrawCommand.PopTransform)
    }

    /** Appends an existing display list, optionally fading its single-content output. */
    fun append(list: DisplayList, alpha: Float = 1f) {
        if (list.isEmpty || alpha <= 0f) return
        endCompact()
        val fade = alpha < 1f
        if (fade) commands.add(DrawCommand.PushAlpha(alpha.coerceIn(0f, 1f)))
        commands.addAll(list.commands)
        if (fade) commands.add(DrawCommand.PopAlpha)
    }

    fun pushAlpha(alpha: Float) {
        if (alpha >= 1f) return
        endCompact()
        commands.add(DrawCommand.PushAlpha(alpha.coerceIn(0f, 1f)))
        alphaDepth++
    }

    fun popAlpha() {
        if (alphaDepth == 0) return
        endCompact()
        alphaDepth--
        commands.add(DrawCommand.PopAlpha)
    }
}
