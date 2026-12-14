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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ViewModelProviderTest {

    @Test
    fun providerReturnsTheSameInstanceAndClearsItWithTheOwner() {
        val owner = ViewModelStoreOwnerImpl()
        val factory = viewModelFactory(CountingViewModel::class) { CountingViewModel() }
        val first = ViewModelProvider.create(owner, factory)[CountingViewModel::class]
        val second = ViewModelProvider.create(owner, factory)[CountingViewModel::class]

        assertSame(first, second)
        assertFalse(first.cleared)

        owner.clear()
        assertTrue(first.cleared)
    }

    @Test
    fun keysSeparateInstancesAndFactoryReceivesExtras() {
        val owner = ViewModelStoreOwnerImpl()
        val numberKey = object : CreationExtras.Key<Int> {}
        val extras = MutableCreationExtras()
        extras[numberKey] = 7
        val factory = viewModelFactory(ValueViewModel::class) {
            ValueViewModel(this[numberKey] ?: 0)
        }
        val provider = ViewModelProvider.create(owner, factory, extras)

        val first = provider["first", ValueViewModel::class]
        val sameFirst = provider["first", ValueViewModel::class]
        val second = provider["second", ValueViewModel::class]

        assertSame(first, sameFirst)
        assertNotSame(first, second)
        assertEquals(7, first.value)
        assertEquals(2, owner.viewModelStore.keys().size)
    }

    @Test
    fun ownerCanSupplyTheDefaultFactoryAndExtras() {
        val owner = DefaultFactoryOwner()
        val first = ViewModelProvider.create(owner)[ValueViewModel::class]
        val second = ViewModelProvider.create(owner)[ValueViewModel::class]

        assertSame(first, second)
        assertEquals(11, first.value)
    }

    @Test
    fun factoryReceivesTheRegistrationKey() {
        val owner = ViewModelStoreOwnerImpl()
        var observedKey: String? = null
        val factory = viewModelFactory(KeyAwareViewModel::class) {
            observedKey = this[ViewModelProvider.VIEW_MODEL_KEY]
            KeyAwareViewModel()
        }

        ViewModelProvider.create(owner, factory)["custom", KeyAwareViewModel::class]

        assertEquals("custom", observedKey)
    }

    @Test
    fun closeablesAreReleasedInKeyedConstructorUnkeyedOrder() {
        val events = mutableListOf<String>()
        val viewModel = CloseableViewModel(
            events,
            AutoCloseable { events += "constructor" },
            AutoCloseable { events += "constructor-2" },
        )
        viewModel.addCloseable("first", AutoCloseable { events += "keyed" })
        viewModel.addCloseable(AutoCloseable { events += "unkeyed" })
        assertTrue(viewModel.getCloseable<AutoCloseable>("first") != null)

        viewModel.clear()

        assertEquals(
            listOf("keyed", "constructor", "constructor-2", "unkeyed", "onCleared"),
            events,
        )
    }

    @Test
    fun replacingAndClearingAStoreCloseViewModels() {
        val owner = ViewModelStoreOwnerImpl()
        val first = CountingViewModel()
        owner.viewModelStore.put("same", first)

        val second = CountingViewModel()
        owner.viewModelStore.put("same", second)
        assertTrue(first.cleared)

        owner.clear()
        assertTrue(second.cleared)
    }

    @Test
    fun clearCancelsViewModelScopeAndClosesCloseables() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val viewModel = ScopedViewModel(scope)
        var closeableClosed = 0
        viewModel.addCloseable(AutoCloseable { closeableClosed++ })
        val job = viewModel.viewModelScope.launch { awaitCancellation() }

        val owner = ViewModelStoreOwnerImpl()
        owner.viewModelStore.put("scoped", viewModel)
        owner.clear()

        assertTrue(job.isCancelled)
        assertEquals(1, closeableClosed)
        assertTrue(viewModel.cleared)
    }

    private class CountingViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }

    private class ValueViewModel(val value: Int) : ViewModel()

    private class KeyAwareViewModel : ViewModel()

    private class CloseableViewModel(
        private val events: MutableList<String>,
        vararg closeables: AutoCloseable,
    ) : ViewModel(*closeables) {
        override fun onCleared() {
            events += "onCleared"
        }
    }

    private class ScopedViewModel(
        viewModelScope: CoroutineScope,
    ) : ViewModel(viewModelScope) {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }

    private class DefaultFactoryOwner :
        ViewModelStoreOwner,
        HasDefaultViewModelProviderFactory {
        override val viewModelStore = ViewModelStore()
        override val defaultViewModelProviderFactory: ViewModelProvider.Factory =
            viewModelFactory(ValueViewModel::class) { ValueViewModel(11) }
    }
}
