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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.DisplayList
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.renderer.Renderer
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.sdl.*
import kotlin.concurrent.Volatile

/** An owned snapshot of the rendered color target in top-to-bottom, row-major RGBA8 order. */
class SdlFramePixels internal constructor(val width: Int, val height: Int, val rgba: ByteArray)

internal interface SdlDeviceRenderer : Renderer {
    fun readPixels(): SdlFramePixels
}

internal fun SDLEvent.resetsRenderer() = this is SDLEvent.RenderTargetsReset ||
    (this is SDLEvent.Unknown && type in 0x2000..0x2002) // SDL_RENDER_TARGETS_RESET, DEVICE_RESET, DEVICE_LOST

internal class SdlDeviceWindow private constructor(
    val window: SDLWindow,
    private var backend: SdlRendererPreference,
    private val resources: DeviceResources,
) : AutoCloseable {
    private var attached: SdlDeviceRenderer? = null
    val renderer get() = checkNotNull(attached) { "The SDL rendering device has been released" }

    @Volatile
    private var currentRendererName = ""

    /** Number of device-loss recoveries performed for this window. */
    @Volatile
    var recoveryCount = 0
        private set

    /** The active backend name, safe to read while the render thread recovers. */
    val rendererName: String get() = currentRendererName

    private val recreated = mutableSetOf<SdlRendererPreference>()
    private val retired = mutableSetOf<SdlRendererPreference>()
    private var presentationDeferred = false

    /** Makes a window that was shown transparent for its first frame visible. */
    fun reveal() {
        if (!presentationDeferred) return
        presentationDeferred = false
        window.opacity = 1f
        window.raise()
    }

    private fun detach() {
        val device = attached
        attached = null
        device?.close()
    }

    private fun attach(candidate: SdlRendererPreference) {
        val device = when (candidate) {
            SdlRendererPreference.Vulkan, SdlRendererPreference.Metal -> SdlGpuRenderer.open(candidate, window)
            SdlRendererPreference.OpenGl, SdlRendererPreference.OpenGlEs -> try {
                val es = candidate == SdlRendererPreference.OpenGlEs
                OpenGlRenderer.configure(es)
                OpenGlRenderer.open(window, es)
            } finally { SDL.glResetAttributes() }
            SdlRendererPreference.Software -> CpuWindowRenderer(
                SDL.createRenderer(window, "software", SDLRendererFlags.PRESENTVSYNC),
            )
            SdlRendererPreference.Auto -> error("Expected a concrete renderer")
        }
        try {
            val pixels = window.sizeInPixels
            device.resize(pixels.x, pixels.y)
        } catch (error: Throwable) {
            device.close()
            throw error
        }
        attached = device
        currentRendererName = device.name
        backend = candidate
    }

    /** Recreates each lost backend once. A repeated loss retires it for the life of this window. */
    fun recover(loss: SdlDeviceLost) {
        recoveryCount++
        detach()
        if (!recreated.add(backend)) retired.add(backend)
        val candidates = if (backend == SdlRendererPreference.Software) listOf(backend)
            else listOf(backend) + order.filter { it != backend }
        for (candidate in candidates) {
            if (candidate in retired) continue
            if ((candidate == SdlRendererPreference.OpenGl || candidate == SdlRendererPreference.OpenGlEs) &&
                window.flags and SDLWindowFlags.OPENGL == 0uL) continue
            try {
                attach(candidate)
                return
            } catch (error: Exception) {
                loss.addSuppressed(error)
                retired.add(candidate)
                SDL.clearError()
            }
        }
        throw loss
    }

    /** Draws without acquiring or presenting a display swapchain. */
    fun drawOffscreen(list: DisplayList, width: Int, height: Int) {
        renderer.resize(width, height)
        renderer.render(list)
    }

    /**
     * Draws a frame and returns true when it reached the window swapchain.
     * False means the surface is temporarily unavailable (for example while
     * Android recreates the Activity surface) and the caller should retry.
     */
    fun drawFrame(list: DisplayList, width: Int, height: Int, direct: Boolean = false): Boolean {
        while (true) {
            try {
                renderer.resize(width, height)
                val targetRenderer = renderer
                if (direct && targetRenderer is SdlGpuRenderer) {
                    when (targetRenderer.renderToWindow(list, width, height)) {
                        SdlGpuWindowFrame.Presented -> return true
                        SdlGpuWindowFrame.Unavailable -> return false
                        SdlGpuWindowFrame.Fallback -> {
                            val warmFirstFrame = !targetRenderer.hasRendered
                            targetRenderer.render(list)
                            if (warmFirstFrame) targetRenderer.render(list)
                            return targetRenderer.presentToWindow()
                        }
                    }
                }
                val warmFirstFrame = targetRenderer is SdlGpuRenderer && !targetRenderer.hasRendered
                targetRenderer.render(list)
                if (warmFirstFrame) targetRenderer.render(list)
                renderer.present()
                return true
            } catch (loss: SdlDeviceLost) {
                recover(loss)
            }
        }
    }

    override fun close() = resources.close()

    companion object {
        private val order = autoRendererOrder(preferMetalRenderer, isAndroidHost)

        fun open(
            config: WindowConfig,
            preference: SdlRendererPreference,
            deferPresentation: Boolean = false,
        ): SdlDeviceWindow {
            val candidates = when (preference) {
                SdlRendererPreference.Auto -> order
                SdlRendererPreference.Software -> listOf(preference)
                else -> listOf(preference) + order.filter { it != preference }
            }
            val failures = ArrayList<String>()
            for (candidate in candidates) {
                try {
                    return openExact(config, candidate, deferPresentation = deferPresentation)
                } catch (error: Exception) {
                    failures.add("$candidate: ${error.message}")
                    SDL.clearError()
                }
            }
            error("No SDL renderer available. ${failures.joinToString()}")
        }

        fun openExact(
            config: WindowConfig,
            backend: SdlRendererPreference,
            hidden: Boolean = false,
            deferPresentation: Boolean = false,
        ): SdlDeviceWindow {
            require(backend != SdlRendererPreference.Auto)
            val gl = backend == SdlRendererPreference.OpenGl || backend == SdlRendererPreference.OpenGlEs
            val es = backend == SdlRendererPreference.OpenGlEs
            val resources = DeviceResources()
            try {
                var flags = SDLWindowFlags.HIDDEN or SDLWindowFlags.HIGH_PIXEL_DENSITY
                if (config.resizable) flags = flags or SDLWindowFlags.RESIZABLE
                if (gl) flags = flags or SDLWindowFlags.OPENGL
                // Deliver the activation click to the newly focused window and let the
                // first launch participate in normal window activation.
                SDL.setHint("SDL_MOUSE_FOCUS_CLICKTHROUGH", "1")
                SDL.setHint("SDL_WINDOW_ACTIVATE_WHEN_SHOWN", "1")
                SDL.setHint("SDL_WINDOW_ACTIVATE_WHEN_RAISED", "1")
                val window = try {
                    if (gl) OpenGlRenderer.configure(es)
                    resources.own(SDL.createWindow(config.title,config.width,config.height,flags))
                } finally {
                    if (gl) SDL.glResetAttributes()
                }
                val surface = SdlDeviceWindow(window, backend, resources)
                resources.releaseWith(surface::detach)
                surface.attach(backend)
                if (!hidden) {
                    if (deferPresentation) {
                        surface.presentationDeferred = true
                        window.opacity = 0f
                    }
                    window.show()
                    window.raise()
                }
                return surface
            } catch (error: Throwable) {
                resources.close()
                throw error
            }
        }
    }
}

