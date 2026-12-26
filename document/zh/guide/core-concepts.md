---
title: 核心概念
description: 理解 Compencil 的状态、重组、副作用与组合。
---

# 核心概念

Compencil 采用与 Jetpack Compose 类似的声明式模型：组合函数读取状态并发出 UI，状态变化后重新执行。

## 组合函数

使用 `@Composable` 注解声明组合函数：

```kotlin
@Composable
fun Greeting(name: String) {
    Text("你好，$name")
}
```

组合函数只能在其他组合函数中调用。编译器插件会检查这一约束，并对调用进行分组，使未变化的部分可以跳过。

## 状态与重组

使用 `mutableStateOf` 保存可变值，使用 `remember` 在重组之间保留它：

```kotlin
@Composable
fun Counter() {
    var count by remember { mutableStateOf(0) }

    Column {
        Text("计数：$count")
        Button(onClick = { count++ }) {
            Text("增加")
        }
    }
}
```

在组合函数中读取 `count` 会注册依赖；写入它会标记相关组合失效。界面树、测量和绘制只在需要时更新。

## 记住值

`remember` 会在当前组合位置的生命周期内保留值：

```kotlin
val state = remember { ExpensiveObject() }
```

如果值依赖其他参数，传入 key：

```kotlin
val controller = remember(userId) { UserController(userId) }
```

需要跨组合重建保留的值使用 `rememberSaveable`，例如输入框草稿：

```kotlin
var query by rememberSaveable { mutableStateOf("") }
```

## 派生状态

`derivedStateOf` 根据其他快照状态计算值：

```kotlin
val filtered = remember(items) {
    derivedStateOf { items.filter { it.matches(query) } }
}
```

## 快照集合与观察者

可变快照集合和标量状态一样参与重组：

```kotlin
val selected = remember { mutableStateSetOf<String>() }
val rows = remember { mutableStateListOf("第一项", "第二项") }
val labels = remember { mutableStateMapOf("a" to "Alpha") }

Button(onClick = { selected.add("opt") }) {
    Text("添加选项")
}
```

`mutableStateListOf`、`mutableStateMapOf` 和 `mutableStateSetOf` 都提供 `toMutableState*` 转换函数，`rememberSaveable` 也能在宿主重建时保存这些集合。

底层代码可以通过 `Snapshot.observe(readObserver, writeObserver)` 观察状态读写，通过 `Snapshot.registerApplyObserver { changed, snapshot -> ... }` 观察已提交的快照变化。两者都返回 `ObserverHandle`，调用 `close()` 可移除观察者。全局写入会在 `Snapshot.sendApplyNotifications()` 后派发，而应用可变快照会直接用该快照通知观察者。

## 副作用与协程

组合用于描述 UI，副作用应放在副作用 API 中：

```kotlin
LaunchedEffect(userId) {
    user = repository.loadUser(userId)
}

DisposableEffect(listener) {
    listener.start()
    onDispose { listener.stop() }
}
```

`LaunchedEffect` 在 key 变化时启动新协程并取消旧协程。`DisposableEffect` 在组合完成后启动，在离开组合或 key 变化时执行 `onDispose`。

## 组合局部值

组合局部值可以沿树向下传递，而不必给每层组合函数增加参数：

```kotlin
val LocalUser = staticCompositionLocalOf<User?> { null }

CompositionLocalProvider(LocalUser provides user) {
    Profile()
}
```

普通业务数据优先使用显式参数。组合局部值适合密度、主题、文本引擎或窗口服务等环境型值。

## key 与身份

当同级元素集合变化时需要保留各项身份，使用 `key`：

```kotlin
for (item in items) {
    key(item.id) {
        ItemRow(item)
    }
}
```

Lazy 布局通过 `key` 参数提供同样的身份保证。稳定的 key 可以在插入、删除或重新排序时保留 `remember` 和 `rememberSaveable` 状态。

## 组合生命周期

宿主挂载内容时创建组合，例如通过 `SdlApplication` 或 `UiComposition`。宿主驱动帧，组合处理失效、副作用、布局和绘制。关闭宿主会关闭组合并释放副作用。

## Lifecycle 与 ViewModel

窗口宿主和 `UiComposition` 会提供 `LocalLifecycleOwner` 与
`LocalViewModelStoreOwner`。ViewModel 绑定到所有者，在所有者销毁或 Store 清空时关闭。

```kotlin
class CounterViewModel : ViewModel() {
    var count by mutableStateOf(0)
        private set

    fun increment() {
        count++
    }

    override fun onCleared() {
        // 释放资源，或通过 addCloseable 注册。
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

`viewModelScope` 会随 ViewModel 取消。有主线程调度器时使用主线程，否则使用调用方上下文；在 Linux、Windows 和 Android Native 上，SDL 宿主会安装由事件循环驱动的主线程调度器；Apple Native 使用 Darwin 主队列。可向 `ViewModel` 构造器传入自定义 `CoroutineScope`。需要跨宿主保存/恢复的值可通过 CreationExtras 交给 `SavedStateHandle`。

键盘、输入法和返回键参见[输入与返回键](/zh/guide/input-back)。
