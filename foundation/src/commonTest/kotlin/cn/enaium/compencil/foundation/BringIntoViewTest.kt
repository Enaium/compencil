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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BringIntoViewRequester
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.bringIntoViewRequester
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class BringIntoViewTest {

    @Test
    fun requesterScrollsVerticalAncestorToRevealTarget() {
        UiComposition().use { ui ->
            val scroll = ScrollState()
            val requester = BringIntoViewRequester()
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(scroll)) {
                    Column {
                        Box(Modifier.size(100.dp, 200.dp)) {}
                        Box(Modifier.size(100.dp, 40.dp).bringIntoViewRequester(requester)) {}
                    }
                }
            }
            ui.render(100, 100)
            assertEquals(0, scroll.value)
            requester.bringIntoView()
            assertEquals(140, scroll.value)
            ui.render(100, 100)
            assertEquals(140, scroll.value)
        }
    }

    @Test
    fun requesterScrollsAfterInitialPlacement() {
        UiComposition().use { ui ->
            val scroll = ScrollState()
            val requester = BringIntoViewRequester()
            ui.setContent {
                Box(Modifier.size(100.dp).verticalScroll(scroll)) {
                    Column {
                        Box(Modifier.size(100.dp, 200.dp)) {}
                        Box(
                            Modifier.size(100.dp, 40.dp).bringIntoViewRequester(requester),
                        ) {
                            LaunchedEffect(Unit) { requester.bringIntoView() }
                        }
                    }
                }
            }
            ui.render(100, 100)
            ui.render(100, 100)
            assertEquals(140, scroll.value)
        }
    }

    @Test
    fun requesterScrollsHorizontalRtlAncestorToRevealTarget() {
        UiComposition().use { ui ->
            ui.layoutDirection = LayoutDirection.Rtl
            val scroll = ScrollState()
            val requester = BringIntoViewRequester()
            ui.setContent {
                Box(Modifier.size(100.dp, 20.dp).horizontalScroll(scroll)) {
                    Row {
                        Box(Modifier.size(100.dp, 20.dp)) {}
                        Box(Modifier.size(100.dp, 20.dp)) {}
                        Box(Modifier.size(100.dp, 20.dp).bringIntoViewRequester(requester)) {}
                    }
                }
            }
            ui.render(100, 20)
            assertEquals(0, scroll.value)
            requester.bringIntoView()
            ui.render(100, 20)
            assertEquals(200, scroll.value)
        }
    }
}
