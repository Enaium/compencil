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

@file:Suppress("DEPRECATION")

package org.koin.test.check

import org.koin.core.error.InstanceCreationException
import org.koin.core.logger.Level
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CheckModulesTest {

    private class Dependency

    private class Service(val dependency: Dependency)

    @Test
    fun checkKoinModulesVarargChecksEveryModuleAndStopsGlobalContext() {
        val broken = module {
            single { Service(get()) }
        }
        assertFailsWith<InstanceCreationException> {
            checkKoinModules(broken, level = Level.ERROR)
        }
        assertNull(KoinPlatform.getKoinOrNull())
    }

    @Test
    fun checkModulesStopsGlobalContextAfterSuccessAndFailure() {
        val valid = module {
            single { Dependency() }
            single { Service(get()) }
        }
        checkModules(level = Level.ERROR, appDeclaration = { modules(valid) })
        assertNull(KoinPlatform.getKoinOrNull())

        checkModules(level = Level.ERROR, appDeclaration = { modules(valid) })
        assertNull(KoinPlatform.getKoinOrNull())
    }
}
