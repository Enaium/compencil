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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.WindowInsets
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SafeInsetsTest {
    @Test
    fun galleryPadsSystemBars() {
        UiComposition().use { ui ->
            ui.density = Density(2f, 1f)
            ui.windowInsets = WindowInsets(systemBars = InsetsPx(top = 60f, bottom = 24f))
            ui.setContent { MaterialGalleryApp() }
            repeat(2) { ui.render(800, 1600) }
            val title = assertNotNull(ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == MaterialGalleryTitle })
            assertTrue(title.bounds.top >= 60f, "gallery must respect the top safe inset")
        }
    }

    private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
        yield(this@tree)
        for (child in children) yieldAll(child.tree())
    }
}
