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

import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.currentCompositeKeyHashCode
import cn.enaium.compencil.runtime.ProvidedValue
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import kotlin.reflect.KClass

/** The CompositionLocal containing the current [ViewModelStoreOwner]. */
object LocalViewModelStoreOwner {

    private val local = cn.enaium.compencil.runtime.compositionLocalWithHostDefaultOf(
        ViewModelStoreOwnerHostDefaultKey,
    )

    /** Returns the current owner, or null when none was provided. */
    val current: ViewModelStoreOwner?
        get() = local.current

    /** Associates an owner with the composition below a provider. */
    infix fun provides(viewModelStoreOwner: ViewModelStoreOwner): ProvidedValue<ViewModelStoreOwner?> =
        local provides viewModelStoreOwner
}

/** Host default key for [LocalViewModelStoreOwner]. */
val ViewModelStoreOwnerHostDefaultKey: cn.enaium.compencil.runtime.HostDefaultKey<ViewModelStoreOwner?> =
    object : cn.enaium.compencil.runtime.HostDefaultKey<ViewModelStoreOwner?> {}

/** The CompositionLocal containing the current [SavedStateRegistryOwner]. */
object LocalSavedStateRegistryOwner {

    private val local = staticCompositionLocalOf<SavedStateRegistryOwner?> { null }

    /** Returns the current registry owner, or null when none was provided. */
    val current: SavedStateRegistryOwner?
        get() = local.current

    /** Associates a registry owner with the composition below a provider. */
    infix fun provides(
        savedStateRegistryOwner: SavedStateRegistryOwner,
    ): ProvidedValue<SavedStateRegistryOwner?> = local provides savedStateRegistryOwner
}

/**
 * Remembers a new [ViewModelStoreProvider] linked to [parent]. The provider is
 * cleared when it leaves the composition.
 */
@Composable
fun rememberViewModelStoreProvider(
    parent: ViewModelStoreOwner? = checkNotNull(LocalViewModelStoreOwner.current) {
        "CompositionLocal LocalViewModelStoreOwner not present"
    },
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = parent.defaultViewModelCreationExtras,
    defaultFactory: ViewModelProvider.Factory = parent.defaultViewModelProviderFactory,
): ViewModelStoreProvider {
    val providerKey = currentCompositeKeyHashCode()
    val provider = remember(providerKey, parent, defaultArgs, defaultCreationExtras, defaultFactory) {
        ViewModelStoreProvider(
            parentOwner = parent,
            parentKey = providerKey,
            defaultArgs = defaultArgs,
            defaultCreationExtras = defaultCreationExtras,
            defaultFactory = defaultFactory,
        )
    }
    val lifecycle = LocalLifecycleOwner.current?.lifecycle
    DisposableEffect(provider, lifecycle) {
        val token = provider.acquireToken(ViewModelStoreProvider.ProviderMarkerKey)
        onDispose {
            token.close()
            if (lifecycle == null || lifecycle.currentState.isAtLeast(LifecycleState.CREATED)) {
                provider.clearAllKeys()
            }
        }
    }
    return provider
}

/** Remembers a provider with an explicit key. */
@Composable
fun rememberViewModelStoreProvider(
    key: Any?,
    parent: ViewModelStoreOwner? = checkNotNull(LocalViewModelStoreOwner.current) {
        "CompositionLocal LocalViewModelStoreOwner not present"
    },
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = parent.defaultViewModelCreationExtras,
    defaultFactory: ViewModelProvider.Factory = parent.defaultViewModelProviderFactory,
): ViewModelStoreProvider {
    val provider = remember(key, parent, defaultArgs, defaultCreationExtras, defaultFactory) {
        ViewModelStoreProvider(
            parentOwner = parent,
            parentKey = key,
            defaultArgs = defaultArgs,
            defaultCreationExtras = defaultCreationExtras,
            defaultFactory = defaultFactory,
        )
    }
    val lifecycle = LocalLifecycleOwner.current?.lifecycle
    DisposableEffect(provider, lifecycle) {
        val token = provider.acquireToken(ViewModelStoreProvider.ProviderMarkerKey)
        onDispose {
            token.close()
            if (lifecycle == null || lifecycle.currentState.isAtLeast(LifecycleState.CREATED)) {
                provider.clearAllKeys()
            }
        }
    }
    return provider
}

