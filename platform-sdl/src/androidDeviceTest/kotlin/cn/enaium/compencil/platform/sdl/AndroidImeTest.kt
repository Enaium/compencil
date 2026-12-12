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
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.WindowInsets
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import cn.enaium.compencil.foundation.rememberScrollState
import cn.enaium.compencil.foundation.verticalScroll
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.IconButton
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.NavigationBar
import cn.enaium.compencil.material3.NavigationBarItem
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.LocalWindowInsets
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.imeAnchored
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

private val TopFieldColor = Color(0xFF9CC9FFu)
private val BottomFieldColor = Color(0xFF9FE3A6u)
private val FieldTextColor = Color(0xFF102A43u)

class AndroidImeTestActivity : SdlApplicationActivity() {
    override val rendererPreference = SdlRendererPreference.Vulkan
    override val windowConfig = WindowConfig("IME layout test", 480, 900)

    override fun onRendererReady(name: String) {
        rendererName = name
    }

    /** Test-only view of the native surface, to prove that IME insets do not resize it. */
    val surfaceHeightForTest: Int get() = mSurface?.height ?: 0

    @Composable
    override fun Content() {
        val selectedTab = remember { mutableStateOf(0) }
        val topValue = remember { mutableStateOf("") }
        val bottomValue = remember { mutableStateOf("") }
        val topFocus = remember { MutableInteractionSource() }
        val bottomFocus = remember { MutableInteractionSource() }
        val messageScroll = rememberScrollState()
        val tabs = listOf("Chats", "People", "Settings")
        val imeVisible = LocalWindowInsets.current.ime.bottom > 0f
        val anchorComposer = imeVisible && bottomFocus.isFocused.value

        MaterialTheme(colorScheme = lightColorScheme()) {
            val colors = MaterialTheme.colorScheme
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(tabs[selectedTab.value], style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Compencil mobile shell",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = {}) {
                                Column(Modifier.padding(vertical = 8.dp)) {
                                    repeat(3) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(Modifier.size(18.dp, 2.dp).background(colors.onSurfaceVariant)) {}
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = {}) {
                                Row {
                                    repeat(3) {
                                        Box(Modifier.size(4.dp).clip(CircleShape).background(colors.onSurfaceVariant)) {}
                                        Spacer(Modifier.size(3.dp))
                                    }
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    // The composer is the only element that follows the keyboard. The navigation
                    // bar is hidden while typing, so bottom chrome is not pushed above the IME.
                    // Scaffold content is never resized by the keyboard and the SDL surface stays intact.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .then(if (anchorComposer) Modifier.imeAnchored() else Modifier)
                            .background(colors.background),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(8.dp))
                            FieldLabel("BOTTOM INPUT")
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = bottomValue.value,
                                onValueChange = { bottomValue.value = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .background(BottomFieldColor, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                singleLine = true,
                                interactionSource = bottomFocus,
                                textColor = FieldTextColor,
                                cursorColor = FieldTextColor,
                                placeholder = "Write a reply",
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        if (!anchorComposer) {
                            NavigationBar {
                                tabs.forEachIndexed { index, label ->
                                    NavigationBarItem(
                                        selected = selectedTab.value == index,
                                        onClick = { selectedTab.value = index },
                                        icon = {
                                            Box(
                                                Modifier.size(22.dp).clip(CircleShape).background(
                                                    if (selectedTab.value == index) colors.primary else colors.surfaceVariant,
                                                ),
                                            ) {}
                                        },
                                        label = label,
                                    )
                                }
                            }
                        }
                    }
                },
            ) { _ ->
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(12.dp))
                    FieldLabel("TOP INPUT")
                    Spacer(Modifier.height(6.dp))
                    BasicTextField(
                        value = topValue.value,
                        onValueChange = { topValue.value = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(TopFieldColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        singleLine = true,
                        interactionSource = topFocus,
                        textColor = FieldTextColor,
                        cursorColor = FieldTextColor,
                        placeholder = "Search conversations",
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.weight(1f).verticalScroll(messageScroll)) {
                        Text("Today", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        Spacer(Modifier.height(8.dp))
                        repeat(5) { index ->
                            Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        listOf("Design review", "Release train", "Field notes", "Weekend plans", "Build status")[index],
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "The complete shell keeps the composer above the keyboard while the conversation stays scrollable.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        @Volatile
        var rendererName: String? = null
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private data class FieldLayout(
    val top: IntRange,
    val bottom: IntRange,
    val boundary: Int,
    val imeVisible: Boolean,
)

class AndroidImeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun fieldKind(pixel: Int): Int {
        val red = (pixel ushr 16) and 0xFF
        val green = (pixel ushr 8) and 0xFF
        val blue = pixel and 0xFF
        return when {
            blue > 230 && blue > green + 30 && green > 170 -> 1
            green > 205 && green > red + 35 && green > blue + 25 -> 2
            else -> 0
        }
    }

    private fun fields(image: Bitmap): Pair<IntRange, IntRange> {
        val column = IntArray(image.height)
        image.getPixels(column, 0, 1, image.width / 2, 0, 1, image.height)
        val ranges = arrayOf(IntRange.EMPTY, IntRange.EMPTY)
        val heights = intArrayOf(0, 0)
        for (kind in 1..2) {
            var row = 0
            while (row < column.size) {
                if (fieldKind(column[row]) != kind) {
                    row++
                    continue
                }
                val start = row
                while (row < column.size && fieldKind(column[row]) == kind) row++
                val height = row - start
                if (height > heights[kind - 1]) {
                    heights[kind - 1] = height
                    ranges[kind - 1] = start until row
                }
            }
        }
        return ranges[0] to ranges[1]
    }

    private fun captureLayout(
        expectIme: Boolean,
        requireTop: Boolean = true,
        requireBottom: Boolean = true,
    ): FieldLayout {
        val deadline = SystemClock.uptimeMillis() + 10_000
        var last: FieldLayout? = null
        var previous: FieldLayout? = null
        while (SystemClock.uptimeMillis() < deadline) {
            var imeVisible = false
            var boundary = -1
            instrumentation.runOnMainSync {
                val decor = activities().first().window.decorView
                val insets = decor.rootWindowInsets ?: return@runOnMainSync
                imeVisible = insets.isVisible(WindowInsets.Type.ime())
                boundary = activities().first().windowManager.currentWindowMetrics.bounds.bottom -
                    insets.getInsets(WindowInsets.Type.ime() or WindowInsets.Type.systemBars()).bottom
            }
            val capture = instrumentation.uiAutomation.takeScreenshot()
            val image = if (capture.config == Bitmap.Config.HARDWARE) {
                capture.copy(Bitmap.Config.ARGB_8888, false).also { capture.recycle() }
            } else capture
            val (top, bottom) = try {
                fields(image)
            } finally {
                image.recycle()
            }
            val layout = FieldLayout(top, bottom, boundary, imeVisible)
            last = layout
            val fieldsVisible = (!requireTop || top.last >= top.first) &&
                (!requireBottom || bottom.last >= bottom.first)
            if (imeVisible == expectIme && fieldsVisible) {
                // Require two equal captures so an inset animation or first draw cannot be measured.
                if (previous != null && previous == layout) return layout
                previous = layout
                SystemClock.sleep(80)
            } else {
                previous = null
                SystemClock.sleep(30)
            }
        }
        throw AssertionError("IME did not reach $expectIme; last layout=$last")
    }

    private fun activities(): List<AndroidImeTestActivity> =
        ActivityLifecycleMonitorRegistry.getInstance()
            .getActivitiesInStage(Stage.RESUMED)
            .filterIsInstance<AndroidImeTestActivity>()

    private fun tap(bounds: IntRange) {
        val now = SystemClock.uptimeMillis()
        val y = (bounds.first + bounds.last) / 2f
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(now, SystemClock.uptimeMillis(), action, 610f, y, 0)
            try {
                check(instrumentation.uiAutomation.injectInputEvent(event, true)) { "Input injection was rejected" }
            } finally {
                event.recycle()
            }
        }
    }

    private fun back() {
        instrumentation.uiAutomation.executeShellCommand("input keyevent 4").use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }
    }

    @Test
    fun topAndBottomEditorsFollowImeInsets() {
        assumeTrue(Build.VERSION.SDK_INT >= 30)
        AndroidImeTestActivity.rendererName = null
        val context = instrumentation.targetContext
        val component = ComponentName(context, AndroidImeTestActivity::class.java)
        val launch = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${component.flattenToShortString()}",
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().readText()
        }

        var activity: AndroidImeTestActivity? = null
        val launchDeadline = SystemClock.uptimeMillis() + 20_000
        while (SystemClock.uptimeMillis() < launchDeadline &&
            (activity == null || AndroidImeTestActivity.rendererName == null)
        ) {
            var found: AndroidImeTestActivity? = null
            instrumentation.runOnMainSync { found = activities().firstOrNull() }
            activity = found
            if (activity == null || AndroidImeTestActivity.rendererName == null) SystemClock.sleep(50)
        }
        requireNotNull(activity) { "Activity did not resume:\n$launch" }
        val renderer = AndroidImeTestActivity.rendererName
        requireNotNull(renderer) { "Renderer did not initialize:\n$launch" }
        assertEquals("Vulkan", renderer.substringBefore(' '))

        try {
            val idle = captureLayout(expectIme = false)
            val idleSurfaceHeight = activity.surfaceHeightForTest
            assertTrue("SDL surface was not laid out", idleSurfaceHeight > 0)
            val topHeight = idle.top.last - idle.top.first + 1
            val bottomHeight = idle.bottom.last - idle.bottom.first + 1
            assertTrue("Top input was not found: $idle", topHeight > 20)
            assertTrue("Bottom input was not found: $idle", bottomHeight > 20)

            // Top focus must leave the composer at rest; the keyboard covers it instead of
            // lifting any bottom chrome. Only the top field needs to remain visible.
            tap(idle.top)
            val topOpen = captureLayout(expectIme = true, requireBottom = false)
            assertEquals("Top field moved when the IME opened", idle.top, topOpen.top)
            assertTrue("Top field is covered by the IME", topOpen.top.last < topOpen.boundary)
            assertTrue("Composer was lifted while the top field was focused", topOpen.bottom.last < topOpen.bottom.first)
            assertEquals("The SDL surface resized for the IME", idleSurfaceHeight, activity.surfaceHeightForTest)
            back()
            val afterTop = captureLayout(expectIme = false)
            assertEquals(idle.top, afterTop.top)
            assertEquals(idle.bottom, afterTop.bottom)

            // The bottom field is the composer: the inset-aware shell must keep it above the IME.
            tap(afterTop.bottom)
            val bottomOpen = captureLayout(expectIme = true)
            assertEquals("Bottom field changed height", bottomHeight, bottomOpen.bottom.last - bottomOpen.bottom.first + 1)
            assertTrue("Bottom field is covered by the IME", bottomOpen.bottom.last < bottomOpen.boundary)
            assertEquals("The SDL surface resized for the IME", idleSurfaceHeight, activity.surfaceHeightForTest)
            back()
            val restored = captureLayout(expectIme = false)
            assertEquals(idle.top, restored.top)
            assertEquals(idle.bottom, restored.bottom)

            // Reopening must not leave stale inset or scroll state behind.
            tap(restored.bottom)
            val reopened = captureLayout(expectIme = true)
            assertTrue(reopened.bottom.last < reopened.boundary)
            back()
            captureLayout(expectIme = false)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }
}
