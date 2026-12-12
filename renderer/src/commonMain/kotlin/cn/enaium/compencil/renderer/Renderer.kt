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

package cn.enaium.compencil.renderer

import cn.enaium.compencil.graphics.DisplayList

/**
 * A backend that turns a [DisplayList] into pixels or GPU commands.
 *
 * Renderers are intentionally independent of the composition runtime and of
 * windowing: the platform layer creates a renderer for a surface and calls
 * [render] once per frame.
 */
interface Renderer : AutoCloseable {

    /** Human-readable backend and driver name. */
    val name: String

    /** Target width in device pixels. */
    val width: Int

    /** Target height in device pixels. */
    val height: Int

    /** Resizes the render target, recreating GPU resources as needed. */
    fun resize(width: Int, height: Int)

    /** Draws a complete display list into the current target. */
    fun render(displayList: DisplayList)

    /** Presents the rendered result to the platform surface. */
    fun present()

    override fun close() = Unit
}
