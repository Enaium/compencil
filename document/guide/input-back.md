---
title: Input and back handling
description: Handle pointers, focus, keyboard input, IME text, and system back.
---

# Input and back handling

Input flows through the retained UI tree. The host converts native events into
pointer, key, and text-input events; the UI dispatcher performs hit testing,
focus routing, and semantics updates.

## Pointer input

Use `clickable` for ordinary actions:

```kotlin
Box(
    Modifier
        .size(48.dp)
        .clickable { onSelect() },
) {
    Text("Select")
}
```

Use `pointerInput` for gestures that need press, move, release, or scroll data.
Semantics actions mirror clickable controls so keyboard and accessibility users
can activate them.

## Interaction indication

`clickable`, `combinedClickable`, `selectable`, and `toggleable` accept an
optional `Indication`. Pass `DefaultIndication` for a pressed-state overlay, or
implement `Indication.drawIndication` to draw application-specific feedback on
top of the node content:

```kotlin
Box(
    Modifier
        .size(48.dp)
        .background(MaterialTheme.colorScheme.primaryContainer)
        .clickable(indication = DefaultIndication) { onSelect() },
) {
    Text("Select")
}
```

Because the indication is drawn in the node's draw scope, it follows the active
theme, clip, and alpha group without a separate overlay host.

## Focus and keyboard

Focusables participate in tab order and keyboard activation. Text fields request
focus on click and expose an editor state to the host.

```kotlin
var name by remember { mutableStateOf("") }

OutlinedTextField(
    value = name,
    onValueChange = { name = it },
    label = "Name",
    modifier = Modifier.onKeyEvent { event ->
        if (event.key == Key.Escape) {
            false // Let the back dispatcher handle Escape.
        } else {
            false
        }
    },
)
```

Tab moves focus forward and Shift+Tab moves it backward. Enter and Space activate
the focused control when it supports activation.

## IME and text input

The platform host owns the software keyboard. The active text field exposes its
text, selection, composing range, and caret bounds. Android, iOS, browser, and
native SDL hosts use those values to place candidate UI and commit text.

Text fields accept composition updates, selection changes, and committed text
without losing the draft. Use `rememberSaveable` for drafts that should survive
recreation.

## Back handling

Register a back handler for a screen, dialog, or drawer:

```kotlin
var open by remember { mutableStateOf(true) }

BackHandler(enabled = open) {
    open = false
}
```

Handlers are window-scoped. The most recently registered enabled handler is
consulted first; the active modal is dismissed before the handler chain. A
handler is removed automatically when its composable leaves the composition.

Escape on desktop and browser, and the Android system back button, use the same
dispatcher. Android back is delivered to the composition event-loop thread and
falls back to the Activity default only when nothing consumes it.

## Predictive back

`PredictiveBackHandler` reserves callbacks for gesture progress, cancellation,
and commit. Platform bridges that emit these phases can drive a preview without
changing the navigation model. A normal back button can still use `BackHandler`.
