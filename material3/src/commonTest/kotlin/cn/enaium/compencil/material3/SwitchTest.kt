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

package cn.enaium.compencil.material3

import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class SwitchTest {

    @Test
    fun switchHasMaterialTrackSize() {
        val composition = UiComposition()
        try {
            composition.setContent {
                MaterialTheme(lightColorScheme()) {
                    Box(Modifier.size(200.dp)) {
                        Switch(false, {})
                    }
                }
            }
            composition.render(200, 200)
            val tree = composition.semanticsTree()
            val switch = findRole(tree, cn.enaium.compencil.ui.SemanticsRole.Switch)
            assertEquals(52f, switch!!.bounds.width)
            assertEquals(32f, switch.bounds.height)
        } finally {
            composition.close()
        }
    }

    private fun findRole(node: SemanticsNode?, role: cn.enaium.compencil.ui.SemanticsRole): SemanticsNode? {
        if (node == null) return null
        if (node.properties.role == role) return node
        for (child in node.children) {
            findRole(child, role)?.let { return it }
        }
        return null
    }
}
