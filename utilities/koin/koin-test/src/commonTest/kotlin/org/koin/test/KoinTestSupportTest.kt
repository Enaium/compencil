/*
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

package org.koin.test

import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.test.mock.MockProvider
import org.koin.test.mock.declare
import org.koin.test.mock.declareMock
import org.koin.test.parameter.MockParameter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class KoinTestSupportTest : KoinTest {

    private class Dependency

    private class OtherDependency

    private class Service(val dependency: Dependency)

    @Test
    fun mockProviderAndDeclareRegisterInstances() {
        MockProvider.register { clazz ->
            when (clazz) {
                Dependency::class -> Dependency()
                OtherDependency::class -> OtherDependency()
                else -> error("Unexpected mock $clazz")
            }
        }
        val appModule = module { single { Dependency() } }
        val application = org.koin.dsl.koinApplication { modules(appModule) }
        try {
            org.koin.core.context.startKoin(application)
            val instance = declare<Dependency> { Dependency() }
            assertNotNull(instance)
            assertEquals(Dependency::class, instance::class)
            val mock = declareMock<Dependency>()
            assertNotNull(mock)
            val qualified = declare<OtherDependency>(named("other")) { OtherDependency() }
            assertNotNull(qualified)
        } finally {
            org.koin.mp.KoinPlatform.stopKoin()
            application.close()
        }
    }

    @Test
    fun mockParameterProvidesPrimitiveDefaultsAndInstances() {
        val application = org.koin.dsl.koinApplication {}
        try {
            val scope = application.koin.scopeRegistry.rootScope
            val parameter = MockParameter(scope, mutableMapOf("a" to "value"))
            @Suppress("UNCHECKED_CAST")
            val string = parameter.elementAt<String>(0, String::class)
            assertEquals("", string)
            @Suppress("UNCHECKED_CAST")
            val missing = parameter.elementAt<Int>(1, Int::class)
            assertEquals(0, missing)
        } finally {
            application.close()
        }
    }
}
