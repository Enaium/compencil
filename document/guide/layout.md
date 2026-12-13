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
