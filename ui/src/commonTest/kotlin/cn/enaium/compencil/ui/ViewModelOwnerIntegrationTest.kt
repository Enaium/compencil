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

import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.LifecycleState
import cn.enaium.compencil.lifecycle.LocalLifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwnerImpl
import cn.enaium.compencil.lifecycle.viewmodel.viewModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ViewModelOwnerIntegrationTest {

    @Test
    fun compositionProvidesViewModelAndLifecycleOwners() {
        val ui = UiComposition()
        lateinit var first: TestViewModel
        lateinit var second: TestViewModel
        lateinit var lifecycle: LifecycleOwner
        try {
            ui.setContent {
                first = viewModel<TestViewModel> { TestViewModel() }
                second = viewModel<TestViewModel> { TestViewModel() }
                lifecycle = checkNotNull(LocalLifecycleOwner.current)
            }
            ui.render(120, 80)
            assertSame(first, second)
            assertSame(ui.lifecycleOwner, lifecycle)
            assertSame(LifecycleState.RESUMED, ui.lifecycleOwner.lifecycle.currentState)
            assertFalse(first.cleared)
        } finally {
            ui.close()
        }
        assertSame(LifecycleState.DESTROYED, lifecycle.lifecycle.currentState)
        assertTrue(first.cleared)
    }

    @Test
    fun externalOwnerOutlivesTheComposition() {
        val owner = ViewModelStoreOwnerImpl()
        val ui = UiComposition(externalViewModelStoreOwner = owner)
        lateinit var stored: TestViewModel
        try {
            ui.setContent {
                stored = viewModel<TestViewModel> { TestViewModel() }
            }
            ui.render(120, 80)
        } finally {
            ui.close()
        }
        assertFalse(stored.cleared)
        owner.clear()
        assertTrue(stored.cleared)
    }

    private class TestViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }
}
