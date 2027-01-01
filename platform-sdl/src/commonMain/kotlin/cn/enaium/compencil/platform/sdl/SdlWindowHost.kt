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
import cn.enaium.compencil.platform.ApplicationHost
import cn.enaium.compencil.platform.SemanticsAccessibilityTree
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.WindowHost
import cn.enaium.compencil.platform.WindowSession
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.theme.SystemAppearance
import cn.enaium.compencil.thorvg.installThorVgImageDecoder
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.BackResult
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerType
import cn.enaium.compencil.ui.PredictiveBackGestureDetector
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLEventType
import cn.enaium.sdl.SDLInitFlags
import cn.enaium.sdl.SDLMouseButton
import cn.enaium.sdl.SDLPoint
import cn.enaium.sdl.SDLWindow
import cn.enaium.sdl.SDLWindowEventType
import cn.enaium.sdl.SDLWindowFlags
import kotlin.concurrent.Volatile
import kotlin.math.max
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.Channel

/**
 * Multi-window SDL host with one independent composition and renderer per window.
 *
 * [run] opens the primary window and runs a single SDL event loop on the
 * calling thread; [openWindow] opens additional windows on the same loop. Each
 * session owns its own [UiComposition], text input bridge, accessibility
 * bridge, and native SDL window, and closing one window leaves the others
 * running. [SdlApplication] remains the single-window host with Android
 * Activity lifecycle integration.
 *
 * SDL video calls must run on the main thread, so call [run] on that thread.
 * Session methods may be called from the SDL event-loop thread (for example
 * from effects in window content); configuration and content changes are
 * queued to the loop and applied on its next iteration.
 */
