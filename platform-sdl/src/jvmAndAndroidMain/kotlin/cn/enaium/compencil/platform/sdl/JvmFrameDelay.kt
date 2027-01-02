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

import cn.enaium.sdl.SDLWindow

internal actual fun SDLWindow.currentRefreshRate(): Float = refreshRateFromDisplays(this)

// Active frames wait only a few milliseconds. Sleeping through that gap can
// overshoot the deadline when the CPU enters a low-power state, so short
// waits sleep until one millisecond before the deadline and spin the tail.
// Longer waits (idle or low-refresh hosts) keep the plain precise sleep to
// avoid burning CPU while nothing is animating.
private const val SPIN_WAIT_LIMIT_NANOS = 7_000_000L
private const val SPIN_TAIL_NANOS = 1_000_000L

internal actual fun frameDelayFor(window: SDLWindow): SdlFrameDelay =
    SdlFrameDelay { nanos ->
        if (nanos <= 0L) return@SdlFrameDelay
        if (nanos > SPIN_WAIT_LIMIT_NANOS) {
            if (!SdlJni.delayPrecise(nanos)) delayWholeMillis(nanos)
            return@SdlFrameDelay
        }
        val deadline = System.nanoTime() + nanos
        while (true) {
            val remaining = deadline - System.nanoTime()
            if (remaining <= 0L) break
            if (remaining > SPIN_TAIL_NANOS) {
                val sleep = remaining - SPIN_TAIL_NANOS
                if (!SdlJni.delayPrecise(sleep)) delayWholeMillis(sleep)
            }
        }
    }
