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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width
import kotlin.time.Clock

/** A calendar date used by [DatePickerState]. Month is one-based. */
data class DatePickerDate(val year: Int, val month: Int, val day: Int)

internal const val MinYear = 1
internal const val MaxYear = 9999

internal val MonthNames = arrayOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

internal val WeekdayLabels = arrayOf("S", "M", "T", "W", "T", "F", "S")

private fun isLeapYear(year: Int): Boolean =
    year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if (isLeapYear(year)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/**
 * Day of week for a Gregorian date, where 0 is Sunday and 6 is Saturday.
 * Uses Sakamoto's algorithm, which is valid for the proleptic Gregorian calendar.
 */
internal fun dayOfWeek(year: Int, month: Int, day: Int): Int {
    val offsets = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val adjusted = if (month < 3) year - 1 else year
    return (adjusted + adjusted / 4 - adjusted / 100 + adjusted / 400 + offsets[month - 1] + day) % 7
}

/** Converts days since the Unix epoch to a proleptic Gregorian date (UTC). */
internal fun dateFromEpochDays(epochDays: Long): DatePickerDate {
    val z = epochDays + 719468L
    val era = (if (z >= 0L) z else z - 146096L) / 146097L
    val dayOfEra = z - era * 146097L
    val yearOfEra = (dayOfEra - dayOfEra / 1460L + dayOfEra / 36524L - dayOfEra / 146096L) / 365L
    val year = yearOfEra + era * 400L
    val dayOfYear = dayOfEra - (365L * yearOfEra + yearOfEra / 4L - yearOfEra / 100L)
    val monthPrime = (5L * dayOfYear + 2L) / 153L
    val day = dayOfYear - (153L * monthPrime + 2L) / 5L + 1L
    val month = if (monthPrime < 10L) monthPrime + 3L else monthPrime - 9L
    val resolvedYear = if (month <= 2L) year + 1L else year
    return DatePickerDate(
        resolvedYear.toInt().coerceIn(MinYear, MaxYear),
        month.toInt(),
        day.toInt(),
    )
}

internal fun currentDate(): DatePickerDate =
    dateFromEpochDays(Clock.System.now().toEpochMilliseconds() / 86_400_000L)

/**
 * The selected and displayed date of a [DatePicker].
 *
 * The constructor values seed the selection; [onDateChange] reports every
 * user-selected date. The displayed month can be navigated independently with
 * [showMonth], [previousMonth] and [nextMonth]. Use [updateSelection] to mirror
 * an external selection without invoking the callback.
 */
class DatePickerState(
    year: Int,
    month: Int,
    day: Int,
    onDateChange: (year: Int, month: Int, day: Int) -> Unit = { _, _, _ -> },
) {

    private var callback = onDateChange
    private val initialYear = year.coerceIn(MinYear, MaxYear)
    private val initialMonth = month.coerceIn(1, 12)
    private val initialDay = day.coerceIn(1, daysInMonth(initialYear, initialMonth))

    var year: Int by mutableStateOf(initialYear)
        private set

    var month: Int by mutableStateOf(initialMonth)
        private set

    var day: Int by mutableStateOf(initialDay)
        private set

    var displayedYear: Int by mutableStateOf(initialYear)
        private set

    var displayedMonth: Int by mutableStateOf(initialMonth)
        private set

    val selectedDate: DatePickerDate get() = DatePickerDate(year, month, day)

    /** Selects a date, shows its month, and reports the change through [onDateChange]. */
    fun selectDate(year: Int, month: Int, day: Int) {
        val resolvedYear = year.coerceIn(MinYear, MaxYear)
        val resolvedMonth = month.coerceIn(1, 12)
        val resolvedDay = day.coerceIn(1, daysInMonth(resolvedYear, resolvedMonth))
        this.year = resolvedYear
        this.month = resolvedMonth
        this.day = resolvedDay
        displayedYear = resolvedYear
        displayedMonth = resolvedMonth
        callback(resolvedYear, resolvedMonth, resolvedDay)
    }

    /** Updates the selection without invoking [onDateChange]. */
    fun updateSelection(year: Int, month: Int, day: Int) {
        val resolvedYear = year.coerceIn(MinYear, MaxYear)
        val resolvedMonth = month.coerceIn(1, 12)
        this.year = resolvedYear
        this.month = resolvedMonth
        this.day = day.coerceIn(1, daysInMonth(resolvedYear, resolvedMonth))
    }

    /** Shows [month] of [year] in the calendar without changing the selection. */
    fun showMonth(year: Int, month: Int) {
        displayedYear = year.coerceIn(MinYear, MaxYear)
        displayedMonth = month.coerceIn(1, 12)
    }

    fun previousMonth() {
        if (displayedMonth == 1) showMonth(displayedYear - 1, 12) else showMonth(displayedYear, displayedMonth - 1)
    }

    fun nextMonth() {
        if (displayedMonth == 12) showMonth(displayedYear + 1, 1) else showMonth(displayedYear, displayedMonth + 1)
    }
}

/**
 * Remembers a [DatePickerState] seeded with the given values.
 *
 * The seed is read on first composition only; later external changes are applied
 * through [DatePickerState.updateSelection]. The callback always calls the latest
 * [onDateChange] lambda.
 */
@Composable
fun rememberDatePickerState(
    year: Int,
    month: Int,
    day: Int,
    onDateChange: (year: Int, month: Int, day: Int) -> Unit = { _, _, _ -> },
): DatePickerState {
    val latest = rememberUpdatedState(onDateChange)
    return remember {
        DatePickerState(year, month, day) { selectedYear, selectedMonth, selectedDay ->
            latest.value(selectedYear, selectedMonth, selectedDay)
        }
    }
}

/**
 * A Material 3 date picker with a month header, weekday labels and a fixed
 * seven-by-six calendar grid of 40dp day cells separated by 4dp gaps.
 *
 * Dates in adjacent months are rendered in the secondary text color and can be
 * selected; doing so switches the displayed month. [showModeToggle] exposes a
 * button that switches between the calendar and text entry.
 */
@Composable
fun DatePicker(
    state: DatePickerState,
    modifier: Modifier = Modifier,
    showModeToggle: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val textEntry = remember { mutableStateOf(false) }
    val today = remember { currentDate() }
    Column(modifier.width(CalendarWidth)) {
        if (content != null) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurface) { content() }
            Spacer(Modifier.height(12.dp))
        }
        DateHeader(
            state = state,
            showNavigation = !textEntry.value,
            showModeToggle = showModeToggle,
            textEntry = textEntry.value,
            onToggleMode = { textEntry.value = !textEntry.value },
        )
        Spacer(Modifier.height(8.dp))
        if (textEntry.value) {
            DateTextEntry(state)
        } else {
            WeekdayHeader()
            Spacer(Modifier.height(4.dp))
            MonthGrid(state, today)
        }
    }
}

