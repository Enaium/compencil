---
title: 开始使用
description: 将 Compencil 添加到 Kotlin Multiplatform 项目并渲染第一屏。
---

# 开始使用

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/runtime)

Compencil 是一个声明式 UI 框架。你使用 `@Composable` 函数描述界面，并将可变 UI 状态保存在快照状态中。

## 环境要求

- JDK 21
- Kotlin `2.4.21`
- Gradle `9.9.3` 或兼容版本
- 目标平台对应的窗口或浏览器宿主

Compencil `0.1.3` 是开发者预览版。库模块和编译器插件发布在 Maven Central。

## 添加依赖

在 Kotlin Multiplatform 模块中应用 Compencil 编译器插件：

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

添加需要的库。桌面应用通常从运行时、UI、Foundation、Material 3 和 SDL 宿主开始：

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

编译器插件负责 `@Composable` 调用检查和重组分组，缺少它时界面不会按预期工作。

如需统一管理所有核心构件版本，可导入 BOM 并省略单个依赖的版本号：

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

使用 SDL 宿主启动桌面窗口：

```kotlin
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication

fun main() {
    SdlApplication().run(WindowConfig("我的应用", 960, 640)) {
        App()
    }
}
```

在 macOS 上宿主必须运行在主线程。为启动器添加 `-XstartOnFirstThread`（仓库示例的 Gradle 任务已处理）。

## 下一步

- 了解[状态与重组](/zh/guide/core-concepts)。
- 使用[布局与修饰符](/zh/guide/layout)组织内容。
- 使用 [Material 3 和 Fluent 2 组件](/zh/guide/components)构建界面。
- 需要时加入 [Navigation、Koin、Coil 或 Paging](/zh/guide/utilities)。
