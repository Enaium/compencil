---
title: Koin
description: Connect Koin 4.2.2 dependency injection to Compencil compositions and ViewModels.
---

# Koin

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/koin-core?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/koin-core)

The badge above shows the latest published version for the `<version>`
placeholders below.

The Koin utility ports Koin 4.2.2 and adds Compencil composition and ViewModel
integration. The core Koin API keeps its upstream `org.koin` package; the
Compencil bridge uses `cn.enaium.compencil.koin`.

## Add the dependencies

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:koin-core:<version>")
    implementation("cn.enaium.compencil:koin-compose:<version>")
    implementation("cn.enaium.compencil:koin-compose-viewmodel:<version>")
}
```

`koin-compose` provides `KoinApplication`, `KoinContext`, `KoinScope`, and
`koinInject`. `koin-compose-viewmodel` provides `koinViewModel`, ViewModel
definitions, and `SavedStateHandle` support.

## Define modules

```kotlin
import cn.enaium.compencil.koin.compose.viewmodel.viewModelOf
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

class GreetingRepository {
    val message = "Injected by Koin"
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

Use Koin's normal `single`, `factory`, `scoped`, and module DSLs. The
`viewModelOf` helper registers a Koin ViewModel definition with the Compencil
ViewModel provider.

## Provide Koin to a composition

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
                Text("Count: ${viewModel.count}")
                Button(onClick = viewModel::increment) {
                    Text("Increment")
                }
            }
        }
    }
}
```

`KoinApplication` creates a composition-owned Koin application and closes it
when the composition leaves. Use `KoinContext` to provide an application that
you own, or `KoinIsolatedContext` for an isolated context.

`koinInject` resolves a dependency from the current Koin scope. `koinViewModel`
resolves through Compencil's `ViewModelStore`; its lifecycle follows the current
`LocalViewModelStoreOwner`. Constructor injection of `SavedStateHandle` requires
a saved-state-aware owner.

## Scopes

Use `KoinScope` to create a composition-scoped Koin scope:

```kotlin
KoinScope<Editor>("editor") {
    Editor()
}
```

The scope is closed when the composition leaves. `UnboundKoinScope` provides an
existing scope without taking ownership of its lifecycle.

## Packages and sample

The Koin core API remains under `org.koin` for source compatibility. Compencil
integrations are in:

- `cn.enaium.compencil.koin.compose`
- `cn.enaium.compencil.koin.compose.viewmodel`

Run the native sample with
`./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64`; replace
`MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another desktop host.
