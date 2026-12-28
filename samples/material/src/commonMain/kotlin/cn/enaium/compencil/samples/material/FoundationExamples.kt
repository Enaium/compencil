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

import cn.enaium.compencil.foundation.Canvas
import cn.enaium.compencil.foundation.FlowColumn
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.foundation.GridCells
import cn.enaium.compencil.foundation.GridItemSpan
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.foundation.Image
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.foundation.LazyGridScope
import cn.enaium.compencil.foundation.LazyHorizontalGrid
import cn.enaium.compencil.foundation.LazyRow
import cn.enaium.compencil.foundation.LazyVerticalGrid
import cn.enaium.compencil.foundation.ScrollState
import cn.enaium.compencil.foundation.horizontalScroll
import cn.enaium.compencil.foundation.rememberLazyGridState
import cn.enaium.compencil.foundation.rememberLazyListState
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.text.BasicText
import cn.enaium.compencil.foundation.text.BasicTextField
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathParser
import cn.enaium.compencil.graphics.StrokeCap
import cn.enaium.compencil.graphics.StrokeJoin
import cn.enaium.compencil.material3.FilledTonalButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BorderStroke
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Divider
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.rememberVectorPainter
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Surface
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.width
import kotlin.math.abs
import kotlin.math.roundToInt

internal val foundationEntries: List<GalleryEntry> = listOf(
    GalleryEntry("Boxes, rows and columns", GalleryCategory.Layout, GalleryArt.Layout,
        "Align a row of stops inside a box and adjust the space between them.",
        listOf("Box", "Row", "Column", "Spacer", "Alignment"), ::BasicLayoutExample),
    GalleryEntry("Surfaces and dividers", GalleryCategory.Surfaces, GalleryArt.Divider,
        "Frame a trail note with a shaped surface and a divider separating its details.",
        listOf("Surface", "Divider", "BorderStroke"), ::SurfaceExample),
    GalleryEntry("Custom layout", GalleryCategory.Layout, GalleryArt.Layout,
        "Measure two labels and place them on opposite edges of a two-level layout.",
        listOf("Layout", "MeasurePolicy", "MeasureScope", "Constraints", "Placeable"), ::CustomLayoutExample),
    GalleryEntry("Flow layouts", GalleryCategory.Layout, GalleryArt.Grid,
        "Arrange the same six stops across wrapping rows or down wrapping columns.",
        listOf("FlowRow", "FlowColumn"), ::FlowExample),
    GalleryEntry("Text primitives", GalleryCategory.Display, GalleryArt.Type,
        "Compare styled and inherited text at two reading sizes.",
        listOf("Text", "BasicText", "LocalContentColor", "TextStyle"), ::TypeExample),
    GalleryEntry("Basic text field", GalleryCategory.Inputs, GalleryArt.Field,
        "Edit a trail name with a single-line field and see the preview update as you type.",
        listOf("BasicTextField"), ::EditorExample),
    GalleryEntry("Canvas drawing", GalleryCategory.Display, GalleryArt.Artwork,
        "Draw a trail profile in local coordinates and change its elevation.",
        listOf("Canvas", "DrawScope", "drawLine", "drawCircle"), ::CanvasExample),
    GalleryEntry("Images and icons", GalleryCategory.Display, GalleryArt.Artwork,
        "Compare bitmap scaling with a clipped vector scene, trimmed stroke and tinted symbols.",
        listOf("Image", "Painter", "ImageBitmap", "ContentScale", "Alignment", "ImageVector", "PathParser", "Icon", "Icons"), ::ImageExample),
    GalleryEntry("Scrollable content", GalleryCategory.Layout, GalleryArt.Scroll,
        "Explore horizontal and vertical viewports and inspect their scroll offsets.",
        listOf("horizontalScroll", "verticalScroll", "ScrollState", "rememberScrollState", "scrollTo"), ::ScrollExample),
    GalleryEntry("Lazy lists", GalleryCategory.Layout, GalleryArt.List,
        "Browse a hundred trail markers by scrolling or jumping to a numbered item.",
        listOf("LazyRow", "LazyColumn", "LazyListState", "rememberLazyListState", "scrollToItem"), ::LazyListExample),
    GalleryEntry("Lazy grids", GalleryCategory.Layout, GalleryArt.Grid,
        "Explore section headers spanning adaptive columns or both rows of a horizontal grid.",
        listOf("LazyVerticalGrid", "LazyHorizontalGrid", "GridCells", "GridItemSpan", "LazyGridState", "rememberLazyGridState"), ::LazyGridExample),
) + foundationMotionEntries

