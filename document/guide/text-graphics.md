---
title: Text, images, and icons
description: Render text styles, bitmaps, vector icons, and vector assets.
---

# Text, images, and icons

Compencil keeps text, images, and vector graphics separate from the renderer.
All three produce display-list commands that every backend can consume.

## Text

Use `Text` with an explicit style or rely on the surrounding theme:

```kotlin
Text("Headline", style = MaterialTheme.typography.headlineMedium)
Text("Supporting text", style = MaterialTheme.typography.bodyMedium)
```

Create a style directly when an application needs exact values:

```kotlin
Text(
    "Custom label",
    style = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
    ),
    color = MaterialTheme.colorScheme.primary,
)
```

Use `maxLines` and `overflow` for bounded labels. Text shaping, font fallback,
and CJK coverage depend on the host text engine; desktop hosts use the system
font chain or a configured real-font engine.

## Icons

Material and Fluent icon sets are `ImageVector` values. Use `Icon` for tinted
action glyphs:

```kotlin
Icon(
    Icons.Default.Add,
    contentDescription = "Add item",
    tint = MaterialTheme.colorScheme.primary,
)
```

`contentDescription` feeds the semantics tree. Set it for meaningful controls
and omit it for decorative icons.

## Images

Render an immutable bitmap with `Image`:

```kotlin
Image(
    image = bitmap,
    contentDescription = "Profile photo",
    modifier = Modifier.size(96.dp).clip(CircleShape),
    contentScale = ContentScale.Crop,
)
```

`Image` supports `ContentScale.Fit`, `Crop`, `FillBounds`, `Inside`,
`FillWidth`, `FillHeight`, and `None`. Alignment controls the position of the
scaled result inside its bounds.

Use a `Painter` when the drawing source is not a bitmap:

```kotlin
Image(
    painter = rememberVectorPainter(Icons.Default.Add),
    contentDescription = null,
    modifier = Modifier.size(32.dp),
)
```

## Vector assets

`ImageVector` stores a viewport, groups, paths, fills, strokes, and trim values.
Builders and parsed SVG assets produce the same immutable representation, so
icons scale without bitmap resampling.

For SVG and Lottie assets, use the ThorVG integration packaged with Compencil.
Prefer vector assets for icons, charts, and illustrations that need to scale
with density.

## Semantics

Images and icons with a description appear in the semantics tree with the
`Image` role. Text fields expose editor state separately. Use `Modifier.semantics`
to add labels or roles when a custom drawing is interactive.
