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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.LocalLayoutDirection
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.drawWithContent
import cn.enaium.compencil.ui.onFocusChanged
import kotlin.math.abs
import kotlin.jvm.JvmInline

/** Horizontal spacing inserted between repeated marquee content passes. */
fun interface MarqueeSpacing {

    fun Density.calculateSpacing(contentWidth: Int, containerWidth: Int): Int

    companion object {
        /** A spacing equal to [fraction] of the container width. */
        fun fractionOfContainer(fraction: Float): MarqueeSpacing {
            require(fraction.isFinite() && fraction >= 0f) { "fraction must be finite and non-negative: $fraction" }
            return MarqueeSpacing { _, containerWidth ->
                (containerWidth * fraction).roundToIntCompat()
            }
        }
    }
}

/** A fixed marquee spacing. */
fun MarqueeSpacing(spacing: Dp): MarqueeSpacing = MarqueeSpacing { _, _ ->
    spacing.roundToPx()
}

/** Controls when [basicMarquee] runs. */
@JvmInline
value class MarqueeAnimationMode private constructor(val value: Int) {
    companion object {
        val Immediately: MarqueeAnimationMode = MarqueeAnimationMode(0)
        val WhileFocused: MarqueeAnimationMode = MarqueeAnimationMode(1)
    }
}

/** Defaults used by [basicMarquee]. */
object MarqueeDefaults {
    val Iterations: Int = 3
    val RepeatDelayMillis: Int = 1_200
    val Spacing: MarqueeSpacing = MarqueeSpacing.fractionOfContainer(1f / 3f)
    val Velocity: Dp = 30.dp
}

private class MarqueeState {
    var contentWidth by mutableStateOf(0)
    var viewportWidth by mutableStateOf(0)
    var offsetPx by mutableStateOf(0f)

    fun update(content: Int, viewport: Int) {
        if (contentWidth != content) contentWidth = content
        if (viewportWidth != viewport) viewportWidth = viewport
    }
}

private class MarqueeLayoutElement(
    private val onMeasured: (contentWidth: Int, viewportWidth: Int) -> Unit,
) : LayoutModifier {

    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val content = measurable.measure(
            Constraints(
                minWidth = 0,
                maxWidth = Constraints.Infinity,
                minHeight = constraints.minHeight,
                maxHeight = constraints.maxHeight,
            ),
        )
        val viewportWidth = content.width.coerceAtMost(constraints.maxWidth)
        val width = constraints.constrainWidth(viewportWidth)
        val height = constraints.constrainHeight(content.height)
        onMeasured(content.width, width)
        return scope.layout(width, height) { originX, originY ->
            content.place(originX, originY)
        }
    }

    override fun minIntrinsicWidth(scope: MeasureScope, measurable: Measurable, height: Int): Int = 0

    override fun maxIntrinsicWidth(scope: MeasureScope, measurable: Measurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)

    override fun minIntrinsicHeight(scope: MeasureScope, measurable: Measurable, width: Int): Int =
        measurable.minIntrinsicHeight(Constraints.Infinity)

    override fun maxIntrinsicHeight(scope: MeasureScope, measurable: Measurable, width: Int): Int =
        measurable.maxIntrinsicHeight(Constraints.Infinity)
}

/**
 * Scrolls content horizontally when it is wider than its available container.
 *
 * The content is clipped to the container and repeated with [spacing] after a
 * pass when more than one iteration is requested.
 */
