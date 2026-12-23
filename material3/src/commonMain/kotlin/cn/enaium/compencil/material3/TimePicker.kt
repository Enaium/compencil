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

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Canvas
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.onFocusChanged
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * State of a [TimePicker] or [TimeInput].
 *
 * The constructor values seed the time; [onTimeChange] reports every edit.
 * Hours are stored in the 0-23 range even when [is24Hour] is false.
 */
class TimePickerState(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    onTimeChange: (hour: Int, minute: Int) -> Unit = { _, _ -> },
) {

    private var callback = onTimeChange
    private val initialHour = hour.coerceIn(0, 23)
    private val initialMinute = minute.coerceIn(0, 59)
    private val initial24Hour = is24Hour

    var hour: Int by mutableStateOf(initialHour)
        private set

    var minute: Int by mutableStateOf(initialMinute)
        private set

    var is24Hour: Boolean by mutableStateOf(initial24Hour)
        private set

    /** Whether the stored hour is in the afternoon. */
    val isPm: Boolean get() = hour >= 12

    /** The stored hour on a twelve-hour clock, where midnight and noon are 12. */
    val hour12: Int
        get() = (hour % 12).let { if (it == 0) 12 else it }

    /** Selects [hour] in the 0-23 range and reports the new time. */
    fun selectHour(hour: Int) {
        val resolved = hour.coerceIn(0, 23)
        if (this.hour == resolved) return
        this.hour = resolved
        callback(this.hour, minute)
    }

    /** Selects [minute] in the 0-59 range and reports the new time. */
    fun selectMinute(minute: Int) {
        val resolved = minute.coerceIn(0, 59)
        if (this.minute == resolved) return
        this.minute = resolved
        callback(hour, this.minute)
    }

    /** Selects a time without reporting it. */
    fun updateTime(hour: Int, minute: Int) {
        this.hour = hour.coerceIn(0, 23)
        this.minute = minute.coerceIn(0, 59)
    }

    /** Switches the twelve-hour period, keeping the displayed hour. */
    fun setPeriod(isPm: Boolean) {
        val base = hour % 12
        selectHour(if (isPm) base + 12 else base)
    }

    /** Selects [hour12] on the current twelve-hour period. */
    fun setHour12(hour12: Int) {
        val base = hour12.coerceIn(1, 12) % 12
        selectHour(if (isPm) base + 12 else base)
    }
}

/**
 * Remembers a [TimePickerState] seeded with the given time.
 *
 * The seed is read on first composition only. The callback always calls the
 * latest [onTimeChange] lambda.
 */
@Composable
fun rememberTimePickerState(
    hour: Int = 0,
    minute: Int = 0,
    is24Hour: Boolean = false,
    onTimeChange: (hour: Int, minute: Int) -> Unit = { _, _ -> },
): TimePickerState {
    val latest = rememberUpdatedState(onTimeChange)
    return remember {
        TimePickerState(hour, minute, is24Hour) { selectedHour, selectedMinute ->
            latest.value(selectedHour, selectedMinute)
        }
    }
}

private val DialSize = 256.dp
private val DialOuterRadius = 96.dp
private val DialInnerRadius = 56.dp
private val DialNumberSize = 40.dp
private val SelectorSize = 40.dp

private fun dialAngle(position: Offset, centerX: Float, centerY: Float): Float {
    val dx = position.x - centerX
    val dy = position.y - centerY
    val degrees = (atan2(dx.toDouble(), -dy.toDouble()) * 180.0 / PI).toFloat()
    return (degrees + 360f) % 360f
}

private fun dialOffset(centerX: Float, centerY: Float, radius: Float, angleDegrees: Float): Offset {
    val radians = angleDegrees * PI.toFloat() / 180f
    return Offset(centerX + radius * sin(radians), centerY - radius * cos(radians))
}

private fun hourAngle(hour: Int): Float = (hour % 12) * 30f

private fun hourRadius(hour: Int, is24Hour: Boolean, outer: Float, inner: Float): Float =
    if (!is24Hour) outer else if (hour == 0 || hour > 12) inner else outer

