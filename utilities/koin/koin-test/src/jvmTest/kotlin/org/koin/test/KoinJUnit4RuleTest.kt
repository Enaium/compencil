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

import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KoinJUnit4RuleTest {

    private class Dependency

    @Test
    fun ruleReplacesExistingGlobalContextAndStopsOnFinish() {
        startKoin {
            modules(module { single(named("old")) { Dependency() } })
        }
        val rule = KoinTestRule.create {
            modules(module { single { Dependency() } })
        }
        val statement = rule.apply(
            object : Statement() {
                override fun evaluate() {
                    assertNotNull(rule.koin.get<Dependency>())
                }
            },
            Description.createTestDescription("KoinJUnit4RuleTest", "ruleStartsAndStopsKoin"),
        )
        statement.evaluate()
        assertNull(KoinPlatform.getKoinOrNull())
    }
}
