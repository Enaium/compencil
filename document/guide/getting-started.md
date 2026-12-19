---
title: Getting started
description: Add Compencil to a Kotlin Multiplatform project and render your first screen.
---

# Getting started

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/runtime)

Compencil is a declarative UI framework. You describe the interface with
`@Composable` functions and keep mutable UI values in snapshot state.

## Requirements

- JDK 21
- Kotlin `2.4.21`
- Gradle `9.9.3` or a compatible Gradle release
- A window or browser host for the platforms you target

Compencil `0.1.3` is a developer preview. The library modules and compiler
plugin are published to Maven Central.

## Add Compencil to your project

Apply the Compencil compiler plugin in your Kotlin Multiplatform module:

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

Add the libraries you need. A desktop application typically starts with the
runtime, UI, foundation, Material 3, and SDL host:

```kotlin
kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.compencil:runtime:<version>")
            implementation("cn.enaium.compencil:ui:<version>")
            implementation("cn.enaium.compencil:foundation:<version>")
            implementation("cn.enaium.compencil:material3:<version>")
            implementation("cn.enaium.compencil:lifecycle-viewmodel:<version>")
            implementation("cn.enaium.compencil:platform-sdl:<version>")
        }
    }
}
```

The compiler plugin is required for `@Composable` call checking and for the
composition grouping used by recomposition.

To manage all core artifact versions together, import the BOM and omit the
individual versions:

```kotlin
commonMain.dependencies {
    implementation(platform("cn.enaium.compencil:compencil-bom:<version>"))
    implementation("cn.enaium.compencil:runtime")
    implementation("cn.enaium.compencil:ui")
    implementation("cn.enaium.compencil:foundation")
    implementation("cn.enaium.compencil:material3")
    implementation("cn.enaium.compencil:lifecycle-viewmodel")
    implementation("cn.enaium.compencil:platform-sdl")
}
```

The BOM manages the core libraries and `compencil-compiler`. The optional
utility libraries keep their own independent versions.

## Your first screen

```kotlin
import cn.enaium.compencil.foundation.*
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.*
import cn.enaium.compencil.runtime.*
import cn.enaium.compencil.ui.*

@Composable
fun App() {
    var count by remember { mutableStateOf(0) }

    MaterialTheme(colorScheme = lightColorScheme()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = VerticalArrangement.spacedBy(12.dp),
        ) {
            Text("Hello, Compencil", style = MaterialTheme.typography.headlineMedium)
            Text("Count: $count")
            Button(onClick = { count++ }) {
                Text("Increment")
            }
        }
    }
}
```

`MaterialTheme` inherits the current tokens when called without arguments.
Without an explicit `MaterialTheme`, Material components use the default
Material 3 light color scheme; pass `lightColorScheme()` or `darkColorScheme()`
to select a scheme explicitly.

Start a desktop window with the SDL host:

```kotlin
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication

fun main() {
    SdlApplication().run(WindowConfig("My app", 960, 640)) {
        App()
    }
}
```

On macOS the host must run on the first thread. Give the launcher
`-XstartOnFirstThread` (the repository's sample Gradle tasks already do this).

## Next steps

- Learn the [core concepts](/guide/core-concepts) behind state and recomposition.
- Arrange content with [layout and modifiers](/guide/layout).
- Build with [Material 3 and Fluent 2 components](/guide/components).
- Add [Navigation, Koin, Coil, or Paging](/guide/utilities) when the application needs them.
