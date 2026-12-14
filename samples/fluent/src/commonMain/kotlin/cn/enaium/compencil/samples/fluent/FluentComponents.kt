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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.EaseOutEasing
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.GridItemSpan
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.LazyGridState
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveableStateHolder
import cn.enaium.compencil.ui.*

@Composable
internal fun ComponentIndex(state: FluentCatalogState, width: CatalogWidth, grid: LazyGridState) {
    val query = state.query.trim()
    val category = state.category
    val matches = remember(category, query) {
        val group = if (category == null) fluentFamilies else fluentCategories.getValue(category)
        if (query.isEmpty()) group else group.filter { it.matches(query) }
    }
    val list = state.listView
    val gap = if (list) 6.dp else 16.dp
    LazyVerticalGrid(GridCells.Fixed(if (list) 1 else width.columns), Modifier.fillMaxSize(), state = grid,
        contentPadding = Insets(width.inset, if (width.sidebar) 22.dp else 14.dp, width.inset, 30.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(gap), verticalArrangement = VerticalArrangement.spacedBy(gap)) {
        if (category == null && query.isEmpty()) {
            item(key = "overview", span = { GridItemSpan(maxLineSpan) }) { OverviewBanner(state, width) }
        }
        item(key = "results", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.Center) {
                val title = if (query.isNotEmpty()) "Search results" else category?.name ?: "All components"
                Text(title, style = if (width == CatalogWidth.Phone) FluentTheme.typography.subtitle1 else FluentTheme.typography.title3)
                Spacer(Modifier.width(8.dp))
                Text(matches.size.toString(), color = FluentTheme.colors.neutralForeground3, style = FluentTheme.typography.caption1)
                Spacer(Modifier.weight(1f))
                ViewSelector(state)
            }
        }
        if (matches.isEmpty()) {
            item(key = "empty results", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.TopStart) {
                    Text("No components found", style = FluentTheme.typography.subtitle2)
                    Spacer(Modifier.height(7.dp))
                    Text("Try a family name or a Kotlin API such as CounterBadge.", color = FluentTheme.colors.neutralForeground2)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { state.browse(null) }) { Text("Show all components") }
                }
            }
        }
        items(matches, key = { it.title }) { entry ->
            if (list) ComponentRow(entry, state.dark) { state.show(entry) }
            else ComponentTile(entry, state.dark) { state.show(entry) }
        }
    }
}

@Composable
private fun OverviewBanner(state: FluentCatalogState, width: CatalogWidth) {
    val colors = FluentTheme.colors
    val phone = width == CatalogWidth.Phone
    val corner = RoundedCornerShape(10.dp)
    val background = if (state.dark) Color(0xff18243aU) else Color(0xffedf4ffU)
    Row(Modifier.fillMaxWidth().clip(corner).background(background), verticalAlignment = Alignment.Center) {
        Column(Modifier.weight(if (phone) 1.85f else 1.45f)
            .padding(start = if (phone) 16.dp else 30.dp, top = 16.dp, bottom = 16.dp), horizontalAlignment = Alignment.TopStart) {
            Text("Component gallery", style = FluentTheme.typography.largeTitle.copy(fontSize = if (phone) 26.sp else 43.sp,
                lineHeight = if (phone) 31.sp else 50.sp, letterSpacing = (-1.1f).sp, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(7.dp))
            Text("Explore Fluent controls with live Kotlin examples.", color = colors.neutralForeground2,
                style = if (phone) FluentTheme.typography.body1 else FluentTheme.typography.body1.copy(fontSize = 16.sp, lineHeight = 22.sp))
            Spacer(Modifier.height(if (phone) 12.dp else 16.dp))
            Button(onClick = { state.show(FluentFamily.Buttons) }, appearance = FluentButtonAppearance.Primary) {
                Text("Explore buttons", style = if (phone) FluentTheme.typography.caption1.copy(fontWeight = FontWeight.SemiBold)
                    else FluentTheme.typography.body1Strong)
                if (!phone) {
                    Spacer(Modifier.width(8.dp))
                    DocGlyph(Symbol.Right, colors.onBrand, 13.dp)
                }
            }
        }
        FluentHeroArt(Modifier.weight(1f).height(if (phone) 150.dp else 202.dp), dark = state.dark)
    }
}

@Composable
private fun ViewSelector(state: FluentCatalogState) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(5.dp)
    Row(Modifier.border(1.dp, colors.neutralStroke2, shape).padding(2.dp)) {
        for (view in listOf(Symbol.Grid, Symbol.List)) {
            val list = view == Symbol.List
            val selected = state.listView == list
            val label = if (list) "List view" else "Grid view"
            Box(Modifier.size(30.dp, 26.dp).background(if (selected) colors.neutralBackground3 else Color.Transparent, shape)
                .docAction(label, selected = selected) { state.listView = list }, Alignment.Center) {
                DocGlyph(view, if (selected) colors.brandForeground else colors.neutralForeground2, 15.dp)
            }
        }
    }
}

