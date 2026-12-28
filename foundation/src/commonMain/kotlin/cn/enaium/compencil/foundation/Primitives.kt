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

package cn.enaium.compencil.foundation

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.Canvas as UiCanvas

/** Foundation drawing surface. */
@Composable
fun Canvas(
    modifier: Modifier = Modifier,
    onDraw: DrawScope.() -> Unit,
) {
    UiCanvas(modifier = modifier, onDraw = onDraw)
}

/** Foundation drawing surface with an accessible description. */
@Composable
fun Canvas(
    modifier: Modifier = Modifier,
    contentDescription: String,
    onDraw: DrawScope.() -> Unit,
) {
    UiCanvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        onDraw = onDraw,
    )
}
