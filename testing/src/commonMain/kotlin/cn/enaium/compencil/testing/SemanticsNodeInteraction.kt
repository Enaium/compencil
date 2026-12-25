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

import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.ui.SemanticsNode

/**
 * A lazy handle to one semantics node selected by [matcher].
 *
 * Every operation first drives the test composition to idle and then resolves
 * the node again, so interactions stay valid across recomposition. Pointer
 * input, focus requests, and text input are dispatched through the real
 * [cn.enaium.compencil.ui.UiComposition] input pipeline.
 */
class SemanticsNodeInteraction internal constructor(
    private val test: ComposeUiTest,
    private val matcher: SemanticsMatcher,
    private val index: Int? = null,
) {

    /** Resolves the current node, failing with a tree dump when it is missing or ambiguous. */
    fun fetchSemanticsNode(): SemanticsNode = test.fetchNode(matcher, index)

    /** Asserts that the node exists. */
    fun assertExists(): SemanticsNodeInteraction {
        fetchSemanticsNode()
        return this
    }

    /** Asserts that no node matches the selector. */
    fun assertDoesNotExist(): SemanticsNodeInteraction {
        test.waitForIdle()
        val matches = test.findMatchingNodes(matcher)
        if (index == null) {
            if (matches.isNotEmpty()) {
                error("Expected no node matching ${matcher.description}, but found ${matches.size}:\n${test.dumpTree()}")
            }
        } else if (index < matches.size) {
            error("Expected no node at index $index matching ${matcher.description}, but it exists")
        }
        return this
    }

    /** Asserts that the selected node satisfies [assertion]. */
    fun assert(assertion: SemanticsMatcher): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        if (!assertion.matches(node)) {
            error("Node matching ${matcher.description} failed assertion ${assertion.description}:\n${test.dumpTree()}")
        }
        return this
    }

    /** Asserts that the node's text values equal [values]. */
    fun assertTextEquals(vararg values: String, includeEditableText: Boolean = true): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        val actual = node.textValues(includeEditableText)
        val expected = values.toList()
        if (actual != expected) {
            error(
                "Expected text $expected for node matching ${matcher.description}, but was $actual" +
                    "\n${test.dumpTree()}",
            )
        }
        return this
    }

    /** Asserts that the node's text values contain [value]. */
    fun assertTextContains(
        value: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteraction = assert(SemanticsMatcher.hasText(value, substring, ignoreCase))

    /** Asserts that the node's content description equals [values]. */
    fun assertContentDescriptionEquals(vararg values: String): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        val actual = listOfNotNull(node.properties.contentDescription)
        val expected = values.toList()
        if (actual != expected) {
            error(
                "Expected content description $expected for node matching ${matcher.description}, but was $actual" +
                    "\n${test.dumpTree()}",
            )
        }
        return this
    }

    /** Asserts that the node has visible, non-empty bounds. */
    fun assertIsDisplayed(): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        if (node.bounds.isEmpty) {
            error("Expected node matching ${matcher.description} to be displayed, bounds=${node.bounds}:\n${test.dumpTree()}")
        }
        return this
    }

    /** Asserts that the node is not disabled. */
    fun assertIsEnabled(): SemanticsNodeInteraction = assert(SemanticsMatcher.isEnabled())

    /** Asserts that the node is disabled. */
    fun assertIsNotEnabled(): SemanticsNodeInteraction = assert(SemanticsMatcher.isNotEnabled())

    /** Asserts that the node holds focus. */
    fun assertIsFocused(): SemanticsNodeInteraction = assert(SemanticsMatcher.isFocused())

    /** Asserts that the node is selected. */
    fun assertIsSelected(): SemanticsNodeInteraction = assert(SemanticsMatcher.isSelected())

    /**
     * Dispatches a real primary pointer press and release at the center of the
     * node's visible bounds and waits for recomposition.
     */
    fun performClick(): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        if (node.properties.disabled == true) {
            error("Cannot click disabled node matching ${matcher.description}")
        }
        if (node.bounds.isEmpty) {
            error("Cannot click node matching ${matcher.description}: bounds are empty")
        }
        val center = Offset(
            node.bounds.left + node.bounds.width / 2f,
            node.bounds.top + node.bounds.height / 2f,
        )
        test.performClickAt(center)
        return this
    }

    /**
     * Focuses this node when needed and commits [text] through the composition's
     * text input pipeline at the current cursor position.
     */
    fun performTextInput(text: String): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        if (node.properties.disabled == true) {
            error("Cannot input text into disabled node matching ${matcher.description}")
        }
        if (node.editor == null && !node.properties.editable) {
            error("Node matching ${matcher.description} is not editable:\n${test.dumpTree()}")
        }
        test.focusForTextInput(node, matcher)
        if (!test.composition.textInput(text)) {
            error("Composition rejected text input for node matching ${matcher.description}")
        }
        test.waitForIdle()
        return this
    }

    /**
     * Replaces this editable node's text with [text] by selecting its full
     * contents and committing the replacement through the text input pipeline.
     */
    fun performTextReplacement(text: String): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        if (node.properties.disabled == true) {
            error("Cannot replace text in disabled node matching ${matcher.description}")
        }
        val editor = node.editor ?: error("Node matching ${matcher.description} has no editor state")
        test.focusForTextInput(node, matcher)
        test.composition.editText(
            cn.enaium.compencil.ui.TextEditEvent.Select(
                cn.enaium.compencil.ui.TextRange(0, editor.text.length),
            ),
        )
        if (!test.composition.textInput(text)) {
            error("Composition rejected text replacement for node matching ${matcher.description}")
        }
        test.waitForIdle()
        return this
    }
}

/** A lazy handle to all nodes matching [matcher]. */
class SemanticsNodeInteractionCollection internal constructor(
    private val test: ComposeUiTest,
    private val matcher: SemanticsMatcher,
) {

    /** Resolves all currently matching nodes. */
    fun fetchSemanticsNodes(): List<SemanticsNode> {
        test.waitForIdle()
        return test.findMatchingNodes(matcher)
    }

    /** Number of currently matching nodes. */
    val size: Int get() = fetchSemanticsNodes().size

    /** Selects the node at [index] in tree order. */
    operator fun get(index: Int): SemanticsNodeInteraction =
        SemanticsNodeInteraction(test, matcher, index)

    /** Asserts the number of matching nodes. */
    fun assertCountEquals(expectedSize: Int): SemanticsNodeInteractionCollection {
        val actual = size
        if (actual != expectedSize) {
            error("Expected $expectedSize node(s) matching ${matcher.description}, but found $actual:\n${test.dumpTree()}")
        }
        return this
    }
}
