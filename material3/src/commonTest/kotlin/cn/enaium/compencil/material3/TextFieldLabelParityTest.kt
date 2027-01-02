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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.DrawCommand
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.width
import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test
    fun emptyLabelStaysCenteredInTallOutlinedField() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                MaterialTheme {
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        label = "Name",
                        modifier = Modifier.width(220.dp).height(80.dp),
                    )
                }
            }
            val frame = ui.render(240, 120)
            val caption = frame.commands.filterIsInstance<DrawCommand.DrawText>()
                .single { it.layout.lines.first().text == "Name" }
            val outline = frame.commands.filterIsInstance<DrawCommand.DrawPath>()
                .maxBy { it.path.bounds().width * it.path.bounds().height }
            var outlineOffsetY = 0f
            var currentOffsetY = 0f
            val transforms = ArrayList<Float>()
            for (command in frame.commands) {
                when (command) {
                    is DrawCommand.PushTransform -> {
                        transforms.add(currentOffsetY)
                        currentOffsetY += command.matrix.ty
                    }
                    DrawCommand.PopTransform -> {
                        if (transforms.isNotEmpty()) currentOffsetY = transforms.removeAt(transforms.lastIndex)
                    }
                    is DrawCommand.DrawPath -> if (command === outline) outlineOffsetY = currentOffsetY
                    else -> Unit
                }
            }
            val outlineTop = outline.path.bounds().top + outlineOffsetY
            val outlineCenter = outlineTop + outline.path.bounds().height / 2f
            val captionCenter = caption.origin.y + caption.layout.height / 2f
            assertEquals(outlineCenter, captionCenter, 1f)
        }
    }
}
