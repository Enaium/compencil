---
title: Utilities
description: Optional Kotlin Multiplatform libraries for navigation, dependency injection, images, and paging.
---

# Utilities

Compencil's utility libraries add common application infrastructure without
changing the core runtime or renderer. They are optional Kotlin Multiplatform
artifacts under the `cn.enaium.compencil` group.

| Library | Artifacts | Upstream compatibility |
| --- | --- | --- |
| Navigation | `navigation-runtime`, `navigation-ui` | Navigation 3-style API |
| Koin | `koin-core`, `koin-core-annotations`, `koin-annotations`, `koin-core-coroutines`, `koin-compose`, `koin-compose-viewmodel`, `koin-compose-navigation3`, `koin-test` | Koin 4.2.2 |
| Coil | `coil-core`, `coil`, `coil-compose`, `coil-network-core`, `coil-network-cache-control` | Coil 3.7 |
| Paging | `paging-common`, `paging-compose`, `paging-testing` | AndroidX Paging 3.5.3 |

Utility artifacts have independent version numbers from the core libraries.
The badges below show the latest version published on Maven Central:

| Version catalog entry | Artifact version |
| --- | --- |
| `navigationUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/navigation-runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/navigation-runtime) |
| `koinUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/koin-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/koin-core) |
| `coilUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/coil-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/coil-core) |
| `pagingUtilities` | [![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/paging-common?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/paging-common) |

## Add a utility

Use the root artifact coordinate for Kotlin Multiplatform dependencies. Gradle
metadata selects the matching target publication; do not append a platform
suffix manually.

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:navigation-runtime:<version>")
    implementation("cn.enaium.compencil:navigation-ui:<version>")
}
```

The utility libraries use the same Kotlin, Android, JVM, JS, Wasm, and native
target matrix as the core modules unless a library-specific note says otherwise.
The Maven Central badges above show the latest utility versions used by the
`<version>` placeholders. UI-facing utilities also need the Compencil compiler
plugin; its latest version is shown by the Gradle Plugin Portal badge:

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/cn.enaium.compencil.compiler?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/cn.enaium.compencil.compiler)

```kotlin
plugins {
    kotlin("multiplatform") version "2.4.21"
    id("cn.enaium.compencil.compiler") version "<version>"
}
```

## Explore the utilities

- [Navigation](/guide/utilities-navigation) provides a back stack, entry
  resolution, scenes, dialogs, and `NavDisplay`.
- [Koin](/guide/utilities-koin) connects Koin 4.2.2 to Compencil compositions
  and ViewModels.
- [Coil](/guide/utilities-coil) loads images through the Coil 3.7 request
  pipeline and `AsyncImage`.
- [Paging](/guide/utilities-paging) connects Paging 3.5.3 to Compencil lazy
  layouts through `LazyPagingItems` and includes JVM/Android legacy Paging 2
  compatibility.

The repository samples run on the same targets as the core samples. The
commands below use the macOS Apple Silicon Kotlin/Native target; replace
`MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another desktop
host:

```bash
./gradlew :utilities:navigation:navigation-sample:runDebugExecutableMacosArm64
./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64
./gradlew :utilities:coil:coil-sample:runDebugExecutableMacosArm64
./gradlew :utilities:paging:paging-sample:runDebugExecutableMacosArm64
```
