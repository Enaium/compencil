---
title: Navigation
description: Compencil 的返回栈导航、条目提供器、场景和对话框。
---

# Navigation

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/navigation-runtime?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/navigation-runtime)

上方徽章显示最新发布版本，以下 `<version>` 占位符请使用该版本。

Navigation 实用库将 Navigation 3 风格的组合模型移植到 Compencil。`NavBackStack`
保存稳定的 `NavKey`，条目提供器把 key 映射到组合目标，`NavDisplay` 渲染当前场景。

## 添加依赖

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:navigation-runtime:<version>")
    implementation("cn.enaium.compencil:navigation-ui:<version>")
}
```

`navigation-runtime` 包含返回栈、key、条目、装饰器和条目提供器 DSL；
`navigation-ui` 包含场景策略和 `NavDisplay`。

## 定义 key 与返回栈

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

key 应该是稳定值。带参数的目标适合使用 data class。`rememberNavBackStack` 会在重组之间保留返回栈。

## 解析目标并渲染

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

`entryProvider` 默认会对未知 key 抛出异常。传入 `fallback` lambda 可以渲染未找到页面。

## 场景与对话框

`SinglePaneSceneStrategy` 渲染最上层条目。`DialogSceneStrategy` 识别通过
`DialogSceneStrategy.dialog()` 标记的条目，在不丢弃底层页面的情况下显示为浮层。
当返回栈中还有多个条目时，`NavDisplay` 会安装返回处理器，并默认提供可保存状态的条目装饰器。

对话框通过 `DialogProperties` 控制返回关闭、遮罩透明度和容器颜色：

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

## 返回与状态

返回栈驱动窗口级返回处理。返回栈可变时，`NavDisplay` 默认弹出一个 key。
如果导航由更高层宿主协调，请传入显式的 `onBack`。

`rememberNavBackStack` 可以在重组之间存活，但不会跨进程死亡序列化任意 key。
需要恢复状态的应用应自行持久化 key 表示，并在重建时恢复返回栈。

## 包名

- `cn.enaium.compencil.navigation.runtime`
- `cn.enaium.compencil.navigation.ui`
- `cn.enaium.compencil.navigation.scene`

运行交互示例：

```bash
./gradlew :utilities:navigation:navigation-sample:runDebugExecutableMacosArm64
```

在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`。
