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

import android.content.ComponentName
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.backdropBlur
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidBackdropTestActivity : SdlApplicationActivity() {
    override val rendererPreference: SdlRendererPreference
        get() = if (intent?.getStringExtra("compencilBackend") == "OpenGlEs") {
            SdlRendererPreference.OpenGlEs
        } else {
            SdlRendererPreference.Vulkan
        }
    override val windowConfig = WindowConfig("Backdrop GPU test", 480, 320)

    override fun onRendererReady(name: String) {
        rendererName = name
    }

    @Composable
    override fun Content() {
        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxSize().background(Color.Red)) {}
                Box(Modifier.weight(1f).fillMaxSize().background(Color.Blue)) {}
            }
            Box(Modifier.fillMaxSize().backdropBlur(12.dp)) {}
            Box(Modifier.size(56.dp).background(Color.Green)) {}
        }
    }

    companion object {
        @Volatile
        var rendererName: String? = null
    }
}

class AndroidBackdropTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun backdropBlurRunsOnDeviceGpuWithoutSoftwareFallback() {
        val requested = InstrumentationRegistry.getArguments().getString("compencilBackend")
        if (requested == "OpenGlEs") {
            runBackend("OpenGlEs", "OpenGL")
        } else {
            runBackend(null, "Vulkan")
        }
    }

    private fun runBackend(backend: String?, expectedRenderer: String) {
        AndroidBackdropTestActivity.rendererName = null
        val context = instrumentation.targetContext
        val component = ComponentName(context, AndroidBackdropTestActivity::class.java)
        val extra = backend?.let { " --es compencilBackend $it" }.orEmpty()
        val launch = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${component.flattenToShortString()}$extra",
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }
        val deadline = SystemClock.uptimeMillis() + 20_000
        while (SystemClock.uptimeMillis() < deadline && AndroidBackdropTestActivity.rendererName == null) {
            SystemClock.sleep(50)
        }
        val renderer = AndroidBackdropTestActivity.rendererName
        assertTrue("Renderer did not initialize:\n$launch", renderer != null)
        assertTrue("Backdrop blur must use $expectedRenderer, got $renderer", renderer!!.startsWith(expectedRenderer))
        try {
            var mixed = 0
            var green = 0
            val captureDeadline = SystemClock.uptimeMillis() + 10_000
            while (SystemClock.uptimeMillis() < captureDeadline) {
                val capture = instrumentation.uiAutomation.takeScreenshot()
                val image = if (capture.config == Bitmap.Config.HARDWARE) {
                    capture.copy(Bitmap.Config.ARGB_8888, false).also { capture.recycle() }
                } else capture
                mixed = 0
                green = 0
                for (pixel in IntArray(image.width * image.height).also {
                    image.getPixels(it, 0, image.width, 0, 0, image.width, image.height)
                }) {
                    val red = (pixel ushr 16) and 0xFF
                    val blue = pixel and 0xFF
                    val g = (pixel ushr 8) and 0xFF
                    if (red in 18..235 && blue in 18..235 && g < 100) mixed++
                    if (g > 180 && red < 100 && blue < 100) green++
                }
                image.recycle()
                if (mixed > 100 && green > 200) break
                SystemClock.sleep(80)
            }
            assertTrue("backdrop blur produced no mixed boundary pixels: mixed=$mixed green=$green", mixed > 100)
            assertTrue("content after backdrop blur is missing: green=$green", green > 200)
        } finally {
            instrumentation.runOnMainSync {
                ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<AndroidBackdropTestActivity>()
                    .forEach { it.finish() }
            }
            SystemClock.sleep(250)
            AndroidBackdropTestActivity.rendererName = null
        }
    }
}
