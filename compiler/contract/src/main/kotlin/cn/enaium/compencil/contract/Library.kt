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

package cn.enaium.compencil.contract

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember

@Composable
fun token(): Any = remember { Any() }

@Composable
fun <T> twice(content: @Composable () -> T): Pair<T, T> = content() to content()

@Composable
fun <T> genericComposable(value: T, observer: (T) -> Unit) {
    val remembered = remember { value }
    observer(remembered)
}

@Composable
fun earlyExit(first: Boolean): Any {
    repeat(2) { if (first) return token() }
    return token()
}

@Composable
private fun accept(value: Int): Int = value

@Composable
fun leaveDuringArgumentEvaluation(mode: Int) {
    for (i in 0..2) {
        accept(when (mode) {
            1 -> return
            2 -> break
            3 -> continue
            4 -> error("expected")
            else -> i
        })
    }
}

interface Content {
    @Composable
    fun render(fail: Boolean = false): Any
}

class LibraryContent : Content {
    override fun render(fail: Boolean): Any {
        if (fail) error("expected")
        return token()
    }
}
