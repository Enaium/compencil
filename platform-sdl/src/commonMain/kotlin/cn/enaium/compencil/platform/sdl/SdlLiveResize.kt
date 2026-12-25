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
import cn.enaium.sdl.SDLEventRaw
import cn.enaium.sdl.SDLWindowEventType
import kotlin.time.TimeSource

/** The fields of a raw SDL window event needed for live-resize dispatch. */
internal data class SdlRawWindowEvent(
    val type: Int,
    val windowId: Int,
    val data1: Int,
    val data2: Int,
)

internal expect fun SDLEventRaw.windowEventInfo(): SdlRawWindowEvent?

/**
 * Whether the platform drives interactive resize in a modal loop that blocks
 * the manual SDL event loop (Cocoa tracking loops and Windows sizing loops).
 */
internal fun needsInlineLiveResize(): Boolean {
    val driver = SDL.getCurrentVideoDriver()
    return driver == "cocoa" || driver == "windows"
}

/**
 * Presents frames inline while macOS or Windows resizes a window.
 *
 * SDL delivers resize notifications inside AppKit's modal tracking loop or
 * the Windows sizing loop. A manual SDL event loop is blocked in SDL_PollEvent
 * for the duration of the drag, so queued PIXEL_SIZE_CHANGED events are not
 * drained until the mouse is released and the window server stretches the
 * previous frame in the meantime. An SDL event watch runs synchronously while
 * SDL dispatches those events, so the host can relayout and present a frame for
 * each new drawable size.
 */
internal class SdlLiveResizeWatcher(
    private val windowId: Int,
    private val render: () -> Unit,
    private val onError: (Throwable) -> Unit,
) : AutoCloseable {
    private var installed = false
    private var closed = false
    private var rendering = false
    private var lastRenderNanos = Long.MIN_VALUE
    private val clock = TimeSource.Monotonic.markNow()

    private val filter: (SDLEventRaw) -> Boolean = { raw ->
        if (!closed && !rendering) {
            val event = raw.windowEventInfo()
            if (event != null && event.windowId == windowId && event.isLiveResizeFrame()) {
                val now = clock.elapsedNow().inWholeNanoseconds
                val throttled = event.type == SDLWindowEventType.EXPOSED &&
                    lastRenderNanos != Long.MIN_VALUE &&
                    now - lastRenderNanos < LIVE_RESIZE_MIN_INTERVAL_NANOS
                if (!throttled) {
                    rendering = true
                    try {
                        render()
                        lastRenderNanos = now
                    } catch (error: Throwable) {
                        onError(error)
                    } finally {
                        rendering = false
                    }
                }
            }
        }
        true
    }

    fun start() {
        if (closed || installed) return
        installed = SDL.addEventWatch(filter)
    }

    override fun close() {
        if (closed) return
        closed = true
        if (installed) {
            SDL.removeEventWatch(filter)
            installed = false
        }
    }

    private companion object {
        /** Caps SDL's 60 Hz live-resize timer when resize steps already rendered. */
        const val LIVE_RESIZE_MIN_INTERVAL_NANOS = 8_000_000L
    }
}

private fun SdlRawWindowEvent.isLiveResizeFrame(): Boolean = when (type) {
    // PIXEL_SIZE_CHANGED runs after SDL's swapchain/drawable watchers have
    // observed the new extent and before SDL queues the event for the loop.
    SDLWindowEventType.PIXEL_SIZE_CHANGED,
    SDLWindowEventType.METAL_VIEW_RESIZED,
    -> true
    // SDL's Cocoa live-resize timer sends EXPOSED with data1 == 1 at 60 Hz.
    SDLWindowEventType.EXPOSED -> data1 == 1
    else -> false
}
