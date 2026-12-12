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

package cn.enaium.compencil.theme.app

import cn.enaium.compencil.fluent2.FluentColorScheme
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.material3.ColorScheme
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.runtime.Recomposer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class DesignSystemNestingTest {

    @Test
    fun nestedFluentThemeDoesNotReplaceMaterialTokens() {
        val recomposer = Recomposer()
        try {
            val material = lightColorScheme()
            val fluent = darkFluentColorScheme()
            var outerMaterial: ColorScheme? = null
            var innerFluent: FluentColorScheme? = null
            var restoredMaterial: ColorScheme? = null
            val scope = recomposer.createScope {
                MaterialTheme(material) {
                    outerMaterial = MaterialTheme.colorScheme
                    FluentTheme(fluent) {
                        innerFluent = FluentTheme.colors
                    }
                    restoredMaterial = MaterialTheme.colorScheme
                }
            }
            scope.recomposeNow()
            assertSame(material, outerMaterial)
            assertEquals(fluent.brandBackground, requireNotNull(innerFluent).brandBackground)
            assertSame(material, restoredMaterial)
            scope.dispose()
        } finally {
            recomposer.close()
        }
    }
}
