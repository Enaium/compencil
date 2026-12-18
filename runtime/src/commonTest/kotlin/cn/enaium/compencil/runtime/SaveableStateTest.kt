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

package cn.enaium.compencil.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class SaveableStateTest {
    @Test
    fun recreatedCompositionRestoresKeyedStateInNewOrder() {
        val states = mutableMapOf<String, MutableState<String?>>()
        fun mount(composition: Composition, names: List<String>) = composition.setContent {
            for (name in names) key(name) {
                states[name] = rememberSaveable { mutableStateOf<String?>(null, neverEqualPolicy()) }
            }
        }
        val saved = Composition().use { first ->
            mount(first, listOf("left", "right"))
            states.getValue("left").value = "edited"
            first.saveableStateRegistry.performSave()
        }
        val original = states.getValue("left")
        Composition(saveableStateRegistry = SaveableStateRegistry(saved)).use { second ->
            mount(second, listOf("right", "left"))
            val restored = states.getValue("left")
            assertNotSame(original, restored)
            assertEquals("edited", restored.value)
            assertEquals(null, states.getValue("right").value)
            var writes = 0
            Snapshot.observe(writeObserver = { if (it === restored) writes++ }).use {
                restored.value = restored.value
            }
            assertEquals(1, writes)
        }
    }

    @Test
    fun inputsResetWhileTheLatestSaverSuppliesTheSnapshot() {
        data class Draft(var text: String)
        var id = 1
        var format = "old"
        lateinit var draft: Draft
        val saved = Composition().use { first ->
            fun update() = first.setContent {
                val version = format
                val saver = Saver<Draft, String>({ "$version:${it.text}" }, { Draft(it) })
                draft = rememberSaveable(id, saver = saver) { Draft("$id") }
            }
            update()
            draft.text = "one"
            format = "new"
            update()
            assertEquals("one", draft.text)
            id = 2
            update()
            assertEquals("2", draft.text)
            draft.text = "two"
            first.saveableStateRegistry.performSave()
        }
        Composition(saveableStateRegistry = SaveableStateRegistry(saved)).use { second ->
            second.setContent {
                draft = rememberSaveable(id, saver = Saver<Draft, String>({ it.text }, ::Draft)) { Draft("fresh") }
            }
            assertEquals("new:two", draft.text)
        }
    }

    @Test
    fun snapshotDetachesMutableValuesAndPreservesRepeatedProviderOrder() {
        val registry = SaveableStateRegistry(mapOf("field" to listOf("first", "second", "third")))
        assertEquals("first", registry.consumeRestored("field"))
        val edits = mutableListOf("saved")
        val registration = registry.registerProvider("field") { edits }
        val snapshot = registry.performSave()
        edits.add("later")
        assertEquals(listOf(listOf("saved"), "second", "third"), snapshot["field"])
        registration.close()
        registration.close()
        assertEquals(listOf("second", "third"), registry.performSave()["field"])
        registry.registerProvider("unsupported") { Any() }.use {
            assertFailsWith<IllegalArgumentException> { registry.performSave() }
        }
    }

    @Test
    fun holderRestoresActiveAndDepartedItemsAndHonorsRemoval() {
        var names = listOf("a", "b")
        val fields = mutableMapOf<String, MutableIntState>()
        lateinit var holder: SaveableStateHolder
        fun show(composition: Composition) = composition.setContent {
            holder = rememberSaveableStateHolder()
            for (name in names) key(name) {
                holder.SaveableStateProvider(name) {
                    fields[name] = rememberSaveable { mutableIntStateOf(0) }
                }
            }
        }
        val saved = Composition().use { first ->
            show(first)
            fields.getValue("a").intValue = 11
            fields.getValue("b").intValue = 22
            names = listOf("b")
            show(first)
            first.saveableStateRegistry.performSave()
        }
        Composition(saveableStateRegistry = SaveableStateRegistry(saved)).use { second ->
            names = listOf("b", "a")
            show(second)
            assertEquals(22, fields.getValue("b").intValue)
            assertEquals(11, fields.getValue("a").intValue)
            holder.removeState("a")
            names = emptyList()
            show(second)
            names = listOf("a", "b")
            show(second)
            assertEquals(0, fields.getValue("a").intValue)
            assertEquals(22, fields.getValue("b").intValue)
        }
    }

    @Test
    fun defaultSaverRestoresSnapshotListAndMapContainers() {
        var list: SnapshotStateList<String>? = null
        var map: SnapshotStateMap<String, Int>? = null
        val saved = Composition().use { composition ->
            composition.setContent {
                list = rememberSaveable { mutableStateListOf("a") }
                map = rememberSaveable { mutableStateMapOf("k" to 1) }
            }
            list!!.add("b")
            list!!.removeAt(0)
            map!!["x"] = 2
            composition.saveableStateRegistry.performSave()
        }
        list = null
        map = null
        Composition(saveableStateRegistry = SaveableStateRegistry(saved)).use { composition ->
            composition.setContent {
                list = rememberSaveable { mutableStateListOf("fresh") }
                map = rememberSaveable { mutableStateMapOf("fresh" to 0) }
            }
            val restoredList = assertIs<SnapshotStateList<String>>(list)
            assertEquals(listOf("b"), restoredList.toList())
            restoredList.add("c")
            assertEquals(listOf("b", "c"), restoredList.toList())
            val restoredMap = assertIs<SnapshotStateMap<String, Int>>(map)
            assertEquals(mapOf("k" to 1, "x" to 2), restoredMap.toMap())
            restoredMap["y"] = 3
            assertEquals(3, map!!["y"])
        }
    }

    @Test
    fun leavingAConditionalBranchForgetsItsRegistration() {
        var show = true
        Composition().use { composition ->
            fun update() = composition.setContent {
                if (show) key("conditional") { assertEquals("once", rememberSaveable { "once" }) }
            }
            update()
            assertFalse(composition.saveableStateRegistry.performSave().isEmpty())
            show = false
            update()
            assertTrue(composition.saveableStateRegistry.performSave().isEmpty())
        }
    }
}
