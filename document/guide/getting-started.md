---
title: Getting started
description: Add Compencil to a Kotlin Multiplatform project and render your first screen.
---

# Getting started

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/runtime)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/cn.enaium.compencil.compiler?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/cn.enaium.compencil.compiler)

Compencil is a declarative UI framework. You describe the interface with
`@Composable` functions and keep mutable UI values in snapshot state.

## Requirements

- JDK 21
- Kotlin `2.4.21`
- Gradle `9.9.3` or a compatible Gradle release
- Kotlin/Native toolchain for your desktop target (Xcode command line tools on macOS)

Compencil is a developer preview. The Maven Central badge above tracks the
latest core library release; use that version for the `<version>` placeholders
on core artifacts. The Gradle Plugin Portal badge tracks the latest compiler
plugin release.

## Add Compencil to your project

Apply the Compencil compiler plugin in your Kotlin Multiplatform module:

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

The compiler plugin is required for `@Composable` call checking and for the
composition grouping used by recomposition. Its `<version>` is the Gradle
Plugin Portal version shown above.

Add the libraries you need. `platform-sdl` and `thorvg` are multi-target
libraries too, so keep all Compencil artifacts in `commonMain`:

```kotlin
kotlin {
    val desktopTargets = listOf(macosArm64(), macosX64(), linuxX64(), linuxArm64(), mingwX64())
    desktopTargets.forEach { target ->
        target.binaries.executable()
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.compencil:runtime:<version>")
            implementation("cn.enaium.compencil:ui:<version>")
            implementation("cn.enaium.compencil:foundation:<version>")
            implementation("cn.enaium.compencil:material3:<version>")
            implementation("cn.enaium.compencil:lifecycle-viewmodel:<version>")
            implementation("cn.enaium.compencil:platform-sdl:<version>")
            implementation("cn.enaium.compencil:thorvg:<version>")
        }
    }
}
```

Use the Maven Central version shown above for every core `<version>`
placeholder. `platform-sdl` provides the window, input, and platform host for
desktop, Android, and iOS; `thorvg` provides real-font text shaping on supported
targets.

To manage all core artifact versions together, import the BOM and omit the
individual versions:

```kotlin
sourceSets {
    commonMain.dependencies {
        implementation(platform("cn.enaium.compencil:compencil-bom:<version>"))
        implementation("cn.enaium.compencil:runtime")
        implementation("cn.enaium.compencil:ui")
        implementation("cn.enaium.compencil:foundation")
        implementation("cn.enaium.compencil:material3")
        implementation("cn.enaium.compencil:lifecycle-viewmodel")
        implementation("cn.enaium.compencil:platform-sdl")
        implementation("cn.enaium.compencil:thorvg")
    }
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

Start the application with the platform host:

::: code-group

```kotlin [Desktop]
import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.LocalTextEngine

fun main() {
    loadDesktopTextEngine().use { engine ->
        SdlApplication().run(WindowConfig("My app", 960, 640)) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                App()
            }
        }
    }
}
```

```kotlin [Android]
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplicationActivity
import cn.enaium.compencil.runtime.Composable

class MainActivity : SdlApplicationActivity() {
    override val windowConfig = WindowConfig("My app", 960, 640)

    @Composable
    override fun Content() {
        App()
    }
}
```

```kotlin [iOS]
@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.AppleTextEngine
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.LocalTextEngine
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.useContents
import platform.UIKit.UIScreen
import sdl3.SDL_RunApp

class AppLauncher {
    fun run() {
        SDL_RunApp(0, null, appEntry, null)
    }
}

private fun launchApp(argc: Int, argv: CPointer<CPointerVar<ByteVar>>?): Int {
    val engine = AppleTextEngine()
    val scale = UIScreen.mainScreen.scale.toFloat()
    val config = UIScreen.mainScreen.bounds.useContents {
        WindowConfig("My app", size.width.toInt(), size.height.toInt())
    }
    SdlApplication(contentDensity = scale).run(config) {
        CompositionLocalProvider(LocalTextEngine provides engine) {
            App()
        }
    }
    return 0
}

private val appEntry = staticCFunction(::launchApp)
```

:::

On Android, declare `MainActivity` in `AndroidManifest.xml` as the launcher
activity. On iOS, build `AppLauncher` into a framework and call
`AppLauncher().run()` from `main.swift` (after `import MyApp`).

Desktop Kotlin/Native entry points run on the main thread. Build and run a
native target such as `macosArm64` from your IDE or Gradle. If you also target
the JVM on macOS, add `-XstartOnFirstThread` to the JVM launcher.

## Next steps

- Learn the [core concepts](/guide/core-concepts) behind state and recomposition.
- Arrange content with [layout and modifiers](/guide/layout).
- Build with [Material 3 and Fluent 2 components](/guide/components).
- Add [Navigation, Koin, Coil, or Paging](/guide/utilities) when the application needs them.
