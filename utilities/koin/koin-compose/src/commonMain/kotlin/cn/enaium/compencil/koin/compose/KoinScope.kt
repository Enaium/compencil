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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.remember
import org.koin.core.Koin
import org.koin.core.qualifier.Qualifier
import org.koin.core.scope.Scope
import org.koin.core.scope.ScopeID

/**
 * Creates and provides a Koin scope for [content]. The scope is closed when
 * the composition leaves.
 */
@Composable
fun KoinScope(
    scopeDefinition: Koin.() -> Scope,
    content: @Composable () -> Unit,
) {
    val koin = getKoin()
    val scope = remember(koin) { scopeDefinition(koin) }
    OnKoinScope(scope, content)
}

/** Creates and provides a typed Koin scope for [content]. */
@Composable
inline fun <reified T : Any> KoinScope(
    scopeID: ScopeID,
    noinline content: @Composable () -> Unit,
) {
    OnKoinScope(getKoin().getOrCreateScope<T>(scopeID), content)
}

/** Creates and provides a qualified Koin scope for [content]. */
@Composable
inline fun <reified T : Any> KoinScope(
    scopeID: ScopeID,
    scopeQualifier: Qualifier,
    noinline content: @Composable () -> Unit,
) {
    OnKoinScope(getKoin().getOrCreateScope(scopeID, scopeQualifier), content)
}

/** Remembers [scope] and closes it when it leaves the composition. */
@Composable
fun rememberKoinScope(scope: Scope): Scope {
    DisposableEffect(scope) {
        onDispose {
            if (!scope.isRoot && !scope.closed) scope.close()
        }
    }
    return scope
}

/** Provides an existing Koin scope without binding its lifecycle. */
@Composable
fun UnboundKoinScope(
    scope: Scope,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalKoinScopeContext provides scope) {
        content()
    }
}

@PublishedApi
@Composable
internal fun OnKoinScope(scope: Scope, content: @Composable () -> Unit) {
    rememberKoinScope(scope)
    CompositionLocalProvider(LocalKoinScopeContext provides scope) {
        content()
    }
}
