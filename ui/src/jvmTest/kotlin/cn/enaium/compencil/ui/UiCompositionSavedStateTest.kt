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

import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.rememberViewModelStoreOwner
import cn.enaium.compencil.lifecycle.viewmodel.viewModel
import cn.enaium.compencil.runtime.MutableIntState
import cn.enaium.compencil.runtime.mutableIntStateOf
import cn.enaium.compencil.runtime.rememberSaveable
import kotlin.test.Test
import kotlin.test.assertEquals

class UiCompositionSavedStateTest {

    @Test
    fun scopedViewModelReceivesAHandleFromTheCompositionRegistry() {
        val ui = UiComposition()
        lateinit var viewModel: HandleViewModel
        try {
            ui.setContent {
                val owner = rememberViewModelStoreOwner()
                viewModel = viewModel(viewModelStoreOwner = owner)
                viewModel.handle["count"] = 4
            }
            ui.render(120, 80)
            assertEquals(4, viewModel.handle.get<Int>("count"))
        } finally {
            ui.close()
        }
    }

    @Test
    fun savedStateRestoresScopedHandleInANewComposition() {
        val first = UiComposition()
        lateinit var firstModel: HandleViewModel
        first.setContent {
            val owner = rememberViewModelStoreOwner()
            firstModel = viewModel(viewModelStoreOwner = owner)
            firstModel.handle["count"] = 9
        }
        first.render(120, 80)
        val saved = first.saveSavedState()
        first.close()

        val second = UiComposition(initialSavedState = saved)
        lateinit var secondModel: HandleViewModel
        try {
            second.setContent {
                val owner = rememberViewModelStoreOwner()
                secondModel = viewModel(viewModelStoreOwner = owner)
            }
            second.render(120, 80)
            assertEquals(9, secondModel.handle.get<Int>("count"))
        } finally {
            second.close()
        }
    }

    @Test
    fun savedStateRestoresRememberSaveableInANewComposition() {
        fun show(ui: UiComposition, receive: (MutableIntState) -> Unit) = ui.setContent {
            Box {
                receive(rememberSaveable { mutableIntStateOf(3) })
            }
        }

        lateinit var firstState: MutableIntState
        val saved = UiComposition().use { ui ->
            show(ui) { firstState = it }
            ui.render(120, 80)
            firstState.intValue = 21
            ui.saveSavedState()
        }

        lateinit var secondState: MutableIntState
        UiComposition(initialSavedState = saved).use { ui ->
            show(ui) { secondState = it }
            ui.render(120, 80)
            assertEquals(21, secondState.intValue)
        }
    }

    class HandleViewModel(val handle: SavedStateHandle) : ViewModel()
}
