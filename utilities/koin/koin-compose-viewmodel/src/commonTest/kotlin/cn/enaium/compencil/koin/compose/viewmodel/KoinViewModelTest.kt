/*
 * Copyright © 2017-Present the original author or authors.
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(org.koin.core.annotation.KoinViewModelScopeApi::class)

package cn.enaium.compencil.koin.compose.viewmodel

import cn.enaium.compencil.koin.compose.KoinApplication
import cn.enaium.compencil.koin.compose.getKoin
import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LifecycleRegistry
import cn.enaium.compencil.lifecycle.viewmodel.DEFAULT_ARGS_KEY
import cn.enaium.compencil.lifecycle.viewmodel.SAVED_STATE_REGISTRY_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistry
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.VIEW_MODEL_STORE_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStore
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.ui.UiComposition
import org.koin.core.Koin
import org.koin.core.option.viewModelScopeFactory
import org.koin.core.scope.Scope
import org.koin.core.scope.ScopeCallback
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import org.koin.dsl.onClose
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class KoinViewModelTest {

    @Test
    fun resolvesAndReusesAViewModel() {
        val appModule = module {
            single { Greeting("hello") }
            viewModelOf(::GreetingViewModel)
        }
        var first: GreetingViewModel? = null
        var second: GreetingViewModel? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                first = koinViewModel()
                second = koinViewModel()
            }
        }

        assertSame(first, second)
        assertEquals("hello", first?.greeting?.text)
        ui.close()
    }

    @Test
    fun injectsSavedStateHandleIntoAViewModel() {
        val appModule = module {
            viewModelOf(::SavedStateViewModel)
        }
        var viewModel: SavedStateViewModel? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                viewModel = koinViewModel()
            }
        }

        val handle = viewModel?.handle
        assertNotNull(handle)
        handle["value"] = 7
        assertEquals(7, handle.get<Int>("value"))
        ui.close()
    }

    @Test
    fun clearsViewModelsWithTheComposition() {
        val appModule = module {
            viewModelOf(::ClearableViewModel)
        }
        var viewModel: ClearableViewModel? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                viewModel = koinViewModel()
            }
        }

        assertNotNull(viewModel)
        assertTrue(!viewModel!!.cleared)
        ui.close()
        assertTrue(viewModel!!.cleared)
    }

    @Test
    fun viewModelScopeFactoryGivesEachViewModelItsOwnScopedDependencies() {
        var closed = 0
        val appModule = module {
            viewModelScope {
                viewModelOf(::ScopedGreetingViewModel)
                scoped { ScopedGreeting() } onClose { value -> if (value != null) closed++ }
            }
        }
        val configuration = koinConfiguration {
            modules(appModule)
            options(viewModelScopeFactory())
        }
        var first: ScopedGreetingViewModel? = null
        var second: ScopedGreetingViewModel? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                first = koinViewModel(key = "first")
                second = koinViewModel(key = "second")
            }
        }
        val firstVm = requireNotNull(first)
        val secondVm = requireNotNull(second)
        assertNotSame(firstVm, secondVm)
        assertNotSame(firstVm.greeting, secondVm.greeting)
        assertEquals(0, closed)
        ui.close()
        assertEquals(2, closed)
    }

    @Test
    fun scopeViewModelOwnsAScopeClosedWithItsViewModel() {
        var closed = 0
        val appModule = module {
            viewModelScope {
                scoped { ScopedGreeting() } onClose { value -> if (value != null) closed++ }
            }
            viewModel { ScopedViewModel() }
        }
        val configuration = koinConfiguration { modules(appModule) }
        var viewModel: ScopedViewModel? = null
        var contextKoin: Koin? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                contextKoin = getKoin()
                viewModel = koinViewModel()
            }
        }
        assertNotNull(viewModel?.greeting)
        assertEquals(0, closed)
        var scopeClosed = 0
        val scope = viewModel!!.scope
        scope.registerCallback(object : ScopeCallback {
            override fun onScopeClose(scope: Scope) {
                scopeClosed++
            }
        })
        assertSame(contextKoin, viewModel!!.getKoin())
        assertTrue(!scope.closed)
        ui.close()
        assertEquals(1, closed)
        assertTrue(scope.closed)
        assertEquals(1, scopeClosed)
    }

    @Test
    fun failedScopedViewModelResolutionClosesCreatedScope() {
        var closed = 0
        val appModule = module {
            viewModelScope {
                viewModelOf(::FailingScopedViewModel)
                scoped { ScopedGreeting() } onClose { value -> if (value != null) closed++ }
            }
        }
        val configuration = koinConfiguration {
            modules(appModule)
            options(viewModelScopeFactory())
        }
        var failure: Throwable? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                try {
                    koinViewModel<FailingScopedViewModel>()
                } catch (error: Throwable) {
                    failure = error
                }
            }
        }
        assertNotNull(failure)
        assertEquals(1, closed)
        ui.close()
    }

    @Test
    fun failedScopeViewModelConstructionClosesOwnScope() {
        var closed = 0
        val appModule = module {
            viewModelScope {
                scoped { ScopedGreeting() } onClose { value -> if (value != null) closed++ }
            }
            viewModel { FailingScopeViewModel() }
        }
        val configuration = koinConfiguration { modules(appModule) }
        var failure: Throwable? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                try {
                    koinViewModel<FailingScopeViewModel>()
                } catch (error: Throwable) {
                    failure = error
                }
            }
        }
        assertNotNull(failure)
        assertEquals(1, closed)
        ui.close()
    }

    @Test
    fun buildViewModelRegistersExplicitDefinitions() {
        val appModule = module {
            buildViewModel(ExplicitViewModel::class) { ExplicitViewModel() }
        }
        val configuration = koinConfiguration { modules(appModule) }
        var viewModel: ExplicitViewModel? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                viewModel = koinViewModel()
            }
        }
        assertNotNull(viewModel)
        ui.close()
    }

    @Test
    fun savedStateToExtrasBuildsCreationExtrasWhenPossible() {
        val registryOwner = object : SavedStateRegistryOwner, ViewModelStoreOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
            override val savedStateRegistry = SavedStateRegistry()
            override val viewModelStore = ViewModelStore()
        }
        val state: SavedState = mapOf("value" to 7)
        val extras = requireNotNull(state.toExtras(registryOwner))
        assertEquals(state, extras[DEFAULT_ARGS_KEY])
        assertSame(registryOwner, extras[SAVED_STATE_REGISTRY_OWNER_KEY])
        assertSame(registryOwner, extras[VIEW_MODEL_STORE_OWNER_KEY])

        val empty: SavedState = emptyMap()
        assertNull(empty.toExtras(registryOwner))
        val plainOwner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        assertNull(state.toExtras(plainOwner))
    }

    private class Greeting(val text: String)

    private class ScopedGreeting

    private class GreetingViewModel(val greeting: Greeting) : ViewModel()

    private class ScopedGreetingViewModel(val greeting: ScopedGreeting) : ViewModel()

    private class ScopedViewModel : ScopeViewModel() {
        val greeting: ScopedGreeting = scope.get()
    }

    private class FailingScopedViewModel(val greeting: ScopedGreeting) : ViewModel() {
        init {
            error("boom")
        }
    }

    private class FailingScopeViewModel : ScopeViewModel() {
        init {
            scope.get<ScopedGreeting>()
            error("boom")
        }
    }

    private class ExplicitViewModel : ViewModel()

    private class SavedStateViewModel(val handle: SavedStateHandle) : ViewModel()

    private class ClearableViewModel : ViewModel() {
        var cleared = false
            private set

        override fun onCleared() {
            cleared = true
        }
    }
}
