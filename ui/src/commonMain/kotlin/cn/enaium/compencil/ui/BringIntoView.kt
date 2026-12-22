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
import cn.enaium.compencil.runtime.remember

/**
 * Requests that an attached element be brought into the visible region of its
 * nearest scrolling ancestors.
 */
class BringIntoViewRequester {

    internal var node: UiNode? = null

    /** Requests the attached element to be brought into view immediately. */
    fun bringIntoView() {
        val target = node ?: return
        target.composition.bringIntoView(target)
    }

    /**
     * Suspending variant used from coroutines. The callback runs after the
     * request has been dispatched to the composition.
     */
    suspend fun bringIntoView(onComplete: () -> Unit = {}) {
        bringIntoView()
        onComplete()
    }
}

/** Attaches a [BringIntoViewRequester] to this modifier chain. */
class BringIntoViewRequesterElement(
    val requester: BringIntoViewRequester,
) : ModifierElement

/** Attaches [requester] to this element so [BringIntoViewRequester.bringIntoView] can reveal it. */
fun Modifier.bringIntoViewRequester(requester: BringIntoViewRequester): Modifier =
    then(BringIntoViewRequesterElement(requester))

/** Remembers a [BringIntoViewRequester] for a composable scope. */
@Composable
fun rememberBringIntoViewRequester(): BringIntoViewRequester = remember { BringIntoViewRequester() }