@Composable
private fun ComponentTile(entry: FluentFamily, dark: Boolean, onClick: () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(8.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.neutralBackground1).border(1.dp, colors.neutralStroke2, shape)
        .docAction(entry.title, SemanticsRole.Link, radius = 8.dp, onClick = onClick), horizontalAlignment = Alignment.TopStart) {
        FluentThumbnail(entry, Modifier.fillMaxWidth().height(102.dp), dark)
        Column(Modifier.fillMaxWidth().height(87.dp).padding(horizontal = 13.dp, vertical = 10.dp), horizontalAlignment = Alignment.TopStart) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Center) {
                Text(entry.title, Modifier.weight(1f), style = FluentTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                DocGlyph(Symbol.Right, colors.neutralForeground3, 11.dp)
            }
            Spacer(Modifier.height(4.dp))
            Text(entry.summary, color = colors.neutralForeground2, style = FluentTheme.typography.caption1.copy(fontSize = 13.sp, lineHeight = 18.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ComponentRow(entry: FluentFamily, dark: Boolean, onClick: () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(5.dp)
    Column(Modifier.fillMaxWidth().docAction(entry.title, SemanticsRole.Link, onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Center) {
            FluentThumbnail(entry, Modifier.size(72.dp, 46.dp).clip(shape), dark)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.TopStart) {
                Text(entry.title, style = FluentTheme.typography.subtitle2)
                Text(entry.summary, color = colors.neutralForeground2, style = FluentTheme.typography.caption1, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp)); DocGlyph(Symbol.Right, colors.neutralForeground3, 13.dp)
        }
        Divider()
    }
}

@Composable
internal fun ComponentDetail(entry: FluentFamily, width: CatalogWidth, back: () -> Unit) {
    val api = remember { mutableStateOf(false) }
    val examples = rememberSaveableStateHolder()
    val colors = FluentTheme.colors
    val opacity = remember(entry) { AnimatableFloat(0.6f) }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val imeBottom = LocalWindowInsets.current.ime.bottom
    LaunchedEffect(entry) { opacity.animateTo(1f, tween(140, EaseOutEasing)) }
    LaunchedEffect(imeBottom, scroll.maxValue) {
        if (imeBottom > 0f) scroll.scrollTo(scroll.maxValue)
    }
    Column(Modifier.fillMaxSize().alpha(opacity.value.value).verticalScroll(scroll).padding(start = width.inset, end = width.inset,
        top = 19.dp, bottom = 34.dp + with(density) { imeBottom.toDp() }), horizontalAlignment = Alignment.TopStart) {
        Row(Modifier.height(32.dp).docAction("Back to components", SemanticsRole.Link, onClick = back), verticalAlignment = Alignment.Center) {
            Icon(Icons.ArrowBack, null, Modifier.size(15.dp), colors.brandForeground)
            Spacer(Modifier.width(6.dp)); Text("Back to components", color = colors.brandForeground, style = FluentTheme.typography.body1)
        }
        Spacer(Modifier.height(14.dp))
        Text(entry.title, style = if (width == CatalogWidth.Phone) FluentTheme.typography.title1 else FluentTheme.typography.largeTitle)
        Spacer(Modifier.height(6.dp))
        Text(entry.summary, color = colors.neutralForeground2)
        Spacer(Modifier.height(14.dp))
        Row { SectionTab("Example", !api.value) { api.value = false }; SectionTab("API reference", api.value) { api.value = true } }
        Divider()
        Spacer(Modifier.height(16.dp))
        if (api.value) {
            ComponentApi(entry)
        } else {
            examples.SaveableStateProvider(entry.title) {
                Column(Modifier.fillMaxWidth().border(1.dp, colors.neutralStroke2, RoundedCornerShape(8.dp))
                    .semantics { label = "Live example" }.padding(if (width == CatalogWidth.Phone) 15.dp else 24.dp),
                    horizontalAlignment = Alignment.TopStart) { entry.example() }
            }
        }
    }
}

@Composable
private fun ComponentApi(entry: FluentFamily) {
    val colors = FluentTheme.colors
    Text("Kotlin API", style = FluentTheme.typography.subtitle1)
    Spacer(Modifier.height(5.dp))
    Text("cn.enaium.compencil.fluent2", color = colors.brandForeground, style = FluentTheme.typography.body1)
    for (api in entry.apis) {
        Spacer(Modifier.height(15.dp))
        Text(api.name, style = FluentTheme.typography.subtitle2)
        Text(api.guidance, color = colors.neutralForeground2, style = FluentTheme.typography.body1)
        Spacer(Modifier.height(12.dp)); Divider()
    }
}
