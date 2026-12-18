/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.lifecycle.viewmodel

import cn.enaium.compencil.lifecycle.Lifecycle
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

/** Creates a ViewModelStoreOwner with a store, factory, and creation extras. */
@JvmName("create")
@JvmOverloads
fun ViewModelStoreOwner(
    viewModelStore: ViewModelStore,
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = CreationExtras.Empty,
    defaultFactory: ViewModelProvider.Factory = SavedStateViewModelFactory(),
): ViewModelStoreOwner = object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
    private val owner: ViewModelStoreOwner = this

    override val viewModelStore: ViewModelStore get() = viewModelStore

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = defaultFactory

    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras(defaultCreationExtras).also { extras ->
            extras[DEFAULT_ARGS_KEY] = mergeSavedState(extras[DEFAULT_ARGS_KEY], defaultArgs)
            extras[VIEW_MODEL_STORE_OWNER_KEY] = owner
        }
}

/** Creates a ViewModelStoreOwner backed by a SavedStateRegistryOwner. */
@JvmName("create")
@JvmOverloads
fun ViewModelStoreOwner(
    viewModelStore: ViewModelStore,
    savedStateRegistryOwner: SavedStateRegistryOwner,
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = CreationExtras.Empty,
    defaultFactory: ViewModelProvider.Factory = SavedStateViewModelFactory(),
): ViewModelStoreOwner = ViewModelStoreOwner(
    viewModelStore = viewModelStore,
    savedStateRegistry = savedStateRegistryOwner.savedStateRegistry,
    lifecycle = savedStateRegistryOwner.lifecycle,
    defaultArgs = defaultArgs,
    defaultCreationExtras = defaultCreationExtras,
    defaultFactory = defaultFactory,
)

/** Creates a ViewModelStoreOwner backed by an explicit registry and lifecycle. */
@JvmName("create")
@JvmOverloads
fun ViewModelStoreOwner(
    viewModelStore: ViewModelStore,
    savedStateRegistry: SavedStateRegistry,
    lifecycle: Lifecycle,
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = CreationExtras.Empty,
    defaultFactory: ViewModelProvider.Factory = SavedStateViewModelFactory(),
): ViewModelStoreOwner = object :
    ViewModelStoreOwner,
    HasDefaultViewModelProviderFactory,
    SavedStateRegistryOwner {

    private val owner: ViewModelStoreOwner = this
    private val registryOwner: SavedStateRegistryOwner = this

    override val viewModelStore: ViewModelStore get() = viewModelStore

    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistry

    override val lifecycle: Lifecycle get() = lifecycle

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = defaultFactory

    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras(defaultCreationExtras).also { extras ->
            extras[DEFAULT_ARGS_KEY] = mergeSavedState(extras[DEFAULT_ARGS_KEY], defaultArgs)
            extras[SAVED_STATE_REGISTRY_OWNER_KEY] = registryOwner
            extras[VIEW_MODEL_STORE_OWNER_KEY] = owner
        }

}

internal fun mergeSavedState(existing: SavedState?, defaults: SavedState): SavedState {
    if (existing == null) return defaults
    if (defaults.isEmpty()) return existing
    return LinkedHashMap<String, Any?>(existing).apply { putAll(defaults) }
}
