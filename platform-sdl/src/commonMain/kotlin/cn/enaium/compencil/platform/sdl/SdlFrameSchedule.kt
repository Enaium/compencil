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

import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowEventType
import kotlin.math.roundToLong

/** Keeps a steady sequence of deadlines across ordinary scheduler wake-up jitter. */
internal class SdlFrameSchedule(refreshRate: Float, startNanos: Long) {
    internal val period = if (refreshRate.isFinite() && refreshRate >= 1f) {
        (1_000_000_000.0 / refreshRate).roundToLong().coerceAtLeast(1L)
    } else {
        16_666_667L // 60 Hz when the video driver reports no refresh rate.
    }
    private var deadline = startNanos

    fun delayAfterFrame(now: Long): Long {
        deadline += period
        val remaining = deadline - now
        if (remaining <= -period) deadline = now
        return remaining.coerceAtLeast(0L)
    }
}

/**
 * sdl-kmp's native display enumeration frees SDL-owned pointer arrays with
 * Kotlin's allocator, which corrupts the heap on Windows. Native targets query
 * the display mode directly from the SDL cinterop instead.
 */
internal expect fun SDLWindow.currentRefreshRate(): Float

internal fun refreshRateFromDisplays(window: SDLWindow): Float {
    val id = window.displayId
    try {
        for (index in 0 until SDL.numDisplays) {
            SDL.getDisplay(index).use { display ->
                if (display.id == id) return display.currentMode.refreshRate
            }
        }
    } catch (_: IllegalArgumentException) {
        // SDL enumerates again for each index. A display may have just disconnected.
    } catch (_: IllegalStateException) {
        // Some video drivers have no current display mode.
    }
    return 0f
}

internal fun SDLEvent.changesFrameRate(hostWindowId: Int): Boolean = when (this) {
    is SDLEvent.Window -> windowId == hostWindowId && type == SDLWindowEventType.DISPLAY_CHANGED
    is SDLEvent.Display -> type == SDLEventType.DISPLAY_CURRENT_MODE_CHANGED
    is SDLEvent.Unknown -> type == SDLEventType.DISPLAY_CURRENT_MODE_CHANGED
    else -> false
}

/** True when the event changes the drawable size or visibility of an idle window. */
internal fun SDLEvent.invalidatesWindow(hostWindowId: Int): Boolean {
    if (this !is SDLEvent.Window || windowId != hostWindowId) return false
    return when (type) {
        SDLWindowEventType.SHOWN,
        SDLWindowEventType.EXPOSED,
        SDLWindowEventType.RESIZED,
        SDLWindowEventType.PIXEL_SIZE_CHANGED,
        SDLWindowEventType.METAL_VIEW_RESIZED,
        SDLWindowEventType.MAXIMIZED,
        SDLWindowEventType.RESTORED,
        SDLWindowEventType.DISPLAY_SCALE_CHANGED,
        SDLWindowEventType.SAFE_AREA_CHANGED,
        SDLWindowEventType.ENTER_FULLSCREEN,
        SDLWindowEventType.LEAVE_FULLSCREEN,
        SDLWindowEventType.HDR_STATE_CHANGED,
        -> true
        else -> false
    }
}

internal fun interface SdlFrameDelay {
    fun waitNanos(nanos: Long)
}

/** Caps a visible but unfocused window without exceeding the display refresh rate. */
internal fun frameRateFor(focused: Boolean, refreshRate: Float, unfocusedRefreshRate: Float): Float =
    if (focused) refreshRate
    else minOf(unfocusedRefreshRate, refreshRate.takeIf { it > 0f } ?: unfocusedRefreshRate)

internal expect fun frameDelayFor(window: SDLWindow): SdlFrameDelay

internal fun delayWholeMillis(nanos: Long) = SDL.delay(((nanos + 999_999) / 1_000_000).toInt())
