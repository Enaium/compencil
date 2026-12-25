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

package cn.enaium.compencil.ui

import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** Direction used when moving focus through the UI tree. */
enum class FocusDirection {
    Next,
    Previous,
    Up,
    Down,
    Left,
    Right,
    Enter,
    Exit,
}

/** Programmatic focus controller available through [LocalFocusManager]. */
interface FocusManager {

    /** Moves focus in [focusDirection]. Returns true when a new node received focus. */
    fun moveFocus(focusDirection: FocusDirection = FocusDirection.Next): Boolean

    /** Clears focus from the focused node. */
    fun clearFocus(force: Boolean = false)
}

private object DefaultFocusManager : FocusManager {
    override fun moveFocus(focusDirection: FocusDirection): Boolean = false
    override fun clearFocus(force: Boolean) = Unit
}

/** The focus controller for the current composition. */
val LocalFocusManager = staticCompositionLocalOf<FocusManager> { DefaultFocusManager }

internal class CompositionFocusManager(
    private val composition: UiComposition,
) : FocusManager {

    override fun moveFocus(focusDirection: FocusDirection): Boolean =
        composition.inputDispatcher.moveFocus(focusDirection)

    override fun clearFocus(force: Boolean) {
        composition.inputDispatcher.clearFocus(force)
    }
}

/**
 * A snapshot of the focus relationships of a node, delivered to
 * [Modifier.onFocusChanged] callbacks.
 */
class FocusState internal constructor(
    val isFocused: Boolean,
    val isCaptured: Boolean,
    val hasFocus: Boolean,
) {

    internal constructor(node: UiNode?) : this(
        isFocused = node != null && node.composition.focusedNode === node,
        isCaptured = node != null && node.composition.inputDispatcher.isCaptured(node),
        hasFocus = node != null && node.composition.inputDispatcher.hasFocus(node),
    )

    override fun equals(other: Any?): Boolean =
        other is FocusState && isFocused == other.isFocused &&
            isCaptured == other.isCaptured && hasFocus == other.hasFocus

    override fun hashCode(): Int = (isFocused.hashCode() * 31 + isCaptured.hashCode()) * 31 + hasFocus.hashCode()

    override fun toString(): String =
        "FocusState(isFocused=$isFocused, isCaptured=$isCaptured, hasFocus=$hasFocus)"
}

/** Configuration for focus behavior attached with [Modifier.focusProperties]. */
class FocusProperties internal constructor() {

    /** Whether this node may take focus. */
    var canFocus: Boolean = true
}

internal class FocusGroupElement : ModifierElement {
    override val isInteractive: Boolean get() = true
}

/** Remembers the last focused descendant when focus returns to this subtree. */
internal class FocusRestorerElement : ModifierElement {
    override val isInteractive: Boolean get() = true
}

internal class OnFocusChangedElement(
    val onFocusChanged: (FocusState) -> Unit,
) : ModifierElement {
    override val isInteractive: Boolean get() = true
}

internal class FocusPropertiesElement(
    val block: FocusProperties.() -> Unit,
) : ModifierElement {
    override val isInteractive: Boolean get() = true

    fun resolve(): FocusProperties = FocusProperties().apply(block)
}

/** Marks this node as a focus group boundary for [FocusDirection.Enter] and [FocusDirection.Exit]. */
fun Modifier.focusGroup(): Modifier = then(FocusGroupElement())

/**
 * Remembers the last focused descendant and restores it when focus returns to
 * this subtree after focus was cleared or moved outside it.
 */
fun Modifier.focusRestorer(): Modifier = then(FocusRestorerElement())

/** Reports changes to this node's focus state. */
fun Modifier.onFocusChanged(onFocusChanged: (FocusState) -> Unit): Modifier =
    then(OnFocusChangedElement(onFocusChanged))

/** Adjusts focus behavior, such as whether this node can take focus. */
fun Modifier.focusProperties(block: FocusProperties.() -> Unit): Modifier =
    then(FocusPropertiesElement(block))

internal fun UiNode.canFocusByProperties(): Boolean {
    for (element in modifierElements) {
        if (element is FocusPropertiesElement && !element.resolve().canFocus) return false
    }
    return true
}

internal fun UiNode.isFocusGroup(): Boolean = modifierElements.any { it is FocusGroupElement }

internal fun UiNode.isFocusRestorer(): Boolean = modifierElements.any { it is FocusRestorerElement }

internal fun UiNode.isAncestorOf(node: UiNode): Boolean {
    var current: UiNode? = node.parent
    while (current != null) {
        if (current === this) return true
        current = current.parent
    }
    return false
}
