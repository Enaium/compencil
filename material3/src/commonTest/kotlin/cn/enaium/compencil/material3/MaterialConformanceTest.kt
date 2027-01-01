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

import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Sp
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MaterialConformanceTest {

    @Test
    fun materialTextAndIconsRenderThroughTheCanvas() {
        UiComposition().use { ui ->
            ui.setContent {
                MaterialTheme {
                    Text("Hello Material")
                    Text(AnnotatedString("Annotated"), fontSize = 18.sp, color = Color.Red)
                    Icon(MaterialIcons.Add, contentDescription = "Add")
                }
            }
            ui.render(240, 160)
            assertTrue(ui.root.width > 0)
            assertTrue(ui.root.height > 0)
        }
        assertNotEquals(Icons.Add, Icons.Close)
        assertNotEquals(MaterialIcons.Add, MaterialIcons.Clear)
        assertTrue(MaterialIcons.ArrowForward != MaterialIcons.ArrowBack)
    }
}
