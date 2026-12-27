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

package cn.enaium.compencil.koin.compose

import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.UiComposition
import org.koin.core.Koin
import org.koin.core.error.NoDefinitionFoundException
import org.koin.core.logger.Level
import org.koin.core.logger.Logger
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope
import org.koin.dsl.koinApplication
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.koin.mp.KoinPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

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
    fun qualifiedScopeOverloadDoesNotRequireATypeArgument() {
        val appModule = module {
            scope(named("session")) {
                scoped { SessionValue("qualified") }
            }
        }
        var sessionValue: String? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                KoinScope("session", named("session")) {
                    sessionValue = koinInject<SessionValue>().value
                }
            }
        }
        assertEquals("qualified", sessionValue)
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

    @Test
    fun composeContextWrapperResetsAndInitializesLazily() {
        var next = 1
        val wrapper = ComposeContextWrapper<String>(setValue = { "value-${next++}" })
        assertEquals("value-1", wrapper.getValue())
        assertEquals("value-1", wrapper.getValue())
        assertEquals("value-2", wrapper.resetValue())
        assertEquals("value-2", wrapper.getValue())
    }

    @Test
    fun rememberKoinModulesUnloadsWhenForgotten() {
        val baseModule = module { single { Greeting("base") } }
        val extraModule = module { single(named("extra")) { Greeting("extra") } }
        val configuration = koinConfiguration { modules(baseModule) }
        val showExtra = mutableStateOf(true)
        var koin: Koin? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                koin = getKoin()
                if (showExtra.value) {
                    rememberKoinModules(unloadOnForgotten = true) { listOf(extraModule) }
                }
            }
        }
        assertNotNull(koin)
        assertEquals("extra", koin!!.get<Greeting>(named("extra")).text)

        showExtra.value = false
        ui.render(320, 240)
        assertFailsWith<NoDefinitionFoundException> {
            koin!!.get<Greeting>(named("extra"))
        }
        ui.close()
    }

    @Test
    fun rememberKoinModulesCanKeepModulesWhenForgotten() {
        val baseModule = module { single { Greeting("base") } }
        val extraModule = module { single(named("extra")) { Greeting("extra") } }
        val configuration = koinConfiguration { modules(baseModule) }
        val showExtra = mutableStateOf(true)
        var koin: Koin? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                koin = getKoin()
                if (showExtra.value) {
                    rememberKoinModules { listOf(extraModule) }
                }
            }
        }
        showExtra.value = false
        ui.render(320, 240)
        assertEquals("extra", koin!!.get<Greeting>(named("extra")).text)
        ui.close()
    }

    @Test
    fun koinScopeIsClosedWhenItsContentLeaves() {
        val appModule = module {
            scope<Session> {
                scoped { SessionValue("session") }
            }
        }
        val showScope = mutableStateOf(true)
        var capturedScope: Scope? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                if (showScope.value) {
                    KoinScope<Session>("session") {
                        capturedScope = currentKoinScope()
                        assertEquals("session", koinInject<SessionValue>().value)
                    }
                }
            }
        }
        val scope = requireNotNull(capturedScope)
        assertTrue(!scope.closed)

        showScope.value = false
        ui.render(320, 240)
        assertTrue(scope.closed)
        ui.close()
    }

    @Test
    fun koinApplicationProvidesACompositionLocalContext() {
        val appModule = module { single { Greeting("lifecycle") } }
        var localKoin: Koin? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
                localKoin = getKoin()
                assertEquals("lifecycle", koinInject<Greeting>().text)
                assertNull(KoinPlatform.getKoinOrNull())
            }
        }
        assertNotNull(localKoin)
        assertNull(KoinPlatform.getKoinOrNull())
        ui.close()
    }

    @Test
    fun koinApplicationPreviewDoesNotInstallGlobalContext() {
        val appModule = module { single { Greeting("preview") } }
        var previewKoin: Koin? = null
        var injected: String? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplicationPreview(application = { modules(appModule) }) {
                previewKoin = getKoin()
                injected = koinInject<Greeting>().text
            }
        }
        assertNotNull(previewKoin)
        assertEquals("preview", injected)
        assertNull(KoinPlatform.getKoinOrNull())
        ui.close()
    }

    @Test
    fun koinIsolatedContextProvidesItsOwnApplicationAndRootScope() {
        val context = koinApplication { modules(module { single { Greeting("isolated") } }) }
        try {
            var scope: Scope? = null
            var injected: String? = null
            val ui = UiComposition()
            ui.setContent {
                KoinIsolatedContext(context) {
                    scope = currentKoinScope()
                    injected = koinInject<Greeting>().text
                }
            }
            assertSame(context.koin.scopeRegistry.rootScope, scope)
            assertEquals("isolated", injected)
            ui.close()
        } finally {
            context.close()
        }
    }

    @Test
    fun koinApplicationKeepsLoggerFromConfiguration() {
        val customLogger = object : Logger(Level.DEBUG) {
            override fun display(level: Level, msg: String) = Unit
        }
        val configuration = koinConfiguration {
            modules(module { single { Greeting("logger") } })
            logger(customLogger)
        }
        var actualLogger: Logger? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration) {
                actualLogger = getKoin().logger
            }
        }
        assertSame(customLogger, actualLogger)
        ui.close()
    }

    @Test
    fun localKoinContextWithoutScopeLocalProvidesRootScope() {
        val context = koinApplication {
            modules(module { single { Greeting("context") } })
        }
        try {
            var injected: String? = null
            val ui = UiComposition()
            ui.setContent {
                CompositionLocalProvider(LocalKoinContext provides context.koin) {
                    injected = koinInject<Greeting>().text
                }
            }
            assertEquals("context", injected)
            ui.close()
        } finally {
            context.close()
        }
    }

    @Test
    fun rememberKoinModulesFollowsReplacementKoin() {
        val firstBase = module { single { Greeting("first") } }
        val secondBase = module { single { Greeting("second") } }
        val extraModule = module { single(named("extra")) { Greeting("extra") } }
        val configuration = mutableStateOf(koinConfiguration { modules(firstBase) })
        var firstKoin: Koin? = null
        var secondKoin: Koin? = null
        val ui = UiComposition()
        ui.setContent {
            KoinApplication(configuration = configuration.value) {
                val koin = getKoin()
                if (firstKoin == null) firstKoin = koin else secondKoin = koin
                rememberKoinModules { listOf(extraModule) }
            }
        }
        val first = requireNotNull(firstKoin)
        assertEquals("extra", first.get<Greeting>(named("extra")).text)

        configuration.value = koinConfiguration { modules(secondBase) }
        ui.render(320, 240)

        val second = requireNotNull(secondKoin)
        assertNotSame(first, second)
        assertEquals("extra", second.get<Greeting>(named("extra")).text)
        ui.close()
    }

    @Test
    fun failedCompositionClosesKoinApplicationAndRetryRecreatesIt() {
        var fail = true
        var closed = 0
        var firstKoin: Koin? = null
        var secondKoin: Koin? = null
        val appModule = module {
            single { Greeting("retry") } onClose { value -> if (value != null) closed++ }
        }
        val configuration = koinConfiguration { modules(appModule) }
        Recomposer().use { recomposer ->
            val scope = recomposer.createScope {
                KoinApplication(configuration = configuration) {
                    val koin = getKoin()
                    if (firstKoin == null) firstKoin = koin else secondKoin = koin
                    koinInject<Greeting>()
                    if (fail) error("composition failure")
                }
            }
            assertFailsWith<IllegalStateException> { scope.recomposeNow() }
            assertNotNull(firstKoin)
            assertEquals(1, closed)

            fail = false
            scope.recomposeNow()

            val retried = requireNotNull(secondKoin)
            assertNotSame(firstKoin, retried)
            assertEquals(1, closed)
            scope.dispose()
            assertEquals(2, closed)
        }
    }

    private class Greeting(val text: String)

    private class Session

    private class SessionValue(val value: String)
}
