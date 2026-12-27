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

import cn.enaium.compencil.koin.compose.currentKoinScope
import cn.enaium.compencil.lifecycle.viewmodel.CreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.LocalViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.MutableCreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.SAVED_STATE_REGISTRY_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.VIEW_MODEL_STORE_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelProvider
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStore
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.createSavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.defaultViewModelCreationExtras
import cn.enaium.compencil.runtime.Composable
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.option.hasViewModelScopeFactory
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.parameter.ParametersHolder
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.TypeQualifier
import org.koin.core.scope.Scope
import org.koin.mp.KoinPlatformTools
import org.koin.mp.generateId
import kotlin.reflect.KClass

/**
 * Supplies the creation extras needed by Koin ViewModels, including the
 * registry owner when available.
 */
fun defaultExtras(viewModelStoreOwner: ViewModelStoreOwner): CreationExtras {
    val extras = MutableCreationExtras(viewModelStoreOwner.defaultViewModelCreationExtras)
    extras[VIEW_MODEL_STORE_OWNER_KEY] = viewModelStoreOwner
    if (viewModelStoreOwner is SavedStateRegistryOwner) {
        extras[SAVED_STATE_REGISTRY_OWNER_KEY] = viewModelStoreOwner
    }
    return extras
}

/**
 * Parameters holder that lets [SavedStateHandle] be requested through Koin
 * constructor injection.
 */
class KoinParametersHolder(
    initialValues: ParametersDefinition? = null,
    private val extras: CreationExtras,
) : ParametersHolder(initialValues?.invoke()?.values?.toMutableList() ?: mutableListOf()) {

    override fun <T> elementAt(i: Int, clazz: KClass<*>): T =
        createSavedStateHandleOrElse(clazz) { super.elementAt(i, clazz) }

    override fun <T> getOrNull(clazz: KClass<*>): T? =
        createSavedStateHandleOrElse(clazz) { super.getOrNull(clazz) }

    private inline fun <T> createSavedStateHandleOrElse(
        clazz: KClass<*>,
        block: () -> T,
    ): T {
        if (clazz != SavedStateHandle::class) return block()
        return try {
            extras.createSavedStateHandle() as T
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException(
                "Koin could not create a SavedStateHandle because the ViewModel " +
                    "CreationExtras has no SavedStateRegistryOwner. Use koinViewModel() " +
                    "with a saved-state-aware owner and inject SavedStateHandle directly " +
                    "inside the ViewModel constructor.",
                error,
            )
        }
    }
}

/** Resolves Koin ViewModels through Compencil's [ViewModelProvider]. */
class KoinViewModelFactory(
    private val kClass: KClass<out ViewModel>,
    private val scope: Scope,
    private val qualifier: Qualifier? = null,
    private val params: ParametersDefinition? = null,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val holder = KoinParametersHolder(params, extras)
        val koin = scope.getKoin()
        return CurrentViewModelKoin.withKoin(koin) {
            if (!koin.optionRegistry.hasViewModelScopeFactory()) {
                scope.getWithParameters(kClass, qualifier, holder)
            } else {
                val scopeId = getViewModelScopeId(modelClass)
                val vmScope = koin.createScope(
                    scopeId,
                    TypeQualifier(modelClass),
                    null,
                    ViewModelScopeArchetype,
                )
                try {
                    if (!scope.isRoot) vmScope.linkTo(scope)
                    val viewModel: T = vmScope.getWithParameters(kClass, qualifier, holder)
                    viewModel.addCloseable(ViewModelScopeAutoCloseable(scopeId, koin))
                    viewModel
                } catch (error: Throwable) {
                    if (!vmScope.closed) {
                        try {
                            vmScope.close()
                        } catch (closeError: Throwable) {
                            error.addSuppressed(closeError)
                        }
                    }
                    throw error
                }
            }
        }
    }

    private fun <T : ViewModel> getViewModelScopeId(modelClass: KClass<T>): String =
        "${modelClass.simpleName}-${KoinPlatformTools.generateId()}"
}

/** Resolves a ViewModel from Koin and caches it in [viewModelStore]. */
fun <T : ViewModel> resolveViewModel(
    vmClass: KClass<T>,
    viewModelStore: ViewModelStore,
    key: String? = null,
    extras: CreationExtras,
    qualifier: Qualifier? = null,
    scope: Scope,
    parameters: ParametersDefinition? = null,
): T {
    val factory = KoinViewModelFactory(vmClass, scope, qualifier, parameters)
    val provider = ViewModelProvider.create(viewModelStore, factory, extras)
    val className = KoinPlatformTools.getClassFullNameOrNull(vmClass) ?: vmClass.toString()
    val vmKey = getViewModelKey(qualifier, key, className)
    return if (vmKey != null) provider[vmKey, vmClass] else provider[vmClass]
}

/** Builds a stable ViewModel store key for a qualifier and optional explicit key. */
fun getViewModelKey(
    qualifier: Qualifier? = null,
    key: String? = null,
    className: String? = null,
): String? = when {
    key != null -> key
    qualifier != null -> qualifier.value + (className?.let { "_$it" } ?: "")
    else -> null
}

/** Lazily resolves a Koin ViewModel through [resolveViewModel]. */
fun <T : ViewModel> lazyResolveViewModel(
    vmClass: KClass<T>,
    viewModelStore: () -> ViewModelStore,
    key: String? = null,
    extras: () -> CreationExtras,
    qualifier: Qualifier? = null,
    scope: Scope,
    parameters: (() -> ParametersHolder)? = null,
): Lazy<T> = lazy(LazyThreadSafetyMode.NONE) {
    resolveViewModel(
        vmClass = vmClass,
        viewModelStore = viewModelStore(),
        key = key,
        extras = extras(),
        qualifier = qualifier,
        scope = scope,
        parameters = parameters,
    )
}

/**
 * Resolves a Koin-defined ViewModel scoped to the ambient ViewModel store
 * owner.
 */
@Composable
inline fun <reified T : ViewModel> koinViewModel(
    qualifier: Qualifier? = null,
    viewModelStoreOwner: ViewModelStoreOwner = LocalViewModelStoreOwner.current
        ?: error("No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"),
    key: String? = null,
    extras: CreationExtras = defaultExtras(viewModelStoreOwner),
    scope: Scope = currentKoinScope(),
    noinline parameters: ParametersDefinition? = null,
): T = resolveViewModel(
    vmClass = T::class,
    viewModelStore = viewModelStoreOwner.viewModelStore,
    key = key,
    extras = extras,
    qualifier = qualifier,
    scope = scope,
    parameters = parameters,
)
