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
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubcomposeLookaheadTest {

    @Test
    fun boxWithConstraintsSkipsContentOnUnchangedParentRecompose() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val tick = mutableStateOf(0)
            val compositions = intArrayOf(0)
            ui.setContent {
                tick.value
                BoxWithConstraints(Modifier.size(100.dp)) {
                    compositions[0]++
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            ui.render(100, 100)
            assertEquals(1, compositions[0])
            tick.value = 1
            ui.render(100, 100)
            assertEquals(1, compositions[0], "unchanged box should keep its subcompose content")
        }
    }

    @Test
    fun subcomposeCompositionDoesNotForceSecondLayoutPass() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val rootMeasures = intArrayOf(0)
            ui.setContent {
                Layout(
                    Modifier.fillMaxSize(),
                    MeasurePolicy { scope, children, constraints ->
                        rootMeasures[0]++
                        val child = children.single().measure(
                            Constraints(0, constraints.maxWidth, 0, constraints.maxHeight),
                        )
                        scope.layout(constraints.maxWidth, constraints.maxHeight) { originX, originY ->
                            child.place(originX, originY)
                        }
                    },
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        repeat(30) { Box(Modifier.size(4.dp)) {} }
                    }
                }
            }
            ui.render(100, 100)
            assertEquals(1, rootMeasures[0])
        }
    }

    @Test
    fun boxWithConstraintsRecomputesOnConstraintChange() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val width = mutableStateOf(100)
            var observed = -1f
            ui.setContent {
                BoxWithConstraints(Modifier.width(width.value.dp)) {
                    observed = maxWidth.value
                    Box(Modifier.fillMaxSize().background(Color.Red).semantics { label = "content" }) {}
                }
            }
            val renderer = SoftwareRenderer(200, 100, Color.White)
            try {
                renderer.render(ui.render(200, 100))
                assertEquals(100f, observed)
                val first = findLabel(ui.semanticsTree(), "content") ?: error("missing content")
                assertEquals(100f, first.bounds.width)
                assertEquals(Color.Red, pixel(renderer, 50, 50))
                assertEquals(Color.White, pixel(renderer, 125, 50))

                width.value = 150
                renderer.render(ui.render(200, 100))
                assertEquals(150f, observed)
                val second = findLabel(ui.semanticsTree(), "content") ?: error("missing updated content")
                assertEquals(150f, second.bounds.width)
                assertEquals(Color.Red, pixel(renderer, 125, 50))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun subcomposeLayoutPlacesAndDrawsSlotsOnFirstRender() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                SubcomposeLayout { constraints ->
                    val first = subcompose("first") {
                        Box(Modifier.size(20.dp, 10.dp).background(Color.Red).semantics { label = "first" }) {}
                    }
                    val second = subcompose("second") {
                        Box(Modifier.size(20.dp, 10.dp).background(Color.Blue).semantics { label = "second" }) {}
                    }
                    val a = first.single().measure(constraints)
                    val b = second.single().measure(constraints)
                    layout(40, 10) { originX, originY ->
                        a.place(originX, originY)
                        b.place(originX + 20, originY)
                    }
                }
            }
            val renderer = SoftwareRenderer(40, 10, Color.White)
            try {
                renderer.render(ui.render(40, 10))
                val tree = ui.semanticsTree()
                val first = findLabel(tree, "first") ?: error("first slot missing")
                val second = findLabel(tree, "second") ?: error("second slot missing")
                assertEquals(0f, first.bounds.left)
                assertEquals(20f, second.bounds.left)
                assertEquals(Color.Red, pixel(renderer, 5, 5))
                assertEquals(Color.Blue, pixel(renderer, 25, 5))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun lookaheadLayoutRendersContentAndRunsUsingLookahead() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var observedWidth = -1
            var observedHeight = -1
            var ran = false
            var scope: LookaheadLayoutScope? = null
            ui.setContent {
                LookaheadLayout {
                    scope = this
                    Box(
                        Modifier.size(30.dp, 20.dp)
                            .background(Color.Green)
                            .semantics { label = "lookahead" }
                            .usingLookahead {
                                ran = true
                                observedWidth = lookaheadWidth
                                observedHeight = lookaheadHeight
                            },
                    ) {}
                }
            }
            val renderer = SoftwareRenderer(60, 40, Color.White)
            try {
                renderer.render(ui.render(60, 40))
                assertTrue(ran)
                assertEquals(30, observedWidth)
                assertEquals(20, observedHeight)
                val layoutScope = scope ?: error("missing lookahead scope")
                assertEquals(30, layoutScope.lookaheadSize.width)
                assertEquals(20, layoutScope.lookaheadSize.height)
                val content = findLabel(ui.semanticsTree(), "lookahead") ?: error("missing lookahead content")
                assertEquals(30f, content.bounds.width)
                assertEquals(20f, content.bounds.height)
                assertEquals(Color.Green, pixel(renderer, 5, 5))
                assertEquals(Color.White, pixel(renderer, 50, 5))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun lookaheadUsesMeasurePolicyResultAndRunsUsingLookaheadOnce() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            var runs = 0
            var policyCalls = 0
            var observed = IntSize.Zero
            ui.setContent {
                LookaheadLayout(
                    {
                        Box(
                            Modifier.size(30.dp, 20.dp).usingLookahead {
                                runs++
                                observed = lookaheadSize
                            },
                        ) {}
                    },
                    measurePolicy = object : MeasurePolicy {
                        override fun measure(
                            scope: MeasureScope,
                            measurables: List<Measurable>,
                            constraints: Constraints,
                        ): MeasureResult {
                            policyCalls++
                            val placeable = measurables.single().measure(Constraints(0, 30, 0, 20))
                            return scope.layout(50, 40) { originX, originY ->
                                placeable.place(originX, originY)
                            }
                        }
                    },
                )
            }
            ui.render(60, 40)
            assertEquals(1, policyCalls)
            assertEquals(1, runs)
            assertEquals(IntSize(50, 40), observed)
        }
    }

    private fun findLabel(node: SemanticsNode?, label: String): SemanticsNode? {
        if (node == null) return null
        if (node.properties.label == label) return node
        for (child in node.children) findLabel(child, label)?.let { return it }
        return null
    }

    private fun pixel(renderer: SoftwareRenderer, x: Int, y: Int): Color =
        Color.fromArgb(renderer.pixels[y * renderer.width + x])
}
