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

import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Saver
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.drawArc
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.semantics
import kotlin.math.roundToInt

/** State for a single-thumb Material 3 slider. */
class SliderState(
    value: Float = 0f,
    val steps: Int = 0,
    val trackRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    init {
        require(steps >= 0) { "steps must be non-negative" }
        require(trackRange.start < trackRange.endInclusive) { "trackRange must be increasing" }
    }

    private var rawValue by mutableStateOf(coerce(value))

    var value: Float
        get() = rawValue
        set(newValue) {
            rawValue = coerce(newValue).let { if (shouldAutoSnap) snap(it) else it }
        }

    var shouldAutoSnap: Boolean = true
    var isDragging by mutableStateOf(false)
        internal set

    val coercedValueAsFraction: Float
        get() = ((value - trackRange.start) / (trackRange.endInclusive - trackRange.start)).coerceIn(0f, 1f)

    fun dispatchRawDelta(delta: Float) {
        value += delta * (trackRange.endInclusive - trackRange.start)
    }

    internal fun commitFraction(fraction: Float) {
        value = trackRange.start + fraction.coerceIn(0f, 1f) * (trackRange.endInclusive - trackRange.start)
    }

    private fun coerce(value: Float): Float = value.coerceIn(trackRange.start, trackRange.endInclusive)

    private fun snap(value: Float): Float {
        if (steps == 0) return value
        val intervals = steps + 1
        val fraction = ((value - trackRange.start) / (trackRange.endInclusive - trackRange.start)).coerceIn(0f, 1f)
        val snapped = (fraction * intervals).roundToInt() / intervals.toFloat()
        return trackRange.start + snapped * (trackRange.endInclusive - trackRange.start)
    }

    companion object {
        fun Saver(steps: Int, trackRange: ClosedFloatingPointRange<Float>): Saver<SliderState, Any> =
            Saver(
                save = { it.value },
                restore = { restored -> SliderState((restored as Number).toFloat(), steps, trackRange) },
            )
    }
}

@Composable
fun rememberSliderState(
    value: Float = 0f,
    steps: Int = 0,
    trackRange: ClosedFloatingPointRange<Float> = 0f..1f,
): SliderState = rememberSaveable(saver = SliderState.Saver(steps, trackRange)) {
    SliderState(value, steps, trackRange)
}

/** State for a two-thumb Material 3 range slider. */
class RangeSliderState(
    startValue: Float = 0f,
    endValue: Float = 1f,
    val steps: Int = 0,
    val trackRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    init {
        require(steps >= 0) { "steps must be non-negative" }
        require(trackRange.start < trackRange.endInclusive) { "trackRange must be increasing" }
    }

    private var startState by mutableStateOf(coerce(startValue))
    private var endState by mutableStateOf(coerce(endValue))

    var startValue: Float
        get() = startState
        set(value) { startState = coerce(value).coerceAtMost(endState) }

    var endValue: Float
        get() = endState
        set(value) { endState = coerce(value).coerceAtLeast(startState) }
    var isDragging by mutableStateOf(false)
        internal set

    private fun coerce(value: Float): Float = value.coerceIn(trackRange.start, trackRange.endInclusive)

    internal fun setRange(start: Float, end: Float, snap: Boolean = true) {
        var a = coerce(start)
        var b = coerce(end)
        if (a > b) { val swap = a; a = b; b = swap }
        if (snap && steps > 0) {
            val intervals = steps + 1
            fun snapValue(v: Float): Float {
                val fraction = ((v - trackRange.start) / (trackRange.endInclusive - trackRange.start)).coerceIn(0f, 1f)
                return trackRange.start + (fraction * intervals).roundToInt() / intervals.toFloat() *
                    (trackRange.endInclusive - trackRange.start)
            }
            a = snapValue(a)
            b = snapValue(b)
        }
        startState = a.coerceAtMost(b)
        endState = b.coerceAtLeast(a)
    }

    companion object {
        fun Saver(steps: Int, trackRange: ClosedFloatingPointRange<Float>): Saver<RangeSliderState, Any> =
            Saver(
                save = { listOf(it.startValue, it.endValue) },
                restore = { restored ->
                    val values = restored as List<*>
                    RangeSliderState((values[0] as Number).toFloat(), (values[1] as Number).toFloat(), steps, trackRange)
                },
            )
    }
}

