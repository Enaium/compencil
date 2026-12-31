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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.runtime.MutableIntState
import cn.enaium.compencil.runtime.SaveableStateRegistry
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.runtime.rememberSaveableStateHolder
import kotlin.test.Test
import kotlin.test.assertEquals

class UiSaveableStateTest {
    @Test
    fun separatelyRestartableChildrenRestoreByNodeKey() {
        val fields = HashMap<Int, MutableIntState>()
        fun show(ui: UiComposition, order: List<Int>) = ui.setContent {
            Column {
                for (id in order) key(id) {
                    Box { fields[id] = rememberSaveable { mutableIntStateOf(0) } }
                }
            }
        }
        val snapshot = UiComposition().use { ui ->
            show(ui, listOf(1, 2))
            fields.getValue(1).intValue = 123
            fields.getValue(2).intValue = 456
            ui.saveableStateRegistry.performSave()
        }
        UiComposition(saveableStateRegistry = SaveableStateRegistry(snapshot)).use { ui ->
            show(ui, listOf(2, 1))
            assertEquals(123, fields.getValue(1).intValue)
            assertEquals(456, fields.getValue(2).intValue)
        }
    }

    @Test
    fun popupContentSaveableStateUsesPortableKey() {
        var field: MutableIntState? = null
        fun show(ui: UiComposition) = ui.setContent {
            Popup(
                popupPositionProvider = PopupPositionProvider { _, _, _, _ -> IntOffset.Zero },
                properties = PopupProperties(focusable = false),
            ) {
                Box {
                    field = rememberSaveable { mutableIntStateOf(0) }
                }
            }
        }
        val snapshot = UiComposition().use { ui ->
            show(ui)
            ui.render(100, 100)
            field!!.intValue = 73
            ui.saveableStateRegistry.performSave()
        }
        UiComposition(saveableStateRegistry = SaveableStateRegistry(snapshot)).use { ui ->
            show(ui)
            ui.render(100, 100)
            assertEquals(73, field!!.intValue)
        }
    }

    @Test
    fun nestedFieldSurvivesDisposalOfItsUiNode() {
        var visible = true
        lateinit var field: MutableIntState
        UiComposition().use { ui ->
            fun show() = ui.setContent {
                val holder = rememberSaveableStateHolder()
                if (visible) holder.SaveableStateProvider("item") {
                    Box { Column { field = rememberSaveable { mutableIntStateOf(0) } } }
                }
            }
            show()
            field.intValue = 73
            visible = false
            show()
            visible = true
            show()
            assertEquals(73, field.intValue)
        }
    }
}
