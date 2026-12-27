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

package cn.enaium.compencil.koin.compose.viewmodel

import org.koin.core.Koin
import org.koin.core.scope.Scope
import org.koin.mp.ThreadLocal

/**
 * Carries the Koin instance that is currently constructing a ViewModel. This
 * lets [ScopeViewModel] resolve its scope from the application-scoped or
 * isolated Koin context without requiring a global Koin instance.
 */
internal object CurrentViewModelKoin {

    private class ConstructionState(val koin: Koin) {
        val scopes = ArrayList<Scope>()
    }

    private val holder = ThreadLocal<ConstructionState>()

    fun get(): Koin? = holder.get()?.koin

    fun registerScope(scope: Scope) {
        holder.get()?.scopes?.add(scope)
    }

    fun <T> withKoin(koin: Koin, block: () -> T): T {
        val previous = holder.get()
        val state = ConstructionState(koin)
        holder.set(state)
        try {
            val result = block()
            state.scopes.clear()
            return result
        } catch (error: Throwable) {
            for (scope in state.scopes) {
                if (!scope.closed) {
                    try {
                        scope.close()
                    } catch (closeError: Throwable) {
                        error.addSuppressed(closeError)
                    }
                }
            }
            throw error
        } finally {
            if (previous == null) {
                holder.remove()
            } else {
                holder.set(previous)
            }
        }
    }
}
