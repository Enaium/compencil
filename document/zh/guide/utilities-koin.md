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
}
```

`koin-compose` 提供 `KoinApplication`、`KoinContext`、`KoinScope` 和 `koinInject`。
`koin-compose-viewmodel` 提供 `koinViewModel`、ViewModel 定义和 `SavedStateHandle` 支持。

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

## 包名与示例

Koin 核心 API 保持 `org.koin`，Compencil 集成的包名为：

- `cn.enaium.compencil.koin.compose`
- `cn.enaium.compencil.koin.compose.viewmodel`

运行示例：

```bash
./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64
```

在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`。
