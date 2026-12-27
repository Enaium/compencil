---
title: Koin
description: 将 Koin 4.2.2 依赖注入接入 Compencil 组合和 ViewModel。
---

# Koin

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/koin-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/koin-core)

上方徽章显示最新发布版本，以下 `<version>` 占位符请使用该版本。

Koin 实用库移植了 Koin 4.2.2，并增加 Compencil 组合与 ViewModel 集成。
Koin 核心 API 保持上游 `org.koin` 包名；Compencil 桥接代码位于
`cn.enaium.compencil.koin`。

## 添加依赖

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:koin-core:<version>")
    implementation("cn.enaium.compencil:koin-compose:<version>")
    implementation("cn.enaium.compencil:koin-compose-viewmodel:<version>")
    implementation("cn.enaium.compencil:koin-compose-navigation3:<version>")
    implementation("cn.enaium.compencil:koin-core-coroutines:<version>")
}
```

`koin-compose` 提供 `KoinApplication`、`KoinContext`、`KoinIsolatedContext`、
`KoinApplicationPreview`、`KoinScope`、`UnboundKoinScope`、`rememberKoinModules`、
`ComposeContextWrapper`、组合 loader 和 `koinInject`。`koin-compose-viewmodel` 提供
`koinViewModel`、ViewModel 定义、`SavedStateHandle` 支持、独立 ViewModel scope、
`ScopeViewModel` 和 ViewModel CreationExtras 辅助 API。`koin-compose-navigation3`
提供 `Module.navigation<T>`、`ScopeDSL.navigation<T>` 和 `koinEntryProvider`。
`koin-core-coroutines` 提供 `lazyModule`、`lazyModules`、`ModuleConfiguration`
和启动等待 API。`koin-test` 提供 mock 声明、模块检查和 JVM 验证；
`koin-annotations` 与 `koin-core-annotations` 提供声明注解。

## 定义模块

```kotlin
import cn.enaium.compencil.koin.compose.viewmodel.viewModelOf
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

class GreetingRepository {
    val message = "由 Koin 注入"
}

class CounterViewModel(
    private val repository: GreetingRepository,
) : ViewModel() {
    var count by mutableStateOf(0)
        private set

    fun increment() {
        count++
    }
}

val appModule = module {
    single { GreetingRepository() }
    viewModelOf(::CounterViewModel)
}

val appConfiguration = koinConfiguration {
    modules(appModule)
}
```

可以继续使用 Koin 的 `single`、`factory`、`scoped` 和模块 DSL。`viewModelOf` 会把 ViewModel 定义注册到 Compencil 的 ViewModel provider。

## 向组合提供 Koin

```kotlin
import cn.enaium.compencil.koin.compose.KoinApplication

@Composable
fun App() {
    MaterialTheme {
        KoinApplication(configuration = appConfiguration) {
            val repository: GreetingRepository = koinInject()
            val viewModel: CounterViewModel = koinViewModel()

            Column {
                Text(repository.message)
                Text("计数：${viewModel.count}")
                Button(onClick = viewModel::increment) {
                    Text("增加")
                }
            }
        }
    }
}
```

`KoinApplication` 会创建由组合持有的 Koin 应用，并在组合离开时关闭它。
自行管理应用时使用 `KoinContext`，需要隔离上下文时使用 `KoinIsolatedContext`。

`koinInject` 从当前 Koin scope 解析依赖。`koinViewModel` 通过 Compencil 的
`ViewModelStore` 解析，生命周期跟随当前 `LocalViewModelStoreOwner`。
在构造函数中注入 `SavedStateHandle` 需要支持保存状态的 owner。

## Scope

使用 `KoinScope` 创建组合作用域的 Koin scope：

```kotlin
KoinScope<Editor>("editor") {
    Editor()
}
```

组合离开时 scope 会关闭。`UnboundKoinScope` 可以提供一个已有 scope，但不接管其生命周期。

## ViewModel scope

启用每个 ViewModel 独立 Koin scope，并在 `viewModelScope` 中声明该 scope 的依赖：

```kotlin
import cn.enaium.compencil.koin.compose.viewmodel.viewModelScope
import org.koin.core.option.viewModelScopeFactory
import org.koin.dsl.koinConfiguration

val scopedModule = module {
    viewModelScope {
        viewModelOf(::EditorViewModel)
        scoped { EditorRepository() }
    }
}

val scopedConfiguration = koinConfiguration {
    modules(scopedModule)
    options(viewModelScopeFactory())
}
```

未启用该 option 时，可继承 `ScopeViewModel` 让 ViewModel 持有并随其关闭一个 scope。
需要显式 `KClass` 的生成式定义可使用 `buildViewModel`。

## Navigation3 集成

在 Koin 模块或 scope 中声明目的地，再解析为 Navigation3 entry provider：

```kotlin
import cn.enaium.compencil.koin.compose.navigation3.koinEntryProvider
import cn.enaium.compencil.koin.dsl.navigation3.navigation

val navigationModule = module {
    navigation<Home> { key ->
        HomeScreen(key)
    }
}

@Composable
fun NavigationHost(backStack: NavBackStack<Route>) {
    val entryProvider = koinEntryProvider<Route>()
    NavDisplay(backStack = backStack, entryProvider = entryProvider)
}
```

定义 lambda 的 receiver 为解析时的 Koin `Scope`，可以直接用 `get()` 解析依赖。

## 懒加载模块与测试

使用 `lazyModule` 搭配 `koinConfiguration { lazyModules(...) }`（或
`koinApplication { lazyModules(...) }`）通过并发协程加载模块，解析懒加载定义前调用
`awaitAllStartJobs()`。阻塞式 `waitAllStartJobs()`/`runOnKoinStarted()` 可在 JVM、
Android 和 Native 使用；JS 与 Wasm 会拒绝阻塞等待，应使用挂起 API。`koin-test` 提供
`KoinTest`、`declare`、`declareMock`、`MockProvider`、`checkModules`、模块验证
（`verify`）以及 JVM 上的 JUnit 4/5 测试规则和扩展。

## 包名与示例

Koin 核心、注解、协程和测试 API 保持 `org.koin`，Compencil 的 Compose、ViewModel
和 Navigation3 集成包名为：

- `cn.enaium.compencil.koin.compose`
- `cn.enaium.compencil.koin.compose.viewmodel`
- `cn.enaium.compencil.koin.compose.navigation3`
- `cn.enaium.compencil.koin.dsl.navigation3`

运行示例：

```bash
./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64
```

在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`。
