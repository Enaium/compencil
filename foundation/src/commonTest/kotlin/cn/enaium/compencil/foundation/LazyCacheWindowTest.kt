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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.height
import kotlin.test.Test
import kotlin.test.assertTrue

class LazyCacheWindowTest {

    @Test
    fun customAheadWindowComposesBeyondTheViewport() {
        val composed = HashSet<Int>()
        val state = LazyListState()
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = state,
                    cacheWindow = LazyLayoutCacheWindow(aheadFraction = 2f),
                ) {
                    items(100) { index ->
                        composed += index
                        Box(Modifier.height(10.dp)) {}
                    }
                }
            }
            ui.render(100, 100)
            ui.render(100, 100)
            val visible = state.layoutInfo.visibleItems.size
            assertTrue(visible > 0)
            assertTrue(composed.size > visible, "composed=${composed.size}, visible=$visible")
            assertTrue(composed.size >= 20, "ahead window was clamped: composed=${composed.size}")
        }
    }
}
