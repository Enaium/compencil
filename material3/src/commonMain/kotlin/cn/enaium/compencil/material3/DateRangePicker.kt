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

import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

/** UTC timestamps that a [DateRangePickerState] may select. */
interface SelectableDates {
    fun isSelectableDate(utcTimeMillis: Long): Boolean = true

    fun isSelectableYear(year: Int): Boolean = true

    companion object {
        val Default: SelectableDates = object : SelectableDates {}
    }
}

private const val MillisPerDay = 86_400_000L

internal fun utcMillisFromDate(year: Int, month: Int, day: Int): Long =
    daysFromCivil(year, month, day) * MillisPerDay

private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = (if (month <= 2) year - 1 else year).toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = ((month + 9) % 12).toLong()
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

private fun epochDaysOf(millis: Long): Long {
    val days = millis / MillisPerDay
    return if (millis < 0L && millis % MillisPerDay != 0L) days - 1 else days
}

internal fun utcDayStart(millis: Long): Long = epochDaysOf(millis) * MillisPerDay

internal fun dateFromUtcMillis(millis: Long): DatePickerDate = dateFromEpochDays(epochDaysOf(millis))

/**
 * The selected range and displayed month of a [DateRangePicker].
 *
 * Selection uses UTC millisecond timestamps truncated to the start of the day.
 * Selecting a date when no range is active starts a new range; selecting the
 * second date completes it, swapping the endpoints when the second date is
 * earlier than the first. A third selection starts a new range.
 */
class DateRangePickerState(
    initialSelectedStartDateMillis: Long? = null,
    initialSelectedEndDateMillis: Long? = null,
    initialDisplayedMonthMillis: Long? = initialSelectedStartDateMillis,
    val yearRange: IntRange = 1900..2100,
    val selectableDates: SelectableDates = SelectableDates.Default,
) {

    var selectedStartDateMillis: Long? by mutableStateOf(null)
        private set

    var selectedEndDateMillis: Long? by mutableStateOf(null)
        private set

    var displayedMonthMillis: Long by mutableStateOf(0L)
        private set

    val selectedStartDate: DatePickerDate? get() = selectedStartDateMillis?.let(::dateFromUtcMillis)

    val selectedEndDate: DatePickerDate? get() = selectedEndDateMillis?.let(::dateFromUtcMillis)

    val displayedYear: Int get() = dateFromUtcMillis(displayedMonthMillis).year

    val displayedMonth: Int get() = dateFromUtcMillis(displayedMonthMillis).month

    init {
        val start = initialSelectedStartDateMillis?.let(::utcDayStart)
        val rawEnd = initialSelectedEndDateMillis?.let(::utcDayStart)
        if (start == null) {
            selectedStartDateMillis = null
            selectedEndDateMillis = null
        } else if (rawEnd != null && rawEnd < start) {
            selectedStartDateMillis = rawEnd
            selectedEndDateMillis = start
        } else {
            selectedStartDateMillis = start
            selectedEndDateMillis = rawEnd
        }
        val anchor = initialDisplayedMonthMillis?.let(::utcDayStart)
            ?: selectedStartDateMillis
            ?: currentMonthStart()
        val date = dateFromUtcMillis(anchor)
        val year = date.year.coerceIn(yearRange.first, yearRange.last)
        displayedMonthMillis = utcMillisFromDate(year, date.month, 1)
    }

    private fun currentMonthStart(): Long {
        val today = currentDate()
        return utcMillisFromDate(today.year, today.month, 1)
    }

    /** Reports whether [dateMillis] falls inside [yearRange] and [selectableDates]. */
    fun isSelectable(dateMillis: Long): Boolean {
        val day = utcDayStart(dateMillis)
        val date = dateFromUtcMillis(day)
        return date.year in yearRange &&
            selectableDates.isSelectableYear(date.year) &&
            selectableDates.isSelectableDate(day)
    }

    /** Replaces the selection and reports it through [selectedStartDateMillis]. */
    fun setSelection(startDateMillis: Long?, endDateMillis: Long?) {
        val start = startDateMillis?.let(::utcDayStart)
        var end = if (start == null) null else endDateMillis?.let(::utcDayStart)
        if (start != null && end != null && end < start) {
            selectedStartDateMillis = end
            selectedEndDateMillis = start
        } else {
            selectedStartDateMillis = start
            selectedEndDateMillis = end
        }
    }

    /** Selects a date according to range-selection rules and shows its month. */
    fun selectDate(dateMillis: Long) {
        val day = utcDayStart(dateMillis)
        if (!isSelectable(day)) return
        val start = selectedStartDateMillis
        val end = selectedEndDateMillis
        when {
            start == null || end != null -> {
                selectedStartDateMillis = day
                selectedEndDateMillis = null
            }
            day < start -> {
                selectedStartDateMillis = day
                selectedEndDateMillis = start
            }
            else -> selectedEndDateMillis = day
        }
        val date = dateFromUtcMillis(day)
        displayedMonthMillis = utcMillisFromDate(date.year, date.month, 1)
    }

    /** Shows [month] of [year] in the calendar without changing the selection. */
    fun setDisplayedMonth(year: Int, month: Int) {
        val resolvedYear = year.coerceIn(yearRange.first, yearRange.last)
        val resolvedMonth = month.coerceIn(1, 12)
        displayedMonthMillis = utcMillisFromDate(resolvedYear, resolvedMonth, 1)
    }

    fun previousMonth() {
        val date = dateFromUtcMillis(displayedMonthMillis)
        if (date.year > yearRange.first || date.month > 1) {
            if (date.month == 1) setDisplayedMonth(date.year - 1, 12) else setDisplayedMonth(date.year, date.month - 1)
        }
    }

    fun nextMonth() {
        val date = dateFromUtcMillis(displayedMonthMillis)
        if (date.year < yearRange.last || date.month < 12) {
            if (date.month == 12) setDisplayedMonth(date.year + 1, 1) else setDisplayedMonth(date.year, date.month + 1)
        }
    }
}

