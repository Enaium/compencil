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

package cn.enaium.compencil.koin.compose.navigation3

import cn.enaium.compencil.koin.compose.currentKoinScope
import cn.enaium.compencil.navigation.runtime.EntryProviderScope
import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.navigation.runtime.entryProvider
import cn.enaium.compencil.runtime.Composable
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.scope.Scope

/** Function resolving a navigation key to a [NavEntry]. */
typealias EntryProvider<T> = (T) -> NavEntry<T>

/** Installer that registers entries into a Navigation3 [EntryProviderScope]. */
typealias EntryProviderInstaller = EntryProviderScope<Any>.() -> Unit

@KoinExperimentalAPI
internal fun <T : Any> Scope.getEntryProvider(): EntryProvider<T> {
    val entries = getAll<EntryProviderInstaller>()
    val provider: EntryProvider<T> = entryProvider {
        entries.forEach { builder ->
            @Suppress("UNCHECKED_CAST")
            (this as EntryProviderScope<Any>).builder()
        }
    }
    return provider
}

/**
 * Resolves all [EntryProviderInstaller] definitions from [scope] into a
 * Navigation3 entry provider.
 */
@KoinExperimentalAPI
@Composable
fun <T : Any> koinEntryProvider(
    scope: Scope = currentKoinScope(),
): EntryProvider<T> = scope.getEntryProvider()
