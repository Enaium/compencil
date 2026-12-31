---
title: Components
description: Use Material 3 and Fluent 2 components in a Compencil application.
---

# Components

Compencil ships two design systems on top of the same Foundation layer:
Material 3 and Fluent 2. Choose one for an application, or compose both when a
product genuinely needs a mixed surface.

## Material 3

Wrap content in `MaterialTheme` and use Material components:

```kotlin
MaterialTheme(colorScheme = lightColorScheme()) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Account", style = MaterialTheme.typography.titleLarge)
            Text("Manage your profile and preferences.")

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
            ) {
                Button(onClick = {}) { Text("Save") }
                TextButton(onClick = {}) { Text("Cancel") }
            }
        }
    }
}
```

Common Material controls include `Button`, `FilledTonalButton`, `OutlinedButton`,
`TextButton`, `Card`, `TextField`, `OutlinedTextField`, `Checkbox`, `RadioButton`,
`Switch`, `Slider`, `SegmentedButton`, `TopAppBar`, `NavigationBar`,
`NavigationDrawer`, `DropdownMenu`, `ExposedDropdownMenuBox`, `SearchBar`,
`DatePicker`, `DateRangePicker`, `TimePicker`, `ModalBottomSheet`, `Tooltip`,
`Dialog`, `AlertDialog`, and `Snackbar`.

## Fluent 2

Fluent has its own theme and component namespace:

```kotlin
FluentTheme(colorScheme = lightFluentColorScheme()) {
    Column(verticalArrangement = VerticalArrangement.spacedBy(12.dp)) {
        Text("Workspace", style = FluentTheme.typography.title2)

        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            Button(onClick = {}) { Text("Share") }
            Button(
                onClick = {},
                appearance = FluentButtonAppearance.Secondary,
            ) { Text("Cancel") }
        }
    }
}
```

Fluent controls include buttons, text fields, selectors, pickers, dropdowns,
menus, dialogs, message bars, toasts, tooltips, badges, cards, tabs, lists,
tables, trees, sliders, progress indicators, and navigation surfaces.

## Inputs

Material text fields take a value and an update callback:

```kotlin
var name by remember { mutableStateOf("") }

OutlinedTextField(
    value = name,
    onValueChange = { name = it },
    label = "Name",
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
)
```

Use a stable key and `rememberSaveable` for editable rows in lazy layouts.

For editable state that needs cursor, selection, composition, and undo control,
keep a `TextFieldState` with `rememberTextFieldState()` and use the state-based
overload of `TextField` or `OutlinedTextField`:

```kotlin
val state = rememberTextFieldState()

OutlinedTextField(
    state = state,
    label = "Name",
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
)
```

`state.text`, `state.selection`, `state.composition`, and `state.undoState`
drive the editor; use `state.edit { ... }` for direct updates and
`state.setTextAndPlaceCursorAtEnd`, `setTextAndSelectAll`, or `clearText` for
common actions.

## Dialogs and overlays

Dialog APIs belong to their design system. Overlays are composed into the
window-level overlay layer with the call site's composition locals, modality,
scrim, and local cleanup; there is no separate `PopupHost` to install. Material
provides `Dialog`, `AlertDialog`, menus, sheets, and pickers; Fluent provides
`Dialog`, menus, flyouts, and pickers.

For moving anchors or animated scrims, use the state-backed overloads:
`rememberPopupPositionProvider(anchor: State<Rect>)`,
`PopupProperties(scrimAlphaState = ...)`, and Material
`DropdownMenu(anchor: State<Rect>)`. They read state during popup measurement
or draw, so scrolling triggers and fade animations do not recompose popup
content. Material `TooltipBox` opens on hover after 500 ms and on touch
long-press for 1.5 s; its trigger is not a focus stop.

Back buttons and Escape dismiss active modal overlays before page-level back
handlers run. See [input and back handling](/guide/input-back).

## Foundation primitives

Foundation provides the shared building blocks used by both design systems:
`BasicText`/`BasicTextField`, `Canvas`, `Image`/`AnimatedImage`, `Icon`,
`FlowRow`/`FlowColumn`, lazy lists, grids, and pagers, scrolling containers,
selection, tooltips, marquee, context menus, and host resource helpers.
Foundation `Image` accepts `Painter`, `ImageBitmap`, or `ImageVector` and
exposes `filterQuality`/`clipToBounds`; `painterResource`/`imageResource` read
resources installed through `LocalResources`. `checkScrollableContainerConstraints`
validates custom scroll containers that require bounded main-axis constraints.

## Custom components

Compose reusable components from Foundation primitives, then theme them with
tokens from your chosen design system. A design-system component should not
contain application state or business logic.

```kotlin
@Composable
fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
```

For a complete interactive inventory, run the Material or Fluent gallery from
the repository.