@Composable
internal fun FoundationAction(title: String, onClick: () -> Unit) {
    FilledTonalButton(onClick, Modifier.semantics { role = SemanticsRole.Button; label = title }) {
        Text(title, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Tile(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.background(if (accent) scheme.primaryContainer else scheme.surfaceContainerHigh, MaterialTheme.shapes.small)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (accent) scheme.onPrimaryContainer else scheme.onSurface,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun BasicLayoutExample() {
    val spacious = remember { mutableStateOf(false) }
    SampleGroup("Box alignment and spacer width") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
            Text(if (spacious.value) "End aligned · 24 dp gaps" else "Start aligned · 6 dp gaps")
            Box(Modifier.fillMaxWidth().height(64.dp).background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = if (spacious.value) Alignment.CenterEnd else Alignment.CenterStart) {
                Row {
                    for (stop in 1..3) {
                        if (stop > 1) Spacer(Modifier.width(if (spacious.value) 24.dp else 6.dp))
                        Tile("$stop", Modifier.size(32.dp), accent = true)
                    }
                }
            }
        }
        FoundationAction(if (spacious.value) "Use compact layout" else "Spread stops apart") { spacious.value = !spacious.value }
    }
}

@Composable
private fun SurfaceExample() {
    val outlined = remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    SampleGroup("Trail note") {
        Surface(Modifier.fillMaxWidth(), color = if (outlined.value) scheme.surface else scheme.secondaryContainer,
            contentColor = if (outlined.value) scheme.onSurface else scheme.onSecondaryContainer,
            shape = MaterialTheme.shapes.medium, border = if (outlined.value) BorderStroke(2.dp, scheme.outline) else null) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
                Text("Willow Creek", style = MaterialTheme.typography.titleMedium)
                Divider(color = if (outlined.value) scheme.outline else scheme.onSecondaryContainer,
                    thickness = if (outlined.value) 2.dp else 1.dp)
                Text("Loop trail · 4 km", style = MaterialTheme.typography.bodyMedium)
            }
        }
        FoundationAction(if (outlined.value) "Use filled surface" else "Use outlined surface") { outlined.value = !outlined.value }
    }
}

@Composable
private fun CustomLayoutExample() {
    val reversed = remember { mutableStateOf(false) }
    val policy = remember(reversed.value) {
        MeasurePolicy { scope, children, constraints ->
            val loose = constraints.loosen()
            val start = children[0].measure(loose)
            val end = children[1].measure(loose)
            val gap = with(scope.density) { 6.dp.toPx().roundToInt() }
            val width = constraints.constrainWidth(maxOf(start.width, end.width))
            val height = constraints.constrainHeight(start.height + gap + end.height)
            scope.layout(width, height) { x, y ->
                start.place(if (reversed.value) x + width - start.width else x, y)
                end.place(if (reversed.value) x else x + width - end.width, y + height - end.height)
            }
        }
    }
    SampleGroup("Two-level measure policy") {
        Layout(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(8.dp),
            measurePolicy = policy) {
            Tile("Trailhead", accent = true)
            Tile("Overlook", accent = true)
        }
        FoundationAction("Swap edges") { reversed.value = !reversed.value }
    }
}

