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
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals

class MaterialExpressiveTest {

    @Test
    fun sliderStateSnapsToDiscreteSteps() {
        val state = SliderState(0.3f, steps = 4)
        state.value = 0.3f
        assertEquals(0.4f, state.value)
        state.shouldAutoSnap = false
        state.value = 0.31f
        assertEquals(0.31f, state.value)
    }

    @Test
    fun rangeSliderStateKeepsOrderedBounds() {
        val state = RangeSliderState(0.2f, 0.8f)
        state.startValue = 0.9f
        assertEquals(0.8f, state.startValue)
        state.endValue = 0.1f
        assertEquals(0.8f, state.endValue)
        state.setRange(0.6f, 0.4f)
        assertEquals(0.4f, state.startValue)
        assertEquals(0.6f, state.endValue)
    }

    @Test
    fun wavyIndicatorsAndToggleButtonsRender() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    cn.enaium.compencil.ui.Column {
                        LinearWavyProgressIndicator(progress = { 0.5f }, modifier = cn.enaium.compencil.ui.Modifier.size(100.dp, 10.dp))
                        CircularWavyProgressIndicator(progress = { 0.5f }, modifier = cn.enaium.compencil.ui.Modifier.size(32.dp))
                        ToggleButton(checked = true, onCheckedChange = {}) {
                            cn.enaium.compencil.ui.Text("Toggle")
                        }
                    }
                }
            }
            ui.render(200, 200)
        }
    }
}
