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

import kotlin.jvm.JvmName
import kotlin.reflect.KClass

/** DSL marker for [viewModelFactory]. */
@DslMarker
annotation class ViewModelFactoryDsl

/** A single ViewModel initializer registered in an [InitializerViewModelFactory]. */
class ViewModelInitializer<T : ViewModel>(
    internal val clazz: KClass<T>,
    internal val initializer: CreationExtras.() -> T,
)

/** DSL for constructing a new [ViewModelProvider.Factory]. */
@ViewModelFactoryDsl
class InitializerViewModelFactoryBuilder {

    private val initializers = mutableMapOf<KClass<*>, ViewModelInitializer<*>>()

    /** Registers [initializer] for [clazz]. */
    fun <T : ViewModel> addInitializer(
        clazz: KClass<T>,
        initializer: CreationExtras.() -> T,
    ) {
        require(clazz !in initializers) {
            "An initializer with the same clazz has already been added: $clazz."
        }
        initializers[clazz] = ViewModelInitializer(clazz, initializer)
    }

    /** Builds a factory from the registered initializers. */
    fun build(): ViewModelProvider.Factory =
        InitializerViewModelFactory(*initializers.values.toTypedArray())
}

/** Registers an initializer for [VM]. */
inline fun <reified VM : ViewModel> InitializerViewModelFactoryBuilder.initializer(
    noinline initializer: CreationExtras.() -> VM,
) {
    addInitializer(VM::class, initializer)
}

/** Builds a factory from a set of initializers. */
inline fun viewModelFactory(
    builder: InitializerViewModelFactoryBuilder.() -> Unit,
): ViewModelProvider.Factory = InitializerViewModelFactoryBuilder().apply(builder).build()

/** Factory backed by a set of ViewModel initializers. */
internal class InitializerViewModelFactory(
    vararg initializers: ViewModelInitializer<*>,
) : ViewModelProvider.Factory {

    private val initializers = initializers.toList()

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val initializer = initializers.firstOrNull { it.clazz == modelClass }
            ?: error("No initializer set for given class $modelClass.")
        return initializer.initializer(extras) as T
    }
}

/** Convenience factory for a single ViewModel class. */
fun <T : ViewModel> viewModelFactory(
    modelClass: KClass<T>,
    initializer: CreationExtras.() -> T,
): ViewModelProvider.Factory = viewModelFactory {
    addInitializer(modelClass, initializer)
}

/** Convenience factory for a single reified ViewModel class. */
@JvmName("viewModelFactoryForType")
inline fun <reified T : ViewModel> viewModelFactory(
    noinline initializer: CreationExtras.() -> T,
): ViewModelProvider.Factory = viewModelFactory(T::class, initializer)
