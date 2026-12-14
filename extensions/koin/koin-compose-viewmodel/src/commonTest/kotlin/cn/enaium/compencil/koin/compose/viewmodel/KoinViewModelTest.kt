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

package cn.enaium.compencil.koin.compose.viewmodel

import cn.enaium.compencil.koin.compose.KoinApplication
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.ui.UiComposition
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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

    private class Greeting(val text: String)

    private class GreetingViewModel(val greeting: Greeting) : ViewModel()

    private class SavedStateViewModel(val handle: SavedStateHandle) : ViewModel()

    private class ClearableViewModel : ViewModel() {
        var cleared = false
            private set

        override fun onCleared() {
            cleared = true
        }
    }
}
