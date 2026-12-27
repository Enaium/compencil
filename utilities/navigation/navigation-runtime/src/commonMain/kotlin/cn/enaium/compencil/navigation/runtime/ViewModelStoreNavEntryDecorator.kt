/*
 * Copyright © 2025 The Android Open Source Project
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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.lifecycle.Lifecycle
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.LocalSavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.LocalViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateProvider
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistry
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreProvider
import cn.enaium.compencil.lifecycle.viewmodel.rememberViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.rememberViewModelStoreProvider
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.remember

/**
 * Remembers a [NavEntryDecorator] that gives every composed [NavEntry] its
 * own [ViewModelStoreProvider] store and, when a host registry is available,
 * its own [SavedStateRegistry].
 *
 * The store is keyed by [NavEntry.contentKey] and is cleared by [onPop] when
 * the entry leaves the back stack. Nested viewModel() calls resolve the
 * per-entry owner through [LocalViewModelStoreOwner].
 */
@Composable
fun <T : Any> rememberViewModelStoreNavEntryDecorator(
    parentViewModelStoreOwner: ViewModelStoreOwner? = LocalViewModelStoreOwner.current,
    savedStateRegistryOwner: SavedStateRegistryOwner? = LocalSavedStateRegistryOwner.current,
): ViewModelStoreNavEntryDecorator<T> {
    val provider = rememberViewModelStoreProvider(parent = parentViewModelStoreOwner)
    val savedStateHost = remember(savedStateRegistryOwner) {
        savedStateRegistryOwner?.let(::EntrySavedStateHost)
    }
    DisposableEffect(savedStateHost) {
        onDispose { savedStateHost?.clear() }
    }
    return remember(provider, savedStateHost) {
        ViewModelStoreNavEntryDecorator(provider, savedStateHost)
    }
}

/**
 * A [NavEntryDecorator] that scopes a [ViewModelStoreProvider] and saved state
 * registry to each entry's [NavEntry.contentKey].
 */
class ViewModelStoreNavEntryDecorator<T : Any> internal constructor(
    private val provider: ViewModelStoreProvider,
    private val savedStateHost: EntrySavedStateHost?,
) : NavEntryDecorator<T>(
    onPop = { key ->
        provider.clearKey(key)
        savedStateHost?.remove(key)
    },
    decorate = { entry ->
        val registryOwner = savedStateHost?.ownerFor(
            entry.contentKey,
            LocalLifecycleOwner.current.lifecycle,
        )
        val owner = rememberViewModelStoreOwner(
            key = entry.contentKey,
            provider = provider,
            savedStateRegistryOwner = registryOwner,
        )
        if (registryOwner != null) {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalSavedStateRegistryOwner provides registryOwner,
            ) {
                entry.Content()
            }
        } else {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                entry.Content()
            }
        }
    },
)

/**
 * Keeps per-entry saved-state registries attached to the host registry. The
 * host provider stores a nested map under a stable entry-state key so process
 * restoration can rebuild each entry's [SavedStateRegistry] independently.
 */
internal class EntrySavedStateHost(
    private val hostOwner: SavedStateRegistryOwner,
) {

    private val owners = LinkedHashMap<Any, EntrySavedStateRegistryOwner>()
    private val keys = LinkedHashMap<Any, String>()

    fun ownerFor(key: Any, lifecycle: Lifecycle): SavedStateRegistryOwner {
        owners[key]?.let { owner ->
            owner.lifecycle = lifecycle
            return owner
        }
        val stateKey = hostKey(key)
        keys[key] = stateKey
        val registry = SavedStateRegistry()
        hostOwner.savedStateRegistry.consumeRestoredStateForKey(stateKey)?.let(registry::restore)
        hostOwner.savedStateRegistry.registerSavedStateProvider(
            stateKey,
            SavedStateProvider { registry.performSave() },
        )
        return EntrySavedStateRegistryOwner(lifecycle, registry).also { owners[key] = it }
    }

    fun remove(key: Any) {
        owners.remove(key)
        val stateKey = keys.remove(key) ?: hostKey(key)
        hostOwner.savedStateRegistry.unregisterSavedStateProvider(stateKey)
        hostOwner.savedStateRegistry.consumeRestoredStateForKey(stateKey)
    }

    fun clear() {
        val stateKeys = keys.values.toList()
        owners.clear()
        keys.clear()
        for (stateKey in stateKeys) {
            hostOwner.savedStateRegistry.unregisterSavedStateProvider(stateKey)
            hostOwner.savedStateRegistry.consumeRestoredStateForKey(stateKey)
        }
    }

    private fun hostKey(key: Any): String =
        "cn.enaium.compencil.navigation.viewmodel:$key"
}

private class EntrySavedStateRegistryOwner(
    lifecycle: Lifecycle,
    override val savedStateRegistry: SavedStateRegistry,
) : SavedStateRegistryOwner {
    override var lifecycle: Lifecycle = lifecycle
}