/**
 * A modal Material 3 date picker dialog.
 *
 * When [content] is null the dialog hosts a [DatePicker] driven by [state].
 * The surface uses the 28dp extra-large shape with 24dp content padding and
 * end-aligned actions; [dismissButton] is optional.
 */
@Composable
fun DatePickerDialog(
    onDismissRequest: () -> Unit,
    state: DatePickerState,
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
                if (content != null) content() else DatePicker(state)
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

internal val CalendarWidth = 304.dp
internal val CellSize = 40.dp
internal val CellGap = 4.dp

internal val ChevronLeft = materialStrokeIcon("ChevronLeft") {
    moveTo(15f, 6f)
    lineTo(9f, 12f)
    lineTo(15f, 18f)
}

internal val ChevronRight = materialStrokeIcon("ChevronRight") {
    moveTo(9f, 6f)
    lineTo(15f, 12f)
    lineTo(9f, 18f)
}

internal val EditCalendar = materialStrokeIcon("EditCalendar") {
    moveTo(4f, 7f)
    lineTo(16f, 7f)
    moveTo(4f, 7f)
    lineTo(4f, 19f)
    moveTo(4f, 19f)
    lineTo(12f, 19f)
    moveTo(14f, 17f)
    lineTo(19f, 12f)
    moveTo(16f, 10f)
    lineTo(21f, 15f)
}

internal val CalendarIcon = materialStrokeIcon("Calendar") {
    moveTo(4f, 6f)
    lineTo(20f, 6f)
    moveTo(4f, 6f)
    lineTo(4f, 20f)
    moveTo(20f, 6f)
    lineTo(20f, 20f)
    moveTo(4f, 20f)
    lineTo(20f, 20f)
    moveTo(4f, 11f)
    lineTo(20f, 11f)
    moveTo(8f, 3f)
    lineTo(8f, 7f)
    moveTo(16f, 3f)
    lineTo(16f, 7f)
}

@Composable
private fun DateHeader(
    state: DatePickerState,
    showNavigation: Boolean,
    showModeToggle: Boolean,
    textEntry: Boolean,
    onToggleMode: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.Center,
    ) {
        Text(
            "${MonthNames[state.displayedMonth - 1]} ${state.displayedYear}",
            modifier = Modifier.weight(1f),
            color = scheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
        if (showNavigation) {
            IconButton(
                onClick = state::previousMonth,
                enabled = state.displayedYear > MinYear || state.displayedMonth > 1,
            ) {
                Icon(ChevronLeft, "Previous month", Modifier.size(24.dp))
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = state::nextMonth,
                enabled = state.displayedYear < MaxYear || state.displayedMonth < 12,
            ) {
                Icon(ChevronRight, "Next month", Modifier.size(24.dp))
            }
            Spacer(Modifier.width(4.dp))
        }
        if (showModeToggle) {
            IconButton(onClick = onToggleMode) {
                Icon(
                    if (textEntry) CalendarIcon else EditCalendar,
                    if (textEntry) "Switch to calendar input" else "Switch to text input",
                    Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
internal fun WeekdayHeader() {
    Row(horizontalArrangement = HorizontalArrangement.spacedBy(CellGap)) {
        for (index in 0 until 7) {
            Box(Modifier.size(CellSize, 20.dp), contentAlignment = Alignment.Center) {
                Text(
                    WeekdayLabels[index],
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun MonthGrid(state: DatePickerState, today: DatePickerDate) {
    val year = state.displayedYear
    val month = state.displayedMonth
    val previousYear = if (month == 1) year - 1 else year
    val previousMonth = if (month == 1) 12 else month - 1
    val nextYear = if (month == 12) year + 1 else year
    val nextMonth = if (month == 12) 1 else month + 1
    val firstWeekday = dayOfWeek(year, month, 1)
    val currentDays = daysInMonth(year, month)
    val previousDays = daysInMonth(previousYear, previousMonth)
    val gridKey = year * 12 + month
    val lastKey = remember { mutableStateOf(gridKey) }
    val appear = remember { AnimatableFloat(1f) }
    LaunchedEffect(gridKey) {
        if (lastKey.value != gridKey) {
            lastKey.value = gridKey
            appear.snapTo(0f)
            appear.animateTo(1f, tween(180, FastOutSlowInEasing))
        }
    }
    val visibility = appear.value.value.coerceIn(0f, 1f)
    Column(
        Modifier
            .graphicsLayer { alpha = visibility }
            .offset(y = 8.dp * (1f - visibility)),
        verticalArrangement = VerticalArrangement.spacedBy(CellGap),
    ) {
        for (row in 0 until 6) {
            Row(horizontalArrangement = HorizontalArrangement.spacedBy(CellGap)) {
                for (column in 0 until 7) {
                    val cell = row * 7 + column
                    val dayOffset = cell - firstWeekday
                    val cellYear: Int
                    val cellMonth: Int
                    val cellDay: Int
                    val inMonth: Boolean
                    when {
                        dayOffset < 0 -> {
                            cellYear = previousYear
                            cellMonth = previousMonth
                            cellDay = previousDays + dayOffset + 1
                            inMonth = false
                        }
                        dayOffset >= currentDays -> {
                            cellYear = nextYear
                            cellMonth = nextMonth
                            cellDay = dayOffset - currentDays + 1
                            inMonth = false
                        }
                        else -> {
                            cellYear = year
                            cellMonth = month
                            cellDay = dayOffset + 1
                            inMonth = true
                        }
                    }
                    val selected = state.year == cellYear && state.month == cellMonth && state.day == cellDay
                    DayCell(
                        day = cellDay,
                        inMonth = inMonth,
                        selected = selected,
                        today = today.year == cellYear && today.month == cellMonth && today.day == cellDay,
                        onClick = { state.selectDate(cellYear, cellMonth, cellDay) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    inMonth: Boolean,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val position = animateFloatAsState(if (selected) 1f else 0f, ControlMotion).value
    val layer = stateLayerAlpha(source, true)
    val focused = source.isFocused.value
    val baseColor = lerp(Color.Transparent, scheme.primary, position)
    val fill = lerp(scheme.onSurface, scheme.onPrimary, position).withAlpha(layer).compositeOver(baseColor)
    val textColor = lerp(
        if (inMonth) scheme.onSurface else scheme.onSurfaceVariant,
        scheme.onPrimary,
        position,
    )
    val borderColor = animateColorAsState(
        if (focused) scheme.primary else scheme.outline,
        ControlMotion,
    ).value
    val borderWidth = animateDpAsState(
        when {
            focused -> 2.dp
            today && position < 0.5f -> 1.dp
            else -> 0.dp
        },
        ControlMotion,
    ).value
    var cell = Modifier
        .size(CellSize)
        .clip(CircleShape)
        .background(fill, CircleShape)
    if (borderWidth > 0.dp) {
        cell = cell.border(borderWidth, borderColor, CircleShape)
    }
    cell = cell
        .clickable(interactionSource = source, onClick = onClick)
        .hoverable(interactionSource = source)
        .focusable(true, source)
        .semantics {
            role = SemanticsRole.Button
            this.selected = selected
            label = "$day"
            this.onClick = onClick
        }
    Box(cell, contentAlignment = Alignment.Center) {
        Text(day.toString(), color = textColor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DateTextEntry(state: DatePickerState) {
    Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
        DateField("Year", state.year.toString(), 4, Modifier.weight(1f)) { value ->
            if (value in MinYear..MaxYear) {
                state.selectDate(value, state.month, minOf(state.day, daysInMonth(value, state.month)))
            }
        }
        DateField("Month", state.month.toString(), 2, Modifier.weight(1f)) { value ->
            if (value in 1..12) state.selectDate(state.year, value, minOf(state.day, daysInMonth(state.year, value)))
        }
        DateField("Day", state.day.toString(), 2, Modifier.weight(1f)) { value ->
            if (value >= 1) state.selectDate(state.year, state.month, minOf(value, daysInMonth(state.year, state.month)))
        }
    }
}

@Composable
internal fun DateField(
    label: String,
    value: String,
    maxLength: Int,
    modifier: Modifier,
    onCommit: (Int) -> Unit,
) {
    val text = remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        value = text.value,
        onValueChange = { input ->
            val digits = input.filter { it.isDigit() }.take(maxLength)
            text.value = digits
            digits.toIntOrNull()?.let(onCommit)
        },
        modifier = modifier,
        label = label,
        singleLine = true,
    )
}
