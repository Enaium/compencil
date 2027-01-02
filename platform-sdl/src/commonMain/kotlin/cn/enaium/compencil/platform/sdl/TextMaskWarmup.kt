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

import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.graphics.text.TextLayout

/**
 * Materializes all lazy text masks used by a display list before rasterization.
 * Engines may rasterize masks in parallel; platforms without threads run
 * sequentially.
 */
internal expect fun prepareTextMaskWarmup()

internal expect fun warmTextMasks(layouts: List<TextLayout>)
internal expect fun enqueueTextMaskWarmup(layouts: List<TextLayout>)

/** Collects the distinct text layouts drawn at the top level of a display list. */
internal fun DisplayList.textLayouts(requireMaskForGlyphs: Boolean = true): List<TextLayout> {
    val commands = commands
    var result: ArrayList<TextLayout>? = null
    var seen: HashSet<TextLayout>? = null
    for (command in commands) {
        if (command !is DrawCommand.DrawText) continue
        val layout = command.layout
        if (!requireMaskForGlyphs && layout.glyphs != null) continue
        if (!layout.needsMaskWarmup) continue
        val unique = seen ?: HashSet<TextLayout>().also { seen = it }
        if (!unique.add(layout)) continue
        val list = result ?: ArrayList<TextLayout>().also { result = it }
        list.add(layout)
    }
    return result ?: emptyList()
}
