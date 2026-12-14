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

import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SavedStateViewModelFactoryJvmTest {

    @Test
    fun scopedSavedOwnerUsesSavedStateFactoryByDefault() {
        val provider = ViewModelStoreProvider(parentOwner = ViewModelStoreOwnerImpl())
        val owner = provider.getOrCreateOwner("scoped", TestRegistryOwner())

        val viewModel = ViewModelProvider.create(owner)[WithHandleViewModel::class]

        assertTrue(viewModel.handle.contains("count").not())
    }

    @Test
    fun factoryInjectsSavedStateHandle() {
        val handle = SavedStateHandle(mapOf("count" to 4))
        val extras = MutableCreationExtras().apply {
            this[SavedStateHandleSupport.SAVED_STATE_HANDLE_KEY] = handle
        }

        val viewModel = SavedStateViewModelFactory().create(WithHandleViewModel::class, extras)

        assertSame(handle, viewModel.handle)
    }

    class WithHandleViewModel(val handle: SavedStateHandle) : ViewModel()

    private class TestRegistryOwner : SavedStateRegistryOwner {
        override val lifecycle = MutableLifecycleOwner().lifecycle
        override val savedStateRegistry = SavedStateRegistry()
    }
}

class SavedStateViewModelFactoryNoHandleJvmTest {
    @Test
    fun noArgViewModelDoesNotCreateOrRegisterSavedStateHandle() {
        val owner = TestRegistryOwner()
        val extras = MutableCreationExtras().apply {
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = owner
            this[VIEW_MODEL_STORE_OWNER_KEY] = ViewModelStoreOwnerImpl()
            this[ViewModelProvider.VIEW_MODEL_KEY] = "no-handle"
        }

        SavedStateViewModelFactory().create(NoHandleViewModel::class, extras)

        assertTrue(owner.savedStateRegistry.performSave().isEmpty())
    }

    class NoHandleViewModel : ViewModel()

    private class TestRegistryOwner : SavedStateRegistryOwner {
        override val lifecycle = MutableLifecycleOwner().lifecycle
        override val savedStateRegistry = SavedStateRegistry()
    }
}
