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
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.PointerButton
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

/** Browser host for Kotlin/JS and Kotlin/Wasm. */
class WebApplicationHost(
    private val backend: WebRenderBackend = WebRenderBackend.WebGPU,
    private val initialSavedState: cn.enaium.compencil.lifecycle.viewmodel.SavedState? = null,
) : ApplicationHost {

    private var activeUi: UiComposition? = null

    /** Saves the active composition's state; the browser host can invoke this on unload. */
    fun saveSavedState(): cn.enaium.compencil.lifecycle.viewmodel.SavedState? =
        activeUi?.saveSavedState()

    override fun run(config: WindowConfig, content: @Composable () -> Unit) {
        val canvas = document.createElement("canvas") as HTMLCanvasElement
        canvas.style.display = "block"
        canvas.style.setProperty("touch-action", "none")
        canvas.style.setProperty("background-color", "#ffffff")
        document.body?.style?.margin = "0"
        document.body?.style?.setProperty("background-color", "#ffffff")
        val surface = document.createElement("div") as HTMLElement
        surface.style.position = "relative"
        surface.style.display = "table"
        surface.appendChild(canvas)
        document.body?.appendChild(surface)

        val renderer = WebDisplayListRenderer(canvas, backend)
        val ui = UiComposition(
            initialSavedState = initialSavedState,
            clipboardManager = WebClipboardManager(),
            uriHandler = BrowserUriHandler(),
        )
        activeUi = ui
        ui.textEngine = CanvasTextEngine.platformDefault()
        val inputBridge = WebInputBridge(canvas, ui)
        val appearanceQuery = window.matchMedia("(prefers-color-scheme: dark)")
        fun updateSystemAppearance() {
            ui.systemAppearance = SystemAppearance(appearanceQuery.matches)
        }
        updateSystemAppearance()
        val appearanceListener: (org.w3c.dom.events.Event) -> Unit = { updateSystemAppearance() }
        appearanceQuery.addEventListener("change", appearanceListener)
        var backGuardArmed = false
        fun armBackGuard() {
            if (backGuardArmed || !ui.backDispatcher.hasEnabledHandlers) return
            try {
                window.history.pushState(null, "", window.location.href)
                backGuardArmed = true
            } catch (_: Throwable) {
                // Opaque origins and some file:// pages reject history mutation.
            }
        }
        val backListener: (org.w3c.dom.events.Event) -> Unit = {
            if (backGuardArmed) {
                backGuardArmed = false
                if (ui.dispatchBack()) {
                    armBackGuard()
                } else {
                    window.history.back()
                }
            }
        }
        window.addEventListener("popstate", backListener)

        var pixelWidth = 1
        var pixelHeight = 1

        fun applyViewport(logicalWidth: Int, logicalHeight: Int) {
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

        fun resizeToWindow() {
            val logicalWidth = min(config.width, max(320, window.innerWidth.toInt()))
            val logicalHeight = min(config.height, max(240, window.innerHeight.toInt()))
            applyViewport(logicalWidth, logicalHeight)
        }

        resizeToWindow()
        ui.setContent(content)
        val resize: (org.w3c.dom.events.Event) -> Unit = { resizeToWindow() }
        window.addEventListener("resize", resize)
        var releaseOutside: ((org.w3c.dom.events.Event) -> Unit)? = null
        var pointerEnter: ((org.w3c.dom.events.Event) -> Unit)? = null
        var pointerLeave: ((org.w3c.dom.events.Event) -> Unit)? = null

        fun close() {
            window.removeEventListener("resize", resize)
            window.removeEventListener("popstate", backListener)
            pointerEnter?.let { canvas.removeEventListener("pointerenter", it) }
            pointerLeave?.let { canvas.removeEventListener("pointerleave", it) }
            releaseOutside?.let {
                window.removeEventListener("pointerup", it)
                window.removeEventListener("pointercancel", it)
            }
            appearanceQuery.removeEventListener("change", appearanceListener)
            renderer.close()
            inputBridge.close()
            ui.close()
            if (activeUi === ui) activeUi = null
        }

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

        fun pointerEvent(type: PointerEventType, event: DomPointerEvent, pressed: Boolean = false): PointerEvent =
            PointerEvent(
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

        fun releasePointer(event: DomPointerEvent) {
            ui.pointerEvent(pointerEvent(PointerEventType.Release, event))
            inputBridge.sync()
        }

        fun pointerHover(type: PointerEventType, event: DomPointerEvent) {
            ui.pointerEvent(pointerEvent(type, event))
            syncCursor()
        }

        canvas.onpointerdown = { event: DomPointerEvent ->
            ui.pointerEvent(pointerEvent(PointerEventType.Press, event, pressed = true))
            inputBridge.sync()
            event.preventDefault()
        }
        canvas.onpointermove = { event: DomPointerEvent ->
            ui.pointerEvent(pointerEvent(PointerEventType.Move, event, pressed = event.buttons.toInt() != 0))
            syncCursor()
        }
        canvas.onpointerup = { event: DomPointerEvent ->
            releasePointer(event)
            event.preventDefault()
        }
        canvas.onpointercancel = { event: DomPointerEvent ->
            releasePointer(event)
            event.preventDefault()
        }
        releaseOutside = { raw ->
            val event = raw as? DomPointerEvent
            if (event != null && event.target !== canvas) {
                releasePointer(event)
                event.preventDefault()
            }
        }
        window.addEventListener("pointerup", releaseOutside!!)
        window.addEventListener("pointercancel", releaseOutside!!)
        pointerEnter = { raw ->
            (raw as? DomPointerEvent)?.let { event -> pointerHover(PointerEventType.Enter, event) }
        }
        pointerLeave = { raw ->
            (raw as? DomPointerEvent)?.let { event -> pointerHover(PointerEventType.Exit, event) }
        }
        canvas.addEventListener("pointerenter", pointerEnter!!)
        canvas.addEventListener("pointerleave", pointerLeave!!)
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
            if (!canvas.isConnected) {
                close()
                return
            }
            try {
                ui.sendFrame((timeMillis * 1_000_000.0).toLong())
                val displayList = ui.render(pixelWidth, pixelHeight)
                armBackGuard()
                inputBridge.sync()
                renderer.render(displayList)
            } catch (error: Throwable) {
                println("Compencil web: render failed: ${error.message}")
                error.printStackTrace()
                close()
                return
            }
            window.requestAnimationFrame { next -> render(next) }
        }
        window.requestAnimationFrame { time -> render(time) }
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