@Composable
private fun FlowExample() {
    val limit = remember { mutableStateOf(3) }
    FoundationAction(if (limit.value == 3) "Wrap after two stops" else "Wrap after three stops") { limit.value = if (limit.value == 3) 2 else 3 }
    val horizontal = HorizontalArrangement.spacedBy(6.dp)
    val vertical = VerticalArrangement.spacedBy(6.dp)
    SampleGroup("FlowRow · across first") {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = horizontal, verticalArrangement = vertical,
            maxItemsInEachRow = limit.value) {
            for (stop in 1..6) Tile("$stop", Modifier.size(38.dp), accent = stop % 2 == 1)
        }
    }
    SampleGroup("FlowColumn · down first") {
        FlowColumn(Modifier.fillMaxWidth().height(128.dp), horizontalArrangement = horizontal, verticalArrangement = vertical,
            maxItemsInEachColumn = limit.value) {
            for (stop in 1..6) Tile("$stop", Modifier.size(38.dp), accent = stop % 2 == 1)
        }
    }
}

@Composable
private fun TypeExample() {
    val large = remember { mutableStateOf(false) }
    val typography = MaterialTheme.typography
    SampleGroup("Text · explicit color") {
        Text("Alpine crossing", color = MaterialTheme.colorScheme.primary,
            style = if (large.value) typography.headlineLarge else typography.titleLarge)
    }
    SampleGroup("BasicText · inherited color") {
        BasicText("Follow the ridge to the pass.", style = if (large.value) typography.titleLarge else typography.bodyMedium)
    }
    FoundationAction(if (large.value) "Use standard size" else "Enlarge text") { large.value = !large.value }
}

