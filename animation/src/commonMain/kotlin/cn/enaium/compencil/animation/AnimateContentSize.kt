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
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberCoroutineScope
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.clipToBounds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Reports the animated size to the parent and clips the measured content at the layout origin.
 * Apply before size-changing modifiers, once per independently animated layout.
 */
@Composable
fun Modifier.animateContentSize(
    animationSpec: AnimationSpec = tween(),
    alignment: Alignment = Alignment.TopStart,
    finishedListener: ((initialValue: IntSize, targetValue: IntSize) -> Unit)? = null,
    label: String = "animateContentSize",
): Modifier {
    val scope = rememberCoroutineScope()
    val element = remember { ContentSizeElement(scope, animationSpec) }
    val latestFinished = rememberUpdatedState(finishedListener)
    element.spec = animationSpec
    element.alignment = alignment
    element.finishedListener = { initial, target -> latestFinished.value?.invoke(initial, target) }
    return clipToBounds().then(element)
}

private class ContentSizeElement(
    private val scope: CoroutineScope,
    var spec: AnimationSpec,
) : LayoutModifier {
    private var animation: PropertyAnimation<IntSize>? = null
    private var job: Job? = null
    private var previousConstraints: Constraints? = null
    var alignment: Alignment = Alignment.TopStart
    var finishedListener: ((initialValue: IntSize, targetValue: IntSize) -> Unit)? = null
    private var animationStart: IntSize = IntSize.Zero
    private var animationTarget: IntSize = IntSize.Zero

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val child = measurable.measure(constraints)
        val width = constraints.constrainWidth(child.width)
        val height = constraints.constrainHeight(child.height)
        val displayed = animatedSize(width, height, constraints)
        val layoutWidth = constraints.constrainWidth(displayed.width)
        val layoutHeight = constraints.constrainHeight(displayed.height)
        return scope.layout(layoutWidth, layoutHeight) { x, y ->
            val offset = alignment.align(
                IntSize(child.width, child.height),
                IntSize(layoutWidth, layoutHeight),
                scope.layoutDirection,
            )
            child.place(x + offset.x, y + offset.y)
        }
    }

    private fun animatedSize(width: Int, height: Int, constraints: Constraints): IntSize {
        val track = animation
        if (track == null) {
            val size = IntSize(width, height)
            animation = PropertyAnimation(size, spec, ::interpolateSize)
            previousConstraints = constraints
            return size
        }
        val oldTarget = track.target
        val sameSize = oldTarget.width == width && oldTarget.height == height
        if (sameSize && track.spec == spec && previousConstraints == constraints) return track.value

        val target = if (sameSize) oldTarget else IntSize(width, height)
        val size = track.value
        val startWidth = constraints.constrainWidth(previousConstraints?.constrainWidth(size.width) ?: size.width)
        val startHeight = constraints.constrainHeight(previousConstraints?.constrainHeight(size.height) ?: size.height)
        val constrainedStart = if (startWidth != size.width || startHeight != size.height) {
            IntSize(startWidth, startHeight)
        } else null
        previousConstraints = constraints
        val initial = track.value
        if (track.retarget(target, spec, constrainedStart)) {
            if (!track.running) {
                job?.cancel()
                job = null
                finishedListener?.invoke(initial, target)
            } else {
                if (job == null) {
                    animationStart = initial
                    animationTarget = target
                    job = scope.launch {
                        while (track.running) track.advance(withFrameNanos { it })
                        job = null
                        finishedListener?.invoke(animationStart, animationTarget)
                    }
                } else {
                    animationTarget = target
                }
            }
        }
        return track.value
    }
}

private fun interpolateSize(start: IntSize, end: IntSize, fraction: Float): IntSize = IntSize(
    interpolateInt(start.width, end.width, fraction),
    interpolateInt(start.height, end.height, fraction),
)
