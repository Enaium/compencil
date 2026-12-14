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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.foundation.*
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Insets
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.material3.AnimatedTheme
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.darkColorScheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.theme.ThemeMode
import cn.enaium.compencil.theme.ThemeProvider
import cn.enaium.compencil.theme.rememberThemeState
import cn.enaium.compencil.ui.*

internal const val MaterialGalleryTitle = "Compencil · Material Gallery"

private enum class GalleryWidth(val compact: Boolean, val columns: Int, val margin: Dp) {
    Phone(true, 1, 16.dp), Tablet(true, 2, 22.dp), Desktop(false, 2, 24.dp), Wide(false, 3, 28.dp);
}

@Composable
fun MaterialGalleryApp(initialDark: Boolean = false) {
    val theme = rememberThemeState(if (initialDark) ThemeMode.Dark else ThemeMode.Light)
    val nav = remember { GalleryNavigation(theme) }
    BackHandler(enabled = nav.current != null || nav.overlay.value != null) {
        when {
            nav.overlay.value != null -> nav.overlay.value = null
            else -> nav.open(null)
        }
    }
    val density = LocalDensity.current
    val windowWidth = LocalWindowSize.current.width
    val widthDp = with(density) { (if (windowWidth == 0) 1100 else windowWidth).toDp().value }
    val width = when {
        widthDp < 520 -> GalleryWidth.Phone
        widthDp < 760 -> GalleryWidth.Tablet
        widthDp < 960 -> GalleryWidth.Desktop
        else -> GalleryWidth.Wide
    }
    val scheme = remember(nav.dark) {
        if (nav.dark) darkColorScheme() else lightColorScheme(background = Color(0xfffdfbffU), surface = Color.White)
    }
    ThemeProvider(theme) {
        AnimatedTheme(targetColorScheme = scheme) {
            PopupHost {
            CompositionLocalProvider(LocalGalleryOverlay provides nav.overlay) {
                val insets = LocalWindowInsets.current
                val safe = Modifier.padding(
                    start = with(density) { maxOf(insets.systemBars.left, insets.displayCutout.left).toDp() },
                    top = with(density) { maxOf(insets.systemBars.top, insets.displayCutout.top).toDp() },
                    end = with(density) { maxOf(insets.systemBars.right, insets.displayCutout.right).toDp() },
                    bottom = with(density) { maxOf(insets.systemBars.bottom, insets.displayCutout.bottom).toDp() },
                )
                    Box(Modifier.fillMaxSize().background(scheme.background)) {
                        Box(Modifier.fillMaxSize().then(safe)) {
                            GalleryShell(nav, width)
                            nav.overlay.value?.invoke()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryShell(nav: GalleryNavigation, width: GalleryWidth) {
    val grid = remember(nav.library, nav.category, nav.query) { LazyGridState() }
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxSize()) {
        if (!width.compact) {
            key("sidebar") { GallerySidebar(nav) }
            key("sidebar divider") { Spacer(Modifier.width(1.dp).fillMaxHeight().background(scheme.outlineVariant.withAlpha(.6f))) }
        }
        key("catalog content") { GalleryContent(nav, width, grid) }
    }
}

@Composable
private fun GalleryContent(nav: GalleryNavigation, width: GalleryWidth, grid: LazyGridState) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.TopStart) {
        if (width.compact) key("mobile navigation") { CompactNavigation(nav, width.margin) }
        key("search toolbar") {
            Row(Modifier.fillMaxWidth().height(if (width.compact) 54.dp else 70.dp).padding(horizontal = width.margin),
                verticalAlignment = Alignment.Center) {
                if (nav.current != null) {
                    NavControl("Back to catalog", Modifier, icon = Icons.ArrowBack) { nav.open(null) }
                    Spacer(Modifier.width(10.dp))
                } else if (!width.compact) {
                    Text("Gallery", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Text("/", Modifier.padding(horizontal = 10.dp), color = scheme.outline)
                    Text(nav.library.title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                }
                if (!width.compact) Spacer(Modifier.weight(1f))
                GallerySearch(nav, if (width.compact) Modifier.weight(1f) else Modifier.width(236.dp))
            }
        }
        val entry = nav.current
        key(nav.library.name, entry?.title) {
            if (entry == null) GalleryIndex(nav, width, grid) else GalleryDetail(entry, width)
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.Center) {
        GalleryMark()
        Spacer(Modifier.width(9.dp))
        Text(MaterialGalleryTitle, Modifier.width(128.dp), color = MaterialTheme.colorScheme.onSurface,
            style = TextStyle(fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun GallerySidebar(nav: GalleryNavigation) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.width(196.dp).fillMaxHeight().background(lerp(scheme.background, scheme.surfaceVariant, .22f))
        .padding(horizontal = 14.dp, vertical = 16.dp), horizontalAlignment = Alignment.TopStart) {
        Box(Modifier.height(41.dp).padding(start = 5.dp), contentAlignment = Alignment.CenterStart) { Brand() }
        Spacer(Modifier.height(20.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.TopStart) {
            SidebarLabel("Sections")
            for (lib in GalleryLibrary.entries) {
                NavControl(lib.title, Modifier.fillMaxWidth(), selected = nav.library == lib, library = lib) { nav.selectLibrary(lib) }
                Spacer(Modifier.height(3.dp))
            }
            Spacer(Modifier.height(16.dp))
            Divider(color = scheme.outlineVariant.withAlpha(.7f))
            Spacer(Modifier.height(16.dp))
            SidebarLabel("Browse by category")
            NavControl("All components", Modifier.fillMaxWidth(), selected = nav.category == null) { nav.filter(null) }
            for (category in nav.library.categories) {
                NavControl(category.name, Modifier.fillMaxWidth(), selected = nav.category == category,
                    actionLabel = "Filter by ${category.name}") { nav.filter(category) }
            }
        }
        Divider(color = scheme.outlineVariant.withAlpha(.7f))
        Spacer(Modifier.height(9.dp))
        ThemeControl(nav)
    }
}

@Composable
private fun SidebarLabel(text: String) {
    Text(text, Modifier.padding(start = 12.dp, bottom = 7.dp), style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CompactNavigation(nav: GalleryNavigation, margin: Dp) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = margin), horizontalAlignment = Alignment.TopStart) {
        Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.Center) {
            Brand()
            Spacer(Modifier.weight(1f))
            ThemeControl(nav)
        }
        Row(Modifier.fillMaxWidth().height(40.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Center) {
            for (lib in GalleryLibrary.entries) {
                NavControl(lib.title, Modifier, selected = nav.library == lib) { nav.selectLibrary(lib) }
            }
        }
        Divider(color = scheme.outlineVariant.withAlpha(.7f))
    }
}

@Composable
private fun ThemeControl(nav: GalleryNavigation) {
    val label = "Theme: ${nav.theme.mode.label}"
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Row(Modifier.galleryAction(label, source, RoundedCornerShape(20.dp), onClick = { nav.theme.cycle() }).padding(horizontal = 10.dp).height(36.dp),
        verticalAlignment = Alignment.Center) {
        Canvas(Modifier.size(18.dp)) {
            val radius = size.width * .4f
            val center = cn.enaium.compencil.geometry.Offset(size.width / 2, size.height / 2)
            drawCircle(center, radius, scheme.onSurfaceVariant)
            drawCircle(center.copy(x = center.x + radius * .48f, y = center.y - radius * .32f), radius * .8f,
                if (nav.dark) scheme.background else scheme.surfaceContainer)
        }
        Spacer(Modifier.width(7.dp))
        Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun NavControl(label: String, modifier: Modifier, selected: Boolean? = null, library: GalleryLibrary? = null,
                       icon: ImageVector? = null, actionLabel: String = label, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    val tint = if (selected == true) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    val fill = when {
        selected == true -> scheme.primaryContainer
        source.hovered || source.pressed -> scheme.surfaceContainerHigh
        else -> Color.Transparent
    }
    Row(modifier.height(if (library != null) 42.dp else 34.dp).background(fill, shape)
        .galleryAction(actionLabel, source, shape, selected, onClick).padding(horizontal = 12.dp), verticalAlignment = Alignment.Center) {
        if (library != null) { LibraryGlyph(library, tint); Spacer(Modifier.width(10.dp)) }
        if (icon != null) { Icon(icon, null, Modifier.size(17.dp), tint); Spacer(Modifier.width(7.dp)) }
        Text(label, color = tint, style = if (selected == true) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}

@Composable
private fun Modifier.galleryAction(label: String, source: MutableInteractionSource, shape: RoundedCornerShape,
                                   selected: Boolean? = null, onClick: () -> Unit): Modifier {
    val focus = if (source.focused) border(2.dp, MaterialTheme.colorScheme.primary, shape) else this
    return focus.hoverable(interactionSource = source).clickable(interactionSource = source, onClick = onClick)
        .semantics { this.label = label; this.selected = selected }
}

@Composable
private fun GallerySearch(nav: GalleryNavigation, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)
    Row(modifier.height(40.dp).background(scheme.surfaceContainer, shape)
        .border(1.dp, if (source.focused) scheme.primary else scheme.outlineVariant, shape).padding(horizontal = 13.dp),
        verticalAlignment = Alignment.Center) {
        Icon(Icons.Search, null, Modifier.size(17.dp), scheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        BasicTextField(nav.query, nav::search, Modifier.weight(1f).semantics { label = "Search components" },
            singleLine = true, interactionSource = source, placeholder = "Search components", textStyle = MaterialTheme.typography.bodyMedium,
            textColor = scheme.onSurface, cursorColor = scheme.primary)
        if (nav.query.isNotEmpty()) {
            val clear = remember { MutableInteractionSource() }
            Box(Modifier.size(28.dp).galleryAction("Clear search", clear, shape, onClick = { nav.search("") }), Alignment.Center) {
                Icon(Icons.Close, null, Modifier.size(14.dp), scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GalleryIndex(nav: GalleryNavigation, width: GalleryWidth, state: LazyGridState) {
    val library = nav.library
    val category = nav.category
    val term = nav.query.trim()
    val results = remember(library, category, term) { library.families.filter { (category == null || category == it.category) && it.matches(term) } }
    LazyVerticalGrid(GridCells.Fixed(width.columns), Modifier.fillMaxWidth().weight(1f), state,
        contentPadding = Insets(width.margin, 4.dp, width.margin, 28.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(14.dp), verticalArrangement = VerticalArrangement.spacedBy(14.dp)) {
        if (term.isEmpty() && category == null) {
            item(key = "hero", span = { GridItemSpan(maxLineSpan) }) { GalleryBanner(library, width, nav.dark) }
        }
        item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.TopStart) {
                if (width.compact) {
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = HorizontalArrangement.spacedBy(2.dp),
                        verticalArrangement = VerticalArrangement.spacedBy(2.dp)) {
                        NavControl("All", Modifier, selected = category == null) { nav.filter(null) }
                        for (choice in library.categories) NavControl(choice.name, Modifier, selected = category == choice,
                            actionLabel = "Filter by ${choice.name}") { nav.filter(choice) }
                    }
                    Spacer(Modifier.height(9.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.Center) {
                    val title = if (term.isNotEmpty()) "Search results" else category?.name ?: "All components"
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.weight(1f))
                    val count = results.size
                    Text(if (count == 1) "1 family" else "$count families", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (results.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.TopStart) {
                    Text("No matching components", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Try a component name or Kotlin API in ${library.title}.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    NavControl("Show all components", Modifier, icon = Icons.ArrowBack) { nav.filter(null); nav.search("") }
                }
            }
        }
        items(results, key = { it.title }) { item -> FamilyCard(item, nav.dark) { nav.open(item) } }
    }
}

@Composable
private fun GalleryBanner(library: GalleryLibrary, width: GalleryWidth, dark: Boolean) {
    val small = width == GalleryWidth.Phone
    val tint = MaterialTheme.colorScheme.onSurface
    val background = heroBackground(library, dark)
    val corner = RoundedCornerShape(if (small) 20.dp else 28.dp)
    Row(Modifier.fillMaxWidth().height(if (small) 126.dp else 164.dp).clip(corner).background(background), verticalAlignment = Alignment.Center) {
        Column(Modifier.weight(if (small) 2.4f else 1.65f).padding(start = if (small) 18.dp else 29.dp), horizontalAlignment = Alignment.TopStart) {
            Text(if (library == GalleryLibrary.Material) "Components" else library.title, color = tint,
                style = TextStyle(fontSize = if (small) 30.sp else 49.sp, letterSpacing = (-1.5f).sp))
            Spacer(Modifier.height(6.dp))
            Text("${library.apiCount} APIs in ${library.families.size} examples", color = tint,
                style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge)
        }
        GalleryHeroArt(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun FamilyCard(entry: GalleryEntry, dark: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(17.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(if (source.hovered) scheme.surfaceContainer else scheme.surface, shape)
        .border(1.dp, if (source.hovered) scheme.primary else scheme.outlineVariant.withAlpha(.75f), shape)
        .galleryAction(entry.title, source, shape, onClick = onClick), horizontalAlignment = Alignment.TopStart) {
        ComponentArtwork(entry.art, dark, Modifier.fillMaxWidth().height(94.dp))
        Column(Modifier.fillMaxWidth().height(83.dp).padding(horizontal = 13.dp, vertical = 10.dp), horizontalAlignment = Alignment.TopStart) {
            Text(entry.title, color = scheme.onSurface, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(entry.summary, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GalleryDetail(entry: GalleryEntry, width: GalleryWidth) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val entrance = remember(entry) { AnimatableFloat(0f) }
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val imeBottom = LocalWindowInsets.current.ime.bottom
    LaunchedEffect(entry) { entrance.animateTo(1f, tween(180)) }
    LaunchedEffect(imeBottom, scroll.maxValue) {
        if (imeBottom > 0f) scroll.scrollTo(scroll.maxValue)
    }
    val progress = entrance.value.value
    val reveal = if (progress < 1f) Modifier.clipToBounds().offset(y = (10f * (1f - progress)).dp)
        .alpha(0.65f + 0.35f * progress) else Modifier
    Column(Modifier.fillMaxWidth().weight(1f).then(reveal).verticalScroll(scroll)
        .padding(
            start = width.margin,
            end = width.margin,
            top = 6.dp,
            bottom = 30.dp + with(density) { imeBottom.toDp() },
        ), horizontalAlignment = Alignment.TopStart) {
        Text(entry.category.name, color = scheme.primary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(5.dp))
        Text(entry.title, color = scheme.onSurface, style = if (width == GalleryWidth.Phone) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(5.dp))
        Text(entry.summary, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        FlowRow(Modifier.fillMaxWidth(), HorizontalArrangement.spacedBy(6.dp), VerticalArrangement.spacedBy(5.dp)) {
            for (name in entry.components) Text(name, Modifier.background(scheme.surfaceContainer, RoundedCornerShape(9.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().background(scheme.surface, shape).border(1.dp, scheme.outlineVariant, shape)
            .semantics { label = "Live example" }
            .padding(if (width == GalleryWidth.Phone) 14.dp else 22.dp), horizontalAlignment = Alignment.TopStart) {
            entry.demo()
        }
    }
}
