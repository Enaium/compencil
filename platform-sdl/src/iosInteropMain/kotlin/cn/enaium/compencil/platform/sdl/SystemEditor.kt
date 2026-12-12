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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.ui.TextEditEvent
import cn.enaium.compencil.ui.TextRange
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.nativePtr
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.rawValue
import platform.CoreGraphics.CGRectGetMaxY
import platform.CoreGraphics.CGRectGetMinY
import platform.CoreGraphics.CGRectIntersectsRect
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSValue
import platform.UIKit.*
import sdl3.SDL_GetPointerProperty
import sdl3.SDL_GetWindowProperties
import sdl3.SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER

internal actual fun observeSystemEditor(window: SDLWindow, onPreedit: (TextEditEvent) -> Unit): SdlSystemEditor? {
    val properties = SDL_GetWindowProperties(window.nativePtr)
    val pointer = SDL_GetPointerProperty(properties, SDL_PROP_WINDOW_UIKIT_WINDOW_POINTER, null) ?: return null
    return UIKitEditor(interpretObjCPointer<UIWindow>(pointer.rawValue), onPreedit)
}

private class UIKitEditor(private val window: UIWindow, onPreedit: (TextEditEvent) -> Unit) : SdlSystemEditor {
    override var availableHeight = Double.POSITIVE_INFINITY
        private set

    private val center = NSNotificationCenter.defaultCenter
    private val frameObserver = center.addObserverForName(UIKeyboardWillChangeFrameNotification, null, null) { notification ->
        val frame = notification?.userInfo?.get(UIKeyboardFrameEndUserInfoKey) as? NSValue ?: return@addObserverForName
        val keyboard = window.convertRect(frame.CGRectValue(), fromCoordinateSpace = window.screen.coordinateSpace)
        val bounds = window.bounds
        availableHeight = if (CGRectIntersectsRect(keyboard, bounds) && CGRectGetMaxY(keyboard) >= CGRectGetMaxY(bounds)) {
            (CGRectGetMinY(keyboard) - CGRectGetMinY(bounds)).coerceAtLeast(0.0)
        } else Double.POSITIVE_INFINITY
    }

    // SDL's UIKit adapter forwards committed text only. UIKit retains the provisional range in its backing editor.
    private var composing = false
    private val textObserver = center.addObserverForName(UITextFieldTextDidChangeNotification, null, null) { notification ->
        val field = notification?.`object` as? UITextField ?: return@addObserverForName
        if (field.window != window || field.delegate != window.rootViewController || !field.isFirstResponder()) return@addObserverForName
        val mark = field.markedTextRange
        val text = mark?.let { field.textInRange(it) }
        if (mark != null && !text.isNullOrEmpty()) {
            val selection = field.selectedTextRange
            val range = if (selection == null) TextRange(text.length) else TextRange(
                field.offsetFromPosition(mark.start, toPosition = selection.start).toInt(),
                field.offsetFromPosition(mark.start, toPosition = selection.end).toInt(),
            )
            composing = true
            onPreedit(TextEditEvent.Compose(text, range))
        } else if (composing) {
            composing = false
            onPreedit(TextEditEvent.Cancel)
        }
    }

    override fun close() {
        center.removeObserver(textObserver)
        center.removeObserver(frameObserver)
    }
}
