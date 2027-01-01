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

package cn.enaium.compencil.platform.web

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.platform.ApplicationHost
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.WindowHost
import cn.enaium.compencil.platform.WindowSession
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.BackEvent
import cn.enaium.compencil.ui.BackResult
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PredictiveBackGestureDetector
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PointerIcon
import cn.enaium.compencil.ui.PointerType
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.theme.SystemAppearance
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.MouseEvent
import org.w3c.dom.events.WheelEvent
import org.w3c.dom.pointerevents.PointerEvent as DomPointerEvent
import kotlin.math.max
import kotlin.math.min

/**
 * Browser host for Kotlin/JS and Kotlin/Wasm.
 *
 * Every window owns an independent canvas, composition, input bridge, and
 * animation loop. [run] keeps the single-window [ApplicationHost] contract by
 * opening one window; [openWindow] can create any number of additional windows.
 * Browser codecs are asynchronous, so the host installs [BrowserImageDecoder]
 * as the default [cn.enaium.compencil.graphics.ImageDecoders] implementation.
 *
 * When [fillViewport] is true, each canvas follows the browser's visible
 * viewport instead of being capped by the [WindowConfig] dimensions. This is
 * intended for full-page samples and applications; the configuration size is
 * still validated and retained for fallback hosts.
 */