@Composable
fun rememberRangeSliderState(
    startValue: Float = 0f,
    endValue: Float = 1f,
    steps: Int = 0,
    trackRange: ClosedFloatingPointRange<Float> = 0f..1f,
): RangeSliderState = rememberSaveable(saver = RangeSliderState.Saver(steps, trackRange)) {
    RangeSliderState(startValue, endValue, steps, trackRange)
}


/** Colors used by a Material 3 slider. */
data class SliderColors(
    val thumbColor: Color,
    val activeTrackColor: Color,
    val inactiveTrackColor: Color,
    val activeTickColor: Color = activeTrackColor,
    val inactiveTickColor: Color = inactiveTrackColor,
)

object SliderDefaults {
    @Composable
    fun colors(
        thumbColor: Color = MaterialTheme.colorScheme.primary,
        activeTrackColor: Color = MaterialTheme.colorScheme.primary,
        inactiveTrackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
        activeTickColor: Color = MaterialTheme.colorScheme.onPrimary,
        inactiveTickColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    ): SliderColors = SliderColors(thumbColor, activeTrackColor, inactiveTrackColor, activeTickColor, inactiveTickColor)

    @Composable
    fun Thumb(
        interactionSource: MutableInteractionSource,
        colors: SliderColors = colors(),
        enabled: Boolean = true,
    ) {
        val active = animateFloatAsState(
            if (enabled && (interactionSource.isPressed.value || interactionSource.isHovered.value)) 1f else 0f,
            ControlMotion,
        ).value
        val layer = stateLayerAlpha(interactionSource, enabled)
        Canvas(cn.enaium.compencil.ui.Modifier.size(20.dp)) {
            val radius = size.width / 2f
            if (layer > 0f) {
                drawArc(0f, 360f, colors.thumbColor.withAlpha(layer * 0.5f), radius)
            }
            val thumbRadius = radius * (0.86f + 0.14f * active)
            drawArc(0f, 360f, colors.thumbColor, thumbRadius)
        }
    }

    @Composable
    fun Track(
        colors: SliderColors = colors(),
        enabled: Boolean = true,
        sliderState: SliderState,
    ) {
        val fraction = animatedSliderFraction(sliderState.coercedValueAsFraction, sliderState.isDragging)
        Canvas(cn.enaium.compencil.ui.Modifier.fillMaxWidth().height(16.dp)) {
            drawLine(cn.enaium.compencil.geometry.Offset(0f, size.height / 2f),
                cn.enaium.compencil.geometry.Offset(size.width, size.height / 2f),
                colors.inactiveTrackColor, size.height)
            drawLine(cn.enaium.compencil.geometry.Offset(0f, size.height / 2f),
                cn.enaium.compencil.geometry.Offset(size.width * fraction, size.height / 2f),
                colors.activeTrackColor, size.height)
        }
    }
}

