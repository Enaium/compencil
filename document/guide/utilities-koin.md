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
    implementation("cn.enaium.compencil:koin-compose-navigation3:<version>")
    implementation("cn.enaium.compencil:koin-core-coroutines:<version>")
}
```

`koin-compose` provides `KoinApplication`, `KoinContext`,
`KoinIsolatedContext`, `KoinApplicationPreview`, `KoinScope`,
`UnboundKoinScope`, `rememberKoinModules`, `ComposeContextWrapper`,
composition loaders, and `koinInject`. `koin-compose-viewmodel` provides
`koinViewModel`, ViewModel definitions, `SavedStateHandle` support, dedicated
ViewModel scopes, `ScopeViewModel`, and ViewModel CreationExtras helpers.
`koin-compose-navigation3` provides `Module.navigation<T>`,
`ScopeDSL.navigation<T>`, and `koinEntryProvider`. `koin-core-coroutines` adds
`lazyModule`, `lazyModules`, `ModuleConfiguration`, and startup awaiting.
`koin-test` provides mock declarations, module checks, and JVM verification;
`koin-annotations` and `koin-core-annotations` provide the declaration
annotations.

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

## ViewModel scopes

Enable a dedicated Koin scope per ViewModel and declare ViewModel-scoped
dependencies inside `viewModelScope`:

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

When the factory option is off, extend `ScopeViewModel` to own a scope
directly; its scope closes with the ViewModel. Use `buildViewModel` with an
explicit `KClass` for generated/plugin-style definitions.

## Navigation3 integration

Declare destinations in a Koin module or scope and resolve them into a
Navigation3 entry provider:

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

The definition receives the resolving Koin `Scope` as its receiver, so
dependencies can be resolved directly with `get()`.

## Lazy modules and testing

Use `lazyModule` with `koinConfiguration { lazyModules(...) }` (or
`koinApplication { lazyModules(...) }`) to load modules in parallel coroutines,
then `awaitAllStartJobs()` before resolving lazy definitions. Blocking
`waitAllStartJobs()`/`runOnKoinStarted()` are available on JVM, Android, and
Native; JS and Wasm reject blocking waits and should use the suspend APIs.
`koin-test` supplies `KoinTest`, `declare`, `declareMock`, `MockProvider`,
`checkModules`, module verification (`verify`), and the JUnit 4/5 test rules
and extensions on JVM.

## Packages and sample

The Koin core, annotation, coroutine, and test APIs remain under `org.koin`
for source compatibility. Compencil Compose, ViewModel, and Navigation3
integrations are in:

- `cn.enaium.compencil.koin.compose`
- `cn.enaium.compencil.koin.compose.viewmodel`
- `cn.enaium.compencil.koin.compose.navigation3`
- `cn.enaium.compencil.koin.dsl.navigation3`

Run the native sample with
`./gradlew :utilities:koin:koin-sample:runDebugExecutableMacosArm64`; replace
`MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another desktop host.