/**
 * A Material 3 dial time picker.
 *
 * The selected time is shown above a 256dp clock dial. Tapping or dragging on
 * the dial selects the hour, then automatically moves the selection to minutes.
 * A twelve-hour picker adds an AM/PM segmented toggle below the dial.
 */
@Composable
fun TimePicker(
    state: TimePickerState,
    modifier: Modifier = Modifier,
) {
    val selectingHour = remember { mutableStateOf(true) }
    Column(modifier, horizontalAlignment = Alignment.Center) {
        TimeDisplay(
            state = state,
            selectingHour = selectingHour.value,
            onSelectHour = { selectingHour.value = true },
            onSelectMinute = { selectingHour.value = false },
        )
        Spacer(Modifier.height(20.dp))
        ClockDial(
            state = state,
            selectingHour = selectingHour.value,
            onHourSelected = { selectingHour.value = false },
        )
        if (!state.is24Hour) {
            Spacer(Modifier.height(16.dp))
            PeriodToggle(state)
        }
    }
}

/**
 * A modal Material 3 time picker dialog.
 *
 * When [content] is null the dialog hosts a [TimePicker] driven by [state].
 * The surface uses the 28dp extra-large shape with 24dp content padding and
 * end-aligned actions; [dismissButton] is optional.
 */
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    state: TimePickerState,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest) {
        Surface(
            modifier = modifier.padding(24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 6.dp,
        ) {
            Column(Modifier.padding(24.dp)) {
                if (content != null) content() else TimePicker(state)
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.End,
                    verticalAlignment = Alignment.Center,
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                        Spacer(Modifier.width(8.dp))
                    }
                    confirmButton()
                }
            }
        }
    }
}

/**
 * The keyboard-entry alternative to [TimePicker]'s dial.
 *
 * Two OutlinedTextFields edit the hour and minute; a twelve-hour input adds the
 * AM/PM segmented toggle. Invalid values are ignored until the field holds a
 * value inside its range.
 */
@Composable
fun TimeInput(
    state: TimePickerState,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.Center) {
        Row(
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Center,
        ) {
            TimeField(
                label = "Hour",
                value = if (state.is24Hour) state.hour.toString().padStart(2, '0') else state.hour12.toString(),
                modifier = Modifier.width(96.dp),
            ) { value ->
                if (state.is24Hour) {
                    if (value in 0..23) state.selectHour(value)
                } else {
                    if (value in 1..12) state.setHour12(value)
                }
            }
            Text(":", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
            TimeField(
                label = "Minute",
                value = state.minute.toString().padStart(2, '0'),
                modifier = Modifier.width(96.dp),
            ) { value ->
                if (value in 0..59) state.selectMinute(value)
            }
        }
        if (!state.is24Hour) {
            Spacer(Modifier.height(16.dp))
            PeriodToggle(state)
        }
    }
}

@Composable
private fun TimeField(
    label: String,
    value: String,
    modifier: Modifier,
    onCommit: (Int) -> Unit,
) {
    val text = remember { mutableStateOf(value) }
    val focused = remember { mutableStateOf(false) }
    val committed = remember { mutableStateOf<Int?>(null) }
    val committedValue = value.filter { it.isDigit() }.toIntOrNull()
    if (!focused.value) {
        if (text.value != value) text.value = value
        committed.value = null
    } else {
        val lastCommitted = committed.value
        if (lastCommitted != null && committedValue != lastCommitted && text.value != value) {
            text.value = value
            committed.value = null
        }
    }
    OutlinedTextField(
        value = text.value,
        onValueChange = { input ->
            val digits = input.filter { it.isDigit() }.take(2)
            text.value = digits
            digits.toIntOrNull()?.let { parsed ->
                committed.value = parsed
                onCommit(parsed)
            }
        },
        modifier = modifier.onFocusChanged { focused.value = it.hasFocus },
        label = label,
        singleLine = true,
    )
}

