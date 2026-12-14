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

package cn.enaium.compencil.koin.compose

import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.UiComposition
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import org.koin.core.qualifier.named
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class KoinComposeTest {

    @Test
    fun localApplicationProvidesInjectionAndContext() {
        val appModule = module {
            single { Greeting("local") }
        }
        var injected: Greeting? = null
        var contextValue: Greeting? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                injected = koinInject()
                contextValue = getKoin().get()
            }
        }

        assertEquals("local", injected?.text)
        assertSame(injected, contextValue)
        ui.close()
    }

    @Test
    fun stableConfigurationKeepsTheSameKoinApplicationAcrossRecomposition() {
        val appModule = module { single { Greeting("stable") } }
        val configuration = koinConfiguration { modules(appModule) }
        val recomposition = mutableStateOf(0)
        var first: org.koin.core.Koin? = null
        var second: org.koin.core.Koin? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = configuration) {
                first = getKoin()
                recomposition.value
                second = getKoin()
            }
        }
        val initial = first
        recomposition.value = 1
        ui.render(400, 300)

        assertSame(initial, first)
        assertSame(first, second)
        ui.close()
    }

    @Test
    fun parametersArePartOfTheRememberKeys() {
        val appModule = module {
            factory { (value: String) -> Greeting(value) }
        }
        var first: Greeting? = null
        var second: Greeting? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                first = koinInject { parametersOf("first") }
                second = koinInject { parametersOf("second") }
            }
        }

        assertEquals("first", first?.text)
        assertEquals("second", second?.text)
        ui.close()
    }

    @Test
    fun providesTypedScopeToChildren() {
        val appModule = module {
            single { Greeting("root") }
            scope<Session> {
                scoped { SessionValue("session") }
            }
        }
        var sessionValue: String? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                KoinScope<Session>("session") {
                    sessionValue = koinInject<SessionValue>().value
                }
            }
        }

        assertEquals("session", sessionValue)
        ui.close()
    }

    @Test
    fun namedInjectionUsesQualifier() {
        val appModule = module {
            single(named("one")) { Greeting("one") }
            single(named("two")) { Greeting("two") }
        }
        var one: Greeting? = null
        var two: Greeting? = null
        val ui = UiComposition()

        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                one = koinInject(named("one"))
                two = koinInject(named("two"))
            }
        }

        assertEquals("one", one?.text)
        assertEquals("two", two?.text)
        ui.close()
    }

    private class Greeting(val text: String)

    private class Session

    private class SessionValue(val value: String)
}
