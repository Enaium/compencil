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

package org.koin.test

import org.koin.core.module.moduleConfiguration
import org.koin.dsl.lazyModule
import org.koin.dsl.module
import org.koin.test.verify.MissingKoinDefinitionException
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.test.assertFailsWith

class KoinVerifyTest {

    private class Dependency

    private class Service(val dependency: Dependency)

    private class MissingDependency

    private class UntypedService(val dependency: MissingDependency)

    private class ParameterizedService(val value: MissingDependency)

    @Test
    fun verifyAcceptsCompleteModuleAndRejectsMissingDefinition() {
        val valid = module {
            single { Dependency() }
            single { Service(get()) }
        }
        valid.verify()

        val incomplete = module {
            single { UntypedService(get()) }
        }
        assertFailsWith<MissingKoinDefinitionException> {
            incomplete.verify()
        }
    }

    @Test
    fun verifyModuleConfigurationIncludesLazyModules() {
        val configuration = moduleConfiguration {
            modules(module { single { Dependency() } })
            lazyModules(lazyModule { single { Service(get()) } })
        }
        configuration.verify()
    }

    @Test
    fun verifyModuleConfigurationResolvesRegularDependenciesFromLazyModules() {
        val configuration = moduleConfiguration {
            modules(module { single { Service(get()) } })
            lazyModules(lazyModule { single { Dependency() } })
        }
        configuration.verify()
    }

    @Test
    fun verifySupportsDeclaredParameterInjection() {
        val parameterized = module {
            single { ParameterizedService(get()) }
        }
        parameterized.verify(
            injections = injectedParameters(definition<ParameterizedService>(MissingDependency::class)),
        )
        val typed = module {
            single { Service(get()) }
        }
        typed.verify(extraTypes = listOf(Dependency::class))
    }
}
