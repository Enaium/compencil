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
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.lifecycle.LifecycleOwner
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.ViewModelStoreOwner
import cn.enaium.compencil.platform.ApplicationHost
import cn.enaium.compencil.platform.PlatformBackBridge
import cn.enaium.compencil.platform.SemanticsAccessibilityTree
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.BackResult
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.ui.WindowInsets
import cn.enaium.compencil.theme.SystemAppearance
import cn.enaium.compencil.thorvg.installThorVgImageDecoder
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLMouseButton
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowEventType
import cn.enaium.sdl.SDLWindowFlags
import kotlin.concurrent.Volatile
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private fun Float.hasFractionalPart(): Boolean = isFinite() && this % 1f != 0f

/**
 * macOS trackpads report precise deltas as fractions of a scroll step
 * (Cocoa passes `scrollingDeltaY * 0.1` through SDL). A discrete wheel sends
 * integer steps. Detecting the fractional form keeps continuous trackpad
 * gestures from being multiplied by the wheel-notch factor.
 */
internal fun isPreciseWheelDelta(x: Float, y: Float): Boolean =
    x.hasFractionalPart() || y.hasFractionalPart()

/**
 * Converts one SDL wheel unit to device pixels.
 *
 * On macOS a precise trackpad unit is one tenth of a point, so it maps to ten
 * pixels per density unit. Discrete wheel notches map to three text lines
 * regardless of the pointing device.
 */
internal fun wheelPixelsPerStep(precise: Boolean, density: Float): Float =
    (if (precise) 10f else 48f) * density

/** Dispatches a back event to the active SDL application from a host UI thread. */
fun dispatchActiveSdlBackBlocking(): Boolean =
    SdlApplication.activeInstance?.dispatchBackBlocking() == true

/**
 * Returns the active SDL window's in-process accessibility tree when its host
 * uses the shared fallback bridge, or null when a native bridge is active or
 * no window is running.
 */
fun activeSdlAccessibilityTree(): SemanticsAccessibilityTree? =
    SdlApplication.activeInstance?.accessibilityTree

/** Publishes the host's latest system-bar, IME and cutout insets to the active SDL composition. */
fun updateActiveSdlWindowInsets(insets: WindowInsets) {
    val application = SdlApplication.activeInstance
    if (application != null) {
        application.updateWindowInsets(insets)
    } else {
        SdlApplication.pendingWindowInsets = insets
    }
}

/** Updates display density and font scale without recreating the Android host. */
fun updateActiveSdlDensity(density: Float, fontScale: Float) {
    if (density > 0f && fontScale > 0f) {
        SdlApplication.activeInstance?.updateContentDensity(density, fontScale)
    }
}

internal expect fun <T> blockForResult(block: suspend () -> T): T

private class RenderFrame(val displayList: DisplayList, val width: Int, val height: Int)

enum class SdlRendererPreference {
    Auto,
    Vulkan,
    OpenGl,
    OpenGlEs,
    Metal,
    Software,
}

