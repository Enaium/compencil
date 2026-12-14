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

package cn.enaium.compencil.koin.sample

import cn.enaium.compencil.ui.UiComposition
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class KoinSampleTest {

    @Test
    fun moduleResolvesInjectedRepositoryAndViewModel() {
        val application = koinApplication { modules(koinSampleModule) }
        try {
            val repository = application.koin.get<GreetingRepository>()
            val viewModel = application.koin.get<CounterViewModel>()

            assertEquals("This dependency was injected by Koin.", repository.message)
            assertEquals(repository.message, viewModel.message)
        } finally {
            application.close()
        }
    }

    @Test
    fun sampleComposesWithKoinAndViewModel() {
        val ui = UiComposition()
        try {
            ui.setContent { KoinSample() }
        } finally {
            ui.close()
        }
    }

    @Test
    fun viewModelMutatesCounterState() {
        val viewModel = CounterViewModel(GreetingRepository())
        assertEquals(0, viewModel.count)
        viewModel.increment()
        assertEquals(1, viewModel.count)
        viewModel.reset()
        assertEquals(0, viewModel.count)
    }
}
