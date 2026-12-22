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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.GenericShape
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ModifierDrawingParityTest {

    private fun render(
        size: Int,
        content: @cn.enaium.compencil.runtime.Composable () -> Unit,
    ): SoftwareRenderer {
        val renderer = SoftwareRenderer(size, size, Color.White)
        UiComposition().use { ui ->
            ui.setContent(content)
            renderer.render(ui.render(size, size))
        }
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int): Color =
        Color.fromArgb(pixels[y * width + x])

    @Test
    fun drawBehindDrawsBeforeContent() {
        val renderer = render(20) {
            Box(
                Modifier.size(20.dp)
                    .drawBehind { drawRect(Rect(0f, 0f, size.width / 2f, size.height), Color.Red) },
            ) {}
        }
        assertEquals(Color.Red.toArgb(), renderer.pixel(4, 10).toArgb())
        assertEquals(Color.White.toArgb(), renderer.pixel(15, 10).toArgb())
    }

    @Test
    fun drawWithContentControlsInnerContentAndCanDrawAfterIt() {
        val after = render(20) {
            Box(
                Modifier.size(20.dp)
                    .background(Color.Blue)
                    .drawWithContent {
                        drawContent()
                        drawRect(Rect(0f, 0f, 10f, 10f), Color.Green)
                    },
            ) {}
        }
        assertEquals(Color.Green.toArgb(), after.pixel(4, 4).toArgb())
        assertEquals(Color.Blue.toArgb(), after.pixel(15, 4).toArgb())

        val skipped = render(20) {
            Box(
                Modifier.size(20.dp)
                    .drawWithContent { drawRect(Rect(0f, 0f, 10f, 10f), Color.Green) }
                    .background(Color.Blue),
            ) {}
        }
        assertEquals(Color.Green.toArgb(), skipped.pixel(4, 4).toArgb())
        assertEquals(Color.White.toArgb(), skipped.pixel(15, 4).toArgb())
    }

    @Test
    fun drawWithCacheIgnoresWritesToUnobservedStates() {
        var builds = 0
        val color = mutableStateOf(Color.Red)
        val other = mutableStateOf(0)
        val renderer = SoftwareRenderer(20, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(20.dp).drawWithCache {
                        builds++
                        val cached = color.value
                        onDrawBehind { drawRect(cached) }
                    },
                ) {}
            }
            renderer.render(ui.render(20, 20))
            assertEquals(1, builds)
            other.value = 1
            renderer.render(ui.render(20, 20))
            assertEquals(1, builds, "Unrelated state write rebuilt drawWithCache")
            color.value = Color.Blue
            renderer.render(ui.render(20, 20))
            assertEquals(2, builds, "Observed state write did not rebuild drawWithCache")
        }
    }

    @Test
    fun drawWithCacheBuildsOnceForAnUnchangedSizeAndRebuildsOnStateWrites() {
        var builds = 0
        val color = mutableStateOf(Color.Red)
        val renderer = SoftwareRenderer(20, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(20.dp).drawWithCache {
                        builds++
                        val cached = color.value
                        onDrawBehind { drawRect(cached) }
                    },
                ) {}
            }
            renderer.render(ui.render(20, 20))
            renderer.render(ui.render(20, 20))
            assertEquals(1, builds, "drawWithCache rebuilt without a size, density, or state change")
            assertEquals(Color.Red.toArgb(), renderer.pixel(10, 10).toArgb())

            color.value = Color.Blue
            renderer.render(ui.render(20, 20))
            assertEquals(2, builds, "drawWithCache did not rebuild after observing a state write")
            assertEquals(Color.Blue.toArgb(), renderer.pixel(10, 10).toArgb())
        }
    }

    @Test
    fun arbitraryClipBorderAndBlurUseTheRealPathOutline() {
        val shape = GenericShape { size, _, _ ->
            Path().moveTo(size.width / 2f, 0f)
                .lineTo(size.width, size.height)
                .lineTo(0f, size.height)
                .close()
        }
        val clipped = render(40) {
            Box(Modifier.size(40.dp).clip(shape).background(Color.Red)) {}
        }
        assertEquals(Color.White.toArgb(), clipped.pixel(2, 2).toArgb())
        assertEquals(Color.Red.toArgb(), clipped.pixel(20, 35).toArgb())

        val bordered = render(40) {
            Box(Modifier.size(40.dp).border(4.dp, Color.Red, shape)) {}
        }
        assertEquals(Color.White.toArgb(), bordered.pixel(2, 2).toArgb())
        assertEquals(Color.White.toArgb(), bordered.pixel(20, 18).toArgb())
        assertTrue(bordered.pixel(20, 38).red > 200, "triangle base border was not stroked")

        val blurred = render(40) {
            Box(
                Modifier.size(40.dp)
                    .blur(3.dp, BlurredEdgeTreatment(shape))
                    .background(Color.Red),
            ) {}
        }
        assertEquals(Color.White.toArgb(), blurred.pixel(2, 2).toArgb())
        assertTrue(blurred.pixel(20, 35).red > 200, "blurred triangle body is missing")
    }

    @Test
    fun arbitraryShapeShadowFollowsThePathInsteadOfItsBounds() {
        val shape = GenericShape { size, _, _ ->
            Path().moveTo(0f, 0f).lineTo(size.width, 0f).lineTo(size.width, size.height).close()
        }
        val renderer = render(40) {
            Box(
                Modifier.size(40.dp).shadow(4.dp, shape, color = Color.Red),
            ) {}
        }
        val emptyCorner = renderer.pixel(2, 37)
        val shadowNearPath = renderer.pixel(36, 36)
        assertEquals(255, emptyCorner.green, "empty bounds corner should not receive a rectangular shadow: $emptyCorner")
        assertTrue(shadowNearPath.green < 245, "shadow inside the path silhouette is missing: $shadowNearPath")
    }

    @Test
    fun alphaCompositesTheWholeSubtreeOnce() {
        val renderer = render(20) {
            Box(Modifier.size(20.dp).alpha(0.5f)) {
                Box(Modifier.fillMaxSize().background(Color.Red)) {}
                Box(Modifier.fillMaxSize().background(Color.Red)) {}
            }
        }
        val pixel = renderer.pixel(10, 10)
        assertTrue(pixel.green in 120..136, "overlapping children were alpha-blended per command: $pixel")
    }

    @Test
    fun alphaLayerFollowsParentTransform() {
        val renderer = render(40) {
            Box(
                Modifier.size(20.dp)
                    .scale(2f)
                    .alpha(0.5f)
                    .background(Color.Red),
            ) {}
        }
        val scaled = renderer.pixel(25, 10)
        assertTrue(scaled.red > 240 && scaled.green in 120..136, "scaled alpha layer was not transformed: $scaled")
        assertEquals(Color.White.toArgb(), renderer.pixel(35, 10).toArgb())
    }

    @Test
    fun conditionalDrawModifierBeforeLayoutKeepsChildrenDrawn() {
        val show = mutableStateOf(false)
        val renderer = SoftwareRenderer(40, 40, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(40.dp)
                        .let { base -> if (show.value) base.background(Color.Red) else base }
                        .padding(4.dp),
                ) {
                    Box(Modifier.size(8.dp).background(Color.Blue)) {}
                }
            }
            renderer.render(ui.render(40, 40))
            assertTrue(renderer.pixel(8, 8).blue > 200)
            show.value = true
            renderer.render(ui.render(40, 40))
            val child = renderer.pixel(8, 8)
            assertTrue(child.blue > 200 && child.red < 50, "child was not drawn after modifier insertion: $child")
            assertTrue(renderer.pixel(1, 1).red > 200)
        }
    }

    @Test
    fun pressedIndicationIsDrawnOnClickables() {
        val renderer = SoftwareRenderer(20, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(20.dp)
                        .background(Color.White)
                        .clickable(indication = DefaultIndication) {}.fillMaxSize(),
                ) {}
            }
            renderer.render(ui.render(20, 20))
            assertEquals(Color.White.toArgb(), renderer.pixel(10, 10).toArgb())
            val at = Offset(10f, 10f)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, at))
            renderer.render(ui.render(20, 20))
            val pressed = renderer.pixel(10, 10)
            assertTrue(pressed.green in 215..235, "pressed indication overlay was not drawn: $pressed")
            ui.pointerEvent(PointerEvent(PointerEventType.Release, at))
            renderer.render(ui.render(20, 20))
            assertEquals(Color.White.toArgb(), renderer.pixel(10, 10).toArgb())
        }
    }

    @Test
    fun graphicsLayerExposesShadowColorsAndRenderEffectAlias() {
        val element = GraphicsLayerElement {
            ambientShadowColor = Color.Blue
            spotShadowColor = Color.Red
            renderEffect = ImageFilter.blur(2f)
            shadowElevation = 4.dp
        }
        val scope = element.resolveScope(cn.enaium.compencil.geometry.Density.Default)
        assertEquals(Color.Blue, scope.ambientShadowColor)
        assertEquals(Color.Red, scope.spotShadowColor)
        assertEquals(ImageFilter.blur(2f), scope.filter)
        assertEquals(4.dp, scope.shadowElevation)
    }
}