@Composable
private fun TimeDisplay(
    state: TimePickerState,
    selectingHour: Boolean,
    onSelectHour: () -> Unit,
    onSelectMinute: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.displayMedium
    val hourText = if (state.is24Hour) state.hour.toString().padStart(2, '0') else state.hour12.toString()
    val minuteText = state.minute.toString().padStart(2, '0')
    Row(verticalAlignment = Alignment.Center) {
        TimeSegment(
            text = hourText,
            color = if (selectingHour) scheme.primary else scheme.onSurfaceVariant,
            style = style,
            onClick = onSelectHour,
        )
        Text(":", color = scheme.onSurfaceVariant, style = style)
        TimeSegment(
            text = minuteText,
            color = if (!selectingHour) scheme.primary else scheme.onSurfaceVariant,
            style = style,
            onClick = onSelectMinute,
        )
    }
}

@Composable
private fun TimeSegment(
    text: String,
    color: cn.enaium.compencil.geometry.Color,
    style: cn.enaium.compencil.graphics.text.TextStyle,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, true)
    val animatedColor = animateColorAsState(color, ControlMotion).value
    val shape = MaterialTheme.shapes.small
    Text(
        text,
        modifier = Modifier
            .clip(shape)
            .background(animatedColor.withAlpha(layer), shape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(true, source)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics {
                role = SemanticsRole.Button
                this.onClick = onClick
            },
        color = animatedColor,
        style = style,
    )
}

