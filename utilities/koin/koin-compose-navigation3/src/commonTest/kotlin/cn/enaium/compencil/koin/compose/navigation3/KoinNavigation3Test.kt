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

@file:OptIn(org.koin.core.annotation.KoinExperimentalAPI::class)

package cn.enaium.compencil.koin.compose.navigation3

import cn.enaium.compencil.koin.compose.KoinApplication
import cn.enaium.compencil.koin.compose.KoinScope
import cn.enaium.compencil.koin.dsl.navigation3.navigation
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import org.koin.core.Koin
import org.koin.core.scope.Scope
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

class KoinNavigation3Test {

    private data object Home : NavKey

    private class Session

    private class Greeting(val text: String)

    @Test
    fun moduleNavigationDefinitionResolvesEntryAndDependencies() {
        var koin: Koin? = null
        var injected: String? = null
        var rendered: NavKey? = null
        val appModule = module {
            single { Greeting("root") }
            navigation<Home>(metadata = mapOf("flag" to "true")) { key ->
                koin = getKoin()
                rendered = key
                injected = get<Greeting>().text
                Text("Home")
            }
        }
        val configuration = koinConfiguration { modules(appModule) }
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                val provider = koinEntryProvider<NavKey>()
                val entry = provider(Home)
                assertEquals("true", entry.metadata["flag"])
                entry.Content()
            }
        }
        ui.render(200, 100)
        assertEquals(Home, rendered)
        assertEquals("root", injected)
        assertEquals("root", koin?.get<Greeting>()?.text)
        ui.close()
    }

    @Test
    fun scopedNavigationDefinitionUsesTheProvidedScope() {
        var injected: String? = null
        var scope: Scope? = null
        val appModule = module {
            scope<Session> {
                scoped { Greeting("session") }
                navigation<Home> { key ->
                    scope = this
                    injected = get<Greeting>().text
                    Text("Session $key")
                }
            }
        }
        val configuration = koinConfiguration { modules(appModule) }
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                KoinScope<Session>("session") {
                    val provider = koinEntryProvider<NavKey>()
                    provider(Home).Content()
                }
            }
        }
        ui.render(200, 100)
        assertEquals("session", injected)
        assertEquals("session", scope?.id)
        ui.close()
    }
}
