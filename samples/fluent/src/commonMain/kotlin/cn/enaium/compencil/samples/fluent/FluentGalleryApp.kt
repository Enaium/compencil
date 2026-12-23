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

import cn.enaium.compencil.fluent2.AnimatedFluentTheme
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.darkFluentColorScheme
import cn.enaium.compencil.fluent2.lightFluentColorScheme
import cn.enaium.compencil.foundation.LazyGridState
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.theme.ThemeMode
import cn.enaium.compencil.theme.ThemeProvider
import cn.enaium.compencil.theme.ThemeState
import cn.enaium.compencil.theme.rememberThemeState
import cn.enaium.compencil.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class CatalogWidth(val sidebar: Boolean, val columns: Int, val inset: Dp) {
    Phone(false, 1, 16.dp), Tablet(false, 2, 22.dp), Desktop(true, 2, 26.dp), Wide(true, 3, 32.dp), Large(true, 4, 40.dp);
}

internal class FluentCatalogState(val theme: ThemeState) {
    val dark: Boolean get() = theme.isDark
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
    val theme = rememberThemeState(if (initialDark) ThemeMode.Dark else ThemeMode.Light)
    val state = remember { FluentCatalogState(theme) }
    val density = LocalDensity.current
    val windowWidth = LocalWindowSize.current.width
    val widthDp = with(density) { (if (windowWidth == 0) 1100 else windowWidth).toDp().value }
    val width = when {
        widthDp < 560 -> CatalogWidth.Phone
        widthDp < 820 -> CatalogWidth.Tablet
        widthDp < 1020 -> CatalogWidth.Desktop
        widthDp < 1410 -> CatalogWidth.Wide
        else -> CatalogWidth.Large
    }
    val scheme = remember(state.dark) { if (state.dark) darkFluentColorScheme() else lightFluentColorScheme() }
    val thumbnails = remember { mutableStateOf<Map<FluentThumbnailKey, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(state.dark) {
        val dark = state.dark
        val generated = withContext(Dispatchers.Default) { renderFluentThumbnails(dark) }
        // Resume through the frame clock so snapshot state is written on the UI thread.
        withFrameNanos { }
        thumbnails.value = generated
    }
    BackHandler(enabled = state.menuOpen || state.entry != null || state.styles) {
        when {
            state.menuOpen -> state.menuOpen = false
            else -> state.backToResults()
        }
    }
    CompositionLocalProvider(LocalFluentThumbnails provides thumbnails.value) {
        ThemeProvider(state.theme) {
            AnimatedFluentTheme(targetColorScheme = scheme) {
                val insets = LocalWindowInsets.current
                val safe = Modifier.padding(
                    start = with(density) { maxOf(insets.systemBars.left, insets.displayCutout.left).toDp() },
                    top = with(density) { maxOf(insets.systemBars.top, insets.displayCutout.top).toDp() },
                    end = with(density) { maxOf(insets.systemBars.right, insets.displayCutout.right).toDp() },
                    bottom = with(density) { maxOf(insets.systemBars.bottom, insets.displayCutout.bottom).toDp() },
                )
                Box(Modifier.fillMaxSize().background(scheme.neutralBackground1)) {
                    Box(Modifier.fillMaxSize().then(safe)) {
                        GalleryWindow(state, width)
                        if (!width.sidebar) CatalogDrawer(state)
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