@Composable
private fun EditorExample() {
    val name = remember { mutableStateOf("Cedar Ridge") }
    val scheme = MaterialTheme.colorScheme
    SampleGroup("Trail name") {
        BasicTextField(
            value = name.value,
            onValueChange = { name.value = it },
            modifier = Modifier.fillMaxWidth().height(48.dp)
                .border(1.dp, scheme.outline, MaterialTheme.shapes.small).padding(10.dp)
                .semantics { role = SemanticsRole.TextField; label = "Trail name" },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = scheme.onSurface),
            cursorBrush = Brush.solid(scheme.primary),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (name.value.isEmpty()) Text("Enter a trail name", color = scheme.onSurfaceVariant)
                    innerTextField()
                }
            },
        )
        SampleNote("Preview")
        Text(name.value.ifBlank { "Untitled trail" }, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun CanvasExample() {
    val high = remember { mutableStateOf(false) }
    val heights = if (high.value) summitProfile else valleyProfile
    val scheme = MaterialTheme.colorScheme
    val description = if (high.value) "Trail profile with a steep central peak" else "Trail profile with gentle rises"
    SampleGroup(if (high.value) "Summit profile" else "Valley profile") {
        Canvas(Modifier.fillMaxWidth().height(104.dp).background(scheme.surfaceContainer, MaterialTheme.shapes.medium)
            .semantics { role = SemanticsRole.Image; contentDescription = description }) {
            val step = size.width * 0.86f / (heights.size - 1)
            fun point(index: Int) = Offset(size.width * 0.07f + index * step, heights[index] * size.height)
            val lineWidth = with(density) { 3.dp.toPx() }
            for (index in 1 until heights.size) drawLine(point(index - 1), point(index), scheme.primary, lineWidth)
            for (index in heights.indices) drawCircle(point(index), lineWidth * 1.6f, scheme.tertiary)
        }
        FoundationAction(if (high.value) "Draw valley route" else "Draw summit route") { high.value = !high.value }
    }
}

private val valleyProfile = floatArrayOf(0.78f, 0.63f, 0.72f, 0.47f, 0.61f, 0.54f, 0.69f)
private val summitProfile = floatArrayOf(0.78f, 0.65f, 0.45f, 0.12f, 0.34f, 0.55f, 0.69f)

@Composable
private fun ImageExample() {
    val crop = remember { mutableStateOf(false) }
    val symbol = remember { mutableStateOf(0) }
    val scheme = MaterialTheme.colorScheme
    val bitmap = remember(scheme) {
        val sky = scheme.primaryContainer.toArgb()
        val sun = scheme.onPrimaryContainer.toArgb()
        val hills = scheme.secondary.toArgb()
        val ridge = scheme.tertiary.toArgb()
        ImageBitmap(96, 48, IntArray(96 * 48) { index ->
            val x = index % 96
            val y = index / 96
            when {
                y > 31 + abs(x - 64) / 6 -> ridge
                y > minOf(15 + abs(x - 25) / 2, 22 + abs(x - 73) / 3) -> hills
                (x - 69) * (x - 69) + (y - 11) * (y - 11) <= 25 -> sun
                else -> sky
            }
        })
    }
    SampleGroup(if (crop.value) "Image · crop" else "Image · fit") {
        Image(bitmap, "Sun over two mountain ridges", Modifier.size(144.dp, 104.dp)
            .background(scheme.surfaceContainerHigh).clipToBounds(), contentScale = if (crop.value) ContentScale.Crop else ContentScale.Fit)
        FoundationAction(if (crop.value) "Fit image" else "Crop image") { crop.value = !crop.value }
    }
    SampleGroup("Vector · clipped scene") {
        val vector = remember(scheme) {
            ImageVector.Builder("Trail badge", 144.dp, 104.dp, 144f, 104f).apply {
                group(
                    clipPathData = Path().addRoundRect(
                        Rect(4f, 4f, 140f, 100f),
                        CornerRadius.all(18f),
                    ).pathNodes(),
                ) {
                    path(fill = Brush.verticalGradient(listOf(scheme.primaryContainer, scheme.secondaryContainer))) {
                        addPathNodes(PathParser.parse("M0 0 H144 V104 H0 Z"))
                    }
                    path(fill = Brush.Solid(scheme.tertiary)) {
                        addPath(Path().addCircle(Offset(104f, 30f), 15f))
                    }
                    path(fill = Brush.Solid(scheme.primary)) {
                        addPathNodes(PathParser.parse("M0 104 L34 48 L58 74 L84 36 L112 68 L144 42 V104 Z"))
                    }
                    path(
                        stroke = Brush.Solid(scheme.onPrimaryContainer),
                        strokeLineWidth = 3f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                        trimPathStart = 0.08f,
                        trimPathEnd = 0.82f,
                    ) {
                        addPathNodes(PathParser.parse("M12 84 C38 66 54 88 76 62 S112 50 134 22"))
                    }
                }
            }.build()
        }
        Image(
            painter = rememberVectorPainter(vector),
            contentDescription = "Clipped trail badge with a trimmed route line",
            modifier = Modifier.size(144.dp, 104.dp),
            contentScale = ContentScale.FillBounds,
        )
        val icon = when (symbol.value) { 0 -> Icons.Home; 1 -> Icons.Star; else -> Icons.Favorite }
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(12.dp), verticalAlignment = Alignment.Center) {
            Icon(icon, icon.name, Modifier.size(42.dp), tint = scheme.primary)
            Icon(Icons.Search, "Search", Modifier.size(30.dp).background(scheme.surfaceContainer, MaterialTheme.shapes.small), tint = scheme.onSurfaceVariant)
            FoundationAction("Next symbol") { symbol.value = (symbol.value + 1) % 3 }
        }
    }
}

@Composable
private fun ScrollExample() {
    val horizontal = rememberScrollState()
    val vertical = rememberScrollState()
    SampleGroup("Horizontal scroll") {
        Row(Modifier.fillMaxWidth().height(44.dp).horizontalScroll(horizontal),
            horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
            for (stop in 1..18) Tile("Stop $stop", Modifier.width(74.dp), accent = stop % 2 == 1)
        }
        ScrollPosition(horizontal)
    }
    SampleGroup("Vertical scroll") {
        Column(Modifier.fillMaxWidth().height(112.dp).verticalScroll(vertical),
            verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
            for (stop in 1..18) Tile("Stop $stop", Modifier.fillMaxWidth().height(32.dp), accent = stop % 2 == 1)
        }
        ScrollPosition(vertical)
    }
}

