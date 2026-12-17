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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.ColorSpace
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.VectorGroup
import cn.enaium.compencil.graphics.VectorPath
import cn.enaium.compencil.graphics.imageVector
import cn.enaium.compencil.runtime.BroadcastFrameClock
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.ui.UiComposition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AnimationSpecTest {

    @Test
    fun springConvergesWithOvershoot() = runTest {
        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val job = launch(clock) {
            animatable.animateTo(100f, SpringSpec(dampingRatio = 0.4f, stiffness = 200f))
        }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        var maxValue = 0f
        var time = 0L
        var frames = 0
        while (!job.isCompleted && frames < 2000) {
            time += 16_000_000L
            clock.sendFrame(time)
            runCurrent()
            if (animatable.value > maxValue) maxValue = animatable.value
            frames++
        }
        assertTrue(maxValue > 100f, "expected spring overshoot, max=$maxValue")
        assertTrue(job.isCompleted)
        assertEquals(100f, animatable.value)
        assertFalse(animatable.isRunning)
    }

    @Test
    fun springVisibilityThresholdSettlesEarlier() = runTest {
        val defaultDuration = createVectorAnimation(
            SpringSpec(dampingRatio = 1f, stiffness = 1500f),
            AnimationVector1D(0f),
            AnimationVector1D(100f),
        ).durationNanos
        val largeThresholdSpec = SpringSpec(dampingRatio = 1f, stiffness = 1500f, visibilityThreshold = 20f)
        val largeDuration = createVectorAnimation(
            largeThresholdSpec,
            AnimationVector1D(0f),
            AnimationVector1D(100f),
        ).durationNanos
        assertTrue(largeDuration < defaultDuration, "large threshold should settle earlier: $largeDuration vs $defaultDuration")

        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val job = launch(clock) { animatable.animateTo(100f, largeThresholdSpec) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        var time = 0L
        var frames = 0
        while (!job.isCompleted && frames < 2000) {
            time += 16_000_000L
            clock.sendFrame(time)
            runCurrent()
            frames++
        }
        assertTrue(job.isCompleted, "spring with large visibility threshold did not settle")
        assertTrue(time < defaultDuration, "expected settle before default duration, $time >= $defaultDuration")
        assertEquals(100f, animatable.value)
    }

    @Test
    fun keyframesRetainExplicitFinalValue() = runTest {
        val spec = keyframes {
            durationMillis = 100
            0f at 0
            0.5f at 100
        }
        assertEquals(0.5f, spec.fractionAt(100f), absoluteTolerance = 0.0001f)
        assertEquals(0.5f, spec.ease(1f), absoluteTolerance = 0.0001f)
        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val job = launch(clock) { animatable.animateTo(100f, spec) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(50_000_000L)
        runCurrent()
        assertEquals(25f, animatable.value, absoluteTolerance = 0.01f)
        clock.sendFrame(100_000_000L)
        runCurrent()
        assertEquals(50f, animatable.value, absoluteTolerance = 0.01f)
        assertTrue(job.isCompleted)
    }

    @Test
    fun colorAnimationPreservesCommonColorSpace() = runTest {
        val p3 = Color.fromArgb(255, 200, 100, 50, ColorSpace.DisplayP3)
        val p3End = Color.fromArgb(255, 100, 200, 150, ColorSpace.DisplayP3)
        val linear = Color.fromArgb(255, 80, 140, 220, ColorSpace.LinearSrgb)
        val linearEnd = Color.fromArgb(255, 40, 60, 100, ColorSpace.LinearSrgb)

        for (color in listOf(p3, linear, Color.Red)) {
            val roundTrip = Color.VectorConverter.convertFromVector(Color.VectorConverter.convertToVector(color))
            assertEquals(color, roundTrip)
            assertEquals(color.colorSpace, roundTrip.colorSpace)
        }

        val clock = BroadcastFrameClock()
        val animatable = Animatable(p3, Color.VectorConverter)
        val job = launch(clock) { animatable.animateTo(p3End, tween(100, LinearEasing)) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(50_000_000L)
        runCurrent()
        val mid = animatable.value
        assertEquals(ColorSpace.DisplayP3, mid.colorSpace)
        assertEquals(150, mid.red)
        assertEquals(150, mid.green)
        assertEquals(100, mid.blue)
        clock.sendFrame(100_000_000L)
        runCurrent()
        assertTrue(job.isCompleted)
        assertEquals(p3End, animatable.value)

        val midP3 = interpolateColor(p3, p3End, 0.5f)
        assertEquals(ColorSpace.DisplayP3, midP3.colorSpace)
        assertEquals(150, midP3.red)
        assertEquals(150, midP3.green)
        assertEquals(100, midP3.blue)

        val midLinear = interpolateColor(linear, linearEnd, 0.5f)
        assertEquals(ColorSpace.LinearSrgb, midLinear.colorSpace)
        assertEquals(60, midLinear.red)
        assertEquals(100, midLinear.green)
        assertEquals(160, midLinear.blue)

        val srgb = Color.fromArgb(255, 0, 120, 240)
        val mixed = interpolateColor(srgb, p3End, 0.5f)
        val convertedEnd = p3End.convert(ColorSpace.Srgb)
        assertEquals(ColorSpace.Srgb, mixed.colorSpace)
        assertTrue(kotlin.math.abs(mixed.red - (srgb.red + convertedEnd.red) / 2) <= 1)
        assertTrue(kotlin.math.abs(mixed.green - (srgb.green + convertedEnd.green) / 2) <= 1)
        assertTrue(kotlin.math.abs(mixed.blue - (srgb.blue + convertedEnd.blue) / 2) <= 1)
    }

    @Test
    fun keyframesEvaluateAtTimes() = runTest {
        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val spec = keyframes {
            durationMillis = 200
            0f at 0
            1.25f at 100
            1f at 200
        }
        val job = launch(clock) { animatable.animateTo(100f, spec) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(50_000_000L)
        runCurrent()
        assertEquals(62.5f, animatable.value, absoluteTolerance = 0.01f)
        clock.sendFrame(100_000_000L)
        runCurrent()
        assertEquals(125f, animatable.value, absoluteTolerance = 0.01f)
        assertFalse(job.isCompleted)
        clock.sendFrame(200_000_000L)
        runCurrent()
        assertEquals(100f, animatable.value)
        assertTrue(job.isCompleted)
    }

    @Test
    fun repeatableRestartsAndReverses() = runTest {
        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val job = launch(clock) { animatable.animateTo(10f, repeatable(3, tween(100, LinearEasing))) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(50_000_000L)
        runCurrent()
        assertEquals(5f, animatable.value)
        clock.sendFrame(100_000_000L)
        runCurrent()
        assertEquals(0f, animatable.value)
        clock.sendFrame(150_000_000L)
        runCurrent()
        assertEquals(5f, animatable.value)
        clock.sendFrame(300_000_000L)
        runCurrent()
        assertEquals(10f, animatable.value)
        assertTrue(job.isCompleted)

        val reverseClock = BroadcastFrameClock()
        val reversed = Animatable(0f, Float.VectorConverter)
        val reverseJob = launch(reverseClock) {
            reversed.animateTo(10f, repeatable(2, tween(100, LinearEasing), RepeatMode.Reverse))
        }
        runCurrent()
        reverseClock.sendFrame(0L)
        runCurrent()
        reverseClock.sendFrame(50_000_000L)
        runCurrent()
        assertEquals(5f, reversed.value)
        reverseClock.sendFrame(100_000_000L)
        runCurrent()
        assertEquals(10f, reversed.value)
        reverseClock.sendFrame(150_000_000L)
        runCurrent()
        assertEquals(5f, reversed.value)
        reverseClock.sendFrame(200_000_000L)
        runCurrent()
        assertEquals(0f, reversed.value)
        assertTrue(reverseJob.isCompleted)
    }

    @Test
    fun animatableCancelsPreviousAndStopKeepsValue() = runTest {
        val clock = BroadcastFrameClock()
        val animatable = Animatable(0f, Float.VectorConverter)
        val first = launch(clock) { animatable.animateTo(100f, tween(100, LinearEasing)) }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(50_000_000L)
        runCurrent()
        assertEquals(50f, animatable.value)

        val second = launch(clock) { animatable.animateTo(0f, tween(100, LinearEasing)) }
        runCurrent()
        assertTrue(first.isCancelled)
        clock.sendFrame(75_000_000L)
        runCurrent()
        clock.sendFrame(125_000_000L)
        runCurrent()
        assertEquals(25f, animatable.value)

        val third = launch(clock) { animatable.animateTo(100f, tween(100, LinearEasing)) }
        runCurrent()
        assertTrue(second.isCancelled)
        clock.sendFrame(150_000_000L)
        runCurrent()
        clock.sendFrame(200_000_000L)
        runCurrent()
        assertEquals(62.5f, animatable.value)
        animatable.stop()
        runCurrent()
        assertTrue(third.isCancelled)
        clock.sendFrame(300_000_000L)
        runCurrent()
        assertEquals(62.5f, animatable.value)
        assertFalse(animatable.isRunning)

        animatable.snapTo(5f)
        assertEquals(5f, animatable.value)
        assertEquals(5f, animatable.targetValue)
    }

    @Test
    fun infiniteTransitionUsesFrameClockAndRepeatableSpec() {
        var observed: State<Float>? = null
        UiComposition().use { ui ->
            ui.setContent {
                val transition = rememberInfiniteTransition(label = "test")
                observed = transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 100f,
                    animationSpec = infiniteRepeatable(tween(100, LinearEasing)),
                )
            }
            ui.sendFrame(0L)
            ui.sendFrame(50_000_000L)
            assertEquals(50f, observed!!.value, absoluteTolerance = 0.01f)
            ui.sendFrame(100_000_000L)
            assertEquals(0f, observed!!.value, absoluteTolerance = 0.01f)
            ui.sendFrame(150_000_000L)
            assertEquals(50f, observed!!.value, absoluteTolerance = 0.01f)
        }
    }

    @Test
    fun infiniteTransitionHonorsInitialStartOffset() {
        var observed: State<Float>? = null
        UiComposition().use { ui ->
            ui.setContent {
                val transition = rememberInfiniteTransition(
                    label = "offset",
                    initialStartOffset = StartOffset(50, StartOffsetType.Delay),
                )
                observed = transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 100f,
                    animationSpec = infiniteRepeatable(tween(100, LinearEasing)),
                )
            }
            ui.sendFrame(0L)
            ui.sendFrame(50_000_000L)
            assertEquals(0f, observed!!.value, absoluteTolerance = 0.01f)
            ui.sendFrame(100_000_000L)
            assertEquals(50f, observed!!.value, absoluteTolerance = 0.01f)
        }
    }

    @Test
    fun vectorConvertersRoundTripAndInterpolate() {
        assertEquals(AnimationVector1D(1.5f), Float.VectorConverter.convertToVector(1.5f))
        val color = Color.VectorConverter.convertFromVector(AnimationVector4D(255f, 0f, 128f, 255f))
        assertEquals(Color.fromArgb(255, 255, 0, 128), color)
        assertEquals(Offset(1f, 2f), Offset.VectorConverter.convertFromVector(AnimationVector2D(1f, 2f)))
        assertEquals(Size(3f, 4f), Size.VectorConverter.convertFromVector(AnimationVector2D(3f, 4f)))
        assertEquals(Rect(1f, 2f, 3f, 4f), Rect.VectorConverter.convertFromVector(AnimationVector4D(1f, 2f, 3f, 4f)))
        assertEquals(IntOffset(3, 4), IntOffset.VectorConverter.convertFromVector(AnimationVector2D(3f, 4f)))
        assertEquals(IntSize(5, 6), IntSize.VectorConverter.convertFromVector(AnimationVector2D(5f, 6f)))
        assertEquals(2.dp, Dp.VectorConverter.convertFromVector(Dp.VectorConverter.convertToVector(2.dp)))
    }

    @Test
    fun animatedVectorTargetsTrimAlphaAndTransform() {
        val image = imageVector(
            name = "test",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ) {
            group(name = "group", rotate = 0f, alpha = 1f) {
                path(
                    name = "path",
                    fill = Brush.Solid(Color.Red),
                    trimPathEnd = 0f,
                    pathBuilder = {
                        moveTo(0f, 0f)
                        lineTo(24f, 24f)
                    },
                )
            }
        }
        val animated = animatedImageVector(image) {
            target("path", AnimatedVectorProperty.TrimPathEnd, 0f, 1f)
            target("group", AnimatedVectorProperty.Rotation, 0f, 90f)
            alpha("group", 0f, 1f)
        }
        val evaluated = animated.evaluate(0.5f)
        val rootGroup = evaluated.root.children.single() as VectorGroup
        val group = rootGroup.children.single() as VectorGroup
        val path = group.children.single() as VectorPath
        assertEquals(45f, group.rotation, absoluteTolerance = 0.001f)
        assertEquals(0.5f, group.alpha, absoluteTolerance = 0.001f)
        assertEquals(0.5f, path.trimPathEnd, absoluteTolerance = 0.001f)
    }
}
