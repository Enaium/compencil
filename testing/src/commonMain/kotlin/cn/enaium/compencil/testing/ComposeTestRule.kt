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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.runtime.Composable

/**
 * Compose-compatible rule surface for headless UI tests.
 *
 * Implementations own a [ComposeUiTest] and expose the same node lookup,
 * clock, and idling operations used by Compose UI tests.
 */
interface ComposeTestRule : AutoCloseable {

    val density: Density

    val mainClock: MainTestClock

    fun setContent(content: @Composable () -> Unit)

    fun waitForIdle()

    fun waitUntil(timeoutMillis: Long = 1_000, condition: () -> Boolean)

    fun onNode(matcher: SemanticsMatcher): SemanticsNodeInteraction

    fun onAllNodes(matcher: SemanticsMatcher): SemanticsNodeInteractionCollection

    fun onNodeWithText(
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteraction

    fun onNodeWithContentDescription(
        label: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteraction

    fun onNodeWithTag(tag: String): SemanticsNodeInteraction

    fun onAllNodesWithText(
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteractionCollection

    fun onAllNodesWithContentDescription(
        label: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteractionCollection

    fun onAllNodesWithTag(tag: String): SemanticsNodeInteractionCollection
}

/** Rule that accepts content through [setContent]. */
interface ComposeContentTestRule : ComposeTestRule

private class ComposeTestRuleImpl(
    private val width: Int,
    private val height: Int,
    override val density: Density,
) : ComposeContentTestRule {

    private var delegate: ComposeUiTest? = null

    private fun test(): ComposeUiTest =
        delegate ?: ComposeUiTest(width, height, density).also { delegate = it }

    override val mainClock: MainTestClock get() = test().mainClock

    override fun setContent(content: @Composable () -> Unit) {
        test().setContent(content)
    }

    override fun waitForIdle() {
        delegate?.waitForIdle()
    }

    override fun waitUntil(timeoutMillis: Long, condition: () -> Boolean) {
        test().waitUntil(timeoutMillis, condition)
    }

    override fun onNode(matcher: SemanticsMatcher): SemanticsNodeInteraction = test().onNode(matcher)

    override fun onAllNodes(matcher: SemanticsMatcher): SemanticsNodeInteractionCollection = test().onAllNodes(matcher)

    override fun onNodeWithText(
        text: String,
        substring: Boolean,
        ignoreCase: Boolean,
    ): SemanticsNodeInteraction = test().onNodeWithText(text, substring, ignoreCase)

    override fun onNodeWithContentDescription(
        label: String,
        substring: Boolean,
        ignoreCase: Boolean,
    ): SemanticsNodeInteraction = test().onNodeWithContentDescription(label, substring, ignoreCase)

    override fun onNodeWithTag(tag: String): SemanticsNodeInteraction = test().onNodeWithTag(tag)

    override fun onAllNodesWithText(
        text: String,
        substring: Boolean,
        ignoreCase: Boolean,
    ): SemanticsNodeInteractionCollection = test().onAllNodesWithText(text, substring, ignoreCase)

    override fun onAllNodesWithContentDescription(
        label: String,
        substring: Boolean,
        ignoreCase: Boolean,
    ): SemanticsNodeInteractionCollection = test().onAllNodesWithContentDescription(label, substring, ignoreCase)

    override fun onAllNodesWithTag(tag: String): SemanticsNodeInteractionCollection = test().onAllNodesWithTag(tag)

    override fun close() {
        delegate?.close()
        delegate = null
    }
}

/** Creates a rule-backed headless composition for a UI test. */
fun createComposeRule(
    width: Int = 1024,
    height: Int = 768,
    density: Density = Density.Default,
): ComposeContentTestRule = ComposeTestRuleImpl(width, height, density)