class SdlWindowHost(
    private val preference: SdlRendererPreference = SdlRendererPreference.Auto,
    /** Frame rate cap used while a window is visible but does not receive input focus. */
    private val unfocusedRefreshRate: Float = 30f,
    private val contentDensity: Float? = null,
    private val contentFontScale: Float = 1f,
    private val systemAppearanceProvider: () -> SystemAppearance = ::platformSystemAppearance,
) : ApplicationHost, WindowHost {

    init {
        require(unfocusedRefreshRate > 0f) { "unfocusedRefreshRate must be positive" }
        require(contentDensity == null || contentDensity > 0f) { "contentDensity must be positive" }
        require(contentFontScale > 0f) { "contentFontScale must be positive" }
        sdlMainLoop().install()
        installThorVgImageDecoder()
    }

    private sealed interface HostCommand {
        class Open(val session: SdlHostSession) : HostCommand
        class UpdateConfig(val session: SdlHostSession, val config: WindowConfig) : HostCommand
        class SetContent(val session: SdlHostSession) : HostCommand
        class Close(val session: SdlHostSession) : HostCommand
    }

    private val commands = Channel<HostCommand>(Channel.UNLIMITED)

    @Volatile
    private var sessions: List<SdlHostSession> = emptyList()

    @Volatile
    private var loopActive = false

    @Volatile
    private var exitRequested = false

    private var nextId = 1L

    override val windows: List<WindowSession>
        get() = sessions.filter { it.isOpen }

    /**
     * Returns the retained in-process accessibility tree for [windowId] when
     * the window is open on a host without a native accessibility API.
     */
    fun accessibilityTree(windowId: Long): SemanticsAccessibilityTree? =
        sessions.firstOrNull { it.id == windowId }?.runtime?.accessibilityTree

    /** Requests the running loop to finish and close all windows. */
    fun requestExit() {
        exitRequested = true
    }

    override fun openWindow(config: WindowConfig, content: @Composable () -> Unit): WindowSession {
        require(config.width > 0 && config.height > 0) { "Window dimensions must be positive" }
        val session = SdlHostSession(nextId++, config, content)
        sessions = sessions + session
        commands.trySend(HostCommand.Open(session))
        return session
    }

    override fun run(config: WindowConfig, content: @Composable () -> Unit) {
        check(!loopActive) { "SdlWindowHost is already running" }
        exitRequested = false
        loopActive = true
        openWindow(config, content)
        SDL.setMainReady()
        // TouchFinger events are mapped directly; disable SDL's synthetic
        // touch-to-mouse stream so pointer input is not duplicated.
        SDL.setHint("SDL_TOUCH_MOUSE_EVENTS", "0")
        check(SDL.init(SDLInitFlags.VIDEO)) { "SDL_Init failed: ${SDL.error()}" }
        if (SDL.getCurrentVideoDriver() == "cocoa") {
            SDL.setHint("SDL_QUIT_ON_LAST_WINDOW_CLOSE", "0")
        }
        val mainLoop = sdlMainLoop()
        mainLoop.install()
        mainLoop.enter()
        try {
            loop()
        } finally {
            try {
                exitRequested = true
                for (session in sessions) session.closeRuntime()
                sessions = emptyList()
                loopActive = false
                SDL.quit()
            } finally {
                mainLoop.leave()
            }
        }
    }

    override fun closeAll() {
        sessions.toList().forEach { it.close() }
    }

    private fun loop() {
        val mainLoop = sdlMainLoop()
        while (!exitRequested) {
            mainLoop.drain()
            drainCommands()
            sessions.firstNotNullOfOrNull { it.failure }?.let { throw it }
            if (sessions.isEmpty()) break
            val runtimes = sessions.mapNotNull { it.runtime }
            if (runtimes.isEmpty()) {
                if (!mainLoop.hasPendingWork()) delayWholeMillis(4_000_000L)
                continue
            }
            val byWindow = runtimes.associateBy { it.windowId }
            pollEvents(byWindow)
            if (exitRequested) break
            var waitNanos = Long.MAX_VALUE
            for (session in sessions) {
                val runtime = session.runtime ?: continue
                if (!session.isOpen) continue
                waitNanos = minOf(waitNanos, runtime.frame())
            }
            drainCommands()
            if (sessions.none { it.isOpen }) break
            val wait = if (mainLoop.hasPendingWork()) {
                0L
            } else if (waitNanos == Long.MAX_VALUE) {
                16_000_000L
            } else {
                minOf(waitNanos, 16_000_000L)
            }
            if (wait > 0L) delayWholeMillis(wait)
        }
    }

    private fun drainCommands() {
        while (true) {
            val command = commands.tryReceive().getOrNull() ?: break
            when (command) {
                is HostCommand.Open -> openRuntime(command.session)
                is HostCommand.UpdateConfig -> command.session.runtime?.applyConfig(command.config)
                is HostCommand.SetContent -> command.session.runtime?.let { runtime ->
                    setSessionContent(runtime.ui, command.session)
                }
                is HostCommand.Close -> closeSession(command.session)
            }
        }
    }

    private fun openRuntime(session: SdlHostSession) {
        if (!session.isOpen) {
            sessions = sessions - session
            return
        }
        val surface = try {
            SdlDeviceWindow.open(session.config, preference, deferPresentation = true)
        } catch (error: Throwable) {
            session.fail(error)
            return
        }
        val ui = UiComposition(clipboardManager = SdlClipboardManager())
        val textEngine = SdlLazyTextEngine(::createSdlDefaultTextEngine)
        try {
            ui.textEngine = textEngine
            if (contentDensity != null) ui.density = Density(contentDensity, contentFontScale)
            ui.systemAppearance = systemAppearanceProvider()
            setSessionContent(ui, session)
            val inputBridge = SdlInputBridge(surface.window, ui)
            val runtime = SdlHostRuntime(
                session = session,
                surface = surface,
                ui = ui,
                inputBridge = inputBridge,
                textEngine = textEngine,
                contentDensity = contentDensity,
                systemAppearanceProvider = systemAppearanceProvider,
                unfocusedRefreshRate = unfocusedRefreshRate,
            )
            session.attach(runtime)
        } catch (error: Throwable) {
            runCatching { ui.close() }
            runCatching { textEngine.close() }
            runCatching { surface.close() }
            session.fail(error)
        }
    }

    private fun setSessionContent(ui: UiComposition, session: SdlHostSession) {
        ui.setContent {
            CompositionLocalProvider(LocalWindowSession provides session) {
                session.pendingContent()
            }
        }
    }

    private fun closeSession(session: SdlHostSession) {
        session.closeRuntime()
        sessions = sessions - session
    }

    private fun pollEvents(byWindow: Map<Int, SdlHostRuntime>) {
        val preedit: (Int, cn.enaium.compencil.ui.TextEditEvent) -> Unit = { windowId, event ->
            byWindow[windowId]?.ui?.editText(event)
        }
        while (true) {
            val event = pollSdlInput(preedit) ?: break
            when (event) {
                is SDLEvent.Quit -> {
                    exitRequested = true
                    return
                }
                is SDLEvent.Window -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.Key -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.TextInput -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.Drop -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.MouseMotion -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.MouseButton -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.MouseWheel -> byWindow[event.windowId]?.handleEvent(event)
                is SDLEvent.Display -> {
                    // Display changes can affect every window's refresh rate.
                    byWindow.values.forEach { runtime -> runtime.handleEvent(event) }
                }
                is SDLEvent.TouchFinger, is SDLEvent.RenderTargetsReset -> {
                    val target = byWindow.values.firstOrNull { it.focused } ?: byWindow.values.firstOrNull()
                    target?.handleEvent(event)
                }
                is SDLEvent.Unknown -> {
                    if (event.type == SDL_EVENT_FINGER_CANCELED) {
                        val target = byWindow.values.firstOrNull { it.focused } ?: byWindow.values.firstOrNull()
                        target?.handleEvent(event)
                    } else {
                        byWindow.values.forEach { it.handleEvent(event) }
                    }
                }
                else -> Unit
            }
        }
    }

    private inner class SdlHostSession(
        override val id: Long,
        initialConfig: WindowConfig,
        initialContent: @Composable () -> Unit,
    ) : WindowSession {

        @Volatile
        private var currentConfig = initialConfig

        @Volatile
        override var isOpen: Boolean = true
            private set

        @Volatile
        internal var pendingContent: @Composable () -> Unit = initialContent

        @Volatile
        internal var failure: Throwable? = null

        internal var runtime: SdlHostRuntime? = null
            private set

        override val config: WindowConfig get() = currentConfig

        internal fun attach(runtime: SdlHostRuntime) {
            this.runtime = runtime
        }

        internal fun fail(error: Throwable) {
            failure = error
            isOpen = false
            sessions = sessions - this
        }

        internal fun closeRuntime() {
            val current = runtime
            runtime = null
            runCatching { current?.close() }
        }

        override fun updateConfig(config: WindowConfig) {
            require(config.width > 0 && config.height > 0) { "Window dimensions must be positive" }
            currentConfig = config
            commands.trySend(HostCommand.UpdateConfig(this, config))
        }

        override fun setContent(content: @Composable () -> Unit) {
            pendingContent = content
            commands.trySend(HostCommand.SetContent(this))
        }

        override fun close() {
            if (!isOpen) return
            isOpen = false
            commands.trySend(HostCommand.Close(this))
        }
    }

    private inner class SdlHostRuntime(
        private val session: SdlHostSession,
        private val surface: SdlDeviceWindow,
        val ui: UiComposition,
        private val inputBridge: SdlInputBridge,
        private val textEngine: SdlLazyTextEngine,
        private val contentDensity: Float?,
        private val systemAppearanceProvider: () -> SystemAppearance,
        private val unfocusedRefreshRate: Float,
    ) : AutoCloseable {

        val window: SDLWindow = surface.window
        val windowId: Int = window.id
        private val actions = Channel<() -> Unit>(Channel.UNLIMITED)
        private val accessibility: SdlAccessibilityBridge? = createSdlAccessibilityBridge(window)?.also {
            it.setActionDispatcher { action -> actions.trySend(action) }
        }
        val accessibilityTree: SemanticsAccessibilityTree? get() = accessibility?.inProcessTree

        private val clock = TimeSource.Monotonic.markNow()
        private val frameDelay = frameDelayFor(window)
        private var lastMouseX = 0f
        private var lastMouseY = 0f
        private val activeTouches = HashMap<Int, Offset>()
        private val predictiveBack = PredictiveBackGestureDetector(
            onStart = { event -> ui.backDispatcher.dispatchBackStarted(event) },
            onProgress = { event -> ui.backDispatcher.dispatchBackProgressed(event) },
            onCancel = { ui.backDispatcher.dispatchBackCancelled() },
            onCommit = {
                if (ui.backDispatcher.dispatchBackCommitted() != BackResult.Consumed) {
                    ui.backDispatcher.dispatchBack(BackEvent())
                }
            },
        )
        private val cocoaDriver = SDL.getCurrentVideoDriver() == "cocoa"
        private val cocoaWheelPrecision = cocoaDriver
        private var preciseWheel = false
        private var lastWheelNanos = 0L
        var focused = window.flags and SDLWindowFlags.INPUT_FOCUS != 0uL
        private var schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
        private var paused = false
        private var firstFramePending = true
        private var resumeFrames = 0
        private var renderedOutputWidth = -1
        private var renderedOutputHeight = -1
        private var appearanceCountdown = 0
        private var rendererReset = false
        private var refreshChanged = false
        private var closed = false
        private var frameInProgress = false
        private var liveResizeWatcher: SdlLiveResizeWatcher? = null

        init {
            ui.windowFocused = focused
            if (needsInlineLiveResize()) {
                liveResizeWatcher = SdlLiveResizeWatcher(
                    windowId = windowId,
                    render = { renderLiveResizeFrame() },
                    onError = { error -> session.failure = error },
                ).also { it.start() }
            }
        }

        private fun frameRate(focused: Boolean): Float =
            frameRateFor(focused, window.currentRefreshRate(), unfocusedRefreshRate)

        fun applyConfig(config: WindowConfig) {
            window.title = config.title
            window.resizable = config.resizable
            val size = window.size
            if (size.x != config.width || size.y != config.height) {
                window.size = SDLPoint(config.width, config.height)
            }
        }

        fun handleEvent(event: SDLEvent) {
            if (closed || !session.isOpen) return
            inputBridge.handleEvent(event)
            if (event.resetsRenderer()) rendererReset = true
            if (event.changesFrameRate(windowId)) refreshChanged = true
            var primaryPress: Offset? = null
            when (event) {
                is SDLEvent.Window -> {
                    if (event.windowId != windowId) return
                    if (event.type == SDLWindowEventType.CLOSE_REQUESTED || event.type == SDLWindowEventType.DESTROYED) {
                        session.close()
                        return
                    }
                    when (event.type) {
                        SDLWindowEventType.MOUSE_ENTER -> ui.pointerEvent(
                            event.toPointerEvent(
                                PointerEventType.Enter,
                                scaleMouse(lastMouseX, lastMouseY),
                                pointerType = PointerType.Mouse,
                            ),
                        )
                        SDLWindowEventType.MOUSE_LEAVE -> ui.pointerEvent(
                            event.toPointerEvent(
                                PointerEventType.Exit,
                                scaleMouse(lastMouseX, lastMouseY),
                                pointerType = PointerType.Mouse,
                            ),
                        )
                        else -> Unit
                    }
                    if (event.invalidatesWindow(windowId)) ui.requestFrame()
                }
                is SDLEvent.Key -> {
                    if (cocoaDriver && event.hidesWindowOnMacShortcut()) {
                        ui.clearFocus()
                        window.hide()
                        inputBridge.sync()
                        return
                    }
                    ui.keyEvent(event.toUiKey())
                }
                is SDLEvent.MouseMotion -> {
                    lastMouseX = event.x
                    lastMouseY = event.y
                    val position = scaleMouse(event.x, event.y)
                    if (!predictiveBack.pointerMove(0, position.x, position.y)) {
                        ui.pointerEvent(event.toPointerEvent(PointerEventType.Move, position))
                    }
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
                    val position = scaleMouse(event.x, event.y)
                    if (event.down) {
                        if (button == PointerButton.Primary) {
                            predictiveBack.pointerDown(
                                0,
                                position.x,
                                position.y,
                                window.sizeInPixels.x.toFloat(),
                            )
                        }
                    } else {
                        predictiveBack.pointerUp(0, position.x, position.y)
                    }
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
                        if (type == PointerEventType.Press) {
                            predictiveBack.pointerDown(pointerId, position.x, position.y, pixels.x.toFloat())
                            primaryPress = position
                        } else if (type == PointerEventType.Move) {
                            if (predictiveBack.pointerMove(pointerId, position.x, position.y)) {
                                inputBridge.sync(primaryPress)
                                return
                            }
                        } else if (type == PointerEventType.Release) {
                            predictiveBack.pointerUp(pointerId, position.x, position.y)
                        }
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
                            scaleMouse(lastMouseX, lastMouseY),
                            scrollDelta = -event.y * pixelsPerStep,
                            scrollDeltaX = event.x * pixelsPerStep,
                            isPreciseWheel = preciseWheel && cocoaWheelPrecision,
                        ),
                    )
                }
                is SDLEvent.Unknown -> if (event.type == SDL_EVENT_FINGER_CANCELED) {
                    predictiveBack.pointerCancel()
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

        private fun renderLiveResizeFrame() {
            if (frameInProgress || closed || !session.isOpen || session.failure != null ||
                firstFramePending || paused || rendererReset
            ) return
            val pauseMask = SDLWindowFlags.MINIMIZED or SDLWindowFlags.HIDDEN or SDLWindowFlags.OCCLUDED
            if (window.flags and pauseMask != 0uL) return
            val output = window.sizeInPixels
            if (output.x <= 0 || output.y <= 0) return
            frameInProgress = true
            try {
                ui.requestFrame()
                updateDensity(output.x)
                val frameClockNanos = clock.elapsedNow().inWholeNanoseconds
                ui.frameIntervalNanos = schedule.period
                ui.sendFrame(frameClockNanos)
                val displayList = ui.render(output.x, output.y)
                if (accessibility?.requiresSync == true) {
                    accessibility.sync(ui.semanticsTree(), output.x, output.y)
                }
                if (surface.drawFrame(displayList, output.x, output.y, direct = true)) {
                    renderedOutputWidth = output.x
                    renderedOutputHeight = output.y
                } else {
                    ui.requestFrame()
                }
            } finally {
                frameInProgress = false
            }
        }

        fun frame(): Long {
            if (closed || !session.isOpen) return 16_000_000L
            while (true) {
                val action = actions.tryReceive().getOrNull() ?: break
                action()
            }
            if (refreshChanged) {
                refreshChanged = false
                schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
            }
            if (rendererReset) {
                rendererReset = false
                ui.requestFrame()
                if (surface.renderer is SdlGpuRenderer) {
                    resumeFrames = max(resumeFrames, 30)
                } else {
                    surface.recover(SdlDeviceLost("SDL reported a renderer reset"))
                }
            }
            val flags = window.flags
            val nowFocused = flags and SDLWindowFlags.INPUT_FOCUS != 0uL
            if (nowFocused != focused) {
                focused = nowFocused
                ui.windowFocused = focused
                schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
            } else if (nowFocused) {
                ui.windowFocused = true
            }
            val pauseMask = SDLWindowFlags.MINIMIZED or SDLWindowFlags.HIDDEN or SDLWindowFlags.OCCLUDED
            if (flags and pauseMask != 0uL && !firstFramePending) {
                paused = true
                return 16_000_000L
            }
            if (paused) {
                paused = false
                ui.requestFrame()
                resumeFrames = max(resumeFrames, 30)
                schedule = SdlFrameSchedule(frameRate(focused), clock.elapsedNow().inWholeNanoseconds)
            }
            val output = window.sizeInPixels
            if (output.x <= 0 || output.y <= 0) return 16_000_000L
            if (output.x != renderedOutputWidth || output.y != renderedOutputHeight) {
                renderedOutputWidth = output.x
                renderedOutputHeight = output.y
                ui.requestFrame()
            }
            updateDensity(output.x)
            accessibility?.poll()
            if (accessibility?.consumeSyncRequest() == true) ui.requestFrame()
            if (resumeFrames > 0) ui.requestFrame()
            if (appearanceCountdown-- <= 0) {
                val appearance = systemAppearanceProvider()
                if (ui.systemAppearance != appearance) ui.systemAppearance = appearance
                appearanceCountdown = 30
            }
            inputBridge.sync()
            if (ui.hasFrameWork) {
                frameInProgress = true
                try {
                    val frameClockNanos = clock.elapsedNow().inWholeNanoseconds
                    ui.frameIntervalNanos = schedule.period
                    ui.sendFrame(frameClockNanos)
                    val displayList = ui.render(output.x, output.y)
                    if (accessibility?.requiresSync == true) {
                        accessibility.sync(ui.semanticsTree(), output.x, output.y)
                    }
                    val presented = surface.drawFrame(displayList, output.x, output.y, direct = true)
                    if (presented) {
                        if (firstFramePending) {
                            firstFramePending = false
                            surface.reveal()
                        }
                    } else {
                        ui.requestFrame()
                    }
                } finally {
                    frameInProgress = false
                }
                if (resumeFrames > 0) resumeFrames--
            }
            return schedule.delayAfterFrame(clock.elapsedNow().inWholeNanoseconds)
        }

        private fun updateDensity(pixelWidth: Int) {
            if (contentDensity != null) return
            val logicalWidth = window.size.x
            if (logicalWidth <= 0) return
            val density = pixelWidth.toFloat() / logicalWidth
            val current = ui.density
            if (density != current.density) ui.density = Density(density, current.fontScale)
        }

        private fun scaleMouse(x: Float, y: Float): Offset {
            val logicalWidth = window.size.x
            val logicalHeight = window.size.y
            val output = window.sizeInPixels
            val scaleX = if (logicalWidth > 0) output.x.toFloat() / logicalWidth else 1f
            val scaleY = if (logicalHeight > 0) output.y.toFloat() / logicalHeight else 1f
            return Offset(x * scaleX, y * scaleY)
        }

        override fun close() {
            if (closed) return
            closed = true
            predictiveBack.pointerCancel()
            runCatching { liveResizeWatcher?.close() }
            liveResizeWatcher = null
            actions.close()
            runCatching { accessibility?.close() }
            runCatching { inputBridge.close() }
            runCatching { ui.close() }
            runCatching { textEngine.close() }
            runCatching { surface.close() }
        }
    }
}
