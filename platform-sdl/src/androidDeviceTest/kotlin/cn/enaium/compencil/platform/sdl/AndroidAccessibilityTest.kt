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

import android.app.Instrumentation
import android.content.ComponentName
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAccessibilityTestActivity : SdlApplicationActivity() {
    override val windowConfig = WindowConfig("Accessibility test", 320, 240)
    private val clicked = mutableStateOf(false)

    @Composable
    override fun Content() {
        Column(
            Modifier.fillMaxSize().semantics {
                label = "Grid"
                stateDescription = "Ready"
                collectionInfo(rowCount = 2, columnCount = 2)
            },
        ) {
            Box(
                Modifier.size(120.dp, 60.dp)
                    .clickable { clicked.value = true }
                    .semantics {
                        role = SemanticsRole.Button
                        label = if (clicked.value) "Clicked" else "Tap"
                        collectionItemInfo(rowIndex = 0, rowSpan = 1, columnIndex = 1, columnSpan = 1)
                    },
            ) {}
        }
    }
}

class AndroidAccessibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun virtualTreeExposesCollectionStateAndDispatchesClick() {
        val context = instrumentation.targetContext
        val component = ComponentName(context, AndroidAccessibilityTestActivity::class.java)
        val launch = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${component.flattenToShortString()}",
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }
        val deadline = SystemClock.uptimeMillis() + 20_000
        var overlay: AndroidAccessibilityOverlay? = null
        try {
            while (SystemClock.uptimeMillis() < deadline && overlay == null) {
                instrumentation.runOnMainSync {
                    val activity = ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(Stage.RESUMED)
                        .filterIsInstance<AndroidAccessibilityTestActivity>()
                        .firstOrNull()
                    if (activity != null) overlay = findOverlay(activity.window.decorView)
                }
                if (overlay == null) SystemClock.sleep(50)
            }
            assertNotNull("Accessibility overlay was not installed:\n$launch", overlay)
            val currentOverlay = requireNotNull(overlay)

            var labelledDeadline = SystemClock.uptimeMillis() + 10_000
            while (SystemClock.uptimeMillis() < labelledDeadline) {
                val ready = instrumentation.runOnMainSyncWithResult {
                    currentOverlay.nodeIdForLabel("Tap") != null && currentOverlay.nodeIdForLabel("Grid") != null
                }
                if (ready) break
                SystemClock.sleep(50)
            }

            instrumentation.runOnMainSync {
                val provider = currentOverlay.accessibilityNodeProvider
                val host = provider.createAccessibilityNodeInfo(AccessibilityNodeProvider.HOST_VIEW_ID)
                assertNotNull(host)
                assertTrue(host!!.childCount > 0)

                val tapInfos = provider.findAccessibilityNodeInfosByText("Tap", AccessibilityNodeProvider.HOST_VIEW_ID)
                assertNotNull(tapInfos)
                val tap = tapInfos!!.single()
                assertEquals("Tap", tap.contentDescription)
                assertTrue(tap.isClickable)
                assertTrue(tap.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK })
                val item = tap.collectionItemInfo
                assertNotNull(item)
                item!!
                assertEquals(0, item.rowIndex)
                assertEquals(1, item.columnIndex)
                assertEquals(1, item.rowSpan)
                assertEquals(1, item.columnSpan)

                val gridInfos = provider.findAccessibilityNodeInfosByText("Grid", AccessibilityNodeProvider.HOST_VIEW_ID)
                assertNotNull(gridInfos)
                val grid = gridInfos!!.single()
                assertEquals("Ready", grid.stateDescription)
                val collection = grid.collectionInfo
                assertNotNull(collection)
                collection!!
                assertEquals(2, collection.rowCount)
                assertEquals(2, collection.columnCount)

                val tapId = currentOverlay.nodeIdForLabel("Tap")
                assertNotNull(tapId)
                assertTrue(provider.performAction(tapId!!, AccessibilityNodeInfo.ACTION_CLICK, null))
            }

            labelledDeadline = SystemClock.uptimeMillis() + 10_000
            while (SystemClock.uptimeMillis() < labelledDeadline) {
                val clicked = instrumentation.runOnMainSyncWithResult {
                    val id = currentOverlay.nodeIdForLabel("Clicked")
                    id != null && currentOverlay.accessibilityNodeProvider
                        .findAccessibilityNodeInfosByText("Clicked", AccessibilityNodeProvider.HOST_VIEW_ID)
                        ?.isNotEmpty() == true
                }
                if (clicked) break
                SystemClock.sleep(50)
            }
            assertTrue(
                "Accessibility click did not update the retained semantics tree",
                instrumentation.runOnMainSyncWithResult { currentOverlay.nodeIdForLabel("Clicked") != null },
            )
        } finally {
            instrumentation.runOnMainSync {
                ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<AndroidAccessibilityTestActivity>()
                    .forEach { it.finish() }
            }
            SystemClock.sleep(250)
        }
    }

    private fun findOverlay(view: View): AndroidAccessibilityOverlay? {
        if (view is AndroidAccessibilityOverlay) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findOverlay(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun <T> Instrumentation.runOnMainSyncWithResult(block: () -> T): T {
        var result: Result<T>? = null
        runOnMainSync { result = runCatching(block) }
        return result!!.getOrThrow()
    }
}
