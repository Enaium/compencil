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

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.ui.WindowInsets

/** Converts the Activity's pixel insets into the composition-wide inset model. */
fun publishAndroidWindowInsets(
    systemLeft: Int,
    systemTop: Int,
    systemRight: Int,
    systemBottom: Int,
    imeLeft: Int,
    imeTop: Int,
    imeRight: Int,
    imeBottom: Int,
    cutoutLeft: Int,
    cutoutTop: Int,
    cutoutRight: Int,
    cutoutBottom: Int,
) {
    updateActiveSdlWindowInsets(
        WindowInsets(
            systemBars = InsetsPx(
                left = systemLeft.toFloat(),
                top = systemTop.toFloat(),
                right = systemRight.toFloat(),
                bottom = systemBottom.toFloat(),
            ),
            ime = InsetsPx(
                left = imeLeft.toFloat(),
                top = imeTop.toFloat(),
                right = imeRight.toFloat(),
                bottom = imeBottom.toFloat(),
            ),
            displayCutout = InsetsPx(
                left = cutoutLeft.toFloat(),
                top = cutoutTop.toFloat(),
                right = cutoutRight.toFloat(),
                bottom = cutoutBottom.toFloat(),
            ),
        ),
    )
}
