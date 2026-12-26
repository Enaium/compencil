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

import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelScopeJvmTest {

    @Test
    fun defaultScopeCanLaunchWorkOnDesktopJvm() = runTest {
        val viewModel = DefaultScopeViewModel()
        var launched = false

        viewModel.viewModelScope.launch { launched = true }.join()

        assertTrue(launched)
    }

    @Test
    fun defaultScopeLeavesDispatcherUnsetWithoutMain() = runTest {
        val viewModel = DefaultScopeViewModel()

        assertNull(viewModel.viewModelScope.coroutineContext[ContinuationInterceptor])
    }

    @Test
    fun defaultScopeUsesMainImmediateWhenMainIsInstalled() = runTest {
        val main = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(main)
        try {
            val viewModel = DefaultScopeViewModel()

            val dispatcher = viewModel.viewModelScope.coroutineContext[ContinuationInterceptor]

            assertNotNull(dispatcher)
            assertSame(Dispatchers.Main.immediate, dispatcher)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class DefaultScopeViewModel : ViewModel()
}
