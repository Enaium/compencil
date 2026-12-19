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
import cn.enaium.compencil.geometry.DpOffset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.BlurRadiusSpec
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.BlurStop
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlexGridBlurTest {

    @Test
    fun flexBoxJustifiesAndGapsChildren() {
        UiComposition().use { ui ->
            ui.setContent {
                FlexBox(
                    Modifier.size(100.dp, 40.dp),
                    FlexBoxConfig {
                        direction(FlexDirection.Row)
                        alignItems(FlexAlignItems.Center)
                        justifyContent(FlexJustifyContent.SpaceBetween)
                        gap(10.dp)
                    },
                ) {
                    Box(Modifier.size(20.dp, 10.dp).background(Color.Red)) {}
                    Box(Modifier.size(20.dp, 20.dp).background(Color.Blue)) {}
                }
            }
            ui.render(120, 60)
            val flex = ui.root.children.single()
            val children = flex.children
            assertEquals(0, children[0].absoluteX)
            assertEquals(15, children[0].absoluteY)
            assertEquals(80, children[1].absoluteX)
            assertEquals(10, children[1].absoluteY)
            assertEquals(20, children[1].height)
        }
    }

    @Test
    fun flexGrowUsesAvailableMainAxisSpace() {
        UiComposition().use { ui ->
            ui.setContent {
                FlexBox(Modifier.size(100.dp, 20.dp)) {
                    Box(Modifier.size(20.dp, 10.dp).flex { grow(1f) }) {}
                    Box(Modifier.size(20.dp, 10.dp).flex { grow(1f) }) {}
                }
            }
            ui.render(120, 40)
            val children = ui.root.children.single().children
            assertEquals(50, children[0].width)
            assertEquals(50, children[1].width)
            assertEquals(50, children[1].absoluteX)
        }
    }

    @Test
    fun flexItemConfigChangeRelayoutsParent() {
        val grow = mutableStateOf(0f)
        UiComposition().use { ui ->
            ui.setContent {
                FlexBox(Modifier.size(100.dp, 20.dp)) {
                    Box(Modifier.size(20.dp, 10.dp).flex { grow(grow.value) }) {}
                    Box(Modifier.size(20.dp, 10.dp)) {}
                }
            }
            ui.render(120, 40)
            val children = ui.root.children.single().children
            assertEquals(20, children[0].width)
            grow.value = 1f
            ui.render(120, 40)
            assertEquals(80, children[0].width)
        }
    }

    @Test
    fun gridItemConfigChangeRelayoutsParent() {
        val column = mutableStateOf(1)
        UiComposition().use { ui ->
            ui.setContent {
                Grid({ columns(1.fr, 1.fr); rows(1.fr) }, Modifier.size(100.dp, 50.dp)) {
                    Box(Modifier.size(10.dp).gridItem(row = 1, column = column.value)) {}
                }
            }
            ui.render(120, 60)
            val child = ui.root.children.single().children.single()
            assertEquals(0, child.absoluteX)
            column.value = 2
            ui.render(120, 60)
            assertEquals(50, child.absoluteX)
        }
    }

    @Test
    fun flexWrapBuildsMultipleLinesAndHonorsOrder() {
        UiComposition().use { ui ->
            ui.setContent {
                FlexBox(Modifier.size(50.dp, 100.dp), FlexBoxConfig { wrap(FlexWrap.Wrap); gap(2.dp) }) {
                    Box(Modifier.size(30.dp, 10.dp).flex { order(1) }) {}
                    Box(Modifier.size(30.dp, 10.dp).flex { order(0) }) {}
                }
            }
            ui.render(60, 120)
            val children = ui.root.children.single().children
            assertEquals(0, children[1].absoluteX)
            assertEquals(0, children[1].absoluteY)
            assertEquals(0, children[0].absoluteX)
            assertEquals(12, children[0].absoluteY)
        }
    }

    @Test
    fun flexBoxAcceptsDrawPhaseLambdaConfig() {
        UiComposition().use { ui ->
            ui.setContent {
                FlexBox(
                    modifier = Modifier.size(100.dp, 40.dp),
                    config = {
                        direction(FlexDirection.Column)
                        gap(4.dp)
                    },
                ) {
                    Box(Modifier.size(10.dp).background(Color.Red)) {}
                    Box(Modifier.size(10.dp).background(Color.Blue)) {}
                }
            }
            ui.render(120, 60)
            val children = ui.root.children.single().children
            assertEquals(0, children[0].absoluteY)
            assertEquals(14, children[1].absoluteY)
        }
    }

    @Test
    fun gridAutoFlowsIntoExplicitColumns() {
        UiComposition().use { ui ->
            ui.setContent {
                Grid(
                    config = {
                        columns(1.fr, 1.fr)
                        gap(4.dp)
                    },
                    modifier = Modifier.size(100.dp, 100.dp),
                ) {
                    Box(Modifier.size(10.dp).background(Color.Red)) {}
                    Box(Modifier.size(10.dp).background(Color.Blue)) {}
                    Box(Modifier.size(10.dp).background(Color.Green)) {}
                }
            }
            ui.render(120, 120)
            val children = ui.root.children.single().children
            assertEquals(0, children[2].absoluteX)
            assertEquals(14, children[2].absoluteY)
        }
    }

    @Test
    fun gridPlacesItemsIntoFractionalTracksAndSpans() {
        UiComposition().use { ui ->
            ui.setContent {
                Grid({ columns(1.fr, 1.fr); rows(1.fr, 1.fr); gap(4.dp) }, Modifier.size(100.dp, 100.dp)) {
                    Box(Modifier.gridItem(columnSpan = 2).fillMaxSize().background(Color.Red)) {}
                    Box(Modifier.fillMaxSize().background(Color.Blue)) {}
                    Box(Modifier.fillMaxSize().background(Color.Green)) {}
                }
            }
            ui.render(120, 120)
            val children = ui.root.children.single().children
            assertEquals(Rect(0f, 0f, 100f, 48f), children[0].bounds)
            assertEquals(Rect(0f, 52f, 48f, 100f), children[1].bounds)
            assertEquals(Rect(52f, 52f, 100f, 100f), children[2].bounds)
        }
    }

    @Test
    fun borderAcceptsABrush() {
        val renderer = SoftwareRenderer(20, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(20.dp).border(4.dp, Brush.Solid(Color.Red))) {}
            }
            renderer.render(ui.render(20, 20))
            assertTrue(Color.fromArgb(renderer.pixels[2 * 20 + 2]).red > 200)
        }
        renderer.close()
    }

    @Test
    fun progressiveBlurVariesRadiusAcrossTheLayer() {
        val renderer = SoftwareRenderer(32, 32, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(32.dp)
                        .blur {
                            edgeTreatment = BlurredEdgeTreatment.Unbounded
                            blurRadiusSpec = BlurRadiusSpec.linearGradient(
                                start = DpOffset.Zero,
                                end = DpOffset(0.dp, size.height),
                                stops = listOf(BlurStop(0f, 0.dp), BlurStop(1f, 8.dp)),
                            )
                        }
                        .background(Color.Red),
                ) {}
            }
            renderer.render(ui.render(32, 32))
            fun pixel(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * 32 + x])
            assertTrue(pixel(1, 1).green < pixel(1, 30).green, "bottom edge should be more blurred than the top")
        }
        renderer.close()
    }

    @Test
    fun backdropBlurMixesPreviouslyPaintedContent() {
        val renderer = SoftwareRenderer(40, 20, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.size(20.dp, 20.dp).background(Color.Red)) {}
                Box(Modifier.size(20.dp, 20.dp).offset(x = 20.dp, y = 0.dp).background(Color.Blue)) {}
                Box(Modifier.size(40.dp, 20.dp).backdropBlur(4.dp)) {}
            }
            renderer.render(ui.render(40, 20))
            val mixed = Color.fromArgb(renderer.pixels[10 * 40 + 20])
            assertTrue(mixed.red in 1..254 && mixed.blue in 1..254, "backdrop blur did not mix edge pixels: $mixed")
        }
        renderer.close()
    }

    @Test
    fun unboundedBlurKeepsHaloOutsideNodeBounds() {
        val renderer = SoftwareRenderer(40, 40, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(20.dp)
                        .offset(x = 10.dp, y = 10.dp)
                        .blur(4.dp, BlurredEdgeTreatment.Unbounded)
                        .background(Color.Red),
                ) {}
            }
            renderer.render(ui.render(40, 40))
            fun pixel(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * 40 + x])
            assertTrue(pixel(8, 20).green < 250, "expected unbounded blur halo outside bounds, was ${pixel(8, 20)}")
            assertEquals(255, pixel(20, 20).red)
        }
        renderer.close()
    }

    @Test
    fun blurCreatesTransparentEdgesAndRoundedClips() {
        val renderer = SoftwareRenderer(32, 32, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Box(
                    Modifier.size(32.dp)
                        .blur(5.dp, BlurredEdgeTreatment(RoundedCornerShape(12.dp)))
                        .background(Color.Red),
                ) {}
            }
            renderer.render(ui.render(32, 32))
            fun pixel(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * 32 + x])
            assertEquals(255, pixel(16, 16).red)
            assertTrue(pixel(0, 0).green > 0, "blurred rounded corner should fade into the background")
        }
        renderer.close()
    }
}
