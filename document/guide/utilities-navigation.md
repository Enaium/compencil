---
title: Navigation
description: Back-stack navigation, entry providers, scenes, and dialogs for Compencil.
---

# Navigation

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/navigation-runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/navigation-runtime)

The badge above shows the latest published version for the `<version>`
placeholders below.

The Navigation utility ports the Navigation 3-style composition model to
Compencil. A `NavBackStack` holds stable `NavKey` values, an entry provider maps
keys to composable destinations, and `NavDisplay` renders the current scene.

## Add the dependency

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:navigation-runtime:<version>")
    implementation("cn.enaium.compencil:navigation-ui:<version>")
}
```

`navigation-runtime` contains the back stack, keys, entries, decorators, and
entry-provider DSL. `navigation-ui` contains scene strategies and `NavDisplay`.

## Define keys and a stack

```kotlin
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.navigation.runtime.rememberNavBackStack

data object Home : NavKey
data class Details(val id: Int) : NavKey
data object About : NavKey

@Composable
fun App() {
    val backStack = rememberNavBackStack(Home)
    // ...
}
```

Keys should be stable values. Data classes are convenient for destinations with
arguments. `rememberNavBackStack` keeps the stack across recomposition.

## Resolve entries and render

```kotlin
import cn.enaium.compencil.navigation.runtime.entryProvider
import cn.enaium.compencil.navigation.scene.DialogSceneStrategy
import cn.enaium.compencil.navigation.scene.SinglePaneSceneStrategy
import cn.enaium.compencil.navigation.ui.NavDisplay

val provider = entryProvider<NavKey> {
    entry(Home) {
        HomeScreen(onDetails = { backStack.add(Details(42)) })
    }
    entry<Details> { details ->
        DetailsScreen(details, onBack = { backStack.removeLastOrNull() })
    }
    entry(
        About,
        metadata = DialogSceneStrategy.dialog(),
    ) {
        AboutDialog(onClose = { backStack.removeLastOrNull() })
    }
}

NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
    entryProvider = provider,
)
```

`entryProvider` throws for an unknown key by default. Pass a `fallback` lambda to
render a not-found destination instead.

## Scenes and dialogs

`SinglePaneSceneStrategy` renders the top entry. `DialogSceneStrategy` recognizes
entries tagged with `DialogSceneStrategy.dialog()` and overlays them without
discarding the screen underneath. `NavDisplay` installs a back handler while
more than one entry is present and provides the saveable-state entry decorator
by default.

Dialogs use `DialogProperties` for back dismissal, scrim opacity, and container
color:

```kotlin
entry(
    About,
    metadata = DialogSceneStrategy.dialog(
        DialogProperties(containerColor = MaterialTheme.colorScheme.surface),
    ),
) {
    AboutDialog(onClose = { backStack.removeLastOrNull() })
}
```

## Back and state

The stack drives window back handling. `NavDisplay` pops one key by default when
the stack is mutable. Use an explicit `onBack` when navigation is coordinated by
a higher-level host.

`rememberNavBackStack` survives recomposition but does not serialize arbitrary
keys across process death. Applications that need restoration should persist
their own key representation and recreate the stack.

## Packages

- `cn.enaium.compencil.navigation.runtime`
- `cn.enaium.compencil.navigation.ui`
- `cn.enaium.compencil.navigation.scene`

Run the interactive native sample with
`./gradlew :utilities:navigation:navigation-sample:runDebugExecutableMacosArm64`;
replace `MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another
desktop host.