/** Remembers a [DateRangePickerState] seeded with the given selection. */
@Composable
fun rememberDateRangePickerState(
    initialSelectedStartDateMillis: Long? = null,
    initialSelectedEndDateMillis: Long? = null,
    initialDisplayedMonthMillis: Long? = initialSelectedStartDateMillis,
    yearRange: IntRange = 1900..2100,
    selectableDates: SelectableDates = SelectableDates.Default,
): DateRangePickerState = remember {
    DateRangePickerState(
        initialSelectedStartDateMillis,
        initialSelectedEndDateMillis,
        initialDisplayedMonthMillis,
        yearRange,
        selectableDates,
    )
}

private val ShortMonthNames = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

private fun formatShortDate(date: DatePickerDate): String =
    "${ShortMonthNames[date.month - 1]} ${date.day}, ${date.year}"

/**
 * A Material 3 date range picker with a range headline, month navigation and
 * a seven-by-six calendar. Tapping the first day starts a range and tapping a
 * second day completes it; tapping again begins a new range.
 */
@Composable
fun DateRangePicker(
    state: DateRangePickerState,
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
        RangeHeader(
            state = state,
            showNavigation = !textEntry.value,
            showModeToggle = showModeToggle,
            textEntry = textEntry.value,
            onToggleMode = { textEntry.value = !textEntry.value },
        )
        Spacer(Modifier.height(8.dp))
        if (textEntry.value) {
            RangeTextEntry(state)
        } else {
            WeekdayHeader()
            Spacer(Modifier.height(4.dp))
            RangeMonthGrid(state, today)
        }
    }
}

/**
 * A modal Material 3 date range picker dialog.
 *
 * When [content] is null the dialog hosts a [DateRangePicker] driven by
 * [state]. The confirm and optional dismiss buttons sit end-aligned below the
 * calendar.
 */
@Composable
fun DateRangePickerDialog(
    onDismissRequest: () -> Unit,
    state: DateRangePickerState,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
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
                if (content != null) content() else DateRangePicker(state)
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

private fun rangeHeadline(state: DateRangePickerState): String {
    val start = state.selectedStartDateMillis
    val end = state.selectedEndDateMillis
    return when {
        start == null -> "Select start date"
        end == null -> "${formatShortDate(dateFromUtcMillis(start))} - Select end date"
        else -> "${formatShortDate(dateFromUtcMillis(start))} - ${formatShortDate(dateFromUtcMillis(end))}"
    }
}

@Composable
private fun RangeHeader(
    state: DateRangePickerState,
    showNavigation: Boolean,
    showModeToggle: Boolean,
    textEntry: Boolean,
    onToggleMode: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Text(
            rangeHeadline(state),
            color = scheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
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
                    enabled = state.displayedYear > state.yearRange.first || state.displayedMonth > 1,
                ) {
                    Icon(ChevronLeft, "Previous month", Modifier.size(24.dp))
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = state::nextMonth,
                    enabled = state.displayedYear < state.yearRange.last || state.displayedMonth < 12,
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
}

@Composable
private fun RangeMonthGrid(state: DateRangePickerState, today: DatePickerDate) {
    val year = state.displayedYear
    val month = state.displayedMonth
    val previousYear = if (month == 1) year - 1 else year
    val previousMonth = if (month == 1) 12 else month - 1
    val nextYear = if (month == 12) year + 1 else year
    val nextMonth = if (month == 12) 1 else month + 1
    val firstWeekday = dayOfWeek(year, month, 1)
    val currentDays = daysInMonth(year, month)
    val previousDays = daysInMonth(previousYear, previousMonth)
    val startMillis = state.selectedStartDateMillis?.let(::utcDayStart)
    val endMillis = state.selectedEndDateMillis?.let(::utcDayStart)
    Column {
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
                    val cellMillis = utcMillisFromDate(cellYear, cellMonth, cellDay)
                    val isStart = startMillis == cellMillis
                    val isEnd = endMillis == cellMillis
                    val inRange = startMillis != null && endMillis != null && cellMillis > startMillis && cellMillis < endMillis
                    RangeDayCell(
                        day = cellDay,
                        inMonth = inMonth,
                        isStart = isStart,
                        isEnd = isEnd,
                        inRange = inRange,
                        today = today.year == cellYear && today.month == cellMonth && today.day == cellDay,
                        enabled = state.isSelectable(cellMillis),
                        onClick = { state.selectDate(cellMillis) },
                    )
                }
            }
            if (row < 5) Spacer(Modifier.height(CellGap))
        }
    }
}

