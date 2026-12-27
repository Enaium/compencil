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

import cn.enaium.compencil.lifecycle.serialization.SavedStateConfiguration
import cn.enaium.compencil.lifecycle.serialization.saved
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.autoSaver
import cn.enaium.compencil.runtime.mutableStateOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SavedStateHandleTest {

    @Test
    fun valuesRoundTripAndFlowsObserveWrites() = runTest {
        val handle = SavedStateHandle(mapOf("count" to 1))
        val flow = handle.getStateFlow("count", 0)
        assertEquals(1, handle.get<Int>("count"))
        assertEquals(1, flow.first())

        handle["count"] = 2
        assertEquals(2, handle.get<Int>("count"))
        assertEquals(2, handle.getStateFlow("count", 0).value)

        assertTrue(handle.contains("count"))
        assertEquals(setOf("count"), handle.keys())
        assertEquals(2, handle.remove<Int>("count"))
        assertNull(handle.get<Int>("count"))
        assertFalse(handle.contains("count"))
    }

    @Test
    fun savedStateIncludesProvidersAndCanBeRestored() {
        val handle = SavedStateHandle(mapOf("name" to "Compencil"))
        handle.setSavedStateProvider("nested", SavedStateProvider { mapOf("value" to 42) })

        val saved = handle.savedStateProvider().saveState()
        val restored = SavedStateHandle.createHandle(saved)
        assertEquals("Compencil", restored.get<String>("name"))
        assertEquals(mapOf("value" to 42), restored.get<Map<String, Any?>>("nested"))

        val withDefaults = SavedStateHandle.createHandle(
            restoredState = mapOf("name" to "saved"),
            defaultState = mapOf("name" to "default", "other" to 1),
        )
        assertEquals("saved", withDefaults.get<String>("name"))
        assertEquals(1, withDefaults.get<Int>("other"))
    }


    @Test
    fun providerCanChangeProvidersDuringSave() {
        val handle = SavedStateHandle()
        handle.setSavedStateProvider("outer") {
            handle.setSavedStateProvider("inner") { mapOf("value" to 2) }
            mapOf("value" to 1)
        }

        val first = handle.savedStateProvider().saveState()
        assertEquals(mapOf("value" to 1), first["outer"])
        assertTrue(handle.contains("inner"))

        val second = handle.savedStateProvider().saveState()
        assertEquals(mapOf("value" to 1), second["outer"])
        assertEquals(mapOf("value" to 2), second["inner"])
    }

    @Test
    fun clearProviderAndNestedContainersRoundTrip() {
        val handle = SavedStateHandle()
        handle.setSavedStateProvider("temporary") { mapOf("value" to 1) }
        handle.clearSavedStateProvider("temporary")
        assertNull(handle.savedStateProvider().saveState()["temporary"])

        val child = handle.getOrCreateSavedStateHandle("child")
        child["count"] = 3
        val childAgain = handle.getOrCreateSavedStateHandle("child")
        assertSame(child, childAgain)

        val saved = handle.savedStateProvider().saveState()
        assertEquals(mapOf("count" to 3), saved["child"])

        val container = handle.getOrCreateContainer("plain")
        assertSame(container, handle.getOrCreateContainer("plain"))
    }

    @Test
    fun nestedContainersRestoreFromSavedState() {
        val original = SavedStateHandle()
        original.getOrCreateSavedStateHandle("child")["count"] = 3
        original.getOrCreateContainer("plain").values["label"] = "restored"

        val saved = original.savedStateProvider().saveState()
        assertEquals(mapOf("count" to 3), saved["child"])

        val restoredHandle = SavedStateHandle.createHandle(saved)
        assertEquals(3, restoredHandle.getOrCreateSavedStateHandle("child").get<Int>("count"))
        assertEquals("restored", restoredHandle.getOrCreateContainer("plain").values["label"])
        assertEquals(3, restoredHandle.getOrCreateContainer("child").values["count"])
    }

    @Test
    fun validateValueRejectsUnsupportedNestedValues() {
        assertTrue(SavedStateHandle.validateValue(mapOf("numbers" to intArrayOf(1, 2, 3))))
        assertTrue(SavedStateHandle.validateValue(listOf("one", 2, true)))
        assertFalse(SavedStateHandle.validateValue(Any()))
        assertFalse(SavedStateHandle.validateValue(listOf("ok", Any())))
        assertFailsWith<IllegalArgumentException> {
            SavedStateHandle()["unsupported"] = Any()
        }
    }

    @Test
    fun creationExtrasCreateAHandleOnce() {
        val supplied = SavedStateHandle(mapOf("value" to 9))
        val extras = MutableCreationExtras()
        extras[SavedStateHandleSupport.SAVED_STATE_HANDLE_KEY] = supplied
        assertEquals(9, extras.createSavedStateHandle().get<Int>("value"))
    }

    @Test
    fun mutableStateFlowUpdatesAreVisibleAndSaved() {
        val handle = SavedStateHandle()
        val count = handle.getMutableStateFlow("count", 0)
        count.value = 7
        assertEquals(7, handle.get<Int>("count"))
        assertEquals(7, handle.getStateFlow("count", -1).value)
        assertSame(count, handle.getMutableStateFlow("count", -1))
        assertEquals(7, handle.savedStateProvider().saveState()["count"])
        assertEquals(7, handle.remove<Int>("count"))
        assertNull(handle.get<Int>("count"))
    }

    @Test
    fun savingDoesNotWriteProviderResultsIntoLiveValues() {
        val handle = SavedStateHandle()
        var provided = 1
        handle.setSavedStateProvider("custom") { mapOf("value" to provided) }

        assertEquals(mapOf("value" to 1), handle.savedStateProvider().saveState()["custom"])
        assertNull(handle.get<Any?>("custom"))
        assertEquals(mapOf("value" to 1), handle.savedStateProvider().saveState()["custom"])

        provided = 2
        assertEquals(mapOf("value" to 2), handle.savedStateProvider().saveState()["custom"])
        assertNull(handle.get<Any?>("custom"))
    }

    @Test
    @OptIn(SavedStateHandleSaveableApi::class)
    fun saveablePersistsValuesAndMutableState() {
        val handle = SavedStateHandle()
        val value = handle.saveable("value") { "initial" }
        val state = handle.saveable(
            "state",
            stateSaver = autoSaver<Int>(),
        ) { mutableStateOf(0) }
        assertEquals("initial", value)
        state.value = 4

        val saved = handle.savedStateProvider().saveState()
        val restored = SavedStateHandle.createHandle(saved)
        assertEquals("initial", restored.saveable("value") { "other" })
        val restoredState = restored.saveable(
            "state",
            stateSaver = autoSaver<Int>(),
        ) { mutableStateOf(0) }
        assertEquals(4, restoredState.value)
    }

    @Test
    @OptIn(SavedStateHandleSaveableApi::class)
    fun saveablePropertyDelegatesPersistValuesAndState() {
        val first = SavedStateHandle()
        val firstHolder = DelegateHolder(first)
        val firstStateHolder = MutableDelegateHolder(first)
        assertEquals(1, firstHolder.count)
        firstHolder.count = 5
        assertEquals(5, firstHolder.count)
        firstStateHolder.count = 9
        assertEquals(9, firstStateHolder.count)
        val saved = first.savedStateProvider().saveState()

        val restored = DelegateHolder(SavedStateHandle.createHandle(saved))
        assertEquals(5, restored.count)
        val restoredState = MutableDelegateHolder(SavedStateHandle.createHandle(saved))
        assertEquals(9, restoredState.count)
    }

    @Test
    @OptIn(SavedStateHandleSaveableApi::class)
    fun saveableMutableStatePropertyPersistsInnerValue() {
        val handle = SavedStateHandle()
        val holder = StateDelegateHolder(handle)
        assertEquals(1, holder.state.value)
        holder.state.value = 8
        val restored = StateDelegateHolder(
            SavedStateHandle.createHandle(handle.savedStateProvider().saveState()),
        )
        assertEquals(8, restored.state.value)
    }

    @Test
    fun serializationDelegateRoundTripsStringValue() {
        val handle = SavedStateHandle()
        val holder = SerializedHolder(handle)
        assertEquals("initial", holder.value)
        holder.value = "persisted"
        val saved = handle.savedStateProvider().saveState()

        val restored = SerializedHolder(SavedStateHandle.createHandle(saved))
        assertEquals("persisted", restored.value)
    }

    @OptIn(SavedStateHandleSaveableApi::class)
    private class DelegateHolder(handle: SavedStateHandle) {
        var count: Int by handle.saveable(saver = autoSaver()) { 1 }
    }

    @OptIn(SavedStateHandleSaveableApi::class)
    private class MutableDelegateHolder(handle: SavedStateHandle) {
        var count: Int by handle.saveable { mutableStateOf(1) }
    }

    @Test
    fun reifiedSerializationDelegateRoundTrips() {
        val handle = SavedStateHandle()
        val holder = ReifiedSerializedHolder(handle)
        assertEquals("initial", holder.value)
        holder.value = "updated"
        val restored = ReifiedSerializedHolder(
            SavedStateHandle.createHandle(handle.savedStateProvider().saveState()),
        )
        assertEquals("updated", restored.value)
    }

    @OptIn(SavedStateHandleSaveableApi::class)
    private class StateDelegateHolder(handle: SavedStateHandle) {
        val state: MutableState<Int> by handle.saveable(saver = autoSaver()) { mutableStateOf(1) }
    }

    private class SerializedHolder(handle: SavedStateHandle) {
        var value by handle.saved(
            serializer = String.serializer(),
            key = "serialized",
            configuration = SavedStateConfiguration.DEFAULT,
        ) { "initial" }
    }

    private class ReifiedSerializedHolder(handle: SavedStateHandle) {
        var value by handle.saved { "initial" }
    }
}
