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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.parameter.ParametersHolder
import org.koin.core.qualifier.Qualifier
import org.koin.core.scope.Scope

/**
 * Resolves a dependency from [scope], remembering the result for the current
 * composition keys.
 */
@Composable
inline fun <reified T> koinInject(
    qualifier: Qualifier? = null,
    scope: Scope = currentKoinScope(),
    noinline parameters: ParametersDefinition,
): T {
    val holder = parameters()
    return remember(qualifier, scope, holder) {
        scope.getWithParameters<T>(T::class, qualifier, holder)
    }
}

/** Resolves a dependency with an already built [ParametersHolder]. */
@Composable
inline fun <reified T> koinInject(
    qualifier: Qualifier? = null,
    scope: Scope = currentKoinScope(),
    parametersHolder: ParametersHolder,
): T = remember(qualifier, scope, parametersHolder) {
    scope.getWithParameters<T>(T::class, qualifier, parametersHolder)
}

/** Resolves a dependency without parameters. */
@Composable
inline fun <reified T> koinInject(
    qualifier: Qualifier? = null,
    scope: Scope = currentKoinScope(),
): T = remember(qualifier, scope) {
    scope.get<T>(T::class, qualifier)
}
