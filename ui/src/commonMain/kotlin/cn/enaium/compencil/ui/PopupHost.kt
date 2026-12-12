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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** State of the top-level retained-tree popup slot. */
class PopupHostState {
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set

    fun show(content: @Composable () -> Unit) {
        this.content = content
    }

    fun dismiss() {
        if (this.content != null) this.content = null
    }
}

val LocalPopupHost = staticCompositionLocalOf<PopupHostState?> { null }

/**
 * Provides a full-size overlay slot for menus, popovers, selects and tooltips.
 *
 * Applications should wrap their root content once. A popup component rendered
 * inside [content] can publish its overlay through [LocalPopupHost], so it is
 * not constrained by the component's parent layout.
 */
@Composable
fun PopupHost(content: @Composable () -> Unit) {
    val host = remember { PopupHostState() }
    CompositionLocalProvider(LocalPopupHost provides host) {
        Box(Modifier.fillMaxSize()) {
            content()
            PopupSlot(host)
        }
    }
}

@Composable
private fun PopupSlot(host: PopupHostState) {
    host.content?.invoke()
}