/** Hosts a display list on an SDL window. Auto prefers Metal on Apple platforms and Vulkan elsewhere. */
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
    private val systemAppearanceProvider: () -> SystemAppearance = ::platformSystemAppearance,
    private val externalLifecycleOwner: LifecycleOwner? = null,
    private val externalViewModelStoreOwner: ViewModelStoreOwner? = null,
    private val externalSavedStateRegistryOwner: cn.enaium.compencil.lifecycle.viewmodel.SavedStateRegistryOwner? = null,
    private val initialSavedState: SavedState? = null,
    private val savedStateStore: SdlSavedStateStore? = null,
) : ApplicationHost, PlatformBackBridge {
    init {
        require(unfocusedRefreshRate > 0f) { "unfocusedRefreshRate must be positive" }
        require(contentDensity == null || contentDensity > 0f) { "contentDensity must be positive" }
        require(contentFontScale > 0f) { "contentFontScale must be positive" }
        sdlMainLoop().install()
        installThorVgImageDecoder()
    }

    @Volatile
    private var lastFrame: SdlDeviceRenderer? = null
    @Volatile
    private var renderError: Throwable? = null
    @Volatile
    private var pendingRecovery = false
    @Volatile
    private var backgroundRender = false
    private val renderMutex = Mutex()
    private var exitRequested = false

    /** Saves the active composition's saved state. Call on the SDL thread. */
    fun saveSavedState(): SavedState? = activeComposition?.saveSavedState()

    /**
     * Saves composition state from a host thread by marshalling the capture to
     * the SDL thread and waiting for the result. Returns null if the event loop
     * is not accepting work or does not answer before the timeout.
     */
    internal fun saveSavedStateBlocking(): SavedState? {
        if (!running) return null
        return blockForResult {
            withTimeoutOrNull(1_500) {
                val result = CompletableDeferred<SavedState?>()
                if (!saveRequests.trySend(SaveRequest(result)).isSuccess) {
                    return@withTimeoutOrNull null
                }
                result.await()
            }
        }
    }

    /**
     * Requests a composition snapshot from the SDL thread without blocking the
     * caller. Hosts call this on pause so the snapshot is ready before Android
     * asks for instance state.
     */
    internal fun requestSaveSavedState(onSaved: ((SavedState?) -> Unit)? = null): Boolean {
        if (!running) return false
        val sent = saveRequests.trySend(SaveRequest(onSaved = onSaved)).isSuccess
        if (sent) latestSavedState = null
        return sent
    }

    internal fun latestSavedState(): SavedState? = latestSavedState

    /** Synchronously reads the last completed frame, or null while no frame is available. */
    fun readPixels(): SdlFramePixels? {
        if (!backgroundRender) return lastFrame?.readPixels()
        return blockForResult { renderMutex.withLock { lastFrame?.readPixels() } }
    }

    /** Finishes the current event-loop iteration and closes the window. Call on the SDL thread. */
    fun requestExit() { exitRequested = true }

    @Volatile
    var activeRendererName: String = ""
        private set

    /** Number of renderer device-loss recoveries performed by the last [run]. */
    @Volatile
    var rendererRecoveryCount: Int = 0
        private set

    /** Invoked on the SDL thread once the concrete renderer has been created or recovered. */
    var onRendererReady: ((String) -> Unit)? = null

    @Volatile
    private var windowInsets = WindowInsets()

    @Volatile
    private var currentContentDensity: Float? = contentDensity

    @Volatile
    private var currentContentFontScale: Float = contentFontScale

    @Volatile
    private var activeComposition: UiComposition? = null

    @Volatile
    private var activeAccessibility: SdlAccessibilityBridge? = null

    /** Retained in-process accessibility tree for hosts without a native accessibility API. */
    val accessibilityTree: SemanticsAccessibilityTree?
        get() = activeAccessibility?.inProcessTree

    @Volatile
    private var running = false

    private sealed interface BackRequest {
        class Dispatch(val event: BackEvent, val onResult: (Boolean) -> Unit) : BackRequest
        class Started(val event: BackEvent) : BackRequest
        class Progressed(val event: BackEvent) : BackRequest
        object Cancelled : BackRequest
        class Committed(val onResult: (Boolean) -> Unit) : BackRequest
    }

    private val backRequests = Channel<BackRequest>(Channel.UNLIMITED)
    private val accessibilityActions = Channel<() -> Unit>(Channel.UNLIMITED)
    private val accessibilitySyncRequests = Channel<Unit>(Channel.UNLIMITED)

    /**
     * Requests a fresh semantics snapshot on the next SDL frame. Hosts call this
     * when a native accessibility service becomes enabled.
     */
    internal fun requestAccessibilitySync() {
        accessibilitySyncRequests.trySend(Unit)
    }

    private class SaveRequest(
        val result: CompletableDeferred<SavedState?>? = null,
        val onSaved: ((SavedState?) -> Unit)? = null,
    )

    @Volatile
    private var latestSavedState: SavedState? = null

    private val saveRequests = Channel<SaveRequest>(Channel.UNLIMITED)

    /**
     * Dispatches a platform back intent on the window event-loop thread.
     *
     * Platform callbacks that run on another thread must use
     * [dispatchBack] with a callback instead; this method is for the SDL loop
     * itself and for tests.
     */
    fun dispatchBack(): Boolean = activeComposition?.dispatchBack() == true

    override fun dispatchBack(event: BackEvent, onResult: (Boolean) -> Unit): Boolean {
        if (!running) return false
        return backRequests.trySend(BackRequest.Dispatch(event, onResult)).isSuccess
    }

    /** Starts a predictive back gesture on the SDL thread; returns false if not running. */
    fun dispatchBackStarted(event: BackEvent): Boolean {
        if (!running) return false
        return backRequests.trySend(BackRequest.Started(event)).isSuccess
    }

    /** Reports a predictive back progress update on the SDL thread. */
    fun dispatchBackProgressed(event: BackEvent): Boolean {
        if (!running) return false
        return backRequests.trySend(BackRequest.Progressed(event)).isSuccess
    }

    /** Cancels a predictive back gesture on the SDL thread. */
    fun dispatchBackCancelled(): Boolean {
        if (!running) return false
        return backRequests.trySend(BackRequest.Cancelled).isSuccess
    }

    /** Commits a predictive back gesture and reports whether the UI consumed it. */
    fun dispatchBackCommitted(onResult: (Boolean) -> Unit): Boolean {
        if (!running) return false
        return backRequests.trySend(BackRequest.Committed(onResult)).isSuccess
    }

    private fun flushBackRequests(ui: UiComposition) {
        while (true) {
            when (val request = backRequests.tryReceive().getOrNull() ?: break) {
                is BackRequest.Dispatch -> request.onResult(ui.dispatchBack(request.event))
                is BackRequest.Started -> ui.backDispatcher.dispatchBackStarted(request.event)
                is BackRequest.Progressed -> ui.backDispatcher.dispatchBackProgressed(request.event)
                BackRequest.Cancelled -> ui.backDispatcher.dispatchBackCancelled()
                is BackRequest.Committed -> {
                    val result = ui.backDispatcher.dispatchBackCommitted()
                    request.onResult(
                        if (result == BackResult.Consumed) true
                        else ui.dispatchBack(BackEvent()),
                    )
                }
            }
        }
    }

    private fun flushSaveRequests(ui: UiComposition) {
        while (true) {
            val request = saveRequests.tryReceive().getOrNull() ?: break
            val state = ui.saveSavedState()
            request.onSaved?.invoke(state)
            latestSavedState = state
            request.result?.complete(state)
        }
    }

    /** Publishes surface-local insets without changing the SDL window or its swapchain. */
    fun updateWindowInsets(insets: WindowInsets) {
        windowInsets = insets
    }

    /** Updates the composition density when the host configuration changes. */
    fun updateContentDensity(density: Float, fontScale: Float) {
        currentContentDensity = density
        currentContentFontScale = fontScale
        activeComposition?.density = Density(density, fontScale)
    }

    override fun run(config: WindowConfig, content: @Composable () -> Unit) {
        exitRequested = false
        val mainLoop = sdlMainLoop()
        mainLoop.install()
        SDL.setMainReady()
        // TouchFinger events are mapped directly below; disabling SDL's
        // synthetic touch-to-mouse stream prevents duplicate pointer events.
        SDL.setHint("SDL_TOUCH_MOUSE_EVENTS", "0")
        check(SDL.init(SDLInitFlags.VIDEO)) { "SDL_Init failed: ${SDL.error()}" }
        // macOS Cmd+W asks the window to close; keep the process alive so it
        // can hide instead of sending SDL_EVENT_QUIT for the last window.
        if (SDL.getCurrentVideoDriver() == "cocoa") {
            SDL.setHint("SDL_QUIT_ON_LAST_WINDOW_CLOSE", "0")
        }
        activeInstance = this
        pendingWindowInsets?.let {
            windowInsets = it
            pendingWindowInsets = null
        }
        mainLoop.enter()
        try {
            SdlDeviceWindow.open(config, preference, deferPresentation = true).use { surface ->
                activeRendererName = surface.rendererName
                onRendererReady?.invoke(activeRendererName)
                try {
                    runLoop(surface, content)
                } finally {
                    rendererRecoveryCount = surface.recoveryCount
                }
            }
        } finally {
            try {
                lastFrame = null
                if (activeInstance === this) activeInstance = null
                SDL.quit()
            } finally {
                mainLoop.leave()
            }
        }
    }

    /** Dispatches a back event from a non-SDL thread and waits for the composition result. */
    internal fun dispatchBackBlocking(): Boolean = blockForResult {
        withTimeoutOrNull(1_500) {
            val result = CompletableDeferred<Boolean>()
            if (!dispatchBack(BackEvent()) { result.complete(it) }) return@withTimeoutOrNull false
            result.await()
        } ?: false
    }

    /** Commits a predictive back gesture from a non-SDL thread and waits for the result. */
    internal fun dispatchBackCommittedBlocking(): Boolean = blockForResult {
        withTimeoutOrNull(1_500) {
            val result = CompletableDeferred<Boolean>()
            if (!dispatchBackCommitted { result.complete(it) }) return@withTimeoutOrNull false
            result.await()
        } ?: false
    }


    private fun runLoop(
        surface: SdlDeviceWindow,
        content: @Composable () -> Unit,
    ) {
        val window = surface.window
        val mainLoop = sdlMainLoop()
        DeviceResources().use { resources ->
            val platformViewHost = createSdlPlatformViewHost(window)?.also(resources::own)
            val restoredState = initialSavedState
                ?: savedStateStore?.let { runCatching { it.load() }.getOrNull() }
            val ui = UiComposition(
                externalViewModelStoreOwner = externalViewModelStoreOwner,
                externalLifecycleOwner = externalLifecycleOwner,
                externalSavedStateRegistryOwner = externalSavedStateRegistryOwner,
                initialSavedState = restoredState,
                clipboardManager = SdlClipboardManager(),
            )
            ui.recomposer.recompositionBudgetNanos = 1_000_000L
            activeComposition = ui
            running = true
            resources.releaseWith(ui::close)
            ui.textEngine = resources.own(SdlLazyTextEngine(::createSdlDefaultTextEngine))
            currentContentDensity?.let { ui.density = Density(it, currentContentFontScale) }
            ui.windowInsets = windowInsets
            ui.systemAppearance = systemAppearanceProvider()
            ui.setContent {
                val viewHost = platformViewHost
                if (viewHost != null) viewHost.ProvideContent(content) else content()
            }
            // SDL_GPU swapchain acquisition and presentation must run on the
            // window-owning thread. Keep presentation and device recovery on
            // the SDL loop; a background renderer is only safe for backends
            // with an explicit cross-thread present contract.
            backgroundRender = false
            val renderFrames = if (backgroundRender) Channel<RenderFrame>(Channel.CONFLATED) else null
            val renderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
            val renderJob = if (renderFrames != null) renderScope.launch {
                for (frame in renderFrames) {
                    try {
                        renderMutex.withLock {
                            if (pendingRecovery) {
                                pendingRecovery = false
                                surface.recover(SdlDeviceLost("SDL reported a renderer reset"))
                                activeRendererName = surface.rendererName
                            }
                            surface.drawFrame(frame.displayList, frame.width, frame.height, direct = true)
                            lastFrame = surface.renderer
                        }
                    } catch (error: Throwable) {
                        renderError = error
                        break
                    }
                }
            } else null
            var lastMouseX = 0f
            var lastMouseY = 0f
            val activeTouches = HashMap<Int, Offset>()
            val inputBridge = resources.own(SdlInputBridge(window, ui))
            val accessibility = createSdlAccessibilityBridge(window)?.let {
                it.setActionDispatcher { action -> accessibilityActions.trySend(action) }
                resources.own(it)
            }
            activeAccessibility = accessibility
            val clock = TimeSource.Monotonic.markNow()
            val frameDelay = frameDelayFor(window)
            val windowId = window.id
            val focusedMask = SDLWindowFlags.INPUT_FOCUS
            fun frameRate(focused: Boolean): Float =
                frameRateFor(focused, window.currentRefreshRate(), unfocusedRefreshRate)
            var focused = window.flags and focusedMask != 0uL
            ui.windowFocused = focused
            var schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
            var paused = false
            var windowHiddenForActivation = false
            var firstFramePending = true
            var resumeFrames = 0
            var renderedOutputWidth = -1
            var renderedOutputHeight = -1
            var appearanceCountdown = 0
            var frameInProgress = false
            val cocoaDriver = SDL.getCurrentVideoDriver() == "cocoa"
            val cocoaWheelPrecision = cocoaDriver
            var preciseWheel = false
            var lastWheelNanos = 0L
            fun hideWindowForMacShortcut() {
                ui.clearFocus()
                window.hide()
                if (hideApplication()) {
                    windowHiddenForActivation = true
                } else {
                    // Without the AppKit activation bridge, minimize so the
                    // window remains restorable from the Dock.
                    window.show()
                    window.minimize()
                }
                lastFrame = null
                inputBridge.sync()
            }
            fun renderDirect(outputWidth: Int, outputHeight: Int, reveal: Boolean): Boolean {
                frameInProgress = true
                try {
                    val frameClockNanos = clock.elapsedNow().inWholeNanoseconds
                    ui.frameIntervalNanos = schedule.period
                    ui.sendFrame(frameClockNanos)
                    val displayList = ui.render(outputWidth, outputHeight)
                    if (accessibility?.requiresSync == true) {
                        accessibility.sync(ui.semanticsTree(), outputWidth, outputHeight)
                    }
                    val presented = surface.drawFrame(displayList, outputWidth, outputHeight, direct = true)
                    if (presented) {
                        lastFrame = surface.renderer
                        activeRendererName = surface.rendererName
                        if (firstFramePending && reveal) {
                            firstFramePending = false
                            // The window is shown transparent until its first frame
                            // is presented, so no black surface flashes during startup.
                            // Give the submitted presentable one refresh interval so the
                            // window becomes visible with the rendered frame already on screen.
                            val refreshRate = window.currentRefreshRate()
                            SDL.delay(if (refreshRate > 1f) (1000f / refreshRate).toInt() + 6 else 22)
                            surface.reveal()
                        }
                    } else {
                        // Swapchain/surface unavailable: keep the pending UI frame and retry.
                        ui.requestFrame()
                    }
                    return presented
                } finally {
                    frameInProgress = false
                }
            }
            fun renderLiveResizeFrame() {
                if (frameInProgress || exitRequested || firstFramePending || paused || renderError != null) return
                val pauseMask = SDLWindowFlags.MINIMIZED or SDLWindowFlags.HIDDEN or SDLWindowFlags.OCCLUDED
                if (window.flags and pauseMask != 0uL) return
                val output = window.sizeInPixels
                if (output.x <= 0 || output.y <= 0) return
                updateDensity(ui, window, output.x)
                ui.windowInsets = windowInsets
                ui.requestFrame()
                if (renderDirect(output.x, output.y, reveal = false)) {
                    renderedOutputWidth = output.x
                    renderedOutputHeight = output.y
                }
            }
            val liveResizeWatcher = if (needsInlineLiveResize() && renderFrames == null) {
                SdlLiveResizeWatcher(
                    windowId = windowId,
                    render = { renderLiveResizeFrame() },
                    onError = { error -> renderError = error },
                ).also { it.start() }
            } else null
            try {
            while (!exitRequested) {
                mainLoop.drain()
                platformViewHost?.sync()
                while (true) {
                    val action = accessibilityActions.tryReceive().getOrNull() ?: break
                    try {
                        action()
                    } catch (error: Throwable) {
                        renderError = error
                        break
                    }
                }
                renderError?.let { throw it }
                flushBackRequests(ui)
                flushSaveRequests(ui)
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
                            if (event.type == SDLWindowEventType.CLOSE_REQUESTED) {
                                if (cocoaDriver) {
                                    // macOS maps Cmd+W and the red close button to a
                                    // close request. Hide the window instead so the
                                    // application keeps running; Cmd+Q still quits.
                                    hideWindowForMacShortcut()
                                    continue
                                }
                                return
                            }
                            if (event.type == SDLWindowEventType.DESTROYED) return
                            when (event.type) {
                                SDLWindowEventType.MOUSE_ENTER -> ui.pointerEvent(
                                    event.toPointerEvent(
                                        PointerEventType.Enter,
                                        scaleMouse(window, lastMouseX, lastMouseY),
                                        pointerType = PointerType.Mouse,
                                    ),
                                )
                                SDLWindowEventType.MOUSE_LEAVE -> ui.pointerEvent(
                                    event.toPointerEvent(
                                        PointerEventType.Exit,
                                        scaleMouse(window, lastMouseX, lastMouseY),
                                        pointerType = PointerType.Mouse,
                                    ),
                                )
                                else -> Unit
                            }
                            if (event.invalidatesWindow(windowId)) ui.requestFrame()
                        }
                        is SDLEvent.Key -> {
                            if (cocoaDriver && event.hidesWindowOnMacShortcut()) {
                                hideWindowForMacShortcut()
                                continue
                            }
                            ui.keyEvent(event.toUiKey())
                        }
                        is SDLEvent.MouseMotion -> {
                            lastMouseX = event.x
                            lastMouseY = event.y
                            ui.pointerEvent(
                                event.toPointerEvent(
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
                            ui.pointerEvent(event.toPointerEvent(type, position, button = button))
                            if (event.down && button == PointerButton.Primary) primaryPress = position
                        }
                        is SDLEvent.TouchFinger -> {
                            val type = when (event.type) {
                                SDLEventType.FINGER_DOWN -> PointerEventType.Press
                                SDLEventType.FINGER_MOTION -> PointerEventType.Move
                                SDLEventType.FINGER_UP, SDL_EVENT_FINGER_CANCELED -> PointerEventType.Release
                                else -> null
                            }
                            if (type != null) {
                                val pixels = window.sizeInPixels
                                val pointerId = (event.touchId.toLong() * 31L + event.fingerId.toLong()).toInt()
                                val position = Offset(event.x * pixels.x, event.y * pixels.y)
                                if (type == PointerEventType.Release) {
                                    activeTouches.remove(pointerId)
                                } else {
                                    activeTouches[pointerId] = position
                                }
                                if (type == PointerEventType.Press) primaryPress = position
                                ui.pointerEvent(
                                    event.toPointerEvent(
                                        type,
                                        position,
                                        pointerId = pointerId,
                                        pressure = if (type == PointerEventType.Release) 0f else event.pressure,
                                        pointerType = PointerType.Touch,
                                    ),
                                )
                            }
                        }
                        is SDLEvent.MouseWheel -> {
                            val now = clock.elapsedNow().inWholeNanoseconds
                            if (now - lastWheelNanos > 120_000_000L) preciseWheel = false
                            lastWheelNanos = now
                            if (cocoaWheelPrecision && isPreciseWheelDelta(event.x, event.y)) {
                                preciseWheel = true
                            }
                            val pixelsPerStep = wheelPixelsPerStep(
                                preciseWheel && cocoaWheelPrecision,
                                ui.density.density,
                            )
                            ui.pointerEvent(
                                event.toPointerEvent(
                                    PointerEventType.Scroll,
                                    scaleMouse(window, lastMouseX, lastMouseY),
                                    scrollDelta = -event.y * pixelsPerStep,
                                    scrollDeltaX = event.x * pixelsPerStep,
                                    isPreciseWheel = preciseWheel && cocoaWheelPrecision,
                                ),
                            )
                        }
                        is SDLEvent.Unknown -> if (event.type == SDL_EVENT_FINGER_CANCELED) {
                            // Some sdl-kmp targets omit FINGER_CANCELED from their
                            // typed event switch; release every active touch so a
                            // system-interrupted gesture cannot leave a pointer down.
                            for ((pointerId, position) in activeTouches) {
                                ui.pointerEvent(
                                    event.toPointerEvent(
                                        PointerEventType.Release,
                                        position,
                                        pointerId = pointerId,
                                        pressure = 0f,
                                        pointerType = PointerType.Touch,
                                    ),
                                )
                            }
                            activeTouches.clear()
                        }
                        else -> Unit
                    }
                    inputBridge.sync(primaryPress)
                }
                if (windowHiddenForActivation && !isApplicationHidden()) {
                    windowHiddenForActivation = false
                    window.show()
                    window.raise()
                    ui.requestFrame()
                }
                if (refreshChanged) schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                if (rendererReset && !exitRequested) {
                    lastFrame = null
                    ui.requestFrame()
                    if (surface.renderer is SdlGpuRenderer) {
                        // Android emits SDL_EVENT_RENDER_DEVICE_RESET while restoring
                        // its EGL context even for SDL_GPU windows. SDL_GPU recreates
                        // its own surface/swapchain on acquire or present surface loss,
                        // so keep the GPU device and just drive frames until it catches up.
                        resumeFrames = maxOf(resumeFrames, 30)
                    } else if (backgroundRender) {
                        pendingRecovery = true
                    } else {
                        surface.recover(SdlDeviceLost("SDL reported a renderer reset"))
                        activeRendererName = surface.rendererName
                        onRendererReady?.invoke(activeRendererName)
                    }
                }

                // Hidden, minimized and fully occluded windows cannot expose a new frame.
                // Keep polling events, but do not advance animations or submit GPU work.
                val pauseMask = SDLWindowFlags.MINIMIZED or SDLWindowFlags.HIDDEN or SDLWindowFlags.OCCLUDED
                if (window.flags and pauseMask != 0uL && !firstFramePending) {
                    lastFrame = null
                    val nowFocused = window.flags and focusedMask != 0uL
                    if (nowFocused != focused) {
                        focused = nowFocused
                        ui.windowFocused = focused
                    }
                    if (!paused) {
                        paused = true
                        schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                    }
                    if (!mainLoop.hasPendingWork()) SDL.delay(16)
                    continue
                }
                if (paused) {
                    paused = false
                    ui.requestFrame()
                    // Android destroys and recreates the native window surface while an
                    // Activity is backgrounded. SDL_GPU only notices surface loss on a
                    // submit/acquire, so keep presenting a short burst after resume until
                    // its surface and swapchain have been recreated.
                    resumeFrames = maxOf(resumeFrames, 30)
                    focused = window.flags and focusedMask != 0uL
                    ui.windowFocused = focused
                    schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                } else {
                    val nowFocused = window.flags and focusedMask != 0uL
                    if (nowFocused != focused) {
                        focused = nowFocused
                        ui.windowFocused = focused
                        schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
                    }
                }

                if (appearanceCountdown-- <= 0) {
                    val appearance = systemAppearanceProvider()
                    if (ui.systemAppearance != appearance) ui.systemAppearance = appearance
                    appearanceCountdown = 30
                }

                val output = window.sizeInPixels
                if (output.x <= 0 || output.y <= 0) {
                    if (!mainLoop.hasPendingWork()) SDL.delay(8)
                    continue
                }
                // Live resizing can change the drawable size faster than (or
                // without) SDL delivering a resize event. Always redraw with
                // the new pixel extent so the last frame is never stretched.
                if (output.x != renderedOutputWidth || output.y != renderedOutputHeight) {
                    renderedOutputWidth = output.x
                    renderedOutputHeight = output.y
                    ui.requestFrame()
                }
                updateDensity(ui, window, output.x)
                ui.windowInsets = windowInsets
                inputBridge.sync()
                accessibility?.poll()
                val accessibilityEnabled = accessibilitySyncRequests.tryReceive().isSuccess
                if (accessibilityEnabled || accessibility?.consumeSyncRequest() == true) ui.requestFrame()
                renderError?.let { throw it }
                if (resumeFrames > 0) ui.requestFrame()
                if (ui.hasFrameWork) {
                    if (renderFrames != null) {
                        val frameClockNanos = clock.elapsedNow().inWholeNanoseconds
                        ui.frameIntervalNanos = schedule.period
                        ui.sendFrame(frameClockNanos)
                        val displayList = ui.render(output.x, output.y)
                        if (accessibility?.requiresSync == true) {
                            accessibility.sync(ui.semanticsTree(), output.x, output.y)
                        }
                        renderFrames.trySend(RenderFrame(displayList, output.x, output.y))
                    } else {
                        renderDirect(output.x, output.y, reveal = true)
                    }
                    activeRendererName = surface.rendererName
                    if (resumeFrames > 0) {
                        resumeFrames--
                        ui.requestFrame()
                    }
                }

                if (!exitRequested) {
                    val waitNanos = if (mainLoop.hasPendingWork()) {
                        0L
                    } else {
                        schedule.delayAfterFrame(clock.elapsedNow().inWholeNanoseconds)
                    }
                    if (waitNanos > 0) frameDelay.waitNanos(waitNanos)
                }
            }
            } finally {
                liveResizeWatcher?.close()
                renderFrames?.close()
                renderJob?.let { job -> blockForResult { job.join() } }
                renderScope.cancel()
                flushSaveRequests(ui)
                savedStateStore?.let { store ->
                    runCatching { store.save(ui.saveSavedState()) }
                }
                running = false
                if (activeComposition === ui) activeComposition = null
                if (activeAccessibility === accessibility) activeAccessibility = null
                backgroundRender = false
            }
            renderError?.let { throw it }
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


    internal companion object {
        @Volatile
        internal var activeInstance: SdlApplication? = null

        @Volatile
        internal var pendingWindowInsets: WindowInsets? = null
    }
}
