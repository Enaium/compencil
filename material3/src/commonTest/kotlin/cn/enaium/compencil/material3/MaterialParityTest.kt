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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Outline
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.ui.KeyboardActions
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextRange
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.VisualTransformation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MaterialParityTest {

    private fun utc(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = ((month + 9) % 12).toLong()
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return (era * 146097 + doe - 719468) * 86_400_000L
    }

    @Test
    fun colorSchemeExposesFixedRolesForBothAppearances() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        assertEquals(Color.parse("#EADDFF"), light.primaryFixed)
        assertEquals(Color.parse("#21005D"), light.onPrimaryFixed)
        assertEquals(Color.parse("#D0BCFF"), light.primaryFixedDim)
        assertEquals(Color.parse("#4F378B"), light.onPrimaryFixedVariant)
        assertEquals(light.primaryFixed, dark.primaryFixed)
        assertEquals(light.secondaryFixed, dark.secondaryFixed)
        assertEquals(light.tertiaryFixed, dark.tertiaryFixed)
        assertNotEquals(light.onPrimaryFixed, light.onPrimaryFixedVariant)
    }

    @Test
    fun motionSchemeAndShapeLibraryExposeReusableTokens() {
        val scheme = MotionScheme.Standard
        assertEquals(scheme, MotionScheme())
        assertNotNull(scheme.standard)
        assertNotNull(scheme.fast)
        assertNotNull(scheme.slow)
        assertNotNull(scheme.emphasized)
        val shapes = listOf(
            MaterialShapes.Slanted,
            MaterialShapes.Arch,
            MaterialShapes.Fan,
            MaterialShapes.Arrow,
            MaterialShapes.SemiCircle,
            MaterialShapes.Triangle,
            MaterialShapes.Diamond,
            MaterialShapes.Clover,
            MaterialShapes.Sunny,
        )
        for (shape in shapes) {
            val outline = shape.createOutline(Size(100f, 100f))
            assertTrue(outline is Outline.Arbitrary, "expected a path outline")
            assertFalse(outline.bounds.isEmpty, "shape produced an empty outline")
        }
        assertTrue(MaterialShapes.Oval.createOutline(Size(100f, 50f)) is Outline.RoundedRectangle)
    }

    @Test
    fun dateRangePickerStateSelectsAndNormalizesRanges() {
        val start = utc(2026, 12, 3)
        val end = utc(2026, 12, 9)
        val state = DateRangePickerState(
            initialSelectedStartDateMillis = end,
            initialSelectedEndDateMillis = start,
            initialDisplayedMonthMillis = start,
        )
        assertEquals(start, state.selectedStartDateMillis)
        assertEquals(end, state.selectedEndDateMillis)
        assertEquals(2026, state.displayedYear)
        assertEquals(12, state.displayedMonth)

        state.selectDate(utc(2026, 12, 20))
        assertEquals(utc(2026, 12, 20), state.selectedStartDateMillis)
        assertNull(state.selectedEndDateMillis)

        state.selectDate(utc(2026, 12, 12))
        assertEquals(utc(2026, 12, 12), state.selectedStartDateMillis)
        assertEquals(utc(2026, 12, 20), state.selectedEndDateMillis)

        state.selectDate(utc(2026, 12, 15))
        assertEquals(utc(2026, 12, 15), state.selectedStartDateMillis)
        assertNull(state.selectedEndDateMillis)

        state.selectDate(utc(2026, 12, 15))
        assertEquals(utc(2026, 12, 15), state.selectedStartDateMillis)
        assertEquals(utc(2026, 12, 15), state.selectedEndDateMillis)

        state.setDisplayedMonth(2027, 1)
        assertEquals(2027, state.displayedYear)
        assertEquals(1, state.displayedMonth)
        state.previousMonth()
        assertEquals(2026, state.displayedYear)
        assertEquals(12, state.displayedMonth)
    }

    @Test
    fun editingRangeStartPastEndSwapsInsteadOfCollapsingRange() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val state = DateRangePickerState(
                initialSelectedStartDateMillis = utc(2026, 12, 1),
                initialSelectedEndDateMillis = utc(2026, 12, 5),
                initialDisplayedMonthMillis = utc(2026, 12, 1),
            )
            ui.setContent {
                MaterialExpressiveTheme(colorScheme = lightColorScheme()) {
                    DateRangePicker(state)
                }
            }
            ui.render(360, 520)
            val toggle = ui.semanticsTree()?.tree()?.firstOrNull {
                it.properties.label == "Switch to text input"
            } ?: error("missing text input toggle")
            click(ui, toggle)
            ui.render(360, 520)
            val startDay = ui.semanticsTree()?.tree()?.firstOrNull {
                it.properties.label == "Start day"
            } ?: error("missing Start day field")
            click(ui, startDay)
            ui.render(360, 520)
            assertTrue(ui.editText(TextEditEvent.Select(TextRange(0, 1))))
            assertTrue(ui.editText(TextEditEvent.Commit("20")))
            ui.render(360, 520)
            assertEquals(utc(2026, 12, 5), state.selectedStartDateMillis)
            assertEquals(utc(2026, 12, 20), state.selectedEndDateMillis)
        }
    }

    @Test
    fun snackbarTransitionsPromoteQueuedEntriesAndResolveResults() {
        val host = SnackbarHostState()
        val results = ArrayList<Pair<String, SnackbarResult>>()
        UiComposition().use { ui ->
            ui.setContent {
                LaunchedEffect("first") {
                    val result = host.showSnackbar("first", duration = SnackbarDuration.Indefinite)
                    results.add("first" to result)
                }
                LaunchedEffect("second") {
                    val result = host.showSnackbar("second", duration = SnackbarDuration.Indefinite)
                    results.add("second" to result)
                }
            }
            repeat(2) { ui.render(100, 100) }
            assertEquals("first", host.currentSnackbarData?.message)
            host.dismiss()
            assertEquals("second", host.currentSnackbarData?.message)
            val second = assertNotNull(host.currentSnackbarData)
            host.actionPerformed(second)
            assertNull(host.currentSnackbarData)
            assertFalse(host.isVisible)
            assertEquals(
                listOf("first" to SnackbarResult.Dismissed, "second" to SnackbarResult.ActionPerformed),
                results,
            )
        }
    }

    @Test
    fun dateRangePickerHonorsSelectableDatesAndYearRange() {
        val blocked = utc(2026, 6, 15)
        val selectable = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis != blocked
        }
        val state = DateRangePickerState(
            initialDisplayedMonthMillis = utc(2026, 6, 1),
            yearRange = 2026..2026,
            selectableDates = selectable,
        )
        assertTrue(state.isSelectable(utc(2026, 6, 14)))
        assertFalse(state.isSelectable(blocked))
        assertFalse(state.isSelectable(utc(2025, 6, 14)))
        state.selectDate(blocked)
        assertNull(state.selectedStartDateMillis)
        state.selectDate(utc(2026, 6, 14))
        assertEquals(utc(2026, 6, 14), state.selectedStartDateMillis)
    }

    @Test
    fun navigationSuiteResolvesAutomaticLayoutFromWidth() {
        assertEquals(NavigationSuiteType.Compact, NavigationSuiteScaffoldDefaults.navigationSuiteType(500.dp))
        assertEquals(NavigationSuiteType.Medium, NavigationSuiteScaffoldDefaults.navigationSuiteType(700.dp))
        assertEquals(NavigationSuiteType.Expanded, NavigationSuiteScaffoldDefaults.navigationSuiteType(900.dp))
    }

    @Test
    fun visualTransformationNoneIsIdentityAndKeyboardActionsCarryHandlers() {
        val identity = VisualTransformation.None.filter(AnnotatedString("hello"))
        assertEquals("hello", identity.text.text)
        assertEquals(3, identity.offsetMapping.transformedToOriginal(3))
        val actions = KeyboardActions(onDone = {}, onSearch = {})
        assertNotNull(actions.onDone)
        assertNotNull(actions.onSearch)
        assertNull(actions.onSend)
        assertNull(KeyboardActions.Default.onDone)
    }

    private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
        yield(this@tree)
        for (child in children) yieldAll(child.tree())
    }

    private fun click(ui: UiComposition, node: SemanticsNode) {
        val point = Offset(
            node.bounds.left + node.bounds.width / 2f,
            node.bounds.top + node.bounds.height / 2f,
        )
        ui.pointerEvent(PointerEvent(PointerEventType.Press, point))
        ui.pointerEvent(PointerEvent(PointerEventType.Release, point))
    }

    @Test
    fun expressiveThemeProvidesTokensAndDateRangePickerRenders() {
        var observedScheme: ColorScheme? = null
        var observedMotion: MotionScheme? = null
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            ui.setContent {
                MaterialExpressiveTheme(colorScheme = lightColorScheme()) {
                    observedScheme = MaterialTheme.colorScheme
                    observedMotion = MaterialTheme.motionScheme
                    DateRangePicker(
                        rememberDateRangePickerState(
                            initialSelectedStartDateMillis = utc(2026, 12, 1),
                            initialSelectedEndDateMillis = utc(2026, 12, 5),
                            initialDisplayedMonthMillis = utc(2026, 12, 1),
                        ),
                    )
                }
            }
            ui.render(360, 500)
        }
        assertNotNull(observedScheme)
        assertEquals(MotionScheme.Standard, observedMotion)
    }
}
