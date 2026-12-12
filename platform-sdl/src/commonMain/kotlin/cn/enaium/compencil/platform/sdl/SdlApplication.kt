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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.platform.ApplicationHost
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Key
import cn.enaium.compencil.ui.KeyEvent
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.WindowInsets
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLKeycode
import cn.enaium.sdl.SDLMouseButton
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowEventType
import cn.enaium.sdl.SDLWindowFlags
import kotlin.concurrent.Volatile
import kotlin.time.TimeSource

enum class SdlRendererPreference {
    Auto,
    Vulkan,
    OpenGl,
    OpenGlEs,
    Metal,
    Software,
}

/** Hosts a display list on an SDL window. Auto prefers Vulkan, then Metal, GL, GLES and CPU. */
class SdlApplication(
    private val preference: SdlRendererPreference = SdlRendererPreference.Auto,
    /** Frame rate cap used while the window is visible but does not receive input focus. */
    private val unfocusedRefreshRate: Float = 30f,
    /**
     * Platform density override. Mobile SDL windows expose physical pixels as
     * their logical size, so deriving density from pixel/logical width yields 1
     * and makes every dp-sized control too small. Desktop hosts leave this null
     * and keep deriving density from the high-DPI surface ratio.
     */
    private val contentDensity: Float? = null,
    private val contentFontScale: Float = 1f,
) : ApplicationHost {
    init {
        require(unfocusedRefreshRate > 0f) { "unfocusedRefreshRate must be positive" }
        require(contentDensity == null || contentDensity > 0f) { "contentDensity must be positive" }
        require(contentFontScale > 0f) { "contentFontScale must be positive" }
    }

    private var lastFrame: SdlDeviceRenderer? = null
    private var exitRequested = false

    /** Synchronously reads the last completed frame on the SDL thread, or null while no frame is available. */
    fun readPixels(): SdlFramePixels? = lastFrame?.readPixels()

    /** Finishes the current event-loop iteration and closes the window. Call on the SDL thread. */
    fun requestExit() { exitRequested = true }

    var activeRendererName: String = ""
        private set

    /** Invoked on the SDL thread once the concrete renderer has been created or recovered. */
    var onRendererReady: ((String) -> Unit)? = null

    @Volatile
    private var windowInsets = WindowInsets()

    /** Publishes surface-local insets without changing the SDL window or its swapchain. */
    fun updateWindowInsets(insets: WindowInsets) {
        windowInsets = insets
    }

    override fun run(config: WindowConfig, content: @Composable () -> Unit) {
        exitRequested = false
        SDL.setMainReady()
        check(SDL.init(SDLInitFlags.VIDEO)) { "SDL_Init failed: ${SDL.error()}" }
        try {
            SdlDeviceWindow.open(config, preference).use { surface ->
                activeRendererName = surface.renderer.name
                onRendererReady?.invoke(activeRendererName)
                runLoop(surface, content)
            }
        } finally {
            lastFrame = null
            SDL.quit()
        }
    }


    private fun runLoop(
        surface: SdlDeviceWindow,
        content: @Composable () -> Unit,
    ) {
        val window = surface.window
        DeviceResources().use { resources ->
            val ui = UiComposition()
            resources.releaseWith(ui::close)
            if (contentDensity != null) ui.density = Density(contentDensity, contentFontScale)
            ui.windowInsets = windowInsets
            ui.setContent(content)
            var lastMouseX = 0f
            var lastMouseY = 0f
            val inputBridge = resources.own(SdlInputBridge(window, ui))
            val accessibility = createSdlAccessibilityBridge(window)?.let(resources::own)
            val clock = TimeSource.Monotonic.markNow()
            val frameDelay = frameDelayFor(window)
            val windowId = window.id
            val focusedMask = SDLWindowFlags.INPUT_FOCUS
            fun frameRate(focused: Boolean): Float =
                frameRateFor(focused, window.currentRefreshRate(), unfocusedRefreshRate)
            var focused = window.flags and focusedMask != 0uL
            var schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
            var paused = false
            var initialRaisePending = true
            while (!exitRequested) {
                var refreshChanged = false
                var rendererReset = false
                while (true) {
                    val event = inputBridge.pollEvent() ?: break
                    var primaryPress: cn.enaium.compencil.geometry.Offset? = null
                    if (event.resetsRenderer()) rendererReset = true
                    if (event.changesFrameRate(windowId)) refreshChanged = true
                    when (event) {
                        is SDLEvent.Quit -> return
                        is SDLEvent.Window -> {
                            if (event.windowId != windowId) continue
                            if (event.type == SDLWindowEventType.CLOSE_REQUESTED ||
                                event.type == SDLWindowEventType.DESTROYED
                            ) {
                                return
                            }
                        }
                        is SDLEvent.Key -> ui.keyEvent(event.toUiKey())
                        is SDLEvent.MouseMotion -> {
                            lastMouseX = event.x
                            lastMouseY = event.y
                            ui.pointerEvent(
                                PointerEvent(
                                    PointerEventType.Move,
                                    scaleMouse(window, event.x, event.y),
                                ),
                            )
                        }
                        is SDLEvent.MouseButton -> {
                            lastMouseX = event.x
                            lastMouseY = event.y
                            val type = if (event.down) PointerEventType.Press else PointerEventType.Release
                            val button = when (event.button) {
                                SDLMouseButton.RIGHT -> PointerButton.Secondary
                                SDLMouseButton.MIDDLE -> PointerButton.Middle
                                else -> PointerButton.Primary
                            }
                            val position = scaleMouse(window, event.x, event.y)
                            ui.pointerEvent(PointerEvent(type, position, button = button))
                            if (event.down && button == PointerButton.Primary) primaryPress = position
                        }
                        is SDLEvent.MouseWheel -> {
                            val pixelsPerStep = 48f * ui.density.density
                            ui.pointerEvent(
                                PointerEvent(
                                    PointerEventType.Scroll,
                                    scaleMouse(window, lastMouseX, lastMouseY),
                                    scrollDelta = -event.y * pixelsPerStep,
                                    scrollDeltaX = event.x * pixelsPerStep,
                                ),
                            )
                        }
                        else -> Unit
                    }
                    inputBridge.sync(primaryPress)
                }
                if (refreshChanged) schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                if (rendererReset && !exitRequested) {
                    lastFrame = null
                    surface.recover(SdlDeviceLost("SDL reported a renderer reset"))
                    activeRendererName = surface.renderer.name
                    onRendererReady?.invoke(activeRendererName)
                }

                // Hidden, minimized and fully occluded windows cannot expose a new frame.
                // Keep polling events, but do not advance animations or submit GPU work.
                val pauseMask = SDLWindowFlags.MINIMIZED or SDLWindowFlags.HIDDEN or SDLWindowFlags.OCCLUDED
                if (window.flags and pauseMask != 0uL) {
                    lastFrame = null
                    if (!paused) {
                        paused = true
                        schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                    }
                    SDL.delay(16)
                    continue
                }
                if (paused) {
                    paused = false
                    focused = window.flags and focusedMask != 0uL
                    schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                } else {
                    val nowFocused = window.flags and focusedMask != 0uL
                    if (nowFocused != focused) {
                        focused = nowFocused
                        schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                    }
                }

                val output = window.sizeInPixels
                if (output.x <= 0 || output.y <= 0) {
                    SDL.delay(8)
                    continue
                }
                if (surface.renderer.width != output.x || surface.renderer.height != output.y) lastFrame = null
                updateDensity(ui, window, output.x)
                ui.windowInsets = windowInsets
                ui.sendFrame(clock.elapsedNow().inWholeNanoseconds)
                val displayList = ui.render(output.x, output.y)
                accessibility?.sync(ui.semanticsTree(), output.x, output.y)

                inputBridge.sync()
                surface.drawFrame(displayList, output.x, output.y)
                if (initialRaisePending) {
                    initialRaisePending = false
                    // macOS can finish app activation after the first show/raise pair.
                    // Re-raise once the first frame is mapped and visible.
                    window.raise()
                }
                activeRendererName = surface.renderer.name
                lastFrame = surface.renderer

                if (!exitRequested) {
                    val waitNanos = schedule.delayAfterFrame(clock.elapsedNow().inWholeNanoseconds)
                    if (waitNanos > 0) frameDelay.waitNanos(waitNanos)
                }
            }
        }
    }

    private fun updateDensity(ui: UiComposition, window: SDLWindow, pixelWidth: Int) {
        if (contentDensity != null) return
        val logicalWidth = window.size.x
        if (logicalWidth <= 0) return
        val density = pixelWidth.toFloat() / logicalWidth
        val current = ui.density
        if (density != current.density) ui.density = Density(density, current.fontScale)
    }

    private fun scaleMouse(window: SDLWindow, x: Float, y: Float): cn.enaium.compencil.geometry.Offset {
        val logicalWidth = window.size.x
        val logicalHeight = window.size.y
        val output = window.sizeInPixels
        val scaleX = if (logicalWidth > 0) output.x.toFloat() / logicalWidth else 1f
        val scaleY = if (logicalHeight > 0) output.y.toFloat() / logicalHeight else 1f
        return cn.enaium.compencil.geometry.Offset(x * scaleX, y * scaleY)
    }


    private fun SDLEvent.Key.toUiKey(): KeyEvent {
        val key = when (keycode) {
            SDLKeycode.A -> Key.A
            SDLKeycode.TAB -> Key.Tab
            SDLKeycode.RETURN -> Key.Enter
            SDLKeycode.SPACE -> Key.Space
            SDLKeycode.ESCAPE -> Key.Escape
            SDLKeycode.BACKSPACE -> Key.Backspace
            SDLKeycode.DELETE -> Key.Delete
            SDLKeycode.LEFT -> Key.ArrowLeft
            SDLKeycode.RIGHT -> Key.ArrowRight
            SDLKeycode.UP -> Key.ArrowUp
            SDLKeycode.DOWN -> Key.ArrowDown
            SDLKeycode.HOME -> Key.Home
            SDLKeycode.END -> Key.End
            else -> Key.Unknown
        }
        return KeyEvent(
            key = key,
            isPressed = down,
            isShiftPressed = modifiers and 0x0003 != 0,
            isCtrlPressed = modifiers and 0x00C0 != 0,
            isAltPressed = modifiers and 0x0300 != 0,
            isMetaPressed = modifiers and 0x0C00 != 0,
        )
    }
}