@Composable
fun Slider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumb: (@Composable (SliderState) -> Unit)? = null,
    track: (@Composable (SliderState) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val handleWidth = with(density) { 4.dp.toPx() }
    val sideInset = handleWidth / 2f
    val fraction = state.coercedValueAsFraction
    val displayFraction = animatedSliderFraction(fraction, state.isDragging)
    val active = animateFloatAsState(
        if (enabled && (state.isDragging || interactionSource.isPressed.value || interactionSource.isHovered.value)) 1f else 0f,
        ControlMotion,
    ).value
    val layer = maxOf(stateLayerAlpha(interactionSource, enabled), 0.12f * active)
    val interaction = if (enabled) {
        Modifier.pointerInput { change ->
            when (change.type) {
                PointerEventType.Press, PointerEventType.Move -> if (
                    change.type == PointerEventType.Press || change.pressed
                ) {
                    val width = change.size.width.toFloat()
                    if (width > sideInset * 2) {
                        val updated = ((change.localPosition.x - sideInset) / (width - sideInset * 2))
                            .coerceIn(0f, 1f)
                        state.commitFraction(updated)
                        state.isDragging = true
                        onValueChange(state.value)
                        change.consume()
                    }
                }
                PointerEventType.Release -> {
                    state.isDragging = false
                    onValueChangeFinished?.invoke()
                }
                else -> Unit
            }
        }.hoverable(enabled, interactionSource).focusable(enabled, interactionSource)
    } else Modifier
    Box(
        modifier = modifier.fillMaxWidth().height(44.dp).then(interaction).semantics {
            role = SemanticsRole.Slider
            stateDescription = "${(fraction * 100).toInt()}%"
            disabled = !enabled
        },
        contentAlignment = Alignment.Center,
    ) {
        if (track != null) {
            track(state)
        } else {
            val alpha = if (enabled) 1f else 0.38f
            Canvas(Modifier.fillMaxSize()) {
                val centerY = size.height / 2f
                val trackHeight = with(density) { 16.dp.toPx() }
                val gap = with(density) { 6.dp.toPx() }
                val thumbX = sideInset + (size.width - sideInset * 2) * displayFraction
                val activeEnd = (thumbX - gap - handleWidth / 2f).coerceAtLeast(0f)
                val inactiveStart = (thumbX + gap + handleWidth / 2f).coerceAtMost(size.width)
                if (activeEnd > 0f) {
                    drawRoundRect(
                        Rect(0f, centerY - trackHeight / 2f, activeEnd, centerY + trackHeight / 2f),
                        trackHeight / 2f,
                        colors.activeTrackColor.withAlpha(alpha),
                    )
                }
                if (inactiveStart < size.width) {
                    drawRoundRect(
                        Rect(inactiveStart, centerY - trackHeight / 2f, size.width, centerY + trackHeight / 2f),
                        trackHeight / 2f,
                        colors.inactiveTrackColor.withAlpha(alpha),
                    )
                }
            }
        }
        if (thumb != null) {
            Layout(
                modifier = Modifier.fillMaxSize(),
                measurePolicy = MeasurePolicy { scope, children, constraints ->
                    val placeable = children.single().measure(Constraints())
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val thumbX = sideInset + (width - sideInset * 2f).coerceAtLeast(0f) * displayFraction
                    val x = (thumbX - placeable.width / 2f).roundToInt()
                    val y = ((height - placeable.height) / 2f).roundToInt()
                    scope.layout(width, height) { _, _ -> placeable.place(x, y) }
                },
            ) {
                thumb(state)
            }
        } else {
            val alpha = if (enabled) 1f else 0.38f
            Canvas(Modifier.fillMaxSize()) {
                val centerY = size.height / 2f
                val thumbX = sideInset + (size.width - sideInset * 2) * displayFraction
                val halfHeight = with(density) { 22.dp.toPx() }
                val corner = with(density) { 2.dp.toPx() }
                if (layer > 0f) {
                    val haloWidth = with(density) { 20.dp.toPx() }
                    drawRoundRect(
                        Rect(thumbX - haloWidth / 2f, centerY - halfHeight, thumbX + haloWidth / 2f, centerY + halfHeight),
                        haloWidth / 2f,
                        colors.thumbColor.withAlpha(layer * alpha),
                    )
                }
                val expanded = with(density) { 2.dp.toPx() } * active
                drawRoundRect(
                    Rect(
                        thumbX - handleWidth / 2f - expanded,
                        centerY - halfHeight,
                        thumbX + handleWidth / 2f + expanded,
                        centerY + halfHeight,
                    ),
                    corner,
                    colors.thumbColor.withAlpha(alpha),
                )
            }
        }
    }
}

