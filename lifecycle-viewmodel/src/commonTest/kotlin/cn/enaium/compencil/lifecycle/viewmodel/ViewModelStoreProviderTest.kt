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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ViewModelStoreProviderTest {

    @Test
    fun tokensDeferClearingAnOwner() {
        val parent = ViewModelStoreOwnerImpl()
        val provider = ViewModelStoreProvider(parentOwner = parent)
        val owner = provider.getOrCreateOwner("content")
        val viewModel = ViewModelProvider.create(
            owner,
            viewModelFactory(ScopedViewModel::class) { ScopedViewModel() },
        )[ScopedViewModel::class]
        val token = provider.acquireToken("content")

        provider.clearKey("content")
        assertFalse(viewModel.cleared)

        token.close()
        assertTrue(viewModel.cleared)
    }

    @Test
    fun deferredClearIsSharedBetweenProviders() {
        val parent = ViewModelStoreOwnerImpl()
        val providerA = ViewModelStoreProvider(parentOwner = parent, parentKey = "shared")
        val providerB = ViewModelStoreProvider(parentOwner = parent, parentKey = "shared")
        val owner = providerA.getOrCreateOwner("content")
        val viewModel = ViewModelProvider.create(
            owner,
            viewModelFactory(ScopedViewModel::class) { ScopedViewModel() },
        )["viewModel", ScopedViewModel::class]
        val marker = providerB.acquireToken(ViewModelStoreProvider.ProviderMarkerKey)

        providerA.clearAllKeys()
        assertFalse(viewModel.cleared)

        marker.close()
        assertTrue(viewModel.cleared)
    }

    @Test
    fun parentClearDefersStoresWithActiveTokens() {
        val parent = ViewModelStoreOwnerImpl()
        val provider = ViewModelStoreProvider(parentOwner = parent)
        val owner = provider.getOrCreateOwner("content")
        val viewModel = ViewModelProvider.create(
            owner,
            viewModelFactory(ScopedViewModel::class) { ScopedViewModel() },
        )["viewModel", ScopedViewModel::class]
        val token = provider.acquireToken("content")

        parent.clear()
        assertFalse(viewModel.cleared)

        token.close()
        assertTrue(viewModel.cleared)
    }

    @Test
    fun providerMarkerDefersClearAll() {
        val provider = ViewModelStoreProvider(parentOwner = null)
        val owner = provider.getOrCreateOwner("content")
        val viewModel = ViewModelProvider.create(
            owner,
            viewModelFactory(ScopedViewModel::class) { ScopedViewModel() },
        )[ScopedViewModel::class]
        val marker = provider.acquireToken(ViewModelStoreProvider.ProviderMarkerKey)

        provider.clearAllKeys()
        assertFalse(viewModel.cleared)

        marker.close()
        assertTrue(viewModel.cleared)
    }

    @Test
    fun referenceTokenCloseIsIdempotent() {
        val provider = ViewModelStoreProvider(parentOwner = null)
        val owner = provider.getOrCreateOwner("content")
        val viewModel = ViewModelProvider.create(
            owner,
            viewModelFactory(ScopedViewModel::class) { ScopedViewModel() },
        )[ScopedViewModel::class]
        val token = provider.acquireToken("content")
        token.close()
        token.close()

        assertFalse(viewModel.cleared)
    }

    @Test
    fun childOwnerMergesDefaultArgsWithParentExtras() {
        val parent = ViewModelStoreOwner(
            viewModelStore = ViewModelStore(),
            defaultArgs = mapOf("parent" to 1),
        )
        val provider = ViewModelStoreProvider(parentOwner = parent)
        val owner = provider.getOrCreateOwner("content", defaultArgs = mapOf("child" to 2))
        val extras = (owner as HasDefaultViewModelProviderFactory).defaultViewModelCreationExtras
        assertEquals(mapOf("parent" to 1, "child" to 2), extras[DEFAULT_ARGS_KEY])
    }

    @Test
    fun childrenUseDistinctStores() {
        val provider = ViewModelStoreProvider(parentOwner = null)
        val first = provider.getOrCreateOwner("first")
        val second = provider.getOrCreateOwner("second")

        assertNotSame(first.viewModelStore, second.viewModelStore)
        assertSame(first.viewModelStore, provider.getOrCreateOwner("first").viewModelStore)
    }

    private class ScopedViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }
}
