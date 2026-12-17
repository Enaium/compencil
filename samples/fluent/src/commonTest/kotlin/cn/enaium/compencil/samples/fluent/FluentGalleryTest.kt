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

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.geometry.Density
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FluentGalleryTest {
    @Test
    fun eachComponentFamilyIsSearchableAndHasALivePreviewAndReference() {
        for (width in listOf(360, 1160)) UiComposition().use { ui ->
            val page = Page(ui, width)
            for (family in FluentFamily.entries) {
                val query = family.apis.first().name
                page.search(query)
                page.click(family.title)
                val example = assertNotNull(page.find("Live example"), family.title)
                assertTrue(example.children.any { child -> child.tree().any { it.properties.label != null || it.properties.role != null } }, family.title)
                page.click("API reference")
                assertNull(page.find("Live example"))
                assertNotNull(page.find("cn.enaium.compencil.fluent2"))
                assertNotNull(page.find(query), query)
                page.click("Back to components")
                assertEquals(query, page.find("Search components")?.editor?.text)
            }
        }
    }


    @Test
    fun escapeReturnsFromDetailToComponents() {
        UiComposition().use { ui ->
            val page = Page(ui, 1160)
            page.search("counterBadge")
            page.click("Badges")
            assertNotNull(page.find("Back to components"))
            assertTrue(ui.keyEvent(KeyEvent(Key.Escape, true)))
            page.draw()
            assertNull(page.find("Back to components"))
            assertEquals("counterBadge", page.find("Search components")?.editor?.text)
        }
    }

    @Test
    fun editedExampleSurvivesReferenceThemeAndWindowChanges() {
        UiComposition().use { ui ->
            val page = Page(ui, 1160)
            page.search("counterBadge")
            page.click("Badges")
            page.click("Add message")
            assertNotNull(page.find("Unread messages: 10"))
            page.click("API reference")
            page.click("Example")
            assertNotNull(page.find("Unread messages: 10"))
            page.width = 320
            page.draw()
            page.click("Use dark theme")
            assertNotNull(page.find("Unread messages: 10"))
            page.click("Back to components")
            assertEquals("counterBadge", page.find("Search components")?.editor?.text)
            page.click("Browse components")
            assertEquals(SemanticsRole.Dialog, ui.semanticsTree()?.properties?.role)
            assertNull(page.find("Search components"))
            assertTrue(ui.keyEvent(KeyEvent(Key.Escape, true)))
            page.draw()
            page.click("Browse components")
            page.click("Browse Inputs")
            assertEquals("", page.find("Search components")?.editor?.text)
            page.click("List view")
            assertEquals(true, page.find("List view")?.properties?.selected)
            page.search("not in this catalog")
            assertNotNull(page.find("No components found"))
            page.click("Show all components")
            page.click("Explore buttons")
            assertNotNull(page.find("Compact density"))
        }
    }

    @Test
    fun menusAndDialogsOpenCommitAndDismiss() {
        UiComposition().use { ui ->
            val page = Page(ui, 1160)
            page.search("Menu")
            page.click("Menus")
            page.click("View")
            assertNotNull(page.find("All files"))
            page.click("Recent files")
            assertNotNull(page.find("Showing: Recent files"))
            page.click("Back to components")
            page.search("Dialog")
            page.click("Dialogs")
            page.click("Open dialog")
            assertEquals(SemanticsRole.Dialog, ui.semanticsTree()?.properties?.role)
            assertNotNull(page.find("Delete workspace?"))
            page.click("Delete")
            assertNotNull(page.find("Workspace deleted"))
        }
    }

    @Test
    fun advancedInputPopupsAreBoundedAndDismissAfterSelection() {
        UiComposition().use { ui ->
            val page = Page(ui, 1160)
            page.search("TagPicker")
            page.click("Advanced inputs")
            page.click("Labels")
            assertNotNull(page.find("Research"))
            val menu = assertNotNull(page.menu(), "TagPicker must publish a menu surface")
            assertTrue(menu.bounds.width <= 360f, "TagPicker popup width ${menu.bounds.width} must be capped")
            page.click("Research")
            assertNull(page.menu(), "TagPicker menu must dismiss after a selection")
            assertNull(page.find("Marketing"), "options must no longer be composed after dismissal")
            page.click("Density")
            assertNotNull(page.find("Compact"))
            page.click("Compact")
            assertNull(page.menu(), "Select menu must dismiss after a selection")
            assertNull(page.find("Standard"))
        }
    }

    @Test
    fun everyLiveExampleActionCanBeClickedWithoutBreakingThePage() {
        UiComposition().use { ui ->
            val page = Page(ui, 1160)
            val skipped = setOf("Search components", "Back to components")
            for (family in FluentFamily.entries) {
                page.search(family.apis.first().name)
                page.click(family.title)
                val labels = page.liveActions()
                    .filter { it !in skipped }
                    .distinct()
                    .take(32)
                for (label in labels) {
                    if (ui.semanticsTree()?.tree()?.none {
                            it.properties.label == label && it.properties.onClick != null && it.properties.disabled != true
                        } == true) continue
                    page.click(label)
                    if (page.menu() != null || ui.semanticsTree()?.properties?.role == SemanticsRole.Dialog) {
                        ui.keyEvent(KeyEvent(Key.Escape, true))
                        page.draw()
                    }
                }
                page.click("Back to components")
            }
        }
    }

    @Test
    fun phoneWidthUsesTheCompactHeader() {
        UiComposition().use { ui ->
            ui.density = Density(3f, 1f)
            ui.setContent { FluentGalleryApp() }
            repeat(5) { ui.render(1206, 2622) }
            val tree = ui.semanticsTree()?.tree()?.toList().orEmpty()
            assertTrue(tree.any { it.properties.label == "Browse components" }, "phone layout must expose the navigation menu")
            assertTrue(tree.any { it.properties.label == "Advanced inputs" }, "phone catalog must compose visible cards")
            assertTrue(tree.any { it.properties.label == "All components" }, "phone catalog must compose its section header")
        }
    }

    @Test
    fun styleSamplesReadTheCurrentThemeTokens() {
        UiComposition().use { ui ->
            val page = Page(ui, 360)
            page.click("Styles")
            assertNotNull(page.find("#0F6CBD"))
            page.click("Use dark theme")
            assertNotNull(page.find("#115EA3"))
            page.click("Typography")
            assertNotNull(page.find("32 sp · 40 sp line height · 600 weight"))
            page.click("Spacing")
            assertNotNull(page.find("32 dp"))
            page.click("Components")
            assertNotNull(page.find("Component gallery"))
        }
    }

    private class Page(private val ui: UiComposition, var width: Int) {
        private var frameTime = 0L
        init { ui.setContent { FluentGalleryApp() }; draw() }
        fun draw() {
            repeat(4) {
                ui.sendFrame(frameTime)
                frameTime += 300_000_000L
                ui.render(width, 800)
            }
        }
        fun find(label: String) = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == label }
        fun menu(): SemanticsNode? = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.role == SemanticsRole.Menu }
        fun liveActions(): List<String> = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == "Live example" }
            ?.tree()?.filter { it.properties.onClick != null && it.properties.disabled != true }
            ?.mapNotNull { it.properties.label }?.toList() ?: emptyList()
        fun click(label: String) {
            val action = ui.semanticsTree()?.tree()?.firstOrNull { it.properties.label == label && it.properties.onClick != null }
            assertNotNull(action?.properties?.onClick, "No visible action '$label' at $width")
            val position = cn.enaium.compencil.geometry.Offset(
                (action.bounds.left + action.bounds.right) / 2f,
                (action.bounds.top + action.bounds.bottom) / 2f,
            )
            ui.pointerEvent(cn.enaium.compencil.ui.PointerEvent(cn.enaium.compencil.ui.PointerEventType.Press, position))
            ui.pointerEvent(cn.enaium.compencil.ui.PointerEvent(cn.enaium.compencil.ui.PointerEventType.Release, position))
            draw()
        }
        fun search(value: String) {
            assertNotNull(find("Search components")?.requestFocus).invoke()
            ui.keyEvent(KeyEvent(Key.A, true, isCtrlPressed = true))
            assertTrue(ui.textInput(value))
            draw()
        }
    }
}

private fun SemanticsNode.tree(): Sequence<SemanticsNode> = sequence {
    yield(this@tree)
    for (child in children) yieldAll(child.tree())
}
