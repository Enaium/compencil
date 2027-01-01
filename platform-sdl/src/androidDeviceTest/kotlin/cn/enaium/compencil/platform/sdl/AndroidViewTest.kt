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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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

import android.app.Instrumentation
import android.content.ComponentName
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import cn.enaium.compencil.foundation.ScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.AndroidView
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidViewTestActivity : SdlApplicationActivity() {
    override val windowConfig = WindowConfig("AndroidView test", 320, 480)
    val scrollState = ScrollState()
    val showNative = mutableStateOf(true)

    @Composable
    override fun Content() {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxWidth().height(80.dp).clickable {
                    showNative.value = !showNative.value
                },
            ) {}
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(scrollState),
            ) {
                Box(Modifier.fillMaxWidth().height(70.dp)) {}
                if (showNative.value) {
                    AndroidView(
                        factory = { context ->
                            TextView(context).apply {
                                text = "Native AndroidView"
                                textSize = 18f
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        onRelease = {
                            releaseCount.incrementAndGet()
                        },
                    )
                }
                Box(Modifier.fillMaxWidth().height(1200.dp)) {}
            }
        }
    }

    companion object {
        val releaseCount = AtomicInteger(0)
    }
}

class AndroidViewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun positionsScrolledViewAndReleasesOnce() {
        AndroidViewTestActivity.releaseCount.set(0)
        val context = instrumentation.targetContext
        val component = ComponentName(context, AndroidViewTestActivity::class.java)
        instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${component.flattenToShortString()}",
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }

        var activity: AndroidViewTestActivity? = null
        val launchDeadline = SystemClock.uptimeMillis() + 20_000
        while (SystemClock.uptimeMillis() < launchDeadline && activity == null) {
            instrumentation.runOnMainSync {
                activity = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<AndroidViewTestActivity>()
                    .firstOrNull()
            }
            if (activity == null) SystemClock.sleep(50)
        }
        val resolved = requireNotNull(activity) { "AndroidViewTestActivity did not resume" }
        try {
            val density = resolved.resources.displayMetrics.density
            val expectedHeight = 200f * density
            val overlay = waitForOverlay(resolved)
            val child = waitForChild(overlay)
            assertTrue(child is TextView)
            assertEquals(View.VISIBLE, child.visibility)
            assertTrue("unexpected view width ${child.width}", child.width > 0)
            assertTrue(
                "unexpected view height ${child.height}, expected ~$expectedHeight",
                kotlin.math.abs(child.height - expectedHeight) <= 1f,
            )
            assertTrue(
                "unexpected layout height ${child.layoutParams.height}, expected ~$expectedHeight",
                kotlin.math.abs(child.layoutParams.height - expectedHeight) <= 1f,
            )
            val expectedTop = 150f * density
            assertTrue(
                "unexpected initial top ${child.translationY}, expected $expectedTop",
                kotlin.math.abs(child.translationY - expectedTop) <= 2f,
            )

            val initialTranslation = child.translationY
            swipeUp(overlay, density)
            val deadline = SystemClock.uptimeMillis() + 5_000
            var moved = false
            while (SystemClock.uptimeMillis() < deadline) {
                moved = instrumentation.runOnMainSyncWithResult {
                    child.translationY < initialTranslation - 10f && resolved.scrollState.value > 0
                }
                if (moved) break
                SystemClock.sleep(30)
            }
            assertTrue(
                "native view did not follow Compencil scroll (initial=$initialTranslation, " +
                    "now=${instrumentation.runOnMainSyncWithResult { child.translationY }}, " +
                    "scroll=${resolved.scrollState.value})",
                moved,
            )

            tapToggle(overlay, density)
            assertTrue(
                "native view was not released when removed from composition",
                waitUntil {
                    AndroidViewTestActivity.releaseCount.get() == 1 &&
                        instrumentation.runOnMainSyncWithResult { overlay.childCount == 0 }
                },
            )

            tapToggle(overlay, density)
            val recreated = waitForChild(overlay)
            assertTrue(recreated is TextView)
            assertEquals(View.VISIBLE, recreated.visibility)
            assertEquals(1, AndroidViewTestActivity.releaseCount.get())
        } finally {
            instrumentation.runOnMainSync { resolved.finish() }
        }

        assertTrue(
            "native view was not released when the Activity was destroyed",
            waitUntil { AndroidViewTestActivity.releaseCount.get() == 2 },
        )
    }

    private fun waitForOverlay(activity: AndroidViewTestActivity): AndroidViewOverlay {
        var overlay: AndroidViewOverlay? = null
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline && overlay == null) {
            instrumentation.runOnMainSync {
                overlay = findOverlay(activity.window.decorView)
            }
            if (overlay == null) SystemClock.sleep(50)
        }
        return requireNotNull(overlay) { "AndroidViewOverlay was not installed" }
    }

    private fun waitForChild(overlay: AndroidViewOverlay): View {
        var child: View? = null
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline && child == null) {
            instrumentation.runOnMainSync {
                val attached = if (overlay.childCount == 1) overlay.getChildAt(0) else null
                if (attached != null && attached.visibility == View.VISIBLE && attached.width > 0) {
                    child = attached
                }
            }
            if (child == null) SystemClock.sleep(50)
        }
        return requireNotNull(child) { "AndroidView did not attach a visible native view" }
    }

    private fun findOverlay(view: View): AndroidViewOverlay? {
        if (view is AndroidViewOverlay) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findOverlay(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun swipeUp(overlay: AndroidViewOverlay, density: Float) {
        val location = IntArray(2)
        instrumentation.runOnMainSync { overlay.getLocationOnScreen(location) }
        val x = location[0] + overlay.width / 2f
        val startY = location[1] + 140f * density
        val endY = location[1] + 90f * density
        val downTime = SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(
            downTime,
            downTime,
            MotionEvent.ACTION_DOWN,
            x,
            startY,
            0,
        )
        try {
            check(instrumentation.uiAutomation.injectInputEvent(event, true)) {
                "Input injection was rejected"
            }
        } finally {
            event.recycle()
        }
        for (step in 1..8) {
            SystemClock.sleep(20)
            val y = startY + (endY - startY) * step / 8f
            val move = MotionEvent.obtain(
                downTime,
                SystemClock.uptimeMillis(),
                MotionEvent.ACTION_MOVE,
                x,
                y,
                0,
            )
            try {
                check(instrumentation.uiAutomation.injectInputEvent(move, true)) {
                    "Input injection was rejected"
                }
            } finally {
                move.recycle()
            }
        }
        SystemClock.sleep(20)
        val up = MotionEvent.obtain(
            downTime,
            SystemClock.uptimeMillis(),
            MotionEvent.ACTION_UP,
            x,
            endY,
            0,
        )
        try {
            check(instrumentation.uiAutomation.injectInputEvent(up, true)) {
                "Input injection was rejected"
            }
        } finally {
            up.recycle()
        }
    }

    private fun tapToggle(overlay: AndroidViewOverlay, density: Float) {
        val location = IntArray(2)
        instrumentation.runOnMainSync { overlay.getLocationOnScreen(location) }
        val x = location[0] + overlay.width / 2f
        val y = location[1] + 40f * density
        val downTime = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(
                downTime,
                SystemClock.uptimeMillis(),
                action,
                x,
                y,
                0,
            )
            try {
                check(instrumentation.uiAutomation.injectInputEvent(event, true)) {
                    "Input injection was rejected"
                }
            } finally {
                event.recycle()
            }
        }
    }

    private fun waitUntil(condition: () -> Boolean): Boolean {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            if (condition()) return true
            SystemClock.sleep(30)
        }
        return condition()
    }

    private fun <T> Instrumentation.runOnMainSyncWithResult(block: () -> T): T {
        var result: T? = null
        runOnMainSync { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }
}
