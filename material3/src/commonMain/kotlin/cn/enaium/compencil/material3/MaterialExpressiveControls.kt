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

import cn.enaium.compencil.animation.AnimationSpec
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.rememberRepeatingPhase
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.graphics.Stroke
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.drawArc
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import kotlin.math.PI
import kotlin.math.sin

/** Size options for [ToggleButton]. */
class ToggleButtonSize internal constructor(
    val height: Dp,
    val iconSize: Dp,
) {
    companion object {
        val ExtraSmall = ToggleButtonSize(32.dp, 16.dp)
        val Small = ToggleButtonSize(40.dp, 18.dp)
        val Medium = ToggleButtonSize(48.dp, 20.dp)
        val Large = ToggleButtonSize(56.dp, 24.dp)
        val ExtraLarge = ToggleButtonSize(64.dp, 28.dp)
    }
}

/** Shapes used by [ToggleButton] in its checked and unchecked states. */
data class ToggleButtonShapes(val shape: Shape = RoundedCornerShape(16.dp))

data class ToggleButtonColors(
    val checkedContainerColor: Color,
    val checkedContentColor: Color,
    val uncheckedContainerColor: Color,
    val uncheckedContentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

data class ToggleButtonElevation(val defaultElevation: Dp = 0.dp)

object ToggleButtonDefaults {
    val size: ToggleButtonSize get() = ToggleButtonSize.Small

    fun shapesFor(size: ToggleButtonSize): ToggleButtonShapes = ToggleButtonShapes()

    @Composable
    fun colors(): ToggleButtonColors {
        val scheme = MaterialTheme.colorScheme
        return ToggleButtonColors(
            checkedContainerColor = scheme.primary,
            checkedContentColor = scheme.onPrimary,
            uncheckedContainerColor = scheme.surfaceContainerHighest,
            uncheckedContentColor = scheme.onSurfaceVariant,
            disabledContainerColor = scheme.onSurface.withAlpha(0.12f),
            disabledContentColor = scheme.onSurface.withAlpha(0.38f),
        )
    }

    fun elevation(): ToggleButtonElevation = ToggleButtonElevation()

    fun contentPaddingFor(size: ToggleButtonSize, hasStartIcon: Boolean): Insets =
        Insets(left = if (hasStartIcon) 12.dp else 16.dp, right = 16.dp)
}

/** A filled toggle button that switches between primary and tonal colors. */
@Composable
fun ToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: ToggleButtonSize = ToggleButtonDefaults.size,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    shapes: ToggleButtonShapes = ToggleButtonDefaults.shapesFor(buttonSize),
    colors: ToggleButtonColors = ToggleButtonDefaults.colors(),
    elevation: ToggleButtonElevation? = ToggleButtonDefaults.elevation(),
    border: BorderStroke? = null,
    contentPadding: Insets = Insets(left = 16.dp, right = 16.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (checked) 1f else 0f, ControlMotion).value
    val enabledPosition = animateFloatAsState(if (enabled) 1f else 0f, ControlMotion).value
    val activeContainer = lerp(colors.uncheckedContainerColor, colors.checkedContainerColor, position)
    val container = lerp(colors.disabledContainerColor, activeContainer, enabledPosition)
    val activeContent = lerp(colors.uncheckedContentColor, colors.checkedContentColor, position)
    val contentColor = lerp(colors.disabledContentColor, activeContent, enabledPosition)
    val layer = stateLayerAlpha(source, enabled)
    val fill = contentColor.withAlpha(layer).compositeOver(container)
    val base = modifier
        .height(buttonSize.height)
        .clip(shapes.shape)
        .background(fill, shapes.shape)
        .then(if (border != null) Modifier.border(border.width, border.color, shapes.shape) else Modifier)
        .clickable(enabled, source, onClick = { onCheckedChange(!checked) })
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .padding(start = contentPadding.left, top = contentPadding.top, end = contentPadding.right, bottom = contentPadding.bottom)
    Row(base, verticalAlignment = Alignment.Center, horizontalArrangement = cn.enaium.compencil.ui.HorizontalArrangement.spacedBy(8.dp)) {
        if (icon != null) Box(Modifier.size(buttonSize.iconSize)) { icon() }
        cn.enaium.compencil.runtime.CompositionLocalProvider(cn.enaium.compencil.ui.LocalContentColor provides contentColor) {
            content()
        }
    }
}

/** Defaults for the wavy progress indicator family. */
object WavyProgressIndicatorDefaults {
    val LinearContainerHeight: Dp = 10.dp
    val CircularContainerSize: Dp = 48.dp
    val LinearIndicatorTrackGapSize: Dp = 4.dp
    val LinearTrackStopIndicatorSize: Dp = 4.dp
    val LinearDeterminateWavelength: Dp = 40.dp
    val LinearIndeterminateWavelength: Dp = 20.dp
    val indicatorAmplitude: (Float) -> Float = { 1f }
    val linearIndicatorStroke: Stroke = Stroke(width = 4f)
    val linearTrackStroke: Stroke = Stroke(width = 4f)
    val circularIndicatorStroke: Stroke = Stroke(width = 4f)
    val circularTrackStroke: Stroke = Stroke(width = 4f)
    val ProgressAnimationSpec: AnimationSpec = tween(500)

    @Composable
    val indicatorColor: Color get() = MaterialTheme.colorScheme.primary

