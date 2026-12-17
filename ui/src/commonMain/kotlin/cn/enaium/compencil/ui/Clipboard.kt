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

import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/**
 * A platform clipboard bridge.
 *
 * Text fields read and write plain [AnnotatedString] values. Platform hosts can
 * provide their own implementation through [LocalClipboardManager].
 */
interface ClipboardManager {

    /** Returns the current clipboard text, or null when the clipboard is empty or unavailable. */
    fun getText(): AnnotatedString?

    /** Replaces the clipboard contents. */
    fun setText(annotatedString: AnnotatedString)

    /** Convenience overload for plain text. */
    fun setText(text: String) {
        setText(AnnotatedString(text))
    }
}

/**
 * A process-local clipboard suitable for tests, desktop hosts without a system
 * clipboard, and headless compositions.
 */
object MemoryClipboardManager : ClipboardManager {

    private var text: AnnotatedString? = null

    override fun getText(): AnnotatedString? = text

    override fun setText(annotatedString: AnnotatedString) {
        text = annotatedString
    }

    /** Clears the stored text. */
    fun clear() {
        text = null
    }
}

/** The clipboard available to text fields and other copy/paste consumers. */
val LocalClipboardManager = staticCompositionLocalOf<ClipboardManager> { MemoryClipboardManager }
