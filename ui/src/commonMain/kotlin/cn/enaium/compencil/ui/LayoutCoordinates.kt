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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect

/**
 * The placed geometry of a layout node, matching Compose's `LayoutCoordinates`
 * contract for the root, parent, and local coordinate spaces.
 */
interface LayoutCoordinates {
    /** The size of this layout in local pixels. */
    val size: IntSize

    /** Coordinates of the parent layout, or `null` for the root. */
    val parentLayoutCoordinates: LayoutCoordinates?

    /** Alias for [parentLayoutCoordinates]. */
    val parentCoordinates: LayoutCoordinates?
        get() = parentLayoutCoordinates

    /** Whether the corresponding node is still placed in the active hierarchy. */
    val isAttached: Boolean

    /** Converts a position local to this node into root coordinates. */
    fun localToRoot(relativeToLocal: Offset): Offset

    /** Converts a position local to this node into window coordinates. */
    fun localToWindow(relativeToLocal: Offset): Offset = localToRoot(relativeToLocal)

    /** Converts a window position into local coordinates of this node. */
    fun windowToLocal(relativeToWindow: Offset): Offset {
        val origin = localToRoot(Offset.Zero)
        return Offset(relativeToWindow.x - origin.x, relativeToWindow.y - origin.y)
    }

    /** Converts a local position into screen coordinates. */
    fun localToScreen(relativeToLocal: Offset): Offset = localToRoot(relativeToLocal)

    /** Converts a screen position into local coordinates of this node. */
    fun screenToLocal(relativeToScreen: Offset): Offset = windowToLocal(relativeToScreen)

    /** Converts a position in [sourceCoordinates] into local coordinates of this node. */
    fun localPositionOf(
        sourceCoordinates: LayoutCoordinates,
        relativeToSource: Offset,
    ): Offset {
        val sourceOrigin = sourceCoordinates.localToRoot(Offset.Zero)
        val origin = localToRoot(Offset.Zero)
        return Offset(
            sourceOrigin.x + relativeToSource.x - origin.x,
            sourceOrigin.y + relativeToSource.y - origin.y,
        )
    }

    /** Returns the bounding box of [sourceCoordinates] in this node's local coordinates. */
    fun localBoundingBoxOf(
        sourceCoordinates: LayoutCoordinates,
        clipBounds: Boolean = true,
    ): Rect {
        val position = localPositionOf(sourceCoordinates, Offset.Zero)
        return Rect(
            position.x,
            position.y,
            position.x + sourceCoordinates.size.width,
            position.y + sourceCoordinates.size.height,
        )
    }
}

internal class NodeLayoutCoordinates(
    private val node: UiNode,
) : LayoutCoordinates {
    override val size: IntSize get() = IntSize(node.width, node.height)

    override val parentLayoutCoordinates: LayoutCoordinates?
        get() = node.parent?.let(::NodeLayoutCoordinates)

    override val isAttached: Boolean
        get() = node.isRoot || (node.parent != null && node.placedFrame >= 0)

    override fun localToRoot(relativeToLocal: Offset): Offset =
        Offset(node.absoluteX + relativeToLocal.x, node.absoluteY + relativeToLocal.y)
}

/** The position of this layout's top-left corner in root coordinates. */
fun LayoutCoordinates.positionInRoot(): Offset = localToRoot(Offset.Zero)

/** The position of this layout's top-left corner in window coordinates. */
fun LayoutCoordinates.positionInWindow(): Offset = localToWindow(Offset.Zero)

/** The position of this layout's top-left corner in screen coordinates. */
fun LayoutCoordinates.positionOnScreen(): Offset = localToScreen(Offset.Zero)

/** The position of this layout's top-left corner in its parent's content coordinates. */
fun LayoutCoordinates.positionInParent(): Offset =
    parentLayoutCoordinates?.localPositionOf(this, Offset.Zero) ?: Offset.Zero

/** The root-relative boundaries of this layout. */
fun LayoutCoordinates.boundsInRoot(): Rect {
    val position = positionInRoot()
    return Rect(
        position.x,
        position.y,
        position.x + size.width,
        position.y + size.height,
    )
}

/** The boundaries of this layout relative to the window origin. */
fun LayoutCoordinates.boundsInWindow(clipBounds: Boolean = true): Rect {
    val bounds = boundsInRoot()
    if (!clipBounds) return bounds
    val root = findRootCoordinates()
    val left = bounds.left.coerceIn(0f, root.size.width.toFloat())
    val top = bounds.top.coerceIn(0f, root.size.height.toFloat())
    val right = bounds.right.coerceIn(0f, root.size.width.toFloat())
    val bottom = bounds.bottom.coerceIn(0f, root.size.height.toFloat())
    return Rect(left, top, right, bottom)
}

/** The boundaries of this layout in its parent's content coordinates. */
fun LayoutCoordinates.boundsInParent(): Rect =
    parentLayoutCoordinates?.localBoundingBoxOf(this)
        ?: Rect(0f, 0f, size.width.toFloat(), size.height.toFloat())

/** Walks up the parent chain and returns the root coordinates. */
fun LayoutCoordinates.findRootCoordinates(): LayoutCoordinates {
    var current = this
    while (true) {
        val parent = current.parentLayoutCoordinates ?: return current
        current = parent
    }
}
