---
title: Layout and modifiers
description: Arrange content with Compencil layout primitives and modifiers.
---

# Layout and modifiers

Layout composables measure their children and place them inside the available
space. Modifiers customize size, padding, background, interaction, and more.

## Column, Row, and Box

`Column` stacks children vertically, `Row` places them horizontally, and `Box`
overlays children in the same space:

```kotlin
Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = VerticalArrangement.spacedBy(12.dp),
) {
    Text("Title", style = MaterialTheme.typography.headlineSmall)
    Row(
        horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = {}) { Text("Save") }
        OutlinedButton(onClick = {}) { Text("Cancel") }
    }
}
```

Alignment values come from `cn.enaium.compencil.geometry.Alignment`; arrangement
values come from the UI package.

## Modifiers

A modifier is an ordered chain. The order matters:

```kotlin
Modifier
    .fillMaxWidth()
    .padding(16.dp)
    .background(MaterialTheme.colorScheme.surfaceVariant)
    .clip(RoundedCornerShape(12.dp))
```

Common modifiers include:

- `size`, `width`, `height`, `fillMaxSize`, `fillMaxWidth`, and `weight`
- `padding` with physical or logical `start`/`end` values
- `background`, `border`, `clip`, and `shadow`
- `clickable`, `pointerInput`, `focusable`, and `hoverable`
- `semantics` for accessibility and tests

`weight` is a child property inside `Row` or `Column`:

```kotlin
Row(Modifier.fillMaxWidth()) {
    Text("Navigation", Modifier.weight(1f))
    Text("Action")
}
```

## Custom drawing and layers

Drawing modifiers run at their position in the chain:

```kotlin
Box(
    Modifier
        .size(120.dp)
        .drawBehind { drawRect(Color(0xFFE8DEF8)) }
        .drawWithContent {
            drawContent()
            drawLine(
                from = Offset(0f, size.height - 1f),
                to = Offset(size.width, size.height - 1f),
                color = Color.Black,
                width = 2f,
            )
        },
) {
    Text("Surface")
}
```

- `drawBehind` draws before the inner modifier chain and content.
- `drawWithContent` replaces the inner pass unless the block calls `drawContent()`.
- `drawWithCache` builds paths, brushes, or paint state once per size, density,
  and layout direction, and rebuilds when observed snapshot state changes:

```kotlin
Box(
    Modifier.size(48.dp).drawWithCache {
        val outline = Path().addRoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius.all(12f))
        onDrawBehind { drawPath(outline, Color(0xFF6750A4)) }
    },
)
```

Use `graphicsLayer` for compositing transforms and effects without changing
layout:

```kotlin
Box(
    Modifier.graphicsLayer {
        alpha = 0.85f
        rotationZ = 6f
        scaleX = 1.05f
        scaleY = 1.05f
        renderEffect = ImageFilter.blur(4f)
        ambientShadowColor = MaterialTheme.colorScheme.shadow
        spotShadowColor = MaterialTheme.colorScheme.shadow
    },
)
```

`Modifier.alpha` clips to the composable's bounds, matching Compose. Use
`graphicsLayer { alpha = ... }` when a transition needs to paint outside its
bounds. `Modifier.blur` and `Modifier.backdropBlur` apply element and backdrop
blur; arbitrary `Shape` outlines are honored by clip, border, shadow, and blur
edge treatment.

## Constraints and alignment

Layout honors bounded constraints passed by the parent. A child that requests a
larger size than the parent allows is clamped. Use `fillMaxSize` to consume the
available space and `wrapContentSize` when content should keep its measured size.

## Scrolling

Use `verticalScroll` or `horizontalScroll` for a small number of children:

```kotlin
Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
) {
    // ...
}
```

### Nested scrolling

A parent container can observe and consume scroll deltas from a child through
`Modifier.nestedScroll`:

```kotlin
val connection = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        Offset.Zero
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset.Zero
}

Column(
    Modifier
        .nestedScroll(connection)
        .verticalScroll(rememberScrollState()),
) {
    // ...
}
```

`NestedScrollConnection` receives pre-scroll and post-scroll callbacks for
drag, fling, and wheel sources, plus suspension callbacks for pre-fling and
post-fling. Returning a non-zero offset consumes that part of the available
delta before or after the child scrolls.

## Lazy layouts

For large collections use virtualized containers:

```kotlin
LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = Insets(16.dp),
) {
    items(10_000, key = { it }) { index ->
        Text("Row $index", Modifier.fillMaxWidth().padding(vertical = 12.dp))
    }
}
```

`LazyRow`, `LazyVerticalGrid`, `LazyHorizontalGrid`, and staggered grids follow
the same model. Stable keys preserve item state across insertion and removal.

`LazyListState` exposes `animateScrollToItem`, `animateScrollBy`, and
`requestScrollToItem` for coroutine-driven and next-measure scroll requests.
`LazyGridState` and the staggered-grid states provide matching helpers. Use
`stickyHeader(key = ...)` inside a lazy list to pin a section header at the
viewport start while its section is visible.

## Pagers

`HorizontalPager` and `VerticalPager` provide page-snapped lazy scrolling with
saveable state:

```kotlin
val pager = rememberPagerState(pageCount = { 4 })
HorizontalPager(
    state = pager,
    modifier = Modifier.fillMaxSize(),
    pageSpacing = 12.dp,
) { page ->
    OnboardingPage(page)
}
```

Use `pager.currentPage` to observe the nearest page, `animateScrollToPage` or
`scrollToPage` to change it from a coroutine, and `requestScrollToPage` for a
deferred request. `beyondViewportPageCount` keeps a bounded number of adjacent
pages composed during paging.

## Responsive UI

Read the current window size through `LocalWindowSize` and density through
`LocalDensity`:

```kotlin
val width = LocalWindowSize.current.width
val compact = with(LocalDensity.current) { width.toDp().value < 600f }

if (compact) CompactNavigation() else DesktopNavigation()
```

See [components](/guide/components) for the design-system controls that sit on
top of these primitives.
