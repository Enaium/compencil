---
title: Theming
description: Apply Material 3 and Fluent 2 themes, or create a custom design system.
---

# Theming

Themes provide color, typography, shape, spacing, and density tokens to
components. Compencil keeps theme state at the application level so surfaces can
switch without rebuilding the composition host.

## Default appearance

Without an explicit theme, Material components use the default Material 3
light color scheme with a purple primary palette. Pass a scheme such as
`lightColorScheme()` or `darkColorScheme()` to select light or dark colors.
Calling `MaterialTheme` without arguments inherits the tokens already in scope.

Use `isSystemInDarkTheme()` from `cn.enaium.compencil.foundation` to follow
the host's appearance when the application does not choose a theme manually:

```kotlin
val dark = isSystemInDarkTheme()
MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
    AppContent()
}
```

## Material 3

```kotlin
@Composable
fun AppTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme() else lightColorScheme(),
        typography = Typography(),
        shapes = Shapes(),
        content = content,
    )
}
```

Tokens are available through `MaterialTheme.colorScheme`,
`MaterialTheme.typography`, and `MaterialTheme.shapes`.

Use semantic roles rather than hard-coded colors:

```kotlin
Text(
    "Important",
    color = MaterialTheme.colorScheme.error,
    style = MaterialTheme.typography.labelLarge,
)
```

## Fluent 2

```kotlin
@Composable
fun FluentAppTheme(dark: Boolean, content: @Composable () -> Unit) {
    FluentTheme(
        colorScheme = if (dark) darkFluentColorScheme() else lightFluentColorScheme(),
        density = FluentDensity.Comfortable,
        content = content,
    )
}
```

Fluent exposes `colors`, `typography`, `spacing`, `radii`, and `density`.

## Switching themes

Keep the mode in snapshot state and change it from a control:

```kotlin
var dark by remember { mutableStateOf(false) }

MaterialTheme(
    colorScheme = if (dark) darkColorScheme() else lightColorScheme(),
) {
    Column {
        Button(onClick = { dark = !dark }) {
            Text(if (dark) "Use light theme" else "Use dark theme")
        }
        AppContent()
    }
}
```

Prefer a single `AppTheme` function at the root so navigation, overlays, and
dialogs inherit the same tokens.

## Custom design systems

Build tokens and components on Foundation without importing Material or Fluent
internals:

```kotlin
data class BrandColors(
    val background: Color,
    val surface: Color,
    val accent: Color,
)

val LocalBrandColors = staticCompositionLocalOf {
    BrandColors(
        background = Color.White,
        surface = Color(0xFFF7F7F7),
        accent = Color(0xFF4F46E5),
    )
}

@Composable
fun BrandTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBrandColors provides LocalBrandColors.current) {
        content()
    }
}
```

Expose tokens through a `BrandTheme` object and let components read them. This
keeps application code independent of a specific design-system implementation.
