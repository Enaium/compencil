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

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowInsets
import androidx.test.platform.app.InstrumentationRegistry
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class AndroidImeTestActivity : SdlApplicationActivity() {
    override val rendererPreference = SdlRendererPreference.OpenGlEs
    override val windowConfig = WindowConfig("IME test", 480, 900)

    @Composable
    override fun Content() {
        val text = remember { mutableStateOf("") }
        val scroll = rememberScrollState(Int.MAX_VALUE)
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.height(4096.dp))
            BasicTextField(
                text.value,
                { text.value = it },
                Modifier.fillMaxWidth().height(56.dp).background(Color(0xff00ff00u)),
                singleLine = true,
            )
        }
    }
}

class AndroidImeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun bottomEditorStaysVisibleAndReopensAfterBack() {
        assumeTrue(Build.VERSION.SDK_INT >= 30)
        val context = instrumentation.targetContext
        val intent = Intent(context, AndroidImeTestActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent) as AndroidImeTestActivity
        try {
            fun fieldAtBoundary(showing: Boolean, height: Int? = null): IntRange {
                val deadline = SystemClock.uptimeMillis() + 10_000
                var lastField = IntRange.EMPTY
                var boundary = -1
                var imeVisible = false
                while (SystemClock.uptimeMillis() < deadline) {
                    instrumentation.runOnMainSync {
                        val decor = activity.window.decorView
                        val insets = decor.rootWindowInsets ?: return@runOnMainSync
                        imeVisible = insets.isVisible(WindowInsets.Type.ime())
                        boundary = activity.windowManager.currentWindowMetrics.bounds.bottom -
                            insets.getInsets(WindowInsets.Type.ime() or WindowInsets.Type.systemBars()).bottom
                    }
                    val capture = instrumentation.uiAutomation.takeScreenshot()
                    val image = if (capture.config == Bitmap.Config.HARDWARE) {
                        capture.copy(Bitmap.Config.ARGB_8888, false).also { capture.recycle() }
                    } else capture
                    val column = IntArray(image.height)
                    image.getPixels(column, 0, 1, image.width / 2, 0, 1, image.height)
                    image.recycle()
                    // Android can draw a translucent shadow above the keyboard over the last field rows.
                    fun isField(pixel: Int) = pixel and 0x00ff00ff == 0 && pixel and 0x0000ff00 > 0x00008000
                    lastField = column.indexOfFirst(::isField)..column.indexOfLast(::isField)
                    if (imeVisible == showing && lastField.first >= 0 && lastField.last + 1 == boundary &&
                        (height == null || lastField.last - lastField.first + 1 == height)) return lastField
                    SystemClock.sleep(30)
                }
                throw AssertionError("IME visible=$imeVisible, unobstructed bottom=$boundary, visible field=$lastField, expected IME=$showing")
            }

            fun tapField(bounds: IntRange) {
                val now = SystemClock.uptimeMillis()
                val y = (bounds.first + bounds.last) / 2f
                for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                    val event = MotionEvent.obtain(now, SystemClock.uptimeMillis(), action, 36f, y, 0)
                    try {
                        instrumentation.sendPointerSync(event)
                    } finally {
                        event.recycle()
                    }
                }
            }

            val idle = fieldAtBoundary(false)
            val fieldHeight = idle.last - idle.first + 1
            tapField(idle)
            val opened = fieldAtBoundary(true, fieldHeight)
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            val restored = fieldAtBoundary(false, fieldHeight)
            assertEquals(idle, restored)
            tapField(restored)
            assertEquals(opened, fieldAtBoundary(true, fieldHeight))
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
