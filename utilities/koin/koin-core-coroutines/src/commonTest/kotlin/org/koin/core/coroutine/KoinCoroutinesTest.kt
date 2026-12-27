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

package org.koin.core.coroutine

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.koin.core.awaitAllStartJobs
import org.koin.core.isAllStartedJobsDone
import org.koin.core.lazyModules
import org.koin.core.module.moduleConfiguration
import org.koin.core.onKoinStarted
import org.koin.core.qualifier.named
import org.koin.dsl.lazyModule
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KoinCoroutinesTest {

    @Test
    fun lazyModulesLoadBeforeAwaitReturns() = runTest {
        val application = org.koin.dsl.koinApplication {
            lazyModules(
                listOf(
                    lazyModule {
                        single { Value("lazy-a") }
                    },
                    lazyModule {
                        single(named("b")) { Value("lazy-b") }
                    },
                ),
                StandardTestDispatcher(testScheduler),
            )
        }
        try {
            application.koin.awaitAllStartJobs()
            assertTrue(application.koin.isAllStartedJobsDone())
            assertEquals("lazy-a", application.koin.get<Value>().text)
            assertEquals("lazy-b", application.koin.get<Value>(named("b")).text)
        } finally {
            application.close()
        }
    }

    @Test
    fun onKoinStartedAwaitsLazyModules() = runTest {
        val application = org.koin.dsl.koinApplication {
            lazyModules(
                listOf(
                    lazyModule {
                        single { Value("awaited") }
                    },
                ),
                StandardTestDispatcher(testScheduler),
            )
        }
        try {
            application.koin.onKoinStarted { koin ->
                assertEquals("awaited", koin.get<Value>().text)
            }
            assertTrue(application.koin.isAllStartedJobsDone())
            assertEquals("awaited", application.koin.get<Value>().text)
        } finally {
            application.close()
        }
    }

    @Test
    fun moduleConfigurationCombinesRegularAndLazyModules() = runTest {
        val configuration = org.koin.core.module.moduleConfiguration {
            modules(module { single(named("regular")) { Value("regular") } })
            lazyModules(lazyModule { single(named("lazy")) { Value("lazy") } })
            dispatcher(StandardTestDispatcher(testScheduler))
        }
        val application = org.koin.dsl.koinApplication {
            moduleConfiguration(configuration)
        }
        try {
            application.koin.awaitAllStartJobs()
            assertEquals("regular", application.koin.get<Value>(named("regular")).text)
            assertEquals("lazy", application.koin.get<Value>(named("lazy")).text)
        } finally {
            application.close()
        }
    }

    private class Value(val text: String)
}
