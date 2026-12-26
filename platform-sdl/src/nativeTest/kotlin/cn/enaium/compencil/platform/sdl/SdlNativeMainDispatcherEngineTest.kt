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

@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import cn.enaium.compencil.lifecycle.viewmodel.viewModelScope
import kotlin.coroutines.ContinuationInterceptor
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SdlNativeMainDispatcherEngineTest {

    @Test
    fun viewModelScopeUsesMainImmediate() {
        val viewModel = MainDispatcherViewModel()
        val dispatcher = viewModel.viewModelScope.coroutineContext[ContinuationInterceptor]

        assertSame(Dispatchers.Main.immediate, dispatcher)
    }

    @Test
    fun sdlLoopMainImmediateExecutesInline() {
        if (Platform.osFamily != OsFamily.LINUX &&
            Platform.osFamily != OsFamily.WINDOWS &&
            Platform.osFamily != OsFamily.ANDROID
        ) {
            return
        }
        val loop = sdlMainLoop()
        val viewModel = MainDispatcherViewModel()
        var ran = false
        loop.install()
        loop.enter()
        try {
            viewModel.viewModelScope.launch { ran = true }
            assertTrue(ran)
        } finally {
            loop.leave()
        }
    }

    private class MainDispatcherViewModel : ViewModel()
}
