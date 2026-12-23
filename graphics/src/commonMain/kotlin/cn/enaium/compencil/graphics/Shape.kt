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

import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size

/** A geometric outline in pixels. */
sealed interface Outline {

    val bounds: Rect

    data class Rectangle(val rect: Rect) : Outline {
        override val bounds: Rect get() = rect
    }

    data class RoundedRectangle(
        val rect: Rect,
        val cornerRadius: CornerRadius,
    ) : Outline {
        override val bounds: Rect get() = rect
    }

    data class Arbitrary(val path: Path) : Outline {
        override val bounds: Rect get() = path.bounds()
    }
}

/** A shape that can create an [Outline] for a given size. */
interface Shape {

    fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        density: Density = Density.Default,
    ): Outline
}

object RectangleShape : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
}

object CircleShape : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val diameter = minOf(size.width, size.height)
        val left = (size.width - diameter) * 0.5f
        val top = (size.height - diameter) * 0.5f
        return Outline.RoundedRectangle(
            Rect(left, top, left + diameter, top + diameter),
            CornerRadius.all(diameter * 0.5f),
        )
    }
}

/** A corner size that can be absolute or proportional to the shape's short side. */
sealed interface CornerSize {

    fun toPx(shapeSize: Size, density: Density): Float

    data class Absolute(val size: Dp) : CornerSize {
        override fun toPx(shapeSize: Size, density: Density): Float = with(density) { size.toPx() }
    }

    data class Percent(val percent: Int) : CornerSize {
        override fun toPx(shapeSize: Size, density: Density): Float =
            minOf(shapeSize.width, shapeSize.height) * percent / 100f
    }

    data class Pixels(val size: Float) : CornerSize {
        override fun toPx(shapeSize: Size, density: Density): Float = size
    }
}

fun CornerSize(size: Dp): CornerSize = CornerSize.Absolute(size)

fun CornerSize(size: Float): CornerSize = CornerSize.Pixels(size)

fun CornerSize(percent: Int): CornerSize = CornerSize.Percent(percent)

val ZeroCornerSize: CornerSize = CornerSize(Dp.Zero)

/** A shape with independently sized corners. */
class RoundedCornerShape(
    val topStart: CornerSize,
    val topEnd: CornerSize,
    val bottomEnd: CornerSize,
    val bottomStart: CornerSize,
) : Shape {

    fun copy(
        topStart: CornerSize = this.topStart,
        topEnd: CornerSize = this.topEnd,
        bottomEnd: CornerSize = this.bottomEnd,
        bottomStart: CornerSize = this.bottomStart,
    ): RoundedCornerShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    fun copy(all: CornerSize): RoundedCornerShape = copy(all, all, all, all)

    override fun equals(other: Any?): Boolean =
        other is RoundedCornerShape &&
            topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return result
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val topLeft = if (layoutDirection.isRtl) topEnd else topStart
        val topRight = if (layoutDirection.isRtl) topStart else topEnd
        val bottomLeft = if (layoutDirection.isRtl) bottomEnd else bottomStart
        val bottomRight = if (layoutDirection.isRtl) bottomStart else bottomEnd
        return Outline.RoundedRectangle(
            Rect(0f, 0f, size.width, size.height),
            CornerRadius(
                topLeft.toPx(size, density),
                topRight.toPx(size, density),
                bottomRight.toPx(size, density),
                bottomLeft.toPx(size, density),
            ),
        )
    }
}

fun RoundedCornerShape(corner: CornerSize): RoundedCornerShape =
    RoundedCornerShape(corner, corner, corner, corner)

fun RoundedCornerShape(size: Dp): RoundedCornerShape = RoundedCornerShape(CornerSize(size))

fun RoundedCornerShape(size: Float): RoundedCornerShape = RoundedCornerShape(CornerSize(size))

fun RoundedCornerShape(percent: Int): RoundedCornerShape = RoundedCornerShape(CornerSize(percent))

