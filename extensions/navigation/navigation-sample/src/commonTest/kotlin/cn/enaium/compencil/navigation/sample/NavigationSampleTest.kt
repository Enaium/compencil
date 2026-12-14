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

package cn.enaium.compencil.navigation.sample

import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationSampleTest {

    @Test
    fun detailAndDialogRoundTripThroughTheBackStack() {
        val backStack = NavBackStack<NavKey>(Home)
        UiComposition().use { ui ->
            ui.setContent {
                MaterialTheme {
                    NavigationSampleContent(backStack)
                }
            }

            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("Navigation sample"))

            backStack.add(Details(7))
            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("key = Details(id = 7)"))

            backStack.add(AboutDialog)
            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("About this sample"))

            assertTrue(ui.dispatchBack())
            ui.render(720, 640)
            assertEquals(2, backStack.size)
            assertTrue(labels(ui.semanticsTree()).contains("key = Details(id = 7)"))

            assertTrue(ui.dispatchBack())
            ui.render(720, 640)
            assertEquals(1, backStack.size)
            assertTrue(labels(ui.semanticsTree()).contains("Navigation sample"))
        }
    }

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }
}
