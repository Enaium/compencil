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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerType
import cn.enaium.sdl.SDLEvent

/**
 * Builds a pointer event using the SDL event timestamp rather than the time
 * the host drained the queue. High-rate touch and mouse batches can be polled
 * in one frame; dropping their original timestamps collapses velocity samples
 * and cancels fling animations.
 */
internal fun SDLEvent.toPointerEvent(
    type: PointerEventType,
    position: Offset,
    button: PointerButton = PointerButton.Primary,
    scrollDelta: Float = 0f,
    isPrimary: Boolean = true,
    scrollDeltaX: Float = 0f,
    pointerId: Int = 0,
    pressure: Float = 1f,
    pointerType: PointerType = PointerType.Mouse,
    isPreciseWheel: Boolean = false,
): PointerEvent = PointerEvent(
    type = type,
    position = position,
    button = button,
    scrollDelta = scrollDelta,
    isPrimary = isPrimary,
    uptimeMillis = (timestamp / 1_000_000UL).toLong(),
    scrollDeltaX = scrollDeltaX,
    pointerId = pointerId,
    pressure = pressure,
    pointerType = pointerType,
    isPreciseWheel = isPreciseWheel,
)
