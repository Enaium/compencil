---
title: 实用库
description: 可选 Kotlin Multiplatform 库：导航、依赖注入、图片加载和分页。
---

# 实用库

Compencil 的实用库提供常见应用基础设施，同时不改变核心运行时或渲染器。它们都是
`cn.enaium.compencil` 组下的可选 Kotlin Multiplatform 构件。

| 库 | 构件 | 上游兼容版本 |
| --- | --- | --- |
| Navigation | `navigation-runtime`、`navigation-ui` | Navigation 3 风格 API |
| Koin | `koin-core`、`koin-core-annotations`、`koin-annotations`、`koin-core-coroutines`、`koin-compose`、`koin-compose-viewmodel`、`koin-compose-navigation3`、`koin-test` | Koin 4.2.2 |
| Coil | `coil-core`、`coil`、`coil-compose`、`coil-network-core`、`coil-network-cache-control` | Coil 3.7 |
| Paging | `paging-common`、`paging-compose`、`paging-testing` | AndroidX Paging 3.5.3 |

实用库版本与核心库独立声明。以下徽章显示 Maven Central 上最新发布的版本：

| 版本目录条目 | 构件版本 |
| --- | --- |
| `navigationUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/navigation-runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/navigation-runtime) |
| `koinUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/koin-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/koin-core) |
| `coilUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/coil-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/coil-core) |
| `pagingUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/paging-common?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/paging-common) |

## 添加依赖

Kotlin Multiplatform 依赖使用根构件坐标。Gradle 元数据会选择对应目标平台，不要手动追加平台后缀。

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:navigation-runtime:<version>")
    implementation("cn.enaium.compencil:navigation-ui:<version>")
}
```

实用库使用与核心模块相同的 Kotlin、Android、JVM、JS、Wasm 和原生目标矩阵；各库页面的特殊说明除外。上方 Maven Central 徽章显示最新实用库版本，`<version>` 占位符请使用对应版本。带 UI 的实用库还需要 Compencil 编译器插件，其最新版本见 Gradle Plugin Portal 徽章：

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/cn.enaium.compencil.compiler?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/cn.enaium.compencil.compiler)

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

## 浏览实用库

- [Navigation](/zh/guide/utilities-navigation)：返回栈、条目解析、场景、对话框和 `NavDisplay`。
- [Koin](/zh/guide/utilities-koin)：将 Koin 4.2.2 接入 Compencil 组合和 ViewModel。
- [Coil](/zh/guide/utilities-coil)：通过 Coil 3.7 请求管线和 `AsyncImage` 加载图片。
- [Paging](/zh/guide/utilities-paging)：通过 `LazyPagingItems` 将 Paging 3.5.3 接入 Lazy 布局，并提供 JVM/Android 旧版 Paging 2 兼容性。

仓库 sample 与核心 sample 使用相同平台目标。以下命令使用 macOS Apple Silicon 的 Kotlin/Native 目标；在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`：

```bash
./gradlew :utilities:navigation:navigation-sample:runDebugExecutableMacosArm64
./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64
./gradlew :utilities:coil:coil-sample:runDebugExecutableMacosArm64
./gradlew :utilities:paging:paging-sample:runDebugExecutableMacosArm64
```