fun RoundedCornerShape(
    topStart: Dp = Dp.Zero,
    topEnd: Dp = Dp.Zero,
    bottomEnd: Dp = Dp.Zero,
    bottomStart: Dp = Dp.Zero,
): RoundedCornerShape = RoundedCornerShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
)

fun RoundedCornerShape(
    topStart: Float = 0f,
    topEnd: Float = 0f,
    bottomEnd: Float = 0f,
    bottomStart: Float = 0f,
): RoundedCornerShape = RoundedCornerShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
)

fun RoundedCornerShape(
    topStartPercent: Int = 0,
    topEndPercent: Int = 0,
    bottomEndPercent: Int = 0,
    bottomStartPercent: Int = 0,
): RoundedCornerShape = RoundedCornerShape(
    CornerSize(topStartPercent),
    CornerSize(topEndPercent),
    CornerSize(bottomEndPercent),
    CornerSize(bottomStartPercent),
)

/** A shape with independently cut corners. */
class CutCornerShape(
    val topStart: CornerSize,
    val topEnd: CornerSize,
    val bottomEnd: CornerSize,
    val bottomStart: CornerSize,
) : Shape {

    fun copy(
        topStart: CornerSize = this.topStart,
        topEnd: CornerSize = this.topEnd,
        bottomEnd: CornerSize = this.bottomEnd,
        bottomStart: CornerSize = this.bottomStart,
    ): CutCornerShape = CutCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    fun copy(all: CornerSize): CutCornerShape = copy(all, all, all, all)

    override fun equals(other: Any?): Boolean =
        other is CutCornerShape &&
            topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        return result
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val topLeft = (if (layoutDirection.isRtl) topEnd else topStart).toPx(size, density)
        val topRight = (if (layoutDirection.isRtl) topStart else topEnd).toPx(size, density)
        val bottomLeft = (if (layoutDirection.isRtl) bottomEnd else bottomStart).toPx(size, density)
        val bottomRight = (if (layoutDirection.isRtl) bottomStart else bottomEnd).toPx(size, density)
        val width = size.width
        val height = size.height
        val path = Path().apply {
            moveTo(topLeft, 0f)
            lineTo(width - topRight, 0f)
            lineTo(width, topRight)
            lineTo(width, height - bottomRight)
            lineTo(width - bottomRight, height)
            lineTo(bottomLeft, height)
            lineTo(0f, height - bottomLeft)
            lineTo(0f, topLeft)
            close()
        }
        return Outline.Arbitrary(path)
    }
}

fun CutCornerShape(corner: CornerSize): CutCornerShape =
    CutCornerShape(corner, corner, corner, corner)

fun CutCornerShape(size: Dp): CutCornerShape = CutCornerShape(CornerSize(size))

fun CutCornerShape(size: Float): CutCornerShape = CutCornerShape(CornerSize(size))

fun CutCornerShape(percent: Int): CutCornerShape = CutCornerShape(CornerSize(percent))

fun CutCornerShape(
    topStart: Dp = Dp.Zero,
    topEnd: Dp = Dp.Zero,
    bottomEnd: Dp = Dp.Zero,
    bottomStart: Dp = Dp.Zero,
): CutCornerShape = CutCornerShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
)

fun CutCornerShape(
    topStart: Float = 0f,
    topEnd: Float = 0f,
    bottomEnd: Float = 0f,
    bottomStart: Float = 0f,
): CutCornerShape = CutCornerShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
)

fun CutCornerShape(
    topStartPercent: Int = 0,
    topEndPercent: Int = 0,
    bottomEndPercent: Int = 0,
    bottomStartPercent: Int = 0,
): CutCornerShape = CutCornerShape(
    CornerSize(topStartPercent),
    CornerSize(topEndPercent),
    CornerSize(bottomEndPercent),
    CornerSize(bottomStartPercent),
)

/** A shape backed by an arbitrary path built for the final size. */
class GenericShape(
    private val builder: (size: Size, layoutDirection: LayoutDirection, density: Density) -> Path,
) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Arbitrary(builder(size, layoutDirection, density))
}
