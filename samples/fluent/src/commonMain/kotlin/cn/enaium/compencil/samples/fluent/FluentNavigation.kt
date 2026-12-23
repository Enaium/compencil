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

import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.IconButton
import cn.enaium.compencil.fluent2.OverlayDrawer
import cn.enaium.compencil.fluent2.SearchBox
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.*

@Composable
internal fun SiteHeader(state: FluentCatalogState, width: CatalogWidth) {
    val colors = FluentTheme.colors
    val compact = width == CatalogWidth.Phone
    val wordmark = if (compact) FluentTheme.typography.subtitle2 else FluentTheme.typography.subtitle1
    val margin = if (width.sidebar) 22.dp else 14.dp
    Column(Modifier.fillMaxWidth().background(colors.neutralBackground1)) {
        Row(Modifier.fillMaxWidth().height(if (width.sidebar) 62.dp else 49.dp).padding(horizontal = margin),
            verticalAlignment = Alignment.Center) {
            Row(Modifier.docAction("Fluent 2 home", role = SemanticsRole.Link) { state.browse(null) }, verticalAlignment = Alignment.Center) {
                FluentEmblem(Modifier.size(if (width.sidebar) 31.dp else 26.dp))
                Spacer(Modifier.width(7.dp))
                Text("Fluent 2", color = colors.neutralForeground1, style = wordmark.copy(
                    fontWeight = FontWeight.SemiBold, letterSpacing = (-.5f).sp), maxLines = 1)
            }
            if (width.sidebar) {
                Spacer(Modifier.width(16.dp))
                Spacer(Modifier.width(1.dp).height(22.dp).background(colors.neutralStroke1))
                Spacer(Modifier.width(14.dp))
                Text("Compencil", color = colors.neutralForeground2, style = FluentTheme.typography.body1)
                Spacer(Modifier.width(32.dp))
            } else Spacer(Modifier.weight(1f))
            SectionTab("Components", !state.styles, compact, state::backToResults)
            SectionTab("Styles", state.styles, compact, state::showStyles)
            if (width.sidebar) {
                Spacer(Modifier.weight(1f))
                CatalogSearch(state, Modifier.width(238.dp))
                Spacer(Modifier.width(14.dp))
            }
            ThemeButton(state)
        }
        if (!width.sidebar) {
            Row(Modifier.fillMaxWidth().height(45.dp).padding(horizontal = margin), verticalAlignment = Alignment.Center) {
                IconButton(onClick = { state.menuOpen = true }, modifier = Modifier.semantics { label = "Browse components" }) {
                    Icon(Icons.Menu, null, Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                CatalogSearch(state, Modifier.weight(1f))
            }
        }
        Divider()
    }
}

@Composable
private fun CatalogSearch(state: FluentCatalogState, modifier: Modifier) {
    val colors = FluentTheme.colors
    SearchBox(value = state.query, onValueChange = state::search, modifier = modifier,
        placeholder = "Search components",
        trailingIcon = if (state.query.isEmpty()) null else {
            { Box(Modifier.size(20.dp).docAction("Clear search") { state.search("") }, Alignment.Center) {
                Icon(Icons.Close, null, Modifier.size(13.dp), colors.neutralForeground2)
            } }
        })
}

@Composable
private fun ThemeButton(state: FluentCatalogState) {
    val next = state.theme.mode.next()
    val label = "Use ${next.label.lowercase()} theme"
    IconButton({ state.theme.cycle() }, Modifier.semantics { this.label = label }) {
        DocGlyph(if (state.dark) Symbol.Sun else Symbol.Moon, FluentTheme.colors.neutralForeground2)
    }
}

@Composable
internal fun SectionTab(title: String, selected: Boolean, compact: Boolean = false, onClick: () -> Unit) {
    val colors = FluentTheme.colors
    Box(Modifier.height(38.dp).docAction(title, role = SemanticsRole.Tab, selected = selected, onClick = onClick)
        .padding(horizontal = if (compact) 5.dp else 9.dp), Alignment.Center) {
        val style = if (selected) FluentTheme.typography.body1Strong else FluentTheme.typography.body1
        Text(title, color = if (selected) colors.neutralForeground1 else colors.neutralForeground2,
            style = if (compact) style.copy(fontSize = 13.sp) else style, maxLines = 1)
        if (selected) Spacer(Modifier.align(Alignment.BottomCenter).width(21.dp).height(3.dp)
            .background(colors.brandBackground, RoundedCornerShape(2.dp)))
    }
}

@Composable
internal fun Directory(state: FluentCatalogState, modifier: Modifier, drawer: Boolean = false) {
    val colors = FluentTheme.colors
    val surface = if (drawer) colors.neutralBackground1 else colors.neutralBackground2
    Column(modifier.background(surface).padding(horizontal = 12.dp, vertical = 16.dp), horizontalAlignment = Alignment.TopStart) {
        Row(Modifier.fillMaxWidth().height(32.dp).padding(start = 8.dp), verticalAlignment = Alignment.Center) {
            Text("Component library", color = colors.neutralForeground1, style = FluentTheme.typography.subtitle2)
            if (drawer) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { state.menuOpen = false }, modifier = Modifier.semantics { label = "Close navigation" }) {
                    Icon(Icons.Close, null, Modifier.size(15.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.TopStart) {
            val overview = !state.styles && state.category == null && state.entry == null && state.query.isEmpty()
            SideItem("Overview", "Component overview", overview, symbol = Symbol.Grid) { state.browse(null) }
            Spacer(Modifier.height(9.dp))
            Divider()
            Spacer(Modifier.height(9.dp))
            for (category in FluentCategory.entries) {
                val families = fluentCategories.getValue(category)
                val open = state.expanded == category
                SideItem(category.name, "Browse ${category.name}", !state.styles && state.category == category && state.entry == null,
                    symbol = if (open) Symbol.Down else Symbol.Right) { state.browse(category) }
                if (open) for (family in families) {
                    SideItem(family.title, "Open ${family.title}", !state.styles && state.entry == family) { state.show(family) }
                }
            }
        }
    }
}

@Composable
private fun SideItem(title: String, name: String, selected: Boolean, symbol: Symbol? = null, onClick: () -> Unit) {
    val colors = FluentTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Row(Modifier.fillMaxWidth().height(33.dp).background(if (selected) colors.neutralBackgroundHover else Color.Transparent, shape)
        .docAction(name, role = SemanticsRole.Link, selected = selected, onClick = onClick), verticalAlignment = Alignment.Center) {
        Spacer(Modifier.width(3.dp).height(17.dp).background(if (selected) colors.brandBackground else Color.Transparent, shape))
        if (symbol != null) {
            Spacer(Modifier.width(7.dp)); DocGlyph(symbol, colors.neutralForeground2, 14.dp); Spacer(Modifier.width(7.dp))
        } else Spacer(Modifier.width(31.dp))
        Text(title, color = colors.neutralForeground1, style = if (selected) FluentTheme.typography.body1Strong else FluentTheme.typography.body1,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun CatalogDrawer(state: FluentCatalogState) {
    OverlayDrawer(
        open = state.menuOpen,
        onDismissRequest = { state.menuOpen = false },
        modifier = Modifier.semantics { label = "Component navigation" },
    ) {
        Directory(state, Modifier.fillMaxWidth().fillMaxHeight(), drawer = true)
    }
}

@Composable
internal fun Modifier.docAction(name: String, role: SemanticsRole = SemanticsRole.Button, selected: Boolean? = null,
                                radius: Dp = 4.dp, onClick: () -> Unit): Modifier {
    val colors = FluentTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(radius)
    val fill = when {
        source.pressed -> colors.neutralBackgroundPressed
        source.hovered -> colors.neutralBackgroundHover
        else -> Color.Transparent
    }
    var base = if (fill.isTransparent) this else background(fill, shape)
    if (source.focused) base = base.border(2.dp, colors.strokeFocus, shape)
    return base.clickable(interactionSource = source, onClick = onClick).hoverable(interactionSource = source)
        .focusable(interactionSource = source).semantics { this.label = name; this.role = role; this.selected = selected }
}

internal enum class Symbol { Grid, List, Right, Down, Moon, Sun }

private val moonGlyphPaths = LinkedHashMap<Float, Path>()

@Composable
internal fun DocGlyph(symbol: Symbol, color: Color, extent: Dp = 18.dp) {
    Canvas(Modifier.size(extent)) {
        val scale = size.width / 20f
        fun point(x: Float, y: Float) = Offset(x * scale, y * scale)
        fun line(x: Float, y: Float, x2: Float, y2: Float) = drawLine(point(x, y), point(x2, y2), color, 1.6f * scale)
        when (symbol) {
            Symbol.Grid -> for (y in listOf(3f, 11f)) for (x in listOf(3f, 11f)) {
                drawRoundRect(Rect(x * scale, y * scale, (x + 6) * scale, (y + 6) * scale), scale, color)
            }
            Symbol.List -> for (y in listOf(4f, 10f, 16f)) {
                drawCircle(point(4f, y), scale, color); line(8f, y, 17f, y)
            }
            Symbol.Right -> { line(7f, 4f, 13f, 10f); line(13f, 10f, 7f, 16f) }
            Symbol.Down -> { line(4f, 7f, 10f, 13f); line(10f, 13f, 16f, 7f) }
            Symbol.Moon -> {
                val path = moonGlyphPaths.remove(scale) ?: run {
                    val created = Path().moveTo(13f * scale, 2f * scale)
                        .cubicTo(1f*scale, 0f, 0f, 19f*scale, 12f*scale, 18f*scale)
                        .quadTo(17f*scale, 18f*scale, 19f*scale, 13f*scale)
                        .cubicTo(10f*scale, 17f*scale, 6f*scale, 7f*scale, 13f*scale, 2f*scale).close()
                    while (moonGlyphPaths.size >= 8) moonGlyphPaths.remove(moonGlyphPaths.keys.first())
                    created
                }
                moonGlyphPaths[scale] = path
                drawPath(path, color)
            }
            Symbol.Sun -> {
                drawCircle(point(10f, 10f), 4f * scale, color)
                line(10f, 1f, 10f, 4f); line(10f, 16f, 10f, 19f); line(1f, 10f, 4f, 10f); line(16f, 10f, 19f, 10f)
                line(3f, 3f, 5f, 5f); line(15f, 15f, 17f, 17f); line(3f, 17f, 5f, 15f); line(15f, 5f, 17f, 3f)
            }
        }
    }
}
