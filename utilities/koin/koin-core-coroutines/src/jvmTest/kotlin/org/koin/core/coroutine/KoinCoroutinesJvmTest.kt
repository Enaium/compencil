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

import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.context.waitKoinStart
import org.koin.core.isAllStartedJobsDone
import org.koin.core.lazyModules
import org.koin.core.qualifier.named
import org.koin.core.runOnKoinStarted
import org.koin.core.waitAllStartJobs
import org.koin.dsl.lazyModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KoinCoroutinesJvmTest {

    @Test
    fun lazyModulesLoadBeforeBlockingWaitReturns() {
        val application = org.koin.dsl.koinApplication {
            lazyModules(
                lazyModule {
                    single { Value("lazy-a") }
                },
                lazyModule {
                    single(named("b")) { Value("lazy-b") }
                },
            )
        }
        try {
            application.koin.waitAllStartJobs()
            assertTrue(application.koin.isAllStartedJobsDone())
            assertEquals("lazy-a", application.koin.get<Value>().text)
            assertEquals("lazy-b", application.koin.get<Value>(named("b")).text)
        } finally {
            application.close()
        }
    }

    @Test
    fun runOnKoinStartedAwaitsLazyModules() {
        val application = org.koin.dsl.koinApplication {
            lazyModules(
                lazyModule {
                    single { Value("awaited") }
                },
            )
        }
        try {
            var started = false
            application.koin.runOnKoinStarted { koin ->
                assertEquals("awaited", koin.get<Value>().text)
                started = true
            }
            assertTrue(started)
            assertTrue(application.koin.isAllStartedJobsDone())
        } finally {
            application.close()
        }
    }

    @Test
    fun waitKoinStartAwaitsGlobalLazyModules() {
        startKoin {
            lazyModules(
                lazyModule {
                    single { Value("global") }
                },
            )
        }
        try {
            waitKoinStart()
            assertEquals("global", org.koin.mp.KoinPlatform.getKoin().get<Value>().text)
            assertTrue(org.koin.mp.KoinPlatform.getKoin().isAllStartedJobsDone())
        } finally {
            stopKoin()
        }
    }

    private class Value(val text: String)
}