class WebApplicationHost(
    private val backend: WebRenderBackend = WebRenderBackend.WebGPU,
    private val initialSavedState: cn.enaium.compencil.lifecycle.viewmodel.SavedState? = null,
    private val fillViewport: Boolean = false,
) : ApplicationHost, WindowHost {

    private val sessions = mutableListOf<WebWindowSession>()
    private var nextWindowId = 1L
    private var activeUi: UiComposition? = null
    private var backGuardOwner: WebWindowSession? = null
    private var backGuardArmed = false
    private var popstateInstalled = false
    private val popstateListener: (org.w3c.dom.events.Event) -> Unit = {
        handlePopState()
    }

    init {
        installDefaultBrowserImageDecoder()
    }

    /** Saves the active composition's state; the browser host can invoke this on unload. */
    fun saveSavedState(): cn.enaium.compencil.lifecycle.viewmodel.SavedState? =
        activeUi?.saveSavedState() ?: sessions.lastOrNull { it.isOpen }?.ui?.saveSavedState()

    /** Saves the state of one open window, or null when that window is not open. */
    fun saveSavedState(windowId: Long): cn.enaium.compencil.lifecycle.viewmodel.SavedState? =
        sessions.firstOrNull { it.id == windowId && it.isOpen }?.ui?.saveSavedState()

    override val windows: List<WindowSession>
        get() = sessions.filter { it.isOpen }.toList()

    override fun run(config: WindowConfig, content: @Composable () -> Unit) {
        openWindow(config, content)
    }

    override fun openWindow(config: WindowConfig, content: @Composable () -> Unit): WindowSession {
        require(config.width > 0 && config.height > 0) { "Window dimensions must be positive" }
        val id = nextWindowId++
        val session = WebWindowSession(id, config, if (id == 1L) initialSavedState else null)
        sessions.add(session)
        activeUi = session.ui
        if (!popstateInstalled) {
            window.addEventListener("popstate", popstateListener)
            popstateInstalled = true
        }
        session.start(content)
        return session
    }

    override fun closeAll() {
        sessions.toList().forEach { it.close() }
    }

    private fun onSessionClosed(session: WebWindowSession) {
        sessions.remove(session)
        if (sessions.isEmpty() && popstateInstalled) {
            window.removeEventListener("popstate", popstateListener)
            popstateInstalled = false
        }
        if (activeUi === session.ui) activeUi = sessions.lastOrNull { it.isOpen }?.ui
        if (backGuardOwner === session) {
            backGuardOwner = null
            backGuardArmed = false
        }
    }

    private fun requestBackGuard(session: WebWindowSession) {
        if (backGuardArmed || !session.isOpen) return
        if (backGuardOwner != null && backGuardOwner !== session) return
        if (!session.ui.backDispatcher.hasEnabledHandlers) return
        try {
            window.history.pushState(null, "", window.location.href)
            backGuardOwner = session
            backGuardArmed = true
        } catch (_: Throwable) {
            // Opaque origins and some file:// pages reject history mutation.
        }
    }

    private fun handlePopState() {
        if (!backGuardArmed) return
        backGuardArmed = false
        val owner = backGuardOwner
        backGuardOwner = null
        if (owner == null || !owner.isOpen) {
            window.history.back()
            return
        }
        if (owner.ui.dispatchBack()) {
            requestBackGuard(owner)
        } else {
            window.history.back()
        }
    }

    private inner class WebWindowSession(
        override val id: Long,
        initialConfig: WindowConfig,
        savedState: cn.enaium.compencil.lifecycle.viewmodel.SavedState?,
    ) : WindowSession {

        private var currentConfig = initialConfig
        private val cleanups = ArrayList<() -> Unit>()
        private var pixelWidth = 1
        private var pixelHeight = 1
        private var animationFrame = 0
        private var started = false

        private val canvas: HTMLCanvasElement = (document.createElement("canvas") as HTMLCanvasElement).apply {
            style.display = "block"
            style.setProperty("touch-action", "none")
            style.setProperty("background-color", "#ffffff")
        }
        private val surface: HTMLElement = (document.createElement("div") as HTMLElement).apply {
            if (fillViewport) {
                style.position = "fixed"
                style.display = "block"
                style.top = "0"
                style.left = "0"
                style.right = "0"
                style.bottom = "0"
                style.setProperty("overflow", "hidden")
            } else {
                style.position = "relative"
                style.display = "table"
            }
            appendChild(canvas)
        }
        private val renderer = WebDisplayListRenderer(canvas, backend)
        val ui: UiComposition = UiComposition(
            initialSavedState = savedState,
            clipboardManager = WebClipboardManager(),
            uriHandler = BrowserUriHandler(),
        )
        private val inputBridge = WebInputBridge(canvas, ui)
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

        override val config: WindowConfig get() = currentConfig

        override var isOpen: Boolean = true
            private set

        private fun viewportLogicalSize(): Pair<Int, Int> {
            val viewportWidth = window.innerWidth
            val viewportHeight = window.innerHeight
            return if (fillViewport) {
                max(1, viewportWidth) to max(1, viewportHeight)
            } else {
                min(currentConfig.width, max(320, viewportWidth)) to
                    min(currentConfig.height, max(240, viewportHeight))
            }
        }

        private fun applyViewport(logicalWidth: Int, logicalHeight: Int) {
            val dpr = min(window.devicePixelRatio.takeIf { it > 0.0 } ?: 1.0, 2.0)
            val nextWidth = max(1, (logicalWidth * dpr).toInt())
            val nextHeight = max(1, (logicalHeight * dpr).toInt())
            if (nextWidth == pixelWidth && nextHeight == pixelHeight &&
                canvas.style.width == "${logicalWidth}px" &&
                canvas.style.height == "${logicalHeight}px"
            ) {
                return
            }
            pixelWidth = nextWidth
            pixelHeight = nextHeight
            canvas.width = pixelWidth
            canvas.height = pixelHeight
            canvas.style.width = "${logicalWidth}px"
            canvas.style.height = "${logicalHeight}px"
            ui.density = Density(dpr.toFloat(), 1f)
        }

        private fun resizeToViewport() {
            val (logicalWidth, logicalHeight) = viewportLogicalSize()
            applyViewport(logicalWidth, logicalHeight)
        }

        init {
            val body = document.body
            body?.style?.margin = "0"
            body?.style?.setProperty("background-color", "#ffffff")
            surface.title = currentConfig.title
            body?.appendChild(surface)
        }

        fun start(content: @Composable () -> Unit) {
            if (started) return
            started = true
            ui.textEngine = CanvasTextEngine.platformDefault()
            val appearanceQuery = window.matchMedia("(prefers-color-scheme: dark)")
            fun updateSystemAppearance() {
                ui.systemAppearance = SystemAppearance(appearanceQuery.matches)
            }
            updateSystemAppearance()
            val appearanceListener: (org.w3c.dom.events.Event) -> Unit = { updateSystemAppearance() }
            appearanceQuery.addEventListener("change", appearanceListener)
            cleanups.add { appearanceQuery.removeEventListener("change", appearanceListener) }

            resizeToViewport()
            ui.setContent(content)
            val resize: (org.w3c.dom.events.Event) -> Unit = { resizeToViewport() }
            window.addEventListener("resize", resize)
            cleanups.add { window.removeEventListener("resize", resize) }

            fun localPoint(event: MouseEvent): Offset {
                val rect = canvas.getBoundingClientRect()
                val scaleX = if (rect.width > 0.0) canvas.width / rect.width else 1.0
                val scaleY = if (rect.height > 0.0) canvas.height / rect.height else 1.0
                return Offset(
                    ((event.clientX - rect.left) * scaleX).toFloat(),
                    ((event.clientY - rect.top) * scaleY).toFloat(),
                )
            }

            fun DomPointerEvent.pointerId(): Int = this.pointerId.toInt()

            fun DomPointerEvent.pointerButton(): PointerButton = when (button.toInt()) {
                2 -> PointerButton.Secondary
                1 -> PointerButton.Middle
                else -> PointerButton.Primary
            }

            fun DomPointerEvent.pointerType(): PointerType = when (pointerType) {
                "touch" -> PointerType.Touch
                "pen" -> PointerType.Stylus
                "mouse" -> PointerType.Mouse
                else -> PointerType.Unknown
            }

            fun pointerEvent(
                type: PointerEventType,
                event: DomPointerEvent,
                pressed: Boolean = false,
            ): PointerEvent = PointerEvent(
                type,
                localPoint(event),
                button = event.pointerButton(),
                pointerId = event.pointerId(),
                pressure = if (pressed) event.pressure else 0f,
                pointerType = event.pointerType(),
                isPrimary = event.isPrimary,
            )

            fun syncCursor() {
                canvas.style.cursor = when (ui.pointerIcon) {
                    PointerIcon.Hand -> "pointer"
                    PointerIcon.Text -> "text"
                    PointerIcon.Crosshair -> "crosshair"
                    else -> ""
                }
            }

            fun predictiveWidth(): Float = ui.root.width.toFloat().takeIf { it > 0f } ?: pixelWidth.toFloat()

            fun releasePointer(event: DomPointerEvent) {
                val id = event.pointerId()
                val point = localPoint(event)
                if (predictiveBack.pointerUp(id, point.x, point.y)) {
                    inputBridge.sync()
                    return
                }
                ui.pointerEvent(pointerEvent(PointerEventType.Release, event))
                inputBridge.sync()
            }

            fun pointerHover(type: PointerEventType, event: DomPointerEvent) {
                ui.pointerEvent(pointerEvent(type, event))
                syncCursor()
            }

            canvas.onpointerdown = { event: DomPointerEvent ->
                val point = localPoint(event)
                if (event.button.toInt() == 0) {
                    predictiveBack.pointerDown(event.pointerId(), point.x, point.y, predictiveWidth())
                }
                ui.pointerEvent(pointerEvent(PointerEventType.Press, event, pressed = true))
                inputBridge.sync()
                event.preventDefault()
            }
            canvas.onpointermove = { event: DomPointerEvent ->
                val point = localPoint(event)
                if (predictiveBack.pointerMove(event.pointerId(), point.x, point.y)) {
                    event.preventDefault()
                } else {
                    ui.pointerEvent(pointerEvent(PointerEventType.Move, event, pressed = event.buttons.toInt() != 0))
                }
                syncCursor()
            }
            canvas.onpointerup = { event: DomPointerEvent ->
                releasePointer(event)
                event.preventDefault()
            }
            canvas.onpointercancel = { event: DomPointerEvent ->
                val active = predictiveBack.isActive
                predictiveBack.pointerCancel(event.pointerId())
                if (active) {
                    inputBridge.sync()
                } else {
                    releasePointer(event)
                }
                event.preventDefault()
            }
            val outside = { raw: org.w3c.dom.events.Event ->
                val event = raw as? DomPointerEvent
                if (event != null && event.target !== canvas) {
                    predictiveBack.pointerCancel(event.pointerId())
                    releasePointer(event)
                    event.preventDefault()
                }
            }
            window.addEventListener("pointerup", outside)
            window.addEventListener("pointercancel", outside)
            cleanups.add {
                window.removeEventListener("pointerup", outside)
                window.removeEventListener("pointercancel", outside)
            }
            val enter: (org.w3c.dom.events.Event) -> Unit = { raw ->
                (raw as? DomPointerEvent)?.let { event -> pointerHover(PointerEventType.Enter, event) }
            }
            val leave: (org.w3c.dom.events.Event) -> Unit = { raw ->
                (raw as? DomPointerEvent)?.let { event -> pointerHover(PointerEventType.Exit, event) }
            }
            canvas.addEventListener("pointerenter", enter)
            canvas.addEventListener("pointerleave", leave)
            cleanups.add {
                canvas.removeEventListener("pointerenter", enter)
                canvas.removeEventListener("pointerleave", leave)
            }

            canvas.onwheel = { event: WheelEvent ->
                val mode = event.deltaMode
                val scale = ui.density.density * if (mode == WheelEvent.DOM_DELTA_LINE) 16f else 1f
                val page = mode == WheelEvent.DOM_DELTA_PAGE
                ui.pointerEvent(
                    PointerEvent(
                        PointerEventType.Scroll,
                        localPoint(event),
                        scrollDelta = event.deltaY.toFloat() * (if (page) pixelHeight.toFloat() else scale),
                        scrollDeltaX = event.deltaX.toFloat() * (if (page) pixelWidth.toFloat() else scale),
                    ),
                )
                event.preventDefault()
            }

            fun render(timeMillis: Double) {
                if (!isOpen) return
                if (!canvas.isConnected) {
                    close()
                    return
                }
                try {
                    ui.sendFrame((timeMillis * 1_000_000.0).toLong())
                    val displayList = ui.render(pixelWidth, pixelHeight)
                    requestBackGuard(this)
                    inputBridge.sync()
                    renderer.render(displayList)
                } catch (error: Throwable) {
                    println("Compencil web: render failed: ${error.message}")
                    error.printStackTrace()
                    close()
                    return
                }
                animationFrame = window.requestAnimationFrame { next -> render(next) }
            }
            animationFrame = window.requestAnimationFrame { time -> render(time) }
            cleanups.add { window.cancelAnimationFrame(animationFrame) }
        }

        override fun updateConfig(config: WindowConfig) {
            require(config.width > 0 && config.height > 0) { "Window dimensions must be positive" }
            currentConfig = config
            surface.title = config.title
            if (!isOpen) return
            resizeToViewport()
            ui.requestFrame()
        }

        override fun setContent(content: @Composable () -> Unit) {
            if (!isOpen) return
            ui.setContent(content)
            ui.requestFrame()
        }

        override fun close() {
            if (!isOpen) return
            isOpen = false
            predictiveBack.pointerCancel()
            canvas.onpointerdown = null
            canvas.onpointermove = null
            canvas.onpointerup = null
            canvas.onpointercancel = null
            canvas.onwheel = null
            cleanups.forEach { it() }
            cleanups.clear()
            window.cancelAnimationFrame(animationFrame)
            renderer.close()
            inputBridge.close()
            ui.close()
            surface.remove()
            onSessionClosed(this)
        }
    }
}

private class BrowserUriHandler : cn.enaium.compencil.ui.UriHandler {
    override fun openUri(uri: String) {
        try {
            window.open(uri, "_blank")
        } catch (_: Throwable) {
            // Popup blockers and non-browser hosts may reject window.open.
        }
    }
}
