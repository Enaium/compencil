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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.BroadcastFrameClock
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AnimationParityTest {

    private val linear = tween(100, LinearEasing)

    private fun ndConverter(): TwoWayConverter<FloatArray, AnimationVectorND> =
        floatArrayConverter({ it.copyOf() }, { it.copyOf() })

    @Test
    fun arbitraryDimensionsAnimateThroughTweenSpringDecayAndInfinite() = runTest {
        assertEquals(5, AnimationVectorND(5).size)
        assertEquals(listOf(1f, 2f, 3f, 4f, 5f), AnimationVectorND(1f, 2f, 3f, 4f, 5f).toList())
        assertEquals(listOf(1f, 2f, 3f, 4f, 5f), ImmutableAnimationVectorND(listOf(1f, 2f, 3f, 4f, 5f)).toList())
        val converter = ndConverter()
        val start = floatArrayOf(0f, 0f, 0f, 0f, 0f)
        val end = floatArrayOf(10f, 20f, 30f, 40f, 50f)
        val mid = floatArrayOf(5f, 10f, 15f, 20f, 25f)

        val tweenAnimation = TargetBasedAnimation(tween(100, LinearEasing), converter, start, end)
        assertEquals(mid.toList(), tweenAnimation.valueAt(50_000_000L).toList())
        assertEquals(end.toList(), tweenAnimation.valueAt(500_000_000L).toList())
        assertEquals(5, tweenAnimation.getVelocityVectorFromNanos(50_000_000L).size)

        val clock = BroadcastFrameClock()
        val springValue = Animatable(start.copyOf(), converter)
        val springJob = launch(clock) {
            springValue.animateTo(end.copyOf(), spring(dampingRatio = 0.5f, stiffness = 400f))
        }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        var time = 0L
        var frames = 0
        while (!springJob.isCompleted && frames < 2000) {
            time += 16_000_000L
            clock.sendFrame(time)
            runCurrent()
            frames++
        }
        assertTrue(springJob.isCompleted, "5D spring did not settle")
        assertEquals(end.toList(), springValue.value.toList())

        val decayValue = Animatable(start.copyOf(), converter)
        val decayJob = launch(clock) {
            decayValue.animateDecay(
                initialVelocity = floatArrayOf(10f, 20f, 30f, 40f, 50f),
                animationSpec = exponentialDecay(),
            )
        }
        runCurrent()
        clock.sendFrame(time)
        runCurrent()
        var decayFrames = 0
        while (!decayJob.isCompleted && decayFrames < 2000) {
            time += 16_000_000L
            clock.sendFrame(time)
            runCurrent()
            decayFrames++
        }
        assertTrue(decayJob.isCompleted, "5D decay did not settle")
        val decayed = decayValue.value
        assertEquals(2f, decayed[1] / decayed[0].coerceAtLeast(0.0001f), absoluteTolerance = 0.01f)
        assertEquals(3f, decayed[2] / decayed[0].coerceAtLeast(0.0001f), absoluteTolerance = 0.01f)

        var infinite: State<FloatArray>? = null
        UiComposition().use { ui ->
            ui.setContent {
                val transition = rememberInfiniteTransition(label = "nd")
                infinite = transition.animateValue(
                    initialValue = start.copyOf(),
                    targetValue = end.copyOf(),
                    animationSpec = infiniteRepeatable(tween(100, LinearEasing)),
                    converter = converter,
                )
            }
            ui.sendFrame(0L)
            ui.sendFrame(50_000_000L)
            assertEquals(mid.toList(), infinite!!.value.toList())
        }
    }

    @Test
    fun targetKeyframesUseTimestampsAndIntervalStartEasing() {
        val startEasing = keyframes<Float> {
            durationMillis = 100
            0f at 0 using Easing { it * it }
            100f atFraction(1f)
        }
        val eased = TargetBasedAnimation(startEasing, Float.VectorConverter, 0f, 200f)
        assertEquals(25f, eased.valueAt(50_000_000L), absoluteTolerance = 0.01f)
        assertEquals(100f, eased.valueAt(100_000_000L), absoluteTolerance = 0.01f)

        val multipleFrames = keyframes<Float> {
            durationMillis = 100
            0f at 0
            50f at 50 using Easing { it * it }
            100f at 100
        }
        val piecewise = TargetBasedAnimation(multipleFrames, Float.VectorConverter, 0f, 200f)
        assertEquals(25f, piecewise.valueAt(25_000_000L), absoluteTolerance = 0.01f)
        assertEquals(62.5f, piecewise.valueAt(75_000_000L), absoluteTolerance = 0.01f)
        assertEquals(100f, piecewise.valueAt(100_000_000L), absoluteTolerance = 0.01f)
    }

    @Test
    fun animatedContentSizeTransformAnimatesAndClips() {
        val expanded = mutableStateOf(false)
        var size = IntSize.Zero
        UiComposition().use { ui ->
            ui.setContent {
                AnimatedContent(
                    targetState = expanded.value,
                    modifier = Modifier.onPlaced { size = it.size },
                    transitionSpec = {
                        (fadeIn(tween(100, LinearEasing)) togetherWith fadeOut(tween(100, LinearEasing))) using
                            SizeTransform(clip = true) { _, _ -> tween(100, LinearEasing) }
                    },
                    contentAlignment = Alignment.TopStart,
                ) { state ->
                    Box(
                        Modifier
                            .size(if (state) 40.dp else 20.dp, 20.dp)
                            .background(if (state) Color.Red else Color.Blue),
                    ) {}
                }
            }
            ui.draw()
            assertEquals(IntSize(20, 20), size)
            expanded.value = true
            ui.draw()
            ui.draw(0)
            val middle = ui.draw(50)
            assertEquals(IntSize(30, 20), size)
            assertEquals(Color.White, middle.pixel(35, 5))
            ui.draw(100)
            assertEquals(IntSize(40, 20), size)
        }
    }

    @Test
    fun seekableTransitionSeeksAndAnimatesChildren() {
        val seekable = SeekableTransitionState(0)
        lateinit var width: State<Dp>
        lateinit var scope: CoroutineScope
        UiComposition().use { ui ->
            ui.setContent {
                scope = rememberCoroutineScope()
                val transition = updateTransition(seekable)
                width = transition.animateDp(linear) { (it * 10).dp }
            }
            ui.draw()
            assertEquals(0.dp, width.value)

            seekable.seekTo(0.5f, 1)
            ui.draw()
            assertEquals(0.5f, seekable.fraction)
            assertEquals(0, seekable.currentState)
            assertEquals(5.dp, width.value)

            seekable.seekTo(1f)
            ui.draw()
            assertEquals(1f, seekable.fraction)
            assertEquals(1, seekable.currentState)
            assertEquals(10.dp, width.value)

            val job = scope.launch { seekable.animateTo(0, linear) }
            ui.draw()
            ui.draw(0)
            ui.draw(50)
            assertEquals(5.dp, width.value)
            ui.draw(100)
            assertEquals(0.dp, width.value)
            assertEquals(0, seekable.currentState)
            assertTrue(job.isCompleted)
        }
    }

    private fun UiComposition.draw(millis: Long? = null): SoftwareRenderer {
        if (millis != null) sendFrame(millis * 1_000_000L)
        val renderer = SoftwareRenderer(100, 60, Color.White)
        renderer.render(render(renderer.width, renderer.height))
        return renderer
    }

    private fun SoftwareRenderer.pixel(x: Int, y: Int) = Color.fromArgb(pixels[y * width + x])
}
