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

package cn.enaium.compencil.theme

import cn.enaium.compencil.geometry.Color

/**
 * Appearance information supplied by the operating system or browser.
 *
 * [accentColor] is the platform accent when one is available. Design systems
 * may use it as a seed, but must fall back to their own tokens when it is null.
 */
data class SystemAppearance(
    val isDark: Boolean,
    val accentColor: Color? = null,
) {
    companion object {
        val Light = SystemAppearance(isDark = false)
        val Dark = SystemAppearance(isDark = true)
    }
}

/** A subscription owned by a [SystemAppearanceProvider]. */
fun interface SystemAppearanceObserver {
    fun close()
}

/**
 * Supplies platform appearance changes to the UI layer.
 *
 * [observe] must invoke its callback on the UI thread and immediately emit the
 * current appearance. Providers backed by native notification systems should
 * retain no UI references after the returned observer is closed.
 */
interface SystemAppearanceProvider {

    fun current(): SystemAppearance

    fun observe(onChange: (SystemAppearance) -> Unit): SystemAppearanceObserver
}
