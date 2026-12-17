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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertTrue

class TextFieldLabelParityTest {
    @Test
    fun composableLabelRendersAndUpdates() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val value = mutableStateOf("")
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(
                        value = value.value,
                        onValueChange = { value.value = it },
                        label = { Text("Email") },
                    )
                }
            }
            ui.render(320, 100)
            fun labels(): List<String> {
                val out = ArrayList<String>()
                fun visit(n: SemanticsNode) {
                    n.properties.label?.let(out::add)
                    n.children.forEach(::visit)
                }
                ui.semanticsTree()?.let(::visit)
                return out
            }
            assertTrue("Email" in labels(), "composable label should be in the semantics tree: ${labels()}")
            value.value = "hello"
            ui.render(320, 100)
            assertTrue("Email" in labels())
        }
    }
}
