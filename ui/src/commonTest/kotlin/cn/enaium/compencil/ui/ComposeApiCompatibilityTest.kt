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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextLayoutResult
import cn.enaium.compencil.graphics.text.buildAnnotatedString
import cn.enaium.compencil.graphics.text.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ComposeApiCompatibilityTest {

    private fun labels(root: SemanticsNode?): Set<String> {
        val result = LinkedHashSet<String>()
        fun visit(node: SemanticsNode) {
            node.properties.label?.let(result::add)
            node.properties.contentDescription?.let(result::add)
            node.children.forEach(::visit)
        }
        root?.let(::visit)
        return result
    }

    private fun roles(root: SemanticsNode?): Set<SemanticsRole> {
        val result = LinkedHashSet<SemanticsRole>()
        fun visit(node: SemanticsNode) {
            node.properties.role?.let(result::add)
            node.children.forEach(::visit)
        }
        root?.let(::visit)
        return result
    }

    @Test
    fun textExposesFullStyleParametersAndTextLayoutResult() {
        var layout: TextLayoutResult? = null
        UiComposition().use { ui ->
            ui.density = cn.enaium.compencil.geometry.Density(1f, 1f)
            ui.setContent {
                Text(
                    text = "hello",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    softWrap = false,
                    minLines = 2,
                    onTextLayout = { layout = it },
                )
            }
            ui.render(200, 100)
            val measured = assertNotNull(layout)
            assertEquals("hello", measured.lines.first().text)
            assertTrue(measured.width > 0)
        }
    }

    @Test
    fun inlineContentComposesChildAtPlaceholder() {
        val text = buildAnnotatedString {
            append("A")
            appendInlineContent("icon", "X")
            append("B")
        }
        UiComposition().use { ui ->
            ui.density = cn.enaium.compencil.geometry.Density(1f, 1f)
            ui.setContent {
                Text(
                    text = text,
                    inlineContent = mapOf(
                        "icon" to InlineTextContent(Placeholder(12.sp, 12.sp)) { id ->
                            Box(Modifier.size(12.dp).semantics { label = "inline-$id" }) {}
                        },
                    ),
                )
            }
            ui.render(200, 60)
            assertTrue("inline-icon" in labels(ui.semanticsTree()))
        }
    }

    @Test
    fun basicTextFieldDecorationBoxWrapsInnerField() {
        UiComposition().use { ui ->
            ui.density = cn.enaium.compencil.geometry.Density(1f, 1f)
            ui.setContent {
                BasicTextField(
                    value = "value",
                    onValueChange = {},
                    decorationBox = { innerTextField ->
                        Column {
                            Box(Modifier.size(10.dp).semantics { label = "decoration" }) {}
                            innerTextField()
                        }
                    },
                )
            }
            ui.render(200, 60)
            assertTrue("decoration" in labels(ui.semanticsTree()))
        }
    }

    @Test
    fun clickableExposesRoleAndNestedScrollDispatcherDelegates() {
        UiComposition().use { ui ->
            ui.density = cn.enaium.compencil.geometry.Density(1f, 1f)
            ui.setContent {
                Box(
                    Modifier
                        .size(40.dp)
                        .clickable(role = SemanticsRole.Button, onClickLabel = "activate") {},
                ) {}
            }
            ui.render(100, 100)
            assertTrue(SemanticsRole.Button in roles(ui.semanticsTree()))
        }
        var preScroll = Offset.Zero
        val connection = object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                preScroll = available
                return available
            }
        }
        val dispatcher = NestedScrollDispatcher()
        Modifier.nestedScroll(connection, dispatcher)
        assertEquals(Offset(3f, 4f), dispatcher.dispatchPreScroll(Offset(3f, 4f), NestedScrollSource.Drag))
        assertEquals(Offset(3f, 4f), preScroll)
    }

    @Test
    fun dialogComposesInModalOverlay() {
        UiComposition().use { ui ->
            ui.density = cn.enaium.compencil.geometry.Density(1f, 1f)
            ui.setContent {
                Dialog(onDismissRequest = {}) {
                    Box(Modifier.size(80.dp).semantics { label = "dialog-body" }) {}
                }
            }
            ui.render(200, 200)
            assertTrue("dialog-body" in labels(ui.semanticsTree()))
        }
    }
}
