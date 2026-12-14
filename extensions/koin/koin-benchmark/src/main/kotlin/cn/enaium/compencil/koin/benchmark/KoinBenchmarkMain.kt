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

@file:OptIn(org.koin.core.annotation.KoinInternalApi::class)

package cn.enaium.compencil.koin.benchmark

import cn.enaium.compencil.koin.compose.KoinApplication
import cn.enaium.compencil.koin.compose.koinInject
import cn.enaium.compencil.koin.compose.viewmodel.defaultExtras
import cn.enaium.compencil.koin.compose.viewmodel.koinViewModel
import cn.enaium.compencil.koin.compose.viewmodel.resolveViewModel
import cn.enaium.compencil.koin.compose.viewmodel.viewModelOf
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStore
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.ui.UiComposition
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/**
 * JVM benchmark suite for the Koin extension.
 *
 * The core scenarios measure container startup, singleton and factory
 * resolution, scope creation, and ViewModel resolution. The composition
 * scenarios measure the cost of providing Koin through a Compencil
 * composition and resolving dependencies or ViewModels inside it.
 */
fun main(args: Array<String>) {
    require(args.size <= 2) { "Expected optional warmup and sample counts" }
    val warmup = args.getOrNull(0)?.toIntOrNull() ?: 20
    val samples = args.getOrNull(1)?.toIntOrNull() ?: 100
    require(warmup >= 0) { "warmup must be >= 0" }
    require(samples > 0) { "samples must be > 0" }

    println("Koin benchmark warmup=$warmup samples=$samples")
    KoinCoreBenchmark().run(warmup, samples)
    KoinComposeBenchmark().run(warmup, samples)
}

@Volatile
private var sink: Any? = null

private fun consume(value: Any?) {
    sink = value
}

private inline fun measure(block: () -> Unit): Long {
    val start = System.nanoTime()
    block()
    return System.nanoTime() - start
}

private class KoinCoreBenchmark {

    fun run(warmup: Int, samples: Int) {
        startup(warmup, samples)
        singletonLookup(warmup, samples)
        factoryLookup(warmup, samples)
        scopeResolution(warmup, samples)
        viewModelCachedLookup(warmup, samples)
        viewModelCreation(warmup, samples)
    }

    private fun startup(warmup: Int, samples: Int) {
        benchmarkEach("koin_application_startup", warmup, samples) {
            measure {
                val application = koinApplication {
                    modules(
                        module {
                            for (index in 0 until 100) {
                                single(named("service_$index")) { Service(index) }
                            }
                        },
                    )
                }
                consume(application.koin.get<Service>(named("service_99")))
                application.close()
            }
        }
    }

    private fun singletonLookup(warmup: Int, samples: Int) {
        val application = koinApplication {
            modules(module { single { Service(42) } })
        }
        try {
            val koin = application.koin
            benchmarkSession(
                name = "koin_singleton_lookup",
                warmup = warmup,
                samples = samples,
                setup = { koin.get<Service>() },
                step = {
                    measure { consume(koin.get<Service>()) }
                },
                teardown = {},
            )
        } finally {
            application.close()
        }
    }

    private fun factoryLookup(warmup: Int, samples: Int) {
        var nextId = 0
        val application = koinApplication {
            modules(
                module {
                    factory { Service(nextId++) }
                },
            )
        }
        try {
            val koin = application.koin
            benchmarkSession(
                name = "koin_factory_lookup",
                warmup = warmup,
                samples = samples,
                setup = { Unit },
                step = {
                    measure { consume(koin.get<Service>()) }
                },
                teardown = {},
            )
        } finally {
            application.close()
        }
    }

    private fun scopeResolution(warmup: Int, samples: Int) {
        var nextScope = 0
        val application = koinApplication {
            modules(
                module {
                    scope<BenchmarkScope> {
                        scoped { ScopedService() }
                    }
                },
            )
        }
        try {
            val koin = application.koin
            benchmarkSession(
                name = "koin_scope_resolution",
                warmup = warmup,
                samples = samples,
                setup = { Unit },
                step = {
                    measure {
                        val scope = koin.createScope<BenchmarkScope>("scope_${nextScope++}")
                        consume(scope.get<ScopedService>())
                        scope.close()
                    }
                },
                teardown = {},
            )
        } finally {
            application.close()
        }
    }

    private fun viewModelCachedLookup(warmup: Int, samples: Int) {
        val application = koinApplication {
            modules(module { viewModelOf(::BenchmarkViewModel) })
        }
        try {
            val store = ViewModelStore()
            val owner = ViewModelStoreOwner(store)
            val extras = defaultExtras(owner)
            val koin = application.koin
            consume(
                resolveViewModel(
                    vmClass = BenchmarkViewModel::class,
                    viewModelStore = store,
                    extras = extras,
                    scope = koin.scopeRegistry.rootScope,
                ),
            )
            benchmarkSession(
                name = "koin_viewmodel_cached_lookup",
                warmup = warmup,
                samples = samples,
                setup = { Unit },
                step = {
                    measure {
                        consume(
                            resolveViewModel(
                                vmClass = BenchmarkViewModel::class,
                                viewModelStore = store,
                                extras = extras,
                                scope = koin.scopeRegistry.rootScope,
                            ),
                        )
                    }
                },
                teardown = { store.clear() },
            )
        } finally {
            application.close()
        }
    }

    private fun viewModelCreation(warmup: Int, samples: Int) {
        val application = koinApplication {
            modules(module { viewModelOf(::BenchmarkViewModel) })
        }
        try {
            val koin = application.koin
            benchmarkEach("koin_viewmodel_creation", warmup, samples) {
                measure {
                    val store = ViewModelStore()
                    val owner = ViewModelStoreOwner(store)
                    consume(
                        resolveViewModel(
                            vmClass = BenchmarkViewModel::class,
                            viewModelStore = store,
                            extras = defaultExtras(owner),
                            scope = koin.scopeRegistry.rootScope,
                        ),
                    )
                    store.clear()
                }
            }
        } finally {
            application.close()
        }
    }
}

private class KoinComposeBenchmark {

    fun run(warmup: Int, samples: Int) {
        injectComposition(warmup, samples)
        viewModelComposition(warmup, samples)
    }

    private fun injectComposition(warmup: Int, samples: Int) {
        val serviceModule = module { single { Service(7) } }
        benchmarkEach("koin_compose_inject", warmup, samples) {
            measure {
                val ui = UiComposition()
                ui.setContent {
                    KoinApplication(
                        configuration = koinConfiguration { modules(serviceModule) },
                    ) {
                        consume(koinInject<Service>())
                    }
                }
                ui.close()
            }
        }
    }

    private fun viewModelComposition(warmup: Int, samples: Int) {
        val viewModelModule = module { viewModelOf(::ComposeViewModel) }
        benchmarkEach("koin_compose_viewmodel", warmup, samples) {
            measure {
                val ui = UiComposition()
                ui.setContent {
                    KoinApplication(
                        configuration = koinConfiguration { modules(viewModelModule) },
                    ) {
                        consume(koinViewModel<ComposeViewModel>())
                    }
                }
                ui.close()
            }
        }
    }
}

private class Service(val id: Int)

private class ScopedService

private class BenchmarkScope

private class BenchmarkViewModel : ViewModel() {
    val value = 1
}

private class ComposeViewModel : ViewModel() {
    val value = 1
}
