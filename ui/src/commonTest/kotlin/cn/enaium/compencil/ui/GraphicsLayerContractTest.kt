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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GraphicsLayerContractTest {

    @Test
    fun graphicsLayerElementDefaultsAndBlockResolve() {
        val defaults = GraphicsLayerElement(0.5f, null)
        assertEquals(0.5f, defaults.alpha)
        assertEquals(1f, defaults.scaleX)
        assertEquals(1f, defaults.scaleY)
        assertEquals(0f, defaults.rotationZ)
        assertEquals(0f, defaults.translationX)
        assertEquals(0f, defaults.translationY)
        assertEquals(TransformOrigin.Center, defaults.transformOrigin)
        assertEquals(false, defaults.clip)

        val modifier = Modifier.graphicsLayer {
            alpha = 0.25f
            scaleX = 2f
            scaleY = 3f
            rotationZ = 45f
            translationX = 10f
            translationY = 20f
            shadowElevation = 4.dp
            clip = true
            transformOrigin = TransformOrigin(0.25f, 0.75f)
            compositingStrategy = CompositingStrategy.Offscreen
        }
        val element = modifier.elements().filterIsInstance<GraphicsLayerElement>().single()
        val scope = element.resolveScope(Density(2f, 1f))
        assertEquals(0.25f, scope.alpha)
        assertEquals(2f, scope.scaleX)
        assertEquals(3f, scope.scaleY)
        assertEquals(45f, scope.rotationZ)
        assertEquals(10f, scope.translationX)
        assertEquals(20f, scope.translationY)
        assertEquals(4.dp, scope.shadowElevation)
        assertTrue(scope.clip)
        assertEquals(TransformOrigin(0.25f, 0.75f), scope.transformOrigin)
        assertEquals(CompositingStrategy.Offscreen, scope.compositingStrategy)
        assertEquals(2f, scope.density)
        assertEquals(1f, scope.fontScale)
    }

    @Test
    fun interactiveModifierElementsReportInteraction() {
        assertTrue(ClickableElement({}, true, MutableInteractionSource(), null).isInteractive)
        assertTrue(PointerInputElement {}.isInteractive)
        assertTrue(FocusableElement(true, MutableInteractionSource()).isInteractive)
        assertEquals(false, AlphaElement(1f).isInteractive)
    }
}
