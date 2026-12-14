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

import cn.enaium.compencil.lifecycle.LifecycleState

/**
 * Host-side controller for a [SavedStateRegistry].
 *
 * Mirrors AndroidX's savedstate controller for KMP hosts: attach during
 * initialization, restore before creation, and save after stop.
 */
class SavedStateRegistryController private constructor(
    private val owner: SavedStateRegistryOwner,
) {

    val savedStateRegistry: SavedStateRegistry get() = owner.savedStateRegistry

    private var attached = false
    private var restored = false

    fun performAttach() {
        check(owner.lifecycle.currentState == LifecycleState.INITIALIZED) {
            "SavedStateRegistryController must be attached during initialization"
        }
        check(!attached) { "SavedStateRegistry was already attached." }
        attached = true
    }

    fun performRestore(savedState: SavedState?) {
        if (!attached) performAttach()
        check(!owner.lifecycle.currentState.isAtLeast(LifecycleState.STARTED)) {
            "performRestore cannot be called when the owner is STARTED or later"
        }
        check(!restored) { "SavedStateRegistry was already restored." }
        savedStateRegistry.restore(savedState ?: emptyMap())
        restored = true
    }

    fun performSave(outState: MutableMap<String, Any?>) {
        outState.putAll(savedStateRegistry.performSave())
    }

    /** Returns the saved state for hosts that use an immutable map. */
    fun performSave(): SavedState = savedStateRegistry.performSave()

    companion object {
        fun create(owner: SavedStateRegistryOwner): SavedStateRegistryController =
            SavedStateRegistryController(owner)
    }
}