    @Composable
    val trackColor: Color get() = MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
fun LinearWavyProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    stroke: Stroke = WavyProgressIndicatorDefaults.linearIndicatorStroke,
    trackStroke: Stroke = WavyProgressIndicatorDefaults.linearTrackStroke,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    stopSize: Dp = WavyProgressIndicatorDefaults.LinearTrackStopIndicatorSize,
    amplitude: (progress: Float) -> Float = WavyProgressIndicatorDefaults.indicatorAmplitude,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
    waveSpeed: Dp = wavelength,
) {
    val raw = progress()
    val indeterminate = !raw.isFinite()
    val value = if (indeterminate) 0f else raw.coerceIn(0f, 1f)
    val animatedValue = animateFloatAsState(value, WavyProgressIndicatorDefaults.ProgressAnimationSpec).value
        .coerceIn(0f, 1f)
    val displayValue = if (indeterminate) 0f else animatedValue
    val phase = if (indeterminate) rememberRepeatingPhase(1200).value else 0f
    Canvas(modifier.clipToBounds().fillMaxWidth().height(WavyProgressIndicatorDefaults.LinearContainerHeight)) {
        val centerY = size.height / 2f
        val trackPx = trackStroke.width.takeIf { it > 0f } ?: with(density) { 4.dp.toPx() }
        drawLine(cn.enaium.compencil.geometry.Offset(0f, centerY), cn.enaium.compencil.geometry.Offset(size.width, centerY), trackColor, trackPx)
        val segmentWidth = size.width * 0.3f
        val startX = if (indeterminate) {
            val travel = size.width + segmentWidth
            (phase * travel) % travel - segmentWidth
        } else {
            0f
        }
        val endX = if (indeterminate) startX + segmentWidth else size.width * displayValue
        if (!indeterminate && endX <= 0f) return@Canvas
        val waveLength = with(density) { wavelength.toPx() }.coerceAtLeast(1f)
        val amp = (if (indeterminate) 1f else amplitude(if (displayValue == 0f) 0f else displayValue))
            .coerceIn(0f, 1f) * (size.height * 0.5f)
        val path = Path()
        val steps = 32
        for (i in 0..steps) {
            val fraction = i / steps.toFloat()
            val x = startX + (endX - startX) * fraction
            val wave = sin(((x / waveLength) + phase) * 2f * PI).toFloat()
            val y = centerY + wave * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, stroke)
        val stopRadius = with(density) { stopSize.toPx() } / 2f
        if (!indeterminate && stopRadius > 0f) {
            drawCircle(cn.enaium.compencil.geometry.Offset(size.width - stopRadius, centerY), stopRadius, color)
        }
    }
}

@Composable
fun LinearWavyProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    stroke: Stroke = WavyProgressIndicatorDefaults.linearIndicatorStroke,
    trackStroke: Stroke = WavyProgressIndicatorDefaults.linearTrackStroke,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    amplitude: Float = 1f,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearIndeterminateWavelength,
    waveSpeed: Dp = wavelength,
) = LinearWavyProgressIndicator(
    progress = { Float.NaN },
    modifier = modifier,
    color = color,
    trackColor = trackColor,
    stroke = stroke,
    trackStroke = trackStroke,
    gapSize = gapSize,
    amplitude = { amplitude },
    wavelength = wavelength,
    waveSpeed = waveSpeed,
)

@Composable
fun CircularWavyProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    stroke: Stroke = WavyProgressIndicatorDefaults.circularIndicatorStroke,
    trackStroke: Stroke = WavyProgressIndicatorDefaults.circularTrackStroke,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    stopSize: Dp = WavyProgressIndicatorDefaults.LinearTrackStopIndicatorSize,
    amplitude: (progress: Float) -> Float = WavyProgressIndicatorDefaults.indicatorAmplitude,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
    waveSpeed: Dp = wavelength,
) {
    val raw = progress()
    val indeterminate = !raw.isFinite()
    val value = if (indeterminate) 0f else raw.coerceIn(0f, 1f)
    val animatedValue = animateFloatAsState(value, WavyProgressIndicatorDefaults.ProgressAnimationSpec).value
        .coerceIn(0f, 1f)
    val displayValue = if (indeterminate) 0f else animatedValue
    val phase = if (indeterminate) rememberRepeatingPhase(1200).value else 0f
    Canvas(modifier.size(WavyProgressIndicatorDefaults.CircularContainerSize)) {
        val width = stroke.width.takeIf { it > 0f } ?: with(density) { 4.dp.toPx() }
        drawArc(0f, 360f, trackColor, width)
        if (indeterminate) {
            drawArc(-90f + phase * 360f, 90f, color, width)
        } else if (displayValue > 0f) {
            drawArc(-90f, 360f * displayValue, color, width)
        }
    }
}

@Composable
fun CircularWavyProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor,
    stroke: Stroke = WavyProgressIndicatorDefaults.circularIndicatorStroke,
    trackStroke: Stroke = WavyProgressIndicatorDefaults.circularTrackStroke,
    gapSize: Dp = WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
    amplitude: Float = 1f,
    wavelength: Dp = WavyProgressIndicatorDefaults.LinearIndeterminateWavelength,
    waveSpeed: Dp = wavelength,
) = CircularWavyProgressIndicator(
    progress = { Float.NaN },
    modifier = modifier,
    color = color,
    trackColor = trackColor,
    stroke = stroke,
    trackStroke = trackStroke,
    gapSize = gapSize,
    amplitude = { amplitude },
    wavelength = wavelength,
    waveSpeed = waveSpeed,
)

/** A dialog with fully custom content, without the Material AlertDialog layout. */
@Composable
fun BasicAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest, properties, modifier, content)
}
