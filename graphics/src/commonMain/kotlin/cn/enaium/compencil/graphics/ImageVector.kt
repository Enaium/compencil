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

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp

/** An immutable, resolution-independent vector drawing tree. */
class ImageVector internal constructor(
    val name: String,
    val defaultWidth: Dp,
    val defaultHeight: Dp,
    val viewportWidth: Float,
    val viewportHeight: Float,
    val root: VectorGroup,
) {

    class Builder(
        private val name: String,
        private val defaultWidth: Dp = 24.dp,
        private val defaultHeight: Dp = 24.dp,
        private val viewportWidth: Float = 24f,
        private val viewportHeight: Float = 24f,
    ) {

        private val root = GroupBuilder()
        private val groups = ArrayList<GroupBuilder>().apply { add(root) }

        fun path(
            name: String = "",
            fill: Brush? = null,
            fillAlpha: Float = 1f,
            stroke: Brush? = null,
            strokeAlpha: Float = 1f,
            strokeLineWidth: Float = 0f,
            strokeLineCap: StrokeCap = StrokeCap.Butt,
            strokeLineJoin: StrokeJoin = StrokeJoin.Miter,
            strokeLineMiter: Float = 4f,
            trimPathStart: Float = 0f,
            trimPathEnd: Float = 1f,
            trimPathOffset: Float = 0f,
            pathFillType: PathFillType = PathFillType.NonZero,
            pathBuilder: PathBuilder.() -> Unit,
        ): Builder {
            val path = PathBuilder().apply(pathBuilder).build()
            groups.last().children.add(
                VectorPath(
                    name = name,
                    pathData = path,
                    fill = fill,
                    fillAlpha = fillAlpha.coerceIn(0f, 1f),
                    stroke = stroke,
                    strokeAlpha = strokeAlpha.coerceIn(0f, 1f),
                    strokeLineWidth = strokeLineWidth,
                    strokeLineCap = strokeLineCap,
                    strokeLineJoin = strokeLineJoin,
                    strokeLineMiter = strokeLineMiter,
                    trimPathStart = trimPathStart.coerceIn(0f, 1f),
                    trimPathEnd = trimPathEnd.coerceIn(0f, 1f),
                    trimPathOffset = trimPathOffset,
                    pathFillType = pathFillType,
                ),
            )
            return this
        }

        fun group(
            name: String = "",
            rotate: Float = 0f,
            pivotX: Float = 0f,
            pivotY: Float = 0f,
            scaleX: Float = 1f,
            scaleY: Float = 1f,
            translationX: Float = 0f,
            translationY: Float = 0f,
            clipPathData: List<PathNode> = emptyList(),
            alpha: Float = 1f,
            block: Builder.() -> Unit,
        ): Builder {
            val group = GroupBuilder(
                name = name,
                rotate = rotate,
                pivotX = pivotX,
                pivotY = pivotY,
                scaleX = scaleX,
                scaleY = scaleY,
                translationX = translationX,
                translationY = translationY,
                clipPathData = clipPathData.toList(),
                alpha = alpha.coerceIn(0f, 1f),
            )
            groups.last().children.add(group)
            groups.add(group)
            try {
                block()
            } finally {
                groups.removeAt(groups.lastIndex)
            }
            return this
        }

        fun build(): ImageVector = ImageVector(
            name = name,
            defaultWidth = defaultWidth,
            defaultHeight = defaultHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            root = root.freeze(),
        )
    }

    private class GroupBuilder(
        val name: String = "",
        val rotate: Float = 0f,
        val pivotX: Float = 0f,
        val pivotY: Float = 0f,
        val scaleX: Float = 1f,
        val scaleY: Float = 1f,
        val translationX: Float = 0f,
        val translationY: Float = 0f,
        val clipPathData: List<PathNode> = emptyList(),
        val alpha: Float = 1f,
    ) {
        val children = ArrayList<Any>()

        fun freeze(): VectorGroup = VectorGroup(
            name = name,
            rotation = rotate,
            pivotX = pivotX,
            pivotY = pivotY,
            scaleX = scaleX,
            scaleY = scaleY,
            translationX = translationX,
            translationY = translationY,
            clipPathData = clipPathData,
            alpha = alpha,
            children = children.map { child ->
                when (child) {
                    is GroupBuilder -> child.freeze()
                    is VectorPath -> child
                    else -> error("Unknown vector node ${child::class.simpleName}")
                }
            },
        )
    }
}

sealed interface VectorNode

data class VectorGroup(
    val name: String = "",
    val rotation: Float = 0f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val clipPathData: List<PathNode> = emptyList(),
    val alpha: Float = 1f,
    val children: List<VectorNode> = emptyList(),
) : VectorNode

data class VectorPath(
    val name: String = "",
    val pathData: List<PathNode>,
    val fill: Brush? = null,
    val fillAlpha: Float = 1f,
    val stroke: Brush? = null,
    val strokeAlpha: Float = 1f,
    val strokeLineWidth: Float = 0f,
    val strokeLineCap: StrokeCap = StrokeCap.Butt,
    val strokeLineJoin: StrokeJoin = StrokeJoin.Miter,
    val strokeLineMiter: Float = 4f,
    val trimPathStart: Float = 0f,
    val trimPathEnd: Float = 1f,
    val trimPathOffset: Float = 0f,
    val pathFillType: PathFillType = PathFillType.NonZero,
) : VectorNode

/** Creates a vector through the Compose-style builder DSL. */
fun imageVector(
    name: String,
    defaultWidth: Dp = 24.dp,
    defaultHeight: Dp = 24.dp,
    viewportWidth: Float = 24f,
    viewportHeight: Float = 24f,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = defaultWidth,
    defaultHeight = defaultHeight,
    viewportWidth = viewportWidth,
    viewportHeight = viewportHeight,
).apply(block).build()