@Composable
fun Slider(
    state: SliderState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = Slider(state, onValueChange = {}, modifier = modifier, enabled = enabled)

@Composable
fun RangeSlider(
    state: RangeSliderState,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val activeColor = if (enabled) scheme.primary else scheme.onSurface.withAlpha(0.38f)
    val inactiveColor = if (enabled) scheme.surfaceContainerHighest else scheme.onSurface.withAlpha(0.12f)
    val range = state.trackRange.endInclusive - state.trackRange.start
    val startFraction = if (range == 0f) 0f else ((state.startValue - state.trackRange.start) / range).coerceIn(0f, 1f)
    val endFraction = if (range == 0f) 1f else ((state.endValue - state.trackRange.start) / range).coerceIn(0f, 1f)
    val displayedStart = animatedSliderFraction(startFraction, state.isDragging)
    val displayedEnd = animatedSliderFraction(endFraction, state.isDragging)
    val active = animateFloatAsState(
        if (enabled && (state.isDragging || source.isPressed.value || source.isHovered.value)) 1f else 0f,
        ControlMotion,
    ).value
    val interaction = if (enabled) {
        Modifier.pointerInput { change ->
            if (change.type == PointerEventType.Press || (change.type == PointerEventType.Move && change.pressed)) {
                val width = change.size.width.toFloat()
                if (width > 0f) {
                    val fraction = (change.localPosition.x / width).coerceIn(0f, 1f)
                    val value = state.trackRange.start + fraction * range
                    val toStart = kotlin.math.abs(value - state.startValue)
                    val toEnd = kotlin.math.abs(value - state.endValue)
                    if (toStart <= toEnd) state.setRange(value, state.endValue) else state.setRange(state.startValue, value)
                    onValueChange(state.startValue..state.endValue)
                    state.isDragging = true
                    change.consume()
                }
            } else if (change.type == PointerEventType.Release) {
                state.isDragging = false
                onValueChangeFinished?.invoke()
            }
        }.hoverable(enabled, source).focusable(enabled, source)
    } else Modifier
    val handleWidth = 4.dp
    val trackHeight = 16.dp
    Canvas(
        modifier.fillMaxWidth().height(44.dp).then(interaction).semantics {
            role = SemanticsRole.Slider
            stateDescription = "${(startFraction * 100).toInt()}% - ${(endFraction * 100).toInt()}%"
            disabled = !enabled
        },
    ) {
        val centerY = size.height / 2f
        val startX = size.width * displayedStart
        val endX = size.width * displayedEnd
        val trackPx = with(density) { trackHeight.toPx() }
        val handlePx = with(density) { handleWidth.toPx() }
        drawRoundRect(Rect(0f, centerY - trackPx / 2f, startX, centerY + trackPx / 2f), trackPx / 2f, inactiveColor)
        drawRoundRect(Rect(startX, centerY - trackPx / 2f, endX, centerY + trackPx / 2f), trackPx / 2f, activeColor)
        drawRoundRect(Rect(endX, centerY - trackPx / 2f, size.width, centerY + trackPx / 2f), trackPx / 2f, inactiveColor)
        if (active > 0f) {
            val haloPx = with(density) { 20.dp.toPx() }
            val haloColor = activeColor.withAlpha(0.12f * active)
            drawRoundRect(Rect(startX - haloPx / 2f, centerY - 22f, startX + haloPx / 2f, centerY + 22f),
                haloPx / 2f, haloColor)
            drawRoundRect(Rect(endX - haloPx / 2f, centerY - 22f, endX + haloPx / 2f, centerY + 22f),
                haloPx / 2f, haloColor)
        }
        val expanded = with(density) { 2.dp.toPx() } * active
        drawRoundRect(Rect(startX - handlePx / 2f - expanded, centerY - 22f,
            startX + handlePx / 2f + expanded, centerY + 22f), 2f, activeColor)
        drawRoundRect(Rect(endX - handlePx / 2f - expanded, centerY - 22f,
            endX + handlePx / 2f + expanded, centerY + 22f), 2f, activeColor)
    }
}

@Composable
fun RangeSlider(
    state: RangeSliderState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = RangeSlider(state, onValueChange = {}, modifier = modifier, enabled = enabled)

@Composable
fun RangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val state = remember(valueRange, steps) {
        RangeSliderState(value.start, value.endInclusive, steps, valueRange)
    }
    if (state.startValue != value.start || state.endValue != value.endInclusive) {
        state.setRange(value.start, value.endInclusive)
    }
    RangeSlider(state, onValueChange, modifier, enabled, onValueChangeFinished)
}
