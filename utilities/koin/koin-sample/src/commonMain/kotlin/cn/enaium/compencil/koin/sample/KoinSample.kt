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

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.koin.compose.KoinApplication
import cn.enaium.compencil.koin.compose.koinInject
import cn.enaium.compencil.koin.compose.viewmodel.koinViewModel
import cn.enaium.compencil.koin.compose.viewmodel.viewModelOf
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.weight
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

/** Koin definitions used by the sample. */
internal val koinSampleModule = module {
    single { GreetingRepository() }
    viewModelOf(::CounterViewModel)
}

internal val koinSampleConfiguration = koinConfiguration {
    modules(koinSampleModule)
}

/** Repository injected through Koin. */
internal class GreetingRepository {
    val message: String = "This dependency was injected by Koin."
}

/** ViewModel resolved and stored by Compencil's ViewModelStore. */
internal class CounterViewModel(
    private val repository: GreetingRepository,
) : ViewModel() {

    var count by mutableStateOf(0)
        private set

    val message: String get() = repository.message

    fun increment() {
        count++
    }

    fun reset() {
        count = 0
    }
}

/** Runnable Koin sample using Compencil's Material 3 UI. */
@Composable
fun KoinSample() {
    MaterialTheme(lightColorScheme()) {
        KoinApplication(configuration = koinSampleConfiguration) {
            KoinSampleContent()
        }
    }
}

@Composable
internal fun KoinSampleContent() {
    val viewModel: CounterViewModel = koinViewModel()
    val repository: GreetingRepository = koinInject()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Compencil Koin") })
        },
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = VerticalArrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = VerticalArrangement.spacedBy(8.dp)) {
                Text(
                    "Koin dependency injection",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    repository.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                ) {
                    Text("CounterViewModel", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "count = ${viewModel.count}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        "The ViewModel is resolved by Koin and survives recomposition " +
                            "through Compencil's ViewModelStore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = viewModel::increment,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Increment")
                }
                OutlinedButton(
                    onClick = viewModel::reset,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = VerticalArrangement.spacedBy(8.dp),
                ) {
                    Text("Injection points", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "koinInject<GreetingRepository>()",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "koinViewModel<CounterViewModel>()",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Koin definitions are declared in koinSampleModule.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
