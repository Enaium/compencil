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

import cn.enaium.compencil.lifecycle.viewmodel.CreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.DEFAULT_ARGS_KEY
import cn.enaium.compencil.lifecycle.viewmodel.MutableCreationExtras
import cn.enaium.compencil.lifecycle.viewmodel.SAVED_STATE_REGISTRY_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.VIEW_MODEL_STORE_OWNER_KEY
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner

/** Source-compatible name for Koin's ViewModel parameters holder. */
typealias AndroidParametersHolder = KoinParametersHolder

/** Produces saved state for a ViewModel handle. */
typealias SavedStateDefinition = () -> SavedState

/** Returns an empty saved state definition. */
fun emptyState(): SavedStateDefinition = { emptyMap() }

/**
 * Converts saved state into [CreationExtras] for a ViewModel store owner when
 * the state is non-empty and the owner also owns a saved-state registry.
 */
fun SavedState.toExtras(viewModelStoreOwner: ViewModelStoreOwner): CreationExtras? {
    if (isEmpty()) return null
    return runCatching {
        MutableCreationExtras().also { extras ->
            extras[DEFAULT_ARGS_KEY] = this
            extras[VIEW_MODEL_STORE_OWNER_KEY] = viewModelStoreOwner
            extras[SAVED_STATE_REGISTRY_OWNER_KEY] =
                viewModelStoreOwner as SavedStateRegistryOwner
        }
    }.getOrNull()
}
