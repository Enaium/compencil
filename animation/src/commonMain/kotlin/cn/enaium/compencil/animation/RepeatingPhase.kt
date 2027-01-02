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

package cn.enaium.compencil.animation

import cn.enaium.compencil.runtime.BroadcastFrameClock
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.FrameCallback
import cn.enaium.compencil.runtime.MutableState
import cn.enaium.compencil.runtime.RememberObserver
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.currentBroadcastFrameClock
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember

private class RepeatingPhaseRunner(
    private val period: Long,
    private val phase: MutableState<Float>,
    clock: BroadcastFrameClock?,
) : FrameCallback, RememberObserver {

    private var start = Long.MIN_VALUE
    private var handle: AutoCloseable? = clock?.addFrameCallback(this)

    override fun onFrame(frameTimeNanos: Long): Boolean {
        if (start == Long.MIN_VALUE) {
            start = frameTimeNanos
            return true
        }
        val elapsed = frameTimeNanos - start
        phase.value = (elapsed % period).toFloat() / period
        return true
    }

    override fun onRemembered() = Unit

    override fun onForgotten() {
        handle?.close()
        handle = null
    }

    override fun onAbandoned() {
        handle?.close()
        handle = null
    }
}

private class SharedRepeatingPhase(
    private val clock: BroadcastFrameClock,
    private val period: Long,
) : FrameCallback {
    val state: MutableState<Float> = mutableStateOf(0f)
    var references = 0
    private var start = Long.MIN_VALUE
    private var handle: AutoCloseable? = null

    fun acquire() {
        if (references == 0) {
            start = Long.MIN_VALUE
            handle = clock.addFrameCallback(this)
        }
        references++
    }

    fun release() {
        references--
        if (references == 0) {
            handle?.close()
            handle = null
        }
    }

    override fun onFrame(frameTimeNanos: Long): Boolean {
        if (start == Long.MIN_VALUE) {
            start = frameTimeNanos
            return true
        }
        val elapsed = frameTimeNanos - start
        state.value = (elapsed % period).toFloat() / period
        return true
    }
}

private class RepeatingPhaseHolder(
    val phase: State<Float>,
    private val release: () -> Unit,
) : RememberObserver {
    private var closed = false

    private fun close() {
        if (!closed) {
            closed = true
            release()
        }
    }

    override fun onRemembered() = Unit
    override fun onForgotten() = close()
    override fun onAbandoned() = close()
}

private val sharedRepeatingPhases = HashMap<BroadcastFrameClock, HashMap<Int, SharedRepeatingPhase>>()

/** A linear phase in [0, 1) that repeats on the composition's frame clock. */
@Composable
fun rememberRepeatingPhase(durationMillis: Int): State<Float> {
    require(durationMillis > 0)
    val clock = currentBroadcastFrameClock()
    if (clock != null) {
        val holder = remember(durationMillis) {
            val clockPhases = sharedRepeatingPhases.getOrPut(clock) { HashMap() }
            val shared = clockPhases.getOrPut(durationMillis) {
                SharedRepeatingPhase(clock, durationMillis * 1_000_000L)
            }
            shared.acquire()
            RepeatingPhaseHolder(shared.state) {
                shared.release()
                if (shared.references == 0) {
                    clockPhases.remove(durationMillis)
                    if (clockPhases.isEmpty()) sharedRepeatingPhases.remove(clock)
                }
            }
        }
        return holder.phase
    }
    val phase = remember(durationMillis) { mutableStateOf(0f) }
    remember(durationMillis) {
        RepeatingPhaseRunner(durationMillis * 1_000_000L, phase, null)
    }
    return phase
}
