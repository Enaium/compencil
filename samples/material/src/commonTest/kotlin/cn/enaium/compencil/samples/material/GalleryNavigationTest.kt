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

package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.*
import cn.enaium.compencil.ui.BasicTextFieldNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GalleryNavigationTest {
    @Test
    fun everyFamilyOpensFromItsCatalogAndShowsAnExample() {
        assertEquals(42, GalleryLibrary.Material.families.size)
        assertEquals(17, GalleryLibrary.Foundation.families.size)
        val components = setOf(
            "AlertDialog", "AssistChip", "Badge", "Button", "Card", "Checkbox", "CircularProgressIndicator",
            "Dialog", "DropdownMenu", "DropdownMenuItem", "ElevatedCard", "ExtendedFloatingActionButton",
            "FilledTonalButton", "FilterChip",
            "FloatingActionButton", "HorizontalDivider", "IconButton", "LinearProgressIndicator", "ListItem",
            "NavigationBar", "NavigationBarItem", "NavigationRail", "NavigationRailItem", "OutlinedButton",
            "OutlinedCard", "OutlinedTextField", "RadioButton", "Scaffold", "Slider", "Snackbar", "SnackbarHost",
            "Surface", "Switch", "Tab", "TabRow", "TextButton", "TextField", "TopAppBar",
        )
        val catalog = GalleryLibrary.Material.families.flatMap { it.components }.toSet()
        assertTrue(catalog.containsAll(components), "Missing Material components: ${components - catalog}")
        for (width in listOf(360, 1100)) UiComposition().use { ui ->
            val screen = Screen(ui, width)
            for (library in GalleryLibrary.entries) {
                screen.click(library.title)
                for (entry in library.families) {
                    screen.search(entry.title)
                    screen.click(entry.title)
                    for (api in entry.components) {
                        assertNotNull(screen.node(api), "${entry.title} must list $api at $width")
                    }
                    val example = assertNotNull(screen.node("Live example"), "${library.title} / ${entry.title} at $width")
                    assertTrue(example.children.any { it.tree().any { child -> child.properties.label != null || child.properties.role != null } }, entry.title)
                    screen.click("Back to catalog")
                    assertEquals(entry.title, screen.node("Search components")?.editor?.text)
                }
            }
        }
    }


    @Test
    fun escapeReturnsFromDetailToCatalog() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.search("Button")
            screen.click("Buttons")
            assertTrue(screen.hasAction("Back to catalog"))
            assertTrue(ui.keyEvent(KeyEvent(Key.Escape, true)))
            repeat(3) { ui.render(1100, 760) }
            assertFalse(screen.hasAction("Back to catalog"))
            assertEquals("Button", screen.node("Search components")?.editor?.text)
        }
    }

    @Test
    fun filtersApiSearchAndLiveControlsWorkAcrossSectionsAndWindowSizes() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.click("Filter by Feedback")
            screen.search("OutlinedTextField")
            assertNotNull(screen.node("No matching components"))
            screen.click("Show all components")
            screen.search("aLeRtDiAlOg")
            screen.click("Dialogs")
            screen.click("Choose a route")
            assertEquals(SemanticsRole.Dialog, ui.semanticsTree()?.properties?.role)
            assertFalse(screen.hasAction("Back to catalog"))
            screen.click("Coast path")
            assertNotNull(screen.node("Selected route: Coast path"))
            screen.resize(360)
            assertNotNull(screen.node("Selected route: Coast path"))
            screen.click("Back to catalog")
            assertEquals("aLeRtDiAlOg", screen.node("Search components")?.editor?.text)
            screen.search("IconButton")
            screen.click("Icon buttons")
            screen.click("Add to favorites")
            assertNotNull(screen.node("Saved to favorites"))
            screen.click("Theme: Light")
            assertTrue(screen.hasAction("Theme: Dark"))
            screen.click("Theme: Dark")
            assertTrue(screen.hasAction("Theme: System"))
            screen.click("Theme: System")
            assertTrue(screen.hasAction("Theme: Light"))
            assertNotNull(screen.node("Saved to favorites"))
            screen.click("Foundation")
            screen.search("LazyHorizontalGrid")
            screen.click("Lazy grids")
            assertNotNull(screen.node("LazyHorizontalGrid"))
        }
    }

    @Test
    fun datePickerDayCanBeSelectedWithAPointerClick() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.search("DatePicker")
            screen.click("Date pickers")
            screen.click("15")
            val day = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == "15" }
            assertNotNull(day)
            assertEquals(true, day.properties.selected)
        }
    }

    @Test
    fun searchBarOpensWithFocusAndClosesFromTheBackButton() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.search("SearchBar")
            screen.click("Search bars")
            screen.click("Search")
            assertTrue(ui.focusedNode is BasicTextFieldNode, "the search editor must receive focus on open")
            // Let the popup entrance transform settle before clicking its layout bounds.
            ui.sendFrame(0L)
            ui.render(1100, 760)
            ui.sendFrame(200_000_000L)
            ui.render(1100, 760)
            screen.click("Close search")
            assertNull(ui.focusedNode as? BasicTextFieldNode)
        }
    }

    @Test
    fun exposedSelectOpensAndCommitsASelection() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.search("SelectField")
            screen.click("Selects")
            screen.click("Density")
            assertNotNull(screen.node("Standard"))
            screen.click("Compact")
            assertNotNull(screen.node("Selected: Compact"))
            assertNull(screen.node("Standard"))
        }
    }

    @Test
    fun everyLiveExampleActionCanBeClickedWithoutBreakingThePage() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            val skipped = setOf("Search components", "Back to catalog")
            for (family in GalleryLibrary.Material.families) {
                screen.search(family.title)
                screen.click(family.title)
                val example = screen.node("Live example") ?: continue
                val labels = example.tree()
                    .filter { it.properties.onClick != null && it.properties.disabled != true }
                    .mapNotNull { it.properties.label }
                    .filter { it !in skipped }
                    .distinct()
                    .take(32)
                    .toList()
                for (label in labels) {
                    val action = ui.semanticsTree()?.tree()?.firstOrNull {
                        it.properties.label == label && it.properties.onClick != null && it.properties.disabled != true
                    } ?: continue
                    screen.click(label)
                    repeat(2) { ui.render(1100, 760) }
                    if (ui.semanticsTree()?.properties?.role == SemanticsRole.Dialog ||
                        ui.semanticsTree()?.tree()?.any { it.properties.role == SemanticsRole.Menu } == true
                    ) {
                        ui.keyEvent(KeyEvent(Key.Escape, true))
                        repeat(2) { ui.render(1100, 760) }
                    }
                }
                screen.click("Back to catalog")
            }
        }
    }

    @Test
    fun anchoredMenuCommitsASelectionAndDismisses() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.search("DropdownMenu")
            screen.click("Menus")
            screen.click("Open route menu")
            assertNotNull(ui.semanticsTree()?.tree()?.firstOrNull { it.properties.role == SemanticsRole.Menu })
            assertNotNull(screen.node("All routes"))
            screen.click("Coastal paths")
            assertNotNull(screen.node("Showing Coastal paths"))
            assertEquals(null, ui.semanticsTree()?.let { tree -> tree.tree().firstOrNull { it.properties.role == SemanticsRole.Menu } })
        }
    }

    @Test
    fun motionSequencePlaysOnEntryAndCanBeReplayed() {
        UiComposition().use { ui ->
            val screen = Screen(ui, 1100)
            screen.click("Foundation")
            screen.search("AnimatableFloat")
            screen.click("Animatable sequence")
            fun advance(millis: Long) {
                ui.sendFrame(millis * 1_000_000L)
                ui.render(1100, 760)
            }
            advance(0)
            advance(450)
            assertNotNull(screen.node("Signal strength 50%"))
            advance(900)
            assertNotNull(screen.node("Signal strength 100%"))
            advance(910)
            advance(2010)
            assertNotNull(screen.node("Signal strength 0%"))
            screen.click("Replay signal")
            advance(2100)
            advance(2550)
            assertNotNull(screen.node("Signal strength 50%"))
        }
    }

    internal class Screen(val ui: UiComposition, var width: Int) {
        init {
            ui.setContent { MaterialGalleryApp() }
            render()
        }
        fun resize(to: Int) { width = to; render() }
        private fun render() { repeat(3) { ui.render(width, 760) } }
        fun node(label: String) = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == label }
        fun focusEditor(label: String) {
            val field = ui.semanticsTree()?.tree()?.firstOrNull { it.editor != null && it.properties.label == label }
            requireNotNull(field?.requestFocus) { "Missing editor '$label'" }.invoke()
        }
        private fun action(label: String) = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == label && it.properties.onClick != null }
        fun hasAction(label: String) = action(label) != null
        fun click(label: String) {
            val n = assertNotNull(action(label), "Missing action '$label' at $width")
            val position = Offset((n.bounds.left + n.bounds.right) / 2f, (n.bounds.top + n.bounds.bottom) / 2f)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, position))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, position))
            render()
        }
        fun search(query: String) {
            focusEditor("Search components")
            ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true))
            assertTrue(ui.textInput(query))
            render()
        }
    }
}

private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
    yield(this@tree)
    for (child in children) yieldAll(child.tree())
}
