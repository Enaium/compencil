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
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.Recomposer
import cn.enaium.compencil.ui.PointerButton
import cn.enaium.compencil.ui.PointerEvent
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.TextInputState
import cn.enaium.compencil.ui.UiComposition
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler

/**
 * Deterministic, headless UI test scope backed by a real [UiComposition].
 *
 * Content is composed at [width] x [height] device pixels, frames are driven by
 * [mainClock], and coroutine effects run on a virtual-time test dispatcher.
 * Semantics queries inspect the composition's semantics tree, and interactions
 * dispatch pointer and text input through the composition's public input APIs.
 */
class ComposeUiTest internal constructor(
    val width: Int,
    val height: Int,
    density: Density,
) : AutoCloseable {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val recomposer = Recomposer(effectDispatcher = dispatcher)
    internal val composition: UiComposition = UiComposition(recomposer = recomposer)

    private var frameTimeNanos = 0L
    private var virtualTimeMillis = 0L
    private var nextPointerId = 1
    private var contentSet = false
    private var closed = false

    init {
        require(width > 0 && height > 0) { "ComposeUiTest dimensions must be positive" }
        composition.density = density
    }

    /** Virtual frame clock shared by composition effects and pointer timing. */
    val mainClock: MainTestClock = MainTestClock(this)

    /** Current composition density. */
    val density: Density get() = composition.density

    /** Snapshot of the latest semantics tree after driving the composition to idle. */
    val semanticsTree: SemanticsNode?
        get() {
            waitForIdle()
            return composition.semanticsTree()
        }

    /** Semantics id of the node holding input focus, if any. */
    val focusedSemanticsId: Long? get() = composition.focusedSemanticsId

    /** Visible input state of the focused text field, if any. */
    val textInputState: TextInputState? get() = composition.textInputState

    /**
     * Sets the root content once. The content is composed immediately and the
     * first frame is rendered before returning.
     */
    fun setContent(content: @Composable () -> Unit) {
        check(!closed) { "ComposeUiTest is closed" }
        check(!contentSet) { "setContent has already been called on this ComposeUiTest" }
        contentSet = true
        composition.setContent(content)
        renderFrame()
        waitForIdle()
    }

    /**
     * Drives pending recomposition, coroutine tasks, and frame waiters until the
     * composition is idle. At most [maxFrames] animation frames are advanced, so
     * content with an infinite frame loop cannot hang a test; use
     * [waitUntil] or [MainTestClock.advanceTimeBy] to control that explicitly.
     */
    fun waitForIdle(maxFrames: Int = 100) {
        check(!closed) { "ComposeUiTest is closed" }
        scheduler.runCurrent()
        composition.render(width, height)
        scheduler.runCurrent()
        if (!mainClock.autoAdvance) return
        var frames = 0
        while (composition.hasFrameWork && frames < maxFrames) {
            advanceOneFrame()
            frames++
        }
    }

    /**
     * Advances frames and virtual time until [condition] returns true.
     * Fails when [timeoutMillis] of virtual time elapses without satisfaction.
     */
    fun waitUntil(timeoutMillis: Long = 1_000, condition: () -> Boolean) {
        check(!closed) { "ComposeUiTest is closed" }
        require(timeoutMillis >= 0) { "timeoutMillis must not be negative" }
        val deadline = virtualTimeMillis + timeoutMillis
        while (true) {
            scheduler.runCurrent()
            composition.render(width, height)
            scheduler.runCurrent()
            if (condition()) return
            if (virtualTimeMillis >= deadline) {
                error(
                    "Condition was not satisfied within ${timeoutMillis}ms (currentTime=${virtualTimeMillis}ms):\n" +
                        dumpTree(),
                )
            }
            advanceOneFrame()
        }
    }

    /** Creates an interaction targeting the single node matching [matcher]. */
    fun onNode(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        SemanticsNodeInteraction(this, matcher)

    /** Creates interactions targeting every node matching [matcher]. */
    fun onAllNodes(matcher: SemanticsMatcher): SemanticsNodeInteractionCollection =
        SemanticsNodeInteractionCollection(this, matcher)

    /** Targets the single node whose text matches [text]. */
    fun onNodeWithText(
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteraction =
        onNode(SemanticsMatcher.hasText(text, substring = substring, ignoreCase = ignoreCase))

    /** Targets the single node whose content description matches [label]. */
    fun onNodeWithContentDescription(
        label: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteraction =
        onNode(SemanticsMatcher.hasContentDescription(label, substring = substring, ignoreCase = ignoreCase))

    /** Targets the single node carrying [tag]. */
    fun onNodeWithTag(tag: String): SemanticsNodeInteraction =
        onNode(SemanticsMatcher.hasTestTag(tag))

    /** Targets every node whose text matches [text]. */
    fun onAllNodesWithText(
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteractionCollection =
        onAllNodes(SemanticsMatcher.hasText(text, substring = substring, ignoreCase = ignoreCase))

    /** Targets every node whose content description matches [label]. */
    fun onAllNodesWithContentDescription(
        label: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
    ): SemanticsNodeInteractionCollection =
        onAllNodes(SemanticsMatcher.hasContentDescription(label, substring = substring, ignoreCase = ignoreCase))

    /** Targets every node carrying [tag]. */
    fun onAllNodesWithTag(tag: String): SemanticsNodeInteractionCollection =
        onAllNodes(SemanticsMatcher.hasTestTag(tag))

    internal val currentTimeMillis: Long get() = virtualTimeMillis

    internal fun renderFrame() {
        composition.sendFrame(frameTimeNanos)
        composition.render(width, height)
        scheduler.runCurrent()
    }

    internal fun advanceOneFrame() {
        val step = FRAME_DURATION_MILLIS
        virtualTimeMillis += step
        scheduler.advanceTimeBy(step.milliseconds)
        scheduler.runCurrent()
        frameTimeNanos = virtualTimeMillis * 1_000_000L
        composition.sendFrame(frameTimeNanos)
        composition.render(width, height)
        scheduler.runCurrent()
    }

    internal fun advanceTimeBy(milliseconds: Long) {
        require(milliseconds >= 0) { "milliseconds must not be negative" }
        var remaining = milliseconds
        while (remaining > 0L) {
            val step = minOf(FRAME_DURATION_MILLIS, remaining)
            virtualTimeMillis += step
            scheduler.advanceTimeBy(step.milliseconds)
            scheduler.runCurrent()
            frameTimeNanos = virtualTimeMillis * 1_000_000L
            composition.sendFrame(frameTimeNanos)
            composition.render(width, height)
            scheduler.runCurrent()
            remaining -= step
        }
    }

    internal fun performClickAt(position: Offset) {
        val pointerId = nextPointerId++
        val downTime = virtualTimeMillis
        composition.pointerEvent(
            PointerEvent(
                PointerEventType.Press,
                position,
                button = PointerButton.Primary,
                pointerId = pointerId,
                uptimeMillis = downTime,
            ),
        )
        composition.pointerEvent(
            PointerEvent(
                PointerEventType.Release,
                position,
                button = PointerButton.Primary,
                pointerId = pointerId,
                uptimeMillis = downTime + CLICK_DURATION_MILLIS,
            ),
        )
        waitForIdle()
    }

    internal fun focusForTextInput(node: SemanticsNode, matcher: SemanticsMatcher) {
        if (!node.focused) {
            val requestFocus = node.requestFocus
            if (requestFocus != null) {
                requestFocus()
            } else if (!node.bounds.isEmpty) {
                performClickAt(
                    Offset(
                        node.bounds.left + node.bounds.width / 2f,
                        node.bounds.top + node.bounds.height / 2f,
                    ),
                )
            } else {
                error("Node matching ${matcher.description} cannot take focus:\n${dumpTree()}")
            }
            waitForIdle()
        }
        val focused = composition.focusedNode
        if (focused == null) {
            error("Node matching ${matcher.description} did not receive input focus:\n${dumpTree()}")
        }
    }

    internal fun findMatchingNodes(matcher: SemanticsMatcher): List<SemanticsNode> {
        val root = composition.semanticsTree() ?: return emptyList()
        val result = ArrayList<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            if (matcher.matches(node)) result.add(node)
            node.children.forEach(::visit)
        }
        visit(root)
        return result
    }

    internal fun fetchNode(matcher: SemanticsMatcher, index: Int?): SemanticsNode {
        waitForIdle()
        val matches = findMatchingNodes(matcher)
        if (index == null) {
            if (matches.isEmpty()) {
                error("No node found matching ${matcher.description}:\n${dumpTree()}")
            }
            if (matches.size > 1) {
                error(
                    "Found ${matches.size} nodes matching ${matcher.description}; use onAllNodes or refine the matcher:\n" +
                        dumpTree(),
                )
            }
            return matches[0]
        }
        if (index !in matches.indices) {
            error(
                "No node found at index $index matching ${matcher.description} (found ${matches.size}):\n" +
                    dumpTree(),
            )
        }
        return matches[index]
    }

    internal fun dumpTree(): String {
        val root = composition.semanticsTree() ?: return "  <no semantics tree>"
        val builder = StringBuilder()
        fun visit(node: SemanticsNode, depth: Int) {
            repeat(depth) { builder.append("  ") }
            builder.append(node.tag)
            builder.append(" id=").append(node.id)
            node.properties.testTag?.let { builder.append(" testTag=").append(it) }
            node.properties.role?.let { builder.append(" role=").append(it) }
            node.properties.label?.let { builder.append(" label=").append(it) }
            node.properties.contentDescription?.let { builder.append(" contentDescription=").append(it) }
            node.properties.text?.let { builder.append(" text=").append(it) }
            if (node.properties.disabled == true) builder.append(" disabled")
            if (node.focused || node.properties.focused) builder.append(" focused")
            builder.append(" bounds=").append(node.bounds)
            builder.append('\n')
            node.children.forEach { visit(it, depth + 1) }
        }
        visit(root, 0)
        return builder.toString()
    }

    override fun close() {
        if (closed) return
        closed = true
        composition.close()
    }

    internal companion object {
        const val FRAME_DURATION_MILLIS = 16L
        const val CLICK_DURATION_MILLIS = 10L
    }
}

/** Virtual clock that drives frames and composition effects in [ComposeUiTest]. */
class MainTestClock internal constructor(private val test: ComposeUiTest) {

    /**
     * When true, [ComposeUiTest.waitForIdle] advances frames for pending frame
     * waiters. Set false to keep frame time fixed and advance it manually.
     */
    var autoAdvance: Boolean = true

    /** Current virtual time in milliseconds. */
    val currentTime: Long get() = test.currentTimeMillis

    /** Advances virtual time and renders each crossed frame. */
    fun advanceTimeBy(milliseconds: Long) {
        test.advanceTimeBy(milliseconds)
    }

    /** Advances one frame (16 ms) and renders it. */
    fun advanceTimeByFrame() {
        test.advanceTimeBy(ComposeUiTest.FRAME_DURATION_MILLIS)
    }

    /** Advances virtual time until [timeMillis]. */
    fun advanceTimeUntil(timeMillis: Long) {
        val delta = timeMillis - currentTime
        require(delta >= 0) { "Cannot move the clock backwards from $currentTime to $timeMillis" }
        test.advanceTimeBy(delta)
    }
}

/**
 * Runs [block] with a fresh [ComposeUiTest] and closes its composition when the
 * block returns or throws.
 */
fun runComposeUiTest(
    width: Int = 1024,
    height: Int = 768,
    density: Density = Density.Default,
    block: ComposeUiTest.() -> Unit,
) {
    val test = ComposeUiTest(width, height, density)
    try {
        test.block()
    } finally {
        test.close()
    }
}
