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
import cn.enaium.compencil.lifecycle.MutableLifecycleOwner
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedStateRegistryTest {

    @Test
    fun handleStateRoundTripsThroughRegistry() {
        val firstOwner = TestRegistryOwner()
        val storeOwner = ViewModelStoreOwnerImpl()
        val extras = MutableCreationExtras().apply {
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = firstOwner
            this[VIEW_MODEL_STORE_OWNER_KEY] = storeOwner
            this[ViewModelProvider.VIEW_MODEL_KEY] = "saved"
        }

        val handle = extras.createSavedStateHandle()
        handle["count"] = 5
        val saved = firstOwner.savedStateRegistry.performSave()

        val secondOwner = TestRegistryOwner().apply { savedStateRegistry.restore(saved) }
        val restoredStoreOwner = ViewModelStoreOwnerImpl()
        val restoredExtras = MutableCreationExtras().apply {
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = secondOwner
            this[VIEW_MODEL_STORE_OWNER_KEY] = restoredStoreOwner
            this[ViewModelProvider.VIEW_MODEL_KEY] = "saved"
        }

        assertEquals(5, restoredExtras.createSavedStateHandle().get<Int>("count"))
    }

    @Test
    fun controllerAttachesRestoresAndSavesHostState() {
        val owner = TestRegistryOwner()
        val controller = SavedStateRegistryController.create(owner)
        controller.performAttach()
        kotlin.test.assertFalse(owner.savedStateRegistry.isRestored)
        controller.performRestore(mapOf("nested" to mapOf("value" to 7)))
        kotlin.test.assertTrue(owner.savedStateRegistry.isRestored)

        val saved = mutableMapOf<String, Any?>()
        controller.performSave(saved)
        assertEquals(mapOf<String, Any?>("nested" to mapOf<String, Any?>("value" to 7)), saved)

        assertEquals(mapOf("value" to 7), owner.savedStateRegistry.consumeRestoredStateForKey("nested"))
    }

    @Test
    fun controllerRegistrationIsSharedPerRegistryOwner() {
        val registryOwner = TestRegistryOwner()
        val first = SavedStateHandleController.getOrCreate(
            registryOwner,
            ViewModelStoreOwnerImpl(),
        )
        val second = SavedStateHandleController.getOrCreate(
            registryOwner,
            ViewModelStoreOwnerImpl(),
        )
        kotlin.test.assertSame(first, second)
    }

    @Test
    fun defaultArgsAreAppliedToHandles() {
        val extras = MutableCreationExtras().apply {
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = TestRegistryOwner()
            this[VIEW_MODEL_STORE_OWNER_KEY] = ViewModelStoreOwnerImpl()
            this[ViewModelProvider.VIEW_MODEL_KEY] = "defaults"
            this[DEFAULT_ARGS_KEY] = mapOf("default" to 7)
        }

        assertEquals(7, extras.createSavedStateHandle().get<Int>("default"))
    }

    @Test
    fun clearingTheStoreEvictsCachedHandles() {
        val storeOwner = ViewModelStoreOwnerImpl()
        val registryOwner = TestRegistryOwner()
        val extras = MutableCreationExtras().apply {
            this[SAVED_STATE_REGISTRY_OWNER_KEY] = registryOwner
            this[VIEW_MODEL_STORE_OWNER_KEY] = storeOwner
            this[ViewModelProvider.VIEW_MODEL_KEY] = "destination"
        }
        val first = extras.createSavedStateHandle()
        first["count"] = 5

        storeOwner.clear()

        val second = extras.createSavedStateHandle()
        assertEquals(null, second.get<Int>("count"))
    }

    @Test
    fun providersCanChangeRegistryDuringSave() {
        val registry = SavedStateRegistry()
        registry.registerSavedStateProvider("outer") {
            registry.registerSavedStateProvider("inner") { mapOf("value" to 2) }
            mapOf("value" to 1)
        }

        val first = registry.performSave()
        assertEquals(mapOf("value" to 1), first["outer"])

        val second = registry.performSave()
        assertEquals(mapOf("value" to 1), second["outer"])
        assertEquals(mapOf("value" to 2), second["inner"])
    }

    private class TestRegistryOwner : SavedStateRegistryOwner {
        override val lifecycle: Lifecycle = MutableLifecycleOwner().lifecycle
        override val savedStateRegistry = SavedStateRegistry()
    }
}
