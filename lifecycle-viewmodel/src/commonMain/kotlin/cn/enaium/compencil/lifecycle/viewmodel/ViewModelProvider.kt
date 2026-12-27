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

import kotlin.jvm.JvmOverloads
import kotlin.reflect.KClass

/**
 * Creates and retains one ViewModel per store key.
 *
 * Use [create] instead of constructing a provider directly; the provider
 * itself is cheap and ViewModel identity comes from [ViewModelStore].
 */
class ViewModelProvider @JvmOverloads constructor(
    private val store: ViewModelStore,
    private val factory: Factory = DefaultViewModelProviderFactory,
    private val defaultExtras: CreationExtras = CreationExtras.Empty,
) {

    /** Returns the existing ViewModel for [modelClass] or creates it. */
    operator fun <T : ViewModel> get(modelClass: KClass<T>): T =
        get(defaultKey(modelClass), modelClass)

    /**
     * Returns the existing ViewModel for [key] and [modelClass], or creates it
     * through the provider's factory.
     */
    @Suppress("UNCHECKED_CAST")
    operator fun <T : ViewModel> get(key: String, modelClass: KClass<T>): T {
        val existing = store[key]
        if (existing != null) {
            require(modelClass.isInstance(existing)) {
                "The ViewModel for key '$key' is ${existing::class}, not $modelClass."
            }
            (factory as? OnRequeryFactory)?.onRequery(existing)
            return existing as T
        }
        val created = store.getOrPut(key) {
            val extras = MutableCreationExtras(defaultExtras).apply {
                this[VIEW_MODEL_KEY] = key
            }
            factory.create(modelClass, extras).also { viewModel ->
                require(modelClass.isInstance(viewModel)) {
                    "Factory returned ${viewModel::class} for requested $modelClass."
                }
            }
        }
        return created as T
    }

    companion object {
        /**
         * CreationExtras key holding the key used to register the ViewModel.
         * Factories can use it to disambiguate multiple instances of the same
         * class.
         */
        val VIEW_MODEL_KEY: CreationExtras.Key<String> = CreationExtras.Key()

        /** Creates a provider bound to [owner]. */
        fun create(
            owner: ViewModelStoreOwner,
            factory: Factory = owner.defaultViewModelProviderFactory,
            extras: CreationExtras = owner.defaultViewModelCreationExtras,
        ): ViewModelProvider {
            val resolvedFactory = if (
                factory === DefaultViewModelProviderFactory &&
                SAVED_STATE_REGISTRY_OWNER_KEY in extras
            ) {
                SavedStateViewModelFactory()
            } else {
                factory
            }
            return ViewModelProvider(owner.viewModelStore, resolvedFactory, extras)
        }

        /** Creates a provider bound to [store]. */
        fun create(
            store: ViewModelStore,
            factory: Factory = DefaultViewModelProviderFactory,
            extras: CreationExtras = CreationExtras.Empty,
        ): ViewModelProvider = ViewModelProvider(store, factory, extras)

        private fun defaultKey(modelClass: KClass<*>): String {
            val name = canonicalNameOf(modelClass) ?: modelClass.toString()
            return "cn.enaium.compencil.lifecycle.ViewModelProvider.DefaultKey:$name"
        }
    }

    /** Base class for factories notified when an existing instance is requeried. */
    open class OnRequeryFactory {
        open fun onRequery(viewModel: ViewModel) {}
    }

    /**
     * A factory that creates no-argument ViewModels through the platform
     * default factory.
     */
    open class NewInstanceFactory : Factory {
        override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T =
            DefaultViewModelProviderFactory.create(modelClass, extras)

        companion object {
            /** Singleton instance of [NewInstanceFactory]. */
            val instance: NewInstanceFactory = NewInstanceFactory()
        }
    }

    /** Creates ViewModels. Implementations may inspect [CreationExtras]. */
    interface Factory {
        fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T

        /** Compatibility overload for factories that ignore creation extras. */
        fun <T : ViewModel> create(modelClass: KClass<T>): T =
            create(modelClass, CreationExtras.Empty)
    }
}

/** Returns or creates the ViewModel for [VM] using this provider. */
inline fun <reified VM : ViewModel> ViewModelProvider.get(): VM = get(VM::class)
