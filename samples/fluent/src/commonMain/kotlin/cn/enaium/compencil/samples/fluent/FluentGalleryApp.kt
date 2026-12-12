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

import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.fluent2.lightFluentColorScheme
import cn.enaium.compencil.foundation.LazyGridState
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.*

internal val LocalFluentOverlay = staticCompositionLocalOf<MutableState<(@Composable () -> Unit)?>> {
    error("A Fluent gallery overlay requires FluentGalleryApp")
}

internal enum class CatalogWidth(val sidebar: Boolean, val columns: Int, val inset: Dp) {
    Phone(false, 1, 16.dp), Tablet(false, 2, 22.dp), Desktop(true, 2, 26.dp), Wide(true, 3, 32.dp), Large(true, 4, 40.dp);
}

internal class FluentCatalogState(initialDark: Boolean) {
    var dark by mutableStateOf(initialDark)
    var listView by mutableStateOf(false)
    var menuOpen by mutableStateOf(false)
    var styles by mutableStateOf(false)
        private set
    var category by mutableStateOf<FluentCategory?>(null)
        private set
    var expanded by mutableStateOf<FluentCategory?>(FluentCategory.Actions)
        private set
    var query by mutableStateOf("")
        private set
    var entry by mutableStateOf<FluentFamily?>(null)
        private set

    fun browse(choice: FluentCategory?) {
        expanded = if (choice == null) FluentCategory.Actions else choice.takeUnless {
            it == expanded && it == category && entry == null && !styles && query.isEmpty()
        }
        category = choice
        query = ""
        backToResults()
    }

    fun search(text: String) {
        category = null
        query = text
        backToResults()
    }

    fun show(entry: FluentFamily) {
        styles = false
        menuOpen = false
        expanded = entry.category
        this.entry = entry
    }

    fun backToResults() {
        styles = false
        menuOpen = false
        entry = null
    }

    fun showStyles() {
        styles = true
        menuOpen = false
    }
}

@Composable
fun FluentGalleryApp(initialDark: Boolean = false) {
    val state = remember { FluentCatalogState(initialDark) }
    val width = remember { mutableStateOf(CatalogWidth.Wide) }
    val viewport = remember {
        MeasurePolicy { scope, children, constraints ->
            val dp = with(scope.density) { constraints.maxWidth.toDp().value }
            val next = when {
                dp < 560 -> CatalogWidth.Phone
                dp < 820 -> CatalogWidth.Tablet
                dp < 1020 -> CatalogWidth.Desktop
                dp < 1410 -> CatalogWidth.Wide
                else -> CatalogWidth.Large
            }
            if (width.value != next) {
                if (next.sidebar) state.menuOpen = false
                width.value = next
            }
            val content = children.single().measure(constraints)
            scope.layout(content.width, content.height, content::place)
        }
    }
    val scheme = remember(state.dark) { if (state.dark) darkFluentColorScheme() else lightFluentColorScheme() }
    val overlay = remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    FluentTheme(colorScheme = scheme) {
        PopupHost {
            CompositionLocalProvider(LocalFluentOverlay provides overlay) {
                Layout(Modifier.fillMaxSize(), viewport) {
                    Box(Modifier.fillMaxSize().background(scheme.neutralBackground1)) {
                        GalleryWindow(state, width.value)
                        if (!width.value.sidebar && state.menuOpen) CatalogDrawer(state)
                        overlay.value?.invoke()
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryWindow(state: FluentCatalogState, width: CatalogWidth) {
    val grid = remember(state.category, state.query, state.listView) { LazyGridState() }
    val colors = FluentTheme.colors
    Column(Modifier.fillMaxSize()) {
        SiteHeader(state, width)
        Row(Modifier.fillMaxWidth().weight(1f)) {
            if (width.sidebar) {
                key("sidebar") { Directory(state, Modifier.width(208.dp).fillMaxHeight()) }
                key("sidebar edge") { Spacer(Modifier.width(1.dp).fillMaxHeight().background(colors.neutralStroke2)) }
            }
            key("document") {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val entry = state.entry
                    when {
                        state.styles -> FluentStyles(width)
                        entry != null -> key(entry.title) { ComponentDetail(entry, width, state::backToResults) }
                        else -> ComponentIndex(state, width, grid)
                    }
                }
            }
        }
    }
}
