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
}

/** A shape with independently sized corners. */
class RoundedCornerShape(
    val topStart: CornerSize,
    val topEnd: CornerSize,
    val bottomEnd: CornerSize,
    val bottomStart: CornerSize,
) : Shape {

    constructor(all: Dp) : this(
        CornerSize.Absolute(all),
        CornerSize.Absolute(all),
        CornerSize.Absolute(all),
        CornerSize.Absolute(all),
    )

    constructor(percent: Int) : this(
        CornerSize.Percent(percent),
        CornerSize.Percent(percent),
        CornerSize.Percent(percent),
        CornerSize.Percent(percent),
    )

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

fun RoundedCornerShape(all: Float): RoundedCornerShape = RoundedCornerShape(Dp(all))

/** A shape backed by an arbitrary path built for the final size. */
class GenericShape(
    private val builder: (size: Size, layoutDirection: LayoutDirection, density: Density) -> Path,
) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Arbitrary(builder(size, layoutDirection, density))
}
