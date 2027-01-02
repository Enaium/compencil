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

import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.mutableStateOf

/**
 * The interaction state of a component. Components read the [State]s during
 * composition; the input system writes them in response to pointer, focus, and
 * keyboard events.
 */
class MutableInteractionSource {

    private val pressedState = mutableStateOf(false)

    private val hoveredState = mutableStateOf(false)

    private val focusedState = mutableStateOf(false)

    val isPressed: State<Boolean> get() = pressedState

    val isHovered: State<Boolean> get() = hoveredState

    val isFocused: State<Boolean> get() = focusedState

    private var pressedValue = false
    private var hoveredValue = false
    private var focusedValue = false

    internal fun setPressed(pressed: Boolean) {
        if (pressedValue != pressed) {
            pressedValue = pressed
            pressedState.value = pressed
        }
    }

    internal fun setHovered(hovered: Boolean) {
        if (hoveredValue != hovered) {
            hoveredValue = hovered
            hoveredState.value = hovered
        }
    }

    internal fun setFocused(focused: Boolean) {
        if (focusedValue != focused) {
            focusedValue = focused
            focusedState.value = focused
        }
    }

    val pressed: Boolean get() = pressedValue

    val hovered: Boolean get() = hoveredValue

    val focused: Boolean get() = focusedValue
}

/** Draws interaction feedback for click-like modifiers. */
interface Indication {

    /** Draws this indication in a scope positioned at the node's bounds. */
    fun DrawScope.drawIndication(
        interactionSource: MutableInteractionSource,
        size: cn.enaium.compencil.geometry.Size,
        alpha: Float,
    ) = Unit
}

/** Minimal pressed-state overlay used when callers do not supply a design-system indication. */
object DefaultIndication : Indication {

    override fun DrawScope.drawIndication(
        interactionSource: MutableInteractionSource,
        size: cn.enaium.compencil.geometry.Size,
        alpha: Float,
    ) {
        if (!interactionSource.pressed || alpha <= 0f) return
        drawRect(
            cn.enaium.compencil.geometry.Rect(0f, 0f, size.width, size.height),
            cn.enaium.compencil.geometry.Color.Black,
            alpha = 0.12f * alpha,
        )
    }
}
