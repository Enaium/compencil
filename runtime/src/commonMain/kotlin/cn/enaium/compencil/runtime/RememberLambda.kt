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

/**
 * Compiler entry point for memoizing a `@Composable` lambda by its captured
 * values. The lambda expression becomes the `calculation` of a [remember]
 * slot, so the same function instance is reused while every captured value is
 * equal. This keeps restart groups skippable without disabling lambda bodies.
 */
fun <T> rememberComposableLambda0(calculation: () -> T): T =
    currentComposer.remember(calculation)

fun <T> rememberComposableLambda1(key1: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, calculation)

fun <T> rememberComposableLambda2(key1: Any?, key2: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, key2, calculation)

fun <T> rememberComposableLambda3(key1: Any?, key2: Any?, key3: Any?, calculation: () -> T): T =
    currentComposer.remember(key1, key2, key3, calculation)

fun <T> rememberComposableLambda4(
    key1: Any?,
    key2: Any?,
    key3: Any?,
    key4: Any?,
    calculation: () -> T,
): T = currentComposer.remember(key1, key2, key3, key4, calculation)

fun <T> rememberComposableLambda5(
    key1: Any?,
    key2: Any?,
    key3: Any?,
    key4: Any?,
    key5: Any?,
    calculation: () -> T,
): T = currentComposer.remember(key1, key2, key3, key4, key5, calculation)

fun <T> rememberComposableLambda(vararg keys: Any?, calculation: () -> T): T = when (keys.size) {
    0 -> currentComposer.remember(calculation)
    1 -> currentComposer.remember(keys[0], calculation)
    2 -> currentComposer.remember(keys[0], keys[1], calculation)
    3 -> currentComposer.remember(keys[0], keys[1], keys[2], calculation)
    else -> currentComposer.remember(*keys, calculation = calculation)
}
