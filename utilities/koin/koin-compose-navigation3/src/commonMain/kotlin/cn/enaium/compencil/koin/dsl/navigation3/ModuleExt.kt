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

package cn.enaium.compencil.koin.dsl.navigation3

import cn.enaium.compencil.koin.compose.navigation3.EntryProviderInstaller
import cn.enaium.compencil.navigation.runtime.EntryProviderScope
import cn.enaium.compencil.runtime.Composable
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.definition.KoinDefinition
import org.koin.core.module.KoinDslMarker
import org.koin.core.module.Module
import org.koin.core.module._scopedInstanceFactory
import org.koin.core.module._singleInstanceFactory
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope
import org.koin.dsl.ScopeDSL

/**
 * Declares a scoped Navigation3 destination. The route type [T] is also the
 * qualifier under which the [EntryProviderInstaller] is registered.
 */
@KoinExperimentalAPI
@KoinDslMarker
inline fun <reified T : Any> ScopeDSL.navigation(
    metadata: Map<String, Any> = emptyMap(),
    noinline definition: @Composable Scope.(T) -> Unit,
): KoinDefinition<EntryProviderInstaller> {
    val def = _scopedInstanceFactory<EntryProviderInstaller>(
        named<T>(),
        {
            val scope = this
            {
                entry<T>(metadata = metadata) { route ->
                    definition(scope, route)
                }
            }
        },
        scopeQualifier,
    )
    module.indexPrimaryType(def)
    return KoinDefinition(module, def)
}

/**
 * Declares a singleton Navigation3 destination. The route type [T] is also the
 * qualifier under which the [EntryProviderInstaller] is registered.
 */
@KoinExperimentalAPI
@KoinDslMarker
inline fun <reified T : Any> Module.navigation(
    metadata: Map<String, Any> = emptyMap(),
    noinline definition: @Composable Scope.(T) -> Unit,
): KoinDefinition<EntryProviderInstaller> {
    val def = _singleInstanceFactory<EntryProviderInstaller>(
        named<T>(),
        {
            val scope = this
            {
                entry<T>(metadata = metadata) { route ->
                    definition(scope, route)
                }
            }
        },
    )
    indexPrimaryType(def)
    return KoinDefinition(this, def)
}