@Composable
private fun ClockDial(
    state: TimePickerState,
    selectingHour: Boolean,
    onHourSelected: () -> Unit,
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    val outerRadius = with(density) { DialOuterRadius.toPx() }
    val innerRadius = with(density) { DialInnerRadius.toPx() }
    val numberSize = with(density) { DialNumberSize.toPx() }
    val selectorSize = with(density) { SelectorSize.toPx() }

    val selectedAngle: Float
    val selectedRadius: Float
    if (selectingHour) {
        selectedAngle = hourAngle(state.hour)
        selectedRadius = hourRadius(state.hour, state.is24Hour, outerRadius, innerRadius)
    } else {
        selectedAngle = state.minute * 6f
        selectedRadius = outerRadius
    }
    val selectedValue = if (selectingHour) {
        if (state.is24Hour) state.hour.toString().padStart(2, '0') else state.hour12.toString()
    } else {
        state.minute.toString().padStart(2, '0')
    }
    val dialSelectionAngle = animatedAngle(selectedAngle, ControlMotion)
    val animatedRadius = animateFloatAsState(selectedRadius, ControlMotion).value

    Box(Modifier.size(DialSize).semantics {
        role = SemanticsRole.Slider
        label = "Time dial"
        stateDescription = if (selectingHour) state.hour12.toString() else state.minute.toString()
    }.pointerInput { change ->
        when (change.type) {
            PointerEventType.Press, PointerEventType.Move -> {
                if (change.type == PointerEventType.Move && !change.pressed) return@pointerInput
                val width = change.size.width
                val height = change.size.height
                if (width <= 0 || height <= 0) return@pointerInput
                val centerX = width / 2f
                val centerY = height / 2f
                val degrees = dialAngle(change.localPosition, centerX, centerY)
                if (selectingHour) {
                    val distance = kotlin.math.hypot(
                        (change.localPosition.x - centerX).toDouble(),
                        (change.localPosition.y - centerY).toDouble(),
                    ).toFloat()
                    val inner = state.is24Hour && distance < (outerRadius + innerRadius) / 2f
                    val slot = (degrees / 30f).roundToInt() % 12
                    val resolved = when {
                        !state.is24Hour -> if (slot == 0) 12 else slot
                        inner -> if (slot == 0) 0 else slot + 12
                        else -> if (slot == 0) 12 else slot
                    }
                    if (state.is24Hour) {
                        state.selectHour(resolved)
                    } else {
                        val base = resolved % 12
                        state.selectHour(if (state.isPm) base + 12 else base)
                    }
                } else {
                    state.selectMinute((degrees / 6f).roundToInt() % 60)
                }
                change.consume()
            }
            PointerEventType.Release -> {
                if (selectingHour) onHourSelected()
                change.consume()
            }
            else -> Unit
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            drawCircle(Offset(centerX, centerY), size.width / 2f, scheme.surfaceContainerHighest)
            val selected = dialOffset(centerX, centerY, animatedRadius, dialSelectionAngle)
            drawLine(
                Offset(centerX, centerY),
                selected,
                scheme.primary,
                with(density) { 2.dp.toPx() },
            )
            drawCircle(Offset(centerX, centerY), with(density) { 3.dp.toPx() }, scheme.primary)
        }
        DialNumbers(
            selectingHour = selectingHour,
            is24Hour = state.is24Hour,
            outerRadius = outerRadius,
            innerRadius = innerRadius,
            numberSize = numberSize,
            color = scheme.onSurface,
        )
        DialBubble(
            text = selectedValue,
            angle = dialSelectionAngle,
            radius = animatedRadius,
            size = selectorSize,
        )
    }
}

@Composable
private fun DialNumbers(
    selectingHour: Boolean,
    is24Hour: Boolean,
    outerRadius: Float,
    innerRadius: Float,
    numberSize: Float,
    color: cn.enaium.compencil.geometry.Color,
) {
    val labels = ArrayList<Pair<String, Boolean>>(24)
    if (selectingHour) {
        for (slot in 0 until 12) {
            labels.add(((if (slot == 0) 12 else slot).toString()) to false)
        }
        if (is24Hour) {
            for (slot in 0 until 12) {
                val value = if (slot == 0) 0 else slot + 12
                labels.add(value.toString().padStart(2, '0') to true)
            }
        }
    } else {
        for (slot in 0 until 12) {
            labels.add((slot * 5).toString().padStart(2, '0') to false)
        }
    }
    Layout(Modifier.fillMaxSize(), MeasurePolicy { scope, children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val centerX = width / 2f
        val centerY = height / 2f
        val placeables = children.map { it.measure(Constraints.fixed(numberSize.roundToIntCompat(), numberSize.roundToIntCompat())) }
        scope.layout(width, height) { originX, originY ->
            placeables.forEachIndexed { index, placeable ->
                val angle = (index % 12) * 30f
                val inner = index >= 12
                val radius = if (inner) innerRadius else outerRadius
                val center = dialOffset(centerX, centerY, radius, angle)
                placeable.place(
                    originX + (center.x - placeable.width / 2f).roundToIntCompat(),
                    originY + (center.y - placeable.height / 2f).roundToIntCompat(),
                )
            }
        }
    }) {
        labels.forEach { (label, inner) ->
            Box(Modifier.size(DialNumberSize), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    color = if (inner) color.withAlpha(0.7f) else color,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun DialBubble(
    text: String,
    angle: Float,
    radius: Float,
    size: Float,
) {
    val scheme = MaterialTheme.colorScheme
    Layout(Modifier.fillMaxSize(), MeasurePolicy { scope, children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val child = children.single().measure(Constraints.fixed(size.roundToIntCompat(), size.roundToIntCompat()))
        val center = dialOffset(width / 2f, height / 2f, radius, angle)
        scope.layout(width, height) { originX, originY ->
            child.place(
                originX + (center.x - child.width / 2f).roundToIntCompat(),
                originY + (center.y - child.height / 2f).roundToIntCompat(),
            )
        }
    }) {
        Box(
            Modifier.size(SelectorSize).clip(CircleShape).background(scheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = scheme.onPrimary, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun PeriodToggle(state: TimePickerState) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val height = 52.dp
    Row(
        Modifier
            .width(144.dp)
            .height(height)
            .clip(shape)
            .border(1.dp, scheme.outline, shape),
    ) {
        PeriodSegment("AM", !state.isPm, Modifier.weight(1f)) { state.setPeriod(false) }
        PeriodSegment("PM", state.isPm, Modifier.weight(1f)) { state.setPeriod(true) }
    }
}

@Composable
private fun PeriodSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val base = lerp(Color.Transparent, scheme.secondaryContainer, position)
    val contentColor = lerp(scheme.onSurfaceVariant, scheme.onSecondaryContainer, position)
    val fill = contentColor.withAlpha(layer).compositeOver(base)
    Box(
        modifier
            .height(52.dp)
            .background(fill)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(true, source)
            .semantics {
                role = SemanticsRole.Button
                this.selected = selected
                this.onClick = onClick
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
