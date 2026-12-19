---
title: 开始使用
description: 将 Compencil 添加到 Kotlin Multiplatform 项目并渲染第一屏。
---

# 开始使用

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/runtime)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/cn.enaium.compencil.compiler?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/cn.enaium.compencil.compiler)

Compencil 是一个声明式 UI 框架。你使用 `@Composable` 函数描述界面，并将可变 UI 状态保存在快照状态中。

## 环境要求

- JDK 21
- Kotlin `2.4.21`
- Gradle `9.9.3` 或兼容版本
- 目标桌面平台对应的 Kotlin/Native 工具链（macOS 需要 Xcode 命令行工具）

Compencil 是开发者预览版。上方的 Maven Central 徽章显示最新核心库版本，核心构件的 `<version>` 占位符请使用该版本；Gradle Plugin Portal 徽章显示最新编译器插件版本。

## 添加依赖

在 Kotlin Multiplatform 模块中应用 Compencil 编译器插件：

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

编译器插件负责 `@Composable` 调用检查和重组分组，缺少它时界面不会按预期工作。这里的 `<version>` 使用上方 Gradle Plugin Portal 徽章显示的版本。

添加需要的库。`platform-sdl` 和 `thorvg` 本身也是多平台库，因此所有 Compencil 依赖都放在 `commonMain`：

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

所有核心 `<version>` 占位符都使用上方 Maven Central 徽章显示的版本。`platform-sdl` 提供桌面、Android 和 iOS 的窗口、输入与平台宿主，`thorvg` 在支持的平台上提供真实字体文字整形。

如需统一管理所有核心构件版本，可导入 BOM 并省略单个依赖的版本号：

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

BOM 管理核心库和 `compencil-compiler`；可选的实用库仍使用各自独立的版本号。

## 第一个界面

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
            Text("你好，Compencil", style = MaterialTheme.typography.headlineMedium)
            Text("计数：$count")
            Button(onClick = { count++ }) {
                Text("增加")
            }
        }
    }
}
```

`MaterialTheme` 不带参数时会继承当前 token。未显式使用 `MaterialTheme` 时，Material 组件使用默认的
Material 3 浅色配色；传入 `lightColorScheme()` 或 `darkColorScheme()` 可显式选择配色。

使用对应平台宿主启动应用：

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
        SdlApplication().run(WindowConfig("我的应用", 960, 640)) {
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
    override val windowConfig = WindowConfig("我的应用", 960, 640)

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
        WindowConfig("我的应用", size.width.toInt(), size.height.toInt())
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

Android 需在 `AndroidManifest.xml` 中将 `MainActivity` 声明为启动 Activity。iOS 需将 `AppLauncher` 构建进 framework，并在 `main.swift` 中调用 `AppLauncher().run()`（先 `import MyApp`）。

Kotlin/Native 桌面入口在主线程运行。可在 IDE 或 Gradle 中构建并运行 `macosArm64` 等原生目标。如果同时面向 macOS 上的 JVM，请为 JVM 启动器添加 `-XstartOnFirstThread`。

## 下一步

- 了解[状态与重组](/zh/guide/core-concepts)。
- 使用[布局与修饰符](/zh/guide/layout)组织内容。
- 使用 [Material 3 和 Fluent 2 组件](/zh/guide/components)构建界面。
- 需要时加入 [Navigation、Koin、Coil 或 Paging](/zh/guide/utilities)。
