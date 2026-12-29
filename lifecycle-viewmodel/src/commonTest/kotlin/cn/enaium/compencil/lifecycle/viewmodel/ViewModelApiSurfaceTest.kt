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

import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class ViewModelApiSurfaceTest {

    @Test
    fun androidxStyleProviderFactoryAndLazySurfaceCompilesAndWorks() {
        val owner = ViewModelStoreOwnerImpl()
        val extraKey = CreationExtras.Key<String>()
        val extras = CreationExtras { this[extraKey] = "value" }
        val factory = viewModelFactory {
            initializer<ApiViewModel> {
                ApiViewModel(this[extraKey] ?: "missing")
            }
        }

        val provider = ViewModelProvider.create(owner, factory, extras)
        val first = provider[ApiViewModel::class]
        val second = provider.get<ApiViewModel>()
        assertSame(first, second)
        assertEquals("value", first.value)

        val lazyViewModel = ViewModelLazy(
            viewModelClass = ApiViewModel::class,
            storeProducer = { owner.viewModelStore },
            factoryProducer = { factory },
            extrasProducer = { extras },
        )
        assertSame(first, lazyViewModel.value)

        val closeable = AutoCloseable {}
        first.addCloseable("resource", closeable)
        assertSame(closeable, first.getCloseable<AutoCloseable>("resource"))
    }

    @Test
    fun publicProviderConstructorUsesSuppliedFactory() {
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(
                modelClass: KClass<T>,
                extras: CreationExtras,
            ): T = NoArgViewModel() as T
        }
        val store = ViewModelStore()
        val provider = ViewModelProvider(store, factory)
        val first = provider[NoArgViewModel::class]
        val second = provider[NoArgViewModel::class]
        assertSame(first, second)
        store.clear()
    }

    @Test
    fun onRequeryFactoryReceivesExistingViewModel() {
        var requeried: ViewModel? = null
        val factory = object : ViewModelProvider.OnRequeryFactory(), ViewModelProvider.Factory {
            override fun <T : ViewModel> create(
                modelClass: KClass<T>,
                extras: CreationExtras,
            ): T = NoArgViewModel() as T

            override fun onRequery(viewModel: ViewModel) {
                requeried = viewModel
            }
        }
        val store = ViewModelStore()
        val provider = ViewModelProvider(store, factory)
        val first = provider[NoArgViewModel::class]
        assertNull(requeried)
        val second = provider[NoArgViewModel::class]
        assertSame(first, second)
        assertSame(first, requeried)
        store.clear()
    }

    @Test
    fun factoryOptionalOverloadUsesEmptyExtras() {
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(
                modelClass: KClass<T>,
                extras: CreationExtras,
            ): T = ApiViewModel("default") as T
        }
        val result = factory.create(ApiViewModel::class)
        assertEquals("default", result.value)
    }

    private class ApiViewModel(val value: String) : ViewModel()
    private class NoArgViewModel : ViewModel()
}
