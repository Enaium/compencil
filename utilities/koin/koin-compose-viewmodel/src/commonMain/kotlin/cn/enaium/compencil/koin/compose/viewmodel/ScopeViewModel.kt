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

package cn.enaium.compencil.koin.compose.viewmodel

import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import org.koin.core.Koin
import org.koin.core.component.KoinScopeComponent
import org.koin.core.component.getScopeId
import org.koin.core.component.getScopeName
import org.koin.core.module.Module
import org.koin.core.option.hasViewModelScopeFactory
import org.koin.core.qualifier.TypeQualifier
import org.koin.core.scope.Scope
import org.koin.core.scope.ScopeID
import org.koin.dsl.ScopeDSL
import org.koin.mp.KoinPlatformTools

/** Qualifier used by Koin's view-model-scoped definitions. */
val ViewModelScopeArchetype: TypeQualifier = TypeQualifier(ViewModel::class)

/**
 * A [ViewModel] that owns a Koin scope tied to the ViewModel lifecycle.
 */
abstract class ScopeViewModel : ViewModel(), KoinScopeComponent {

    private var scopeReady = false

    override val scope: Scope = viewModelScope().also { scopeReady = true }

    override fun getKoin(): Koin = scope.getKoin()

    internal fun resolveKoinForViewModelScope(): Koin =
        CurrentViewModelKoin.get()
            ?: if (scopeReady) scope.getKoin() else KoinPlatformTools.defaultContext().get()

    /** Kept for source compatibility with Koin 4.2.x. */
    @Deprecated("Not used anymore. Now close scope automatically with ViewModelScopeAutoCloseable")
    open fun onCloseScope() {}
}

/**
 * Creates a Koin scope bound to this ViewModel and registers cleanup with the
 * ViewModel's closeables.
 */
fun KoinScopeComponent.viewModelScope(): Scope {
    if (this !is ViewModel) {
        error("$this should implement ViewModel() class")
    }
    val koin = if (this is ScopeViewModel) {
        resolveKoinForViewModelScope()
    } else {
        CurrentViewModelKoin.get() ?: getKoin()
    }
    if (koin.optionRegistry.hasViewModelScopeFactory()) {
        koin.logger.warn(
            "${this::class} is using viewModelScope() while you are using " +
                "viewModelScopeFactory() option. Remove viewModelScope() usage to use " +
                "ViewModel constructor injection with automatic scope creation.",
        )
    }
    val vmScope = koin.createScope(
        scopeId = getScopeId(),
        qualifier = getScopeName(),
        source = this,
        scopeArchetype = ViewModelScopeArchetype,
    )
    CurrentViewModelKoin.registerScope(vmScope)
    addCloseable(ViewModelScopeAutoCloseable(vmScope.id, koin))
    return vmScope
}

/** Declares a Koin scope section used for [ViewModelScopeArchetype] definitions. */
fun Module.viewModelScope(scopeSet: ScopeDSL.() -> Unit) {
    ScopeDSL(ViewModelScopeArchetype, this).apply(scopeSet)
}

/** Closes a ViewModel-owned Koin scope when its ViewModel is cleared. */
class ViewModelScopeAutoCloseable(
    val scopeId: ScopeID,
    val koin: Koin,
) : AutoCloseable {

    override fun close() {
        koin.getScopeOrNull(scopeId)?.takeIf { !it.closed }?.close()
    }
}