internal fun autoRendererOrder(preferMetal: Boolean, android: Boolean = false): List<SdlRendererPreference> =
    if (android) {
        listOf(
            SdlRendererPreference.Vulkan,
            SdlRendererPreference.OpenGlEs,
            SdlRendererPreference.Software,
        )
    } else if (preferMetal) {
        listOf(
            SdlRendererPreference.Metal,
            SdlRendererPreference.Vulkan,
            SdlRendererPreference.OpenGl,
            SdlRendererPreference.OpenGlEs,
            SdlRendererPreference.Software,
        )
    } else {
        listOf(
            SdlRendererPreference.Vulkan,
            SdlRendererPreference.Metal,
            SdlRendererPreference.OpenGl,
            SdlRendererPreference.OpenGlEs,
            SdlRendererPreference.Software,
        )
    }

internal expect val preferMetalRenderer: Boolean

/** Android prefers SDL_GPU Vulkan and falls back to OpenGL ES when Vulkan is unavailable. */
internal expect val isAndroidHost: Boolean

/** Presents the CPU reference framebuffer when the software backend is selected. */
private class CpuWindowRenderer(private val sdl: SDLRenderer) : SdlDeviceRenderer {
    private val cpu = SoftwareRenderer(0,0,Color.White)
    private var texture: SDLTexture? = null
    private var bytes = ByteArray(0)
    override val name get() = cpu.name
    override val width get() = cpu.width
    override val height get() = cpu.height
    override fun readPixels() = SdlFramePixels(width, height, bytes.copyOf())

    override fun resize(width: Int, height: Int) {
        if (width == this.width && height == this.height) return
        cpu.resize(width,height)
        bytes = ByteArray(cpu.pixels.size * 4)
        texture?.close()
        texture = if (width>0 && height>0) sdl.createTexture(SDLPixelFormat.RGBA32,SDLTextureAccess.STREAMING,width,height) else null
    }

    override fun render(displayList: DisplayList) {
        val texture = texture ?: return
        cpu.render(displayList)
        for (i in cpu.pixels.indices) {
            val argb = cpu.pixels[i]
            bytes[4*i] = (argb ushr 16).toByte()
            bytes[4*i+1] = (argb ushr 8).toByte()
            bytes[4*i+2] = argb.toByte()
            bytes[4*i+3] = (argb ushr 24).toByte()
        }
        gpuCheck(texture.update(null,bytes,width*4),"CPU framebuffer upload")
        gpuCheck(sdl.renderTexture(texture),"CPU framebuffer presentation")
    }

    override fun present() = sdl.present()
    override fun close() {
        try { texture?.close() } finally { sdl.close() }
    }
}
