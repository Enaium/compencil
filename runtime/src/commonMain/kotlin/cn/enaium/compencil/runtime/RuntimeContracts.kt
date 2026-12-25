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

import kotlin.coroutines.CoroutineContext

/**
 * The context shared by compositions and controlled recomposition hosts.
 *
 * Compose exposes composition locals, the owning recomposer, and the effect
 * coroutine context through this contract. Compencil keeps the same shape so
 * composition-aware APIs can be written against a host rather than a concrete
 * [Composition] implementation.
 */
interface CompositionContext {

    val recomposer: Recomposer

    val effectCoroutineContext: CoroutineContext get() = recomposer.effectCoroutineContext

    /** Locals visible at this composition context's root. */
    val compositionLocalScope: CompositionLocalMap get() = CompositionLocalMap.Empty

    /** Returns the raw value supplied for [local], or null when absent. */
    fun getCompositionLocal(local: CompositionLocal<*>): Any? {
        @Suppress("UNCHECKED_CAST")
        val typed = local as CompositionLocal<Any?>
        return compositionLocalScope[typed]?.value
    }
}

/**
 * A composition whose content, invalidation, and disposal are driven by its
 * host. [Composition] is the concrete implementation; hosts can depend on this
 * interface without exposing the slot table.
 */
interface ControlledComposition : CompositionContext {

    /** Installs or replaces the root composable content. */
    fun setContent(content: @Composable () -> Unit)

    /** Permanently disposes this composition and its recomposer. */
    fun dispose()

    /** Whether a pending invalidation or effect still needs a pass. */
    fun hasInvalidations(): Boolean

    /** Recomputes invalid scopes immediately and returns whether any scope ran. */
    fun recompose(): Boolean

    /** Applies pending changes. Recompose applies changes eagerly in this runtime. */
    fun applyChanges()
}