/**
 * Remembers a [ViewModelStoreOwner] scoped to the current composition. The
 * owner's ViewModels are cleared when the composition leaves.
 */
@Composable
fun rememberViewModelStoreOwner(
    parent: ViewModelStoreOwner? = checkNotNull(LocalViewModelStoreOwner.current) {
        "CompositionLocal LocalViewModelStoreOwner not present"
    },
    savedStateRegistryOwner: SavedStateRegistryOwner? = LocalSavedStateRegistryOwner.current,
    defaultArgs: SavedState = emptyMap(),
    defaultCreationExtras: CreationExtras = parent.defaultViewModelCreationExtras,
    defaultFactory: ViewModelProvider.Factory = parent.defaultViewModelProviderFactory,
): ViewModelStoreOwner {
    val provider = rememberViewModelStoreProvider(
        parent = parent,
        defaultArgs = defaultArgs,
        defaultCreationExtras = defaultCreationExtras,
        defaultFactory = defaultFactory,
    )
    val key = currentCompositeKeyHashCode()
    return rememberViewModelStoreOwner(
        key = key,
        provider = provider,
        savedStateRegistryOwner = savedStateRegistryOwner,
    )
}

/** Remembers an owner from an existing [provider]. */
@Composable
fun rememberViewModelStoreOwner(
    provider: ViewModelStoreProvider,
    savedStateRegistryOwner: SavedStateRegistryOwner? = LocalSavedStateRegistryOwner.current,
): ViewModelStoreOwner {
    val key = currentCompositeKeyHashCode()
    return rememberViewModelStoreOwner(key, provider, savedStateRegistryOwner)
}

/** Remembers an owner with an explicit key. */
@Composable
fun rememberViewModelStoreOwner(
    key: Any?,
    provider: ViewModelStoreProvider,
    savedStateRegistryOwner: SavedStateRegistryOwner? = LocalSavedStateRegistryOwner.current,
): ViewModelStoreOwner {
    val owner = remember(provider, key, savedStateRegistryOwner) {
        provider.getOrCreateOwner(key, savedStateRegistryOwner)
    }
    DisposableEffect(provider, key) {
        val token = provider.acquireToken(key)
        onDispose { token.close() }
    }
    return owner
}

/**
 * Returns the ViewModel scoped to [viewModelStoreOwner] (or the ambient owner).
 *
 * The same owner and key always return the same instance. Without an explicit
 * [factory], the owner's default factory is used.
 */
@Composable
fun <VM : ViewModel> viewModel(
    modelClass: KClass<VM>,
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
    key: String? = null,
    factory: ViewModelProvider.Factory? = null,
    extras: CreationExtras = viewModelStoreOwner.defaultViewModelCreationExtras,
): VM {
    val resolvedFactory = factory ?: viewModelStoreOwner.defaultViewModelProviderFactory
    val provider = ViewModelProvider.create(viewModelStoreOwner, resolvedFactory, extras)
    return if (key != null) {
        provider[key, modelClass]
    } else {
        provider[modelClass]
    }
}

/** Returns the ViewModel for the reified type. */
@Composable
inline fun <reified VM : ViewModel> viewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
    key: String? = null,
    factory: ViewModelProvider.Factory? = null,
    extras: CreationExtras = viewModelStoreOwner.defaultViewModelCreationExtras,
): VM = viewModel(VM::class, viewModelStoreOwner, key, factory, extras)

/**
 * Creates the ambient ViewModel with an explicit initializer.
 */
@Composable
inline fun <reified VM : ViewModel> viewModel(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    },
    key: String? = null,
    noinline initializer: CreationExtras.() -> VM,
): VM = viewModel(
    VM::class,
    viewModelStoreOwner,
    key,
    viewModelFactory { initializer(initializer) },
    viewModelStoreOwner.defaultViewModelCreationExtras,
)
