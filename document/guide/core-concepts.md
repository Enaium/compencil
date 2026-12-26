---
title: Core concepts
description: State, recomposition, effects, and composition in Compencil.
---

# Core concepts

Compencil follows the declarative model popularized by Jetpack Compose: a
composable function reads state, emits UI, and runs again when that state
changes.

## Composable functions

A composable function is a Kotlin function annotated with `@Composable`:

```kotlin
@Composable
fun Greeting(name: String) {
    Text("Hello, $name")
}
```

Composables can only be called from other composables. The compiler plugin
checks this contract and groups calls so unchanged parts can be skipped.

## State and recomposition

Use `mutableStateOf` to hold changing values and `remember` to keep the value
across recompositions:

```kotlin
@Composable
fun Counter() {
    var count by remember { mutableStateOf(0) }

    Column {
        Text("Count: $count")
        Button(onClick = { count++ }) {
            Text("Add")
        }
    }
}
```

Reading `count` inside the composable registers a dependency. Writing it
invalidates the affected composition. Recomposable functions run again; the
UI tree, layout, and draw passes update only as needed.

## Remembering values

`remember` keeps a value for the lifetime of the composition position:

```kotlin
val state = remember { MyExpensiveObject() }
```

Pass a key when the value depends on another value:

```kotlin
val controller = remember(userId) { UserController(userId) }
```

Use `rememberSaveable` for values that should survive composition recreation,
such as a text field draft:

```kotlin
var query by rememberSaveable { mutableStateOf("") }
```

## Derived values

`derivedStateOf` creates a value computed from other snapshot state:

```kotlin
val filtered = remember(items) {
    derivedStateOf { items.filter { it.matches(query) } }
}
```

## Snapshot collections and observers

Mutable snapshot collections participate in recomposition just like scalar
state:

```kotlin
val selected = remember { mutableStateSetOf<String>() }
val rows = remember { mutableStateListOf("First", "Second") }
val labels = remember { mutableStateMapOf("a" to "Alpha") }

Button(onClick = { selected.add("opt") }) {
    Text("Add option")
}
```

`mutableStateListOf`, `mutableStateMapOf`, and `mutableStateSetOf` have
`toMutableState*` conversion helpers, and `rememberSaveable` can save those
collections across host recreation.

Low-level code can observe state through `Snapshot.observe(readObserver,
writeObserver)` and committed snapshot changes through
`Snapshot.registerApplyObserver { changed, snapshot -> ... }`. Both return an
`ObserverHandle` whose `close()` removes the observer. Global writes are
delivered after `Snapshot.sendApplyNotifications()`, while applying a mutable
snapshot notifies observers with that snapshot.

## Effects and coroutines

Composition is for describing UI. Put side effects in effect APIs:

```kotlin
LaunchedEffect(userId) {
    user = repository.loadUser(userId)
}

DisposableEffect(listener) {
    listener.start()
    onDispose { listener.stop() }
}
```

`LaunchedEffect` starts a coroutine when its keys change and cancels the old
one. `DisposableEffect` starts after composition and runs `onDispose` when the
effect leaves the composition or its keys change.

## Composition locals

Composition locals pass values down the tree without adding parameters to every
composable:

```kotlin
val LocalUser = staticCompositionLocalOf<User?> { null }

CompositionLocalProvider(LocalUser provides user) {
    Profile()
}
```

Prefer explicit parameters for ordinary application data. Composition locals
work best for environment-like values such as density, theme, text engine, or
window services.

## Keys and identity

Use `key` when a changing set of siblings must preserve the identity of each
item:

```kotlin
for (item in items) {
    key(item.id) {
        ItemRow(item)
    }
}
```

Lazy layouts provide the same identity guarantee through their `key`
parameter. Stable keys preserve `remember` and `rememberSaveable` state when
items are inserted, removed, or reordered.

## Composition lifecycle

A composition is created when a host mounts content, for example through
`SdlApplication` or `UiComposition`. The host drives frames; the composition
processes invalidations, effects, layout, and drawing. Closing the host closes
the composition and disposes its effects.

## Lifecycle and ViewModel

Window hosts and `UiComposition` provide `LocalLifecycleOwner` and
`LocalViewModelStoreOwner`. A ViewModel is scoped to its owner and closed when
that owner is destroyed or its store is cleared.

```kotlin
class CounterViewModel : ViewModel() {
    var count by mutableStateOf(0)
        private set

    fun increment() {
        count++
    }

    override fun onCleared() {
        // Release resources, or add them with addCloseable.
    }
}

@Composable
fun Counter() {
    val model = viewModel<CounterViewModel> { CounterViewModel() }
    Button(onClick = model::increment) {
        Text("Count: ${model.count}")
    }
}
```

`viewModelScope` is cancelled with the ViewModel. It uses the main dispatcher when
available and otherwise runs on the caller context; pass a `CoroutineScope`
to the `ViewModel` constructor to provide a custom scope. On Linux, Windows and
Android Native, the SDL host installs a main dispatcher backed by its event loop;
Apple native targets use the Darwin main queue. Use
`SavedStateHandle` from creation extras when values must survive the host's
save/restore cycle.

See [Input and back handling](/guide/input-back) for focus, keyboard, IME, and
back behavior.
