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

package cn.enaium.compencil.testing

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.testTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.delay

class ComposeUiTestTest {

    @Test
    fun performClickDispatchesPointerInputAndUpdatesSemantics() = runComposeUiTest {
        val count = mutableStateOf(0)
        setContent {
            Column {
                Box(
                    Modifier
                        .size(80.dp, 40.dp)
                        .testTag("increment")
                        .clickable { count.value += 1 },
                ) {}
                Text("Count ${count.value}")
            }
        }
        onNodeWithTag("increment").assertIsEnabled().assertIsDisplayed().performClick()
        onNodeWithText("Count 1").assertExists()
        onNodeWithTag("increment").performClick().performClick()
        onNodeWithText("Count 3").assertExists()
        assertEquals(3, count.value)
        onAllNodes(SemanticsMatcher.hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun semanticsMatchersCombineAndReportMissingNodes() = runComposeUiTest {
        setContent {
            Column(Modifier.testTag("list")) {
                Text("Alpha")
                Text("Beta")
            }
        }
        onNode(
            SemanticsMatcher.hasTestTag("list") and
                SemanticsMatcher.hasAnyDescendant(SemanticsMatcher.hasText("Alpha")),
        ).assertExists()
        onNodeWithText("Alpha").assertTextEquals("Alpha")
        onNode(SemanticsMatcher.hasText("lph", substring = true)).assertTextEquals("Alpha")
        onAllNodes(SemanticsMatcher.hasText("a", substring = true)).assertCountEquals(2)
        onNode(SemanticsMatcher.hasTestTag("missing")).assertDoesNotExist()
        assertFailsWith<IllegalStateException> {
            onNode(SemanticsMatcher.hasText("Gamma")).assertExists()
        }
    }

    @Test
    fun performTextInputFocusesFieldAndCommitsThroughComposition() = runComposeUiTest {
        val value = mutableStateOf("")
        setContent {
            BasicTextField(
                value = value.value,
                onValueChange = { value.value = it },
                modifier = Modifier.size(200.dp, 40.dp).testTag("input"),
            )
        }
        onNodeWithTag("input").performTextInput("hello")
        assertEquals("hello", value.value)
        onNodeWithTag("input").assertTextEquals("hello")
        assertEquals("hello", textInputState?.text)

        onNodeWithTag("input").performTextReplacement("bye")
        assertEquals("bye", value.value)
        onNodeWithTag("input").assertTextEquals("bye")
    }

    @Test
    fun mainClockDrivesVirtualTimeEffects() = runComposeUiTest {
        val status = mutableStateOf("Pending")
        mainClock.autoAdvance = false
        setContent {
            LaunchedEffect(Unit) {
                delay(100)
                status.value = "Ready"
            }
            Text(status.value)
        }
        onNodeWithText("Pending").assertTextEquals("Pending")
        mainClock.advanceTimeBy(96)
        onNodeWithText("Pending").assertTextEquals("Pending")
        mainClock.advanceTimeBy(4)
        waitForIdle()
        onNodeWithText("Ready").assertTextEquals("Ready")
        assertEquals(100, mainClock.currentTime)
    }

    @Test
    fun waitUntilAdvancesFramesUntilConditionHolds() = runComposeUiTest {
        var ticks = 0
        setContent {
            LaunchedEffect(Unit) {
                while (true) {
                    delay(32)
                    ticks++
                }
            }
            Box(Modifier.size(10.dp)) {}
        }
        waitUntil(timeoutMillis = 200) { ticks >= 3 }
        assertTrue(ticks >= 3)
        assertTrue(mainClock.currentTime >= 96)
    }
}