@Composable
private fun ScrollPosition(state: ScrollState) {
    SampleNote("Offset ${state.value} of ${state.maxValue} px")
    FoundationAction(if (state.canScrollForward) "Go to end" else "Go to start") {
        state.scrollTo(if (state.canScrollForward) state.maxValue else 0)
    }
}

@Composable
private fun LazyListExample() {
    val row = rememberLazyListState()
    val column = rememberLazyListState()
    SampleGroup("LazyRow") {
        LazyRow(Modifier.fillMaxWidth().height(52.dp), row, horizontalArrangement = HorizontalArrangement.spacedBy(6.dp)) {
            items(100, key = { it }) { index -> Tile("Marker ${index + 1}", Modifier.size(96.dp, 48.dp), accent = index % 2 == 0) }
        }
        JumpToMarker(row.firstVisibleItemIndex) { row.scrollToItem(it) }
    }
    SampleGroup("LazyColumn") {
        LazyColumn(Modifier.fillMaxWidth().height(148.dp), column, verticalArrangement = VerticalArrangement.spacedBy(4.dp)) {
            items(100, key = { it }) { index -> Tile("Marker ${index + 1}", Modifier.fillMaxWidth().height(36.dp), accent = index % 2 == 0) }
        }
        JumpToMarker(column.firstVisibleItemIndex) { column.scrollToItem(it) }
    }
}

@Composable
private fun JumpToMarker(first: Int, scroll: (Int) -> Unit) {
    SampleNote("First visible marker ${first + 1}")
    val destination = if (first < 50) 50 else 0
    FoundationAction("Jump to marker ${destination + 1}") { scroll(destination) }
}

@Composable
private fun LazyGridExample() {
    val vertical = rememberLazyGridState()
    val horizontal = rememberLazyGridState()
    val rowGap = HorizontalArrangement.spacedBy(6.dp)
    val columnGap = VerticalArrangement.spacedBy(6.dp)
    SampleGroup("LazyVerticalGrid · adaptive columns") {
        LazyVerticalGrid(GridCells.Adaptive(76.dp), Modifier.fillMaxWidth().height(154.dp), vertical,
            verticalArrangement = columnGap, horizontalArrangement = rowGap) { trailSections(horizontal = false) }
        JumpToSection(vertical.firstVisibleItemIndex) { vertical.scrollToItem(it) }
    }
    SampleGroup("LazyHorizontalGrid · two rows") {
        LazyHorizontalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().height(100.dp), horizontal,
            verticalArrangement = columnGap, horizontalArrangement = rowGap) { trailSections(horizontal = true) }
        JumpToSection(horizontal.firstVisibleItemIndex) { horizontal.scrollToItem(it) }
    }
}

private const val sectionSize = 13

private fun LazyGridScope.trailSections(horizontal: Boolean) {
    items(10 * sectionSize, key = { it }, span = { index -> GridItemSpan(if (index % sectionSize == 0) maxLineSpan else 1) }) { index ->
        val position = index % sectionSize
        val modifier = if (horizontal) Modifier.width(88.dp).fillMaxHeight() else Modifier.fillMaxWidth().height(34.dp)
        Tile(if (position == 0) "Trail ${index / sectionSize + 1}" else "Stop $position", modifier, accent = position == 0)
    }
}

@Composable
private fun JumpToSection(first: Int, scroll: (Int) -> Unit) {
    val section = first / sectionSize + 1
    SampleNote("First visible trail $section")
    val destination = if (section < 6) 6 else 1
    FoundationAction("Jump to trail $destination") { scroll((destination - 1) * sectionSize) }
}
