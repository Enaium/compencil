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

import cn.enaium.compencil.theme.LocalSystemAppearance
import cn.enaium.compencil.theme.SystemAppearance
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemAppearanceUiTest {

    @Test
    fun hostAppearanceUpdatesTheCompositionLocal() {
        UiComposition().use { ui ->
            var appearance: SystemAppearance? = null
            ui.setContent { appearance = LocalSystemAppearance.current }
            ui.render(16, 16)
            assertEquals(SystemAppearance.Light, appearance)

            ui.systemAppearance = SystemAppearance.Dark
            ui.render(16, 16)
            assertEquals(SystemAppearance.Dark, appearance)
        }
    }
}