@Composable
fun Modifier.basicMarquee(
    iterations: Int = MarqueeDefaults.Iterations,
    animationMode: MarqueeAnimationMode = MarqueeAnimationMode.Immediately,
    repeatDelayMillis: Int = MarqueeDefaults.RepeatDelayMillis,
    initialDelayMillis: Int = if (animationMode == MarqueeAnimationMode.Immediately) repeatDelayMillis else 0,
    spacing: MarqueeSpacing = MarqueeDefaults.Spacing,
    velocity: Dp = MarqueeDefaults.Velocity,
): Modifier {
    require(iterations >= 0) { "iterations must be non-negative: $iterations" }
    require(repeatDelayMillis >= 0) { "repeatDelayMillis must be non-negative: $repeatDelayMillis" }
    require(initialDelayMillis >= 0) { "initialDelayMillis must be non-negative: $initialDelayMillis" }
    require(velocity.value.isFinite() && velocity.value != 0f) { "velocity must be finite and non-zero: $velocity" }

    val state = remember { MarqueeState() }
    val focusState = remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val focused = if (animationMode == MarqueeAnimationMode.WhileFocused) {
        focusState.value
    } else {
        true
    }
    val contentWidth = state.contentWidth
    val viewportWidth = state.viewportWidth
    val overflow = contentWidth > viewportWidth && viewportWidth > 0
    val spacingPx = with(spacing) {
        with(density) { calculateSpacing(contentWidth, viewportWidth) }
    }
    val rawVelocityPx = with(density) { velocity.toPx() }
    val velocityPx = abs(rawVelocityPx).coerceAtLeast(1f)
    val distance = contentWidth + spacingPx

    LaunchedEffect(
        overflow,
        contentWidth,
        viewportWidth,
        iterations,
        animationMode,
        repeatDelayMillis,
        initialDelayMillis,
        spacingPx,
        rawVelocityPx,
        velocityPx,
        focused,
    ) {
        if (!overflow || !focused || iterations == 0) {
            state.offsetPx = 0f
            return@LaunchedEffect
        }
        val durationNanos = ((distance / velocityPx) * 1_000_000_000.0).toLong().coerceAtLeast(1L)
        val repeatDelayNanos = repeatDelayMillis.toLong() * 1_000_000L
        var completed = 0
        var startTime = withFrameNanos { it } + initialDelayMillis.toLong() * 1_000_000L
        while (completed < iterations) {
            val now = withFrameNanos { it }
            if (now < startTime) {
                state.offsetPx = 0f
                continue
            }
            val elapsed = now - startTime
            if (elapsed >= durationNanos) {
                completed++
                if (completed >= iterations) {
                    state.offsetPx = 0f
                    break
                }
                startTime += durationNanos + repeatDelayNanos
                state.offsetPx = 0f
            } else {
                state.offsetPx = (elapsed.toDouble() / 1_000_000_000.0 * velocityPx).toFloat()
            }
        }
    }

    var chain = this.then(
        MarqueeLayoutElement { measuredContent, measuredViewport ->
            state.update(measuredContent, measuredViewport)
        },
    )
    if (animationMode == MarqueeAnimationMode.WhileFocused) {
        chain = chain.onFocusChanged { focusState.value = it.hasFocus }
    }
    return chain.drawWithContent {
        val drawParent = this@drawWithContent
        val clipWidth = size.width
        val clipHeight = size.height
        val offset = state.offsetPx
        val clipWindowOffset = if (rawVelocityPx > 0f) {
            when (layoutDirection) {
                LayoutDirection.Ltr -> offset
                LayoutDirection.Rtl -> -offset + contentWidth * 2f + spacingPx - clipWidth
            }
        } else {
            when (layoutDirection) {
                LayoutDirection.Ltr -> -offset + distance
                LayoutDirection.Rtl -> offset + contentWidth - clipWidth
            }
        }
        clipRect(Rect(0f, 0f, clipWidth, clipHeight)) {
            translate(left = -clipWindowOffset, top = 0f) {
                if (clipWindowOffset < contentWidth && clipWindowOffset + clipWidth > 0f) {
                    drawParent.drawContent()
                }
                if (clipWindowOffset + clipWidth > distance && clipWindowOffset < distance + contentWidth) {
                    translate(left = distance.toFloat(), top = 0f) {
                        drawParent.drawContent()
                    }
                }
            }
        }
    }
}
