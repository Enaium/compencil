---
title: Animation
description: Animate values, visibility, content, and layout size in Compencil.
---

# Animation

Animations are frame-driven. They update snapshot state, so ordinary
recomposition, layout, and drawing consume animated values without a separate
animation render tree.

## Animate a value

```kotlin
@Composable
fun ExpandButton() {
    var expanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(if (expanded) 240.dp else 120.dp)

    Button(onClick = { expanded = !expanded }) {
        Box(Modifier.width(width)) {
            Text(if (expanded) "Expanded" else "Open")
        }
    }
}
```

The `animate*AsState` helpers return `State<T>` and are available for float,
color, dp, and integer values. Pass a `tween`, `spring`, or another animation
spec to customize timing.

## Animate visibility

```kotlin
AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
) {
    Text("Saved")
}
```

Content remains composed during the exit animation and is removed once the
transition finishes. `slideInVertically`, `slideOutVertically`, and custom enter
and exit transitions are also available.

## Crossfade content

```kotlin
Crossfade(targetState = page) { current ->
    when (current) {
        Page.Home -> Home()
        Page.Settings -> Settings()
    }
}
```

Both outgoing and incoming content remain composed during the transition.

## Coordinate properties with updateTransition

```kotlin
val transition = updateTransition(selected)

val alpha by transition.animateFloat { selected ->
    if (selected) 1f else 0.4f
}

val offset by transition.animateDp { selected ->
    if (selected) 8.dp else 0.dp
}
```

Use `updateTransition` when several properties should share a frame clock and
settle together.

## Keyframes, repeat, and infinite transitions

`keyframes` builds a piecewise curve from normalized progress values; the
`animate*AsState` helper maps that curve from the starting value to the target:

```kotlin
val offset by animateDpAsState(
    targetValue = if (expanded) 40.dp else 0.dp,
    animationSpec = keyframes {
        durationMillis = 400
        0f at 0
        0.8f at 240
        1f at 400
    },
)
```

Use `repeatable` for a finite number of iterations and
`rememberInfiniteTransition` with `infiniteRepeatable` for continuous effects:

```kotlin
val pulse = rememberInfiniteTransition()
val pulseAlpha by pulse.animateFloat(
    initialValue = 0.4f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
)
Box(Modifier.size(48.dp).graphicsLayer { alpha = pulseAlpha })
```

## Animatable

For imperative control, use `AnimatableFloat` and launch animations from a
coroutine:

```kotlin
val scale = remember { AnimatableFloat(1f) }
val scope = rememberCoroutineScope()

Button(onClick = {
    scope.launch { scale.animateTo(1.2f, tween(180)) }
}) {
    Text("Pop")
}
```

Read `scale.value` in layout or drawing. Avoid animating properties that force a
full composition when alpha, translation, or clip can express the same effect.
For reveal and slide transitions, update `graphicsLayer { alpha, translation,
scaleX, scaleY }` when content must paint outside its layout bounds;
`Modifier.alpha` clips to bounds by design.

`animateOffsetAsState`, `animateSizeAsState`, `animateRectAsState`,
`animateIntOffsetAsState`, and `animateIntSizeAsState` animate geometry values
directly; `animateIntAsState` animates integers. For layout-driven size changes,
`Modifier.animateContentSize()` animates the measured bounds while clipping
content to the animation.

`animatedImageVector` + `rememberAnimatedVectorPainter` animate vector group
and path properties such as alpha, translation, scale, rotation, and trim
ranges. See [text, images, and icons](/guide/text-graphics) for vector and
animated-image composition.