@Composable
private fun RangeDayCell(
    day: Int,
    inMonth: Boolean,
    isStart: Boolean,
    isEnd: Boolean,
    inRange: Boolean,
    today: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, enabled)
    val selected = isStart || isEnd
    val baseFill = when {
        selected -> scheme.primary
        inRange -> scheme.primaryContainer
        else -> Color.Transparent
    }
    val layerColor = when {
        selected -> scheme.onPrimary
        inRange -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val fill = if (layer > 0f) layerColor.withAlpha(layer).compositeOver(baseFill) else baseFill
    val textColor = when {
        !enabled -> scheme.onSurface.withAlpha(0.38f)
        selected -> scheme.onPrimary
        inRange -> scheme.onPrimaryContainer
        inMonth -> scheme.onSurface
        else -> scheme.onSurfaceVariant
    }
    var cell = Modifier.size(CellSize).clip(CircleShape).background(fill, CircleShape)
    if (!selected && !inRange && today) {
        cell = cell.border(1.dp, scheme.primary, CircleShape)
    }
    cell = cell
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .semantics {
            role = SemanticsRole.Button
            this.selected = selected
            disabled = !enabled
            label = "$day"
            this.onClick = onClick
        }
    Box(cell, contentAlignment = Alignment.Center) {
        Text(day.toString(), color = textColor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RangeTextEntry(state: DateRangePickerState) {
    val start = state.selectedStartDateMillis?.let(::dateFromUtcMillis)
    val end = state.selectedEndDateMillis?.let(::dateFromUtcMillis)
    Column(verticalArrangement = cn.enaium.compencil.ui.VerticalArrangement.spacedBy(8.dp)) {
        RangeDateRow(
            prefix = "Start",
            date = start,
            fallback = currentDate(),
            yearRange = state.yearRange,
        ) { year, month, day ->
            val startMillis = utcMillisFromDate(year, month, day)
            val existingEnd = state.selectedEndDateMillis
            val endMillis = if (existingEnd != null && existingEnd < startMillis) startMillis else existingEnd
            state.setSelection(startMillis, endMillis)
        }
        RangeDateRow(
            prefix = "End",
            date = end,
            fallback = start ?: currentDate(),
            yearRange = state.yearRange,
        ) { year, month, day ->
            val endMillis = utcMillisFromDate(year, month, day)
            val startMillis = state.selectedStartDateMillis ?: endMillis
            state.setSelection(startMillis, endMillis)
        }
    }
}

@Composable
private fun RangeDateRow(
    prefix: String,
    date: DatePickerDate?,
    fallback: DatePickerDate,
    yearRange: IntRange,
    onCommit: (year: Int, month: Int, day: Int) -> Unit,
) {
    val base = date ?: fallback
    val year = base.year
    val month = base.month
    val day = base.day
    Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
        DateField("$prefix year", if (date != null) year.toString() else "", 4, Modifier.weight(1f)) { value ->
            if (value in yearRange) onCommit(value, month, day.coerceAtMost(daysInMonth(value, month)))
        }
        DateField("$prefix month", if (date != null) month.toString() else "", 2, Modifier.weight(1f)) { value ->
            if (value in 1..12) onCommit(year, value, day.coerceAtMost(daysInMonth(year, value)))
        }
        DateField("$prefix day", if (date != null) day.toString() else "", 2, Modifier.weight(1f)) { value ->
            if (value >= 1) onCommit(year, month, value.coerceAtMost(daysInMonth(year, month)))
        }
    }
}
