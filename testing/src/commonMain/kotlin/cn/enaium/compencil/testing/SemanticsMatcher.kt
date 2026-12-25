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

import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.SemanticsRole

/**
 * Predicate over a semantics node produced by [ComposeUiTest].
 *
 * Matchers are pure and can be combined with [and], [or], and [not].
 */
abstract class SemanticsMatcher(val description: String) {

    abstract fun matches(node: SemanticsNode): Boolean

    infix fun and(other: SemanticsMatcher): SemanticsMatcher =
        expect("($description) and (${other.description})") { matches(it) && other.matches(it) }

    infix fun or(other: SemanticsMatcher): SemanticsMatcher =
        expect("($description) or (${other.description})") { matches(it) || other.matches(it) }

    operator fun not(): SemanticsMatcher = expect("not ($description)") { !matches(it) }

    override fun toString(): String = description

    companion object {

        /** Builds a matcher from a description and predicate. */
        fun expect(description: String, matcher: (SemanticsNode) -> Boolean): SemanticsMatcher =
            object : SemanticsMatcher(description) {
                override fun matches(node: SemanticsNode): Boolean = matcher(node)
            }

        /** Matches nodes that expose [text] through text, editable text, input text, or editor state. */
        fun hasText(text: String, substring: Boolean = false, ignoreCase: Boolean = false): SemanticsMatcher =
            expect("text ${if (substring) "contains" else "equals"} '$text'") { node ->
                node.textValues().any { value ->
                    if (substring) value.contains(text, ignoreCase) else value.equals(text, ignoreCase)
                }
            }

        /** Matches nodes that expose exactly [values] as their distinct text values. */
        fun hasTextExactly(vararg values: String, substring: Boolean = false, ignoreCase: Boolean = false): SemanticsMatcher =
            expect("text values ${values.joinToString(prefix = "[", postfix = "]")}") { node ->
                val actual = node.textValues()
                if (actual.size != values.size) return@expect false
                actual.zip(values).all { (left, right) ->
                    if (substring) left.contains(right, ignoreCase) else left.equals(right, ignoreCase)
                }
            }

        /** Matches nodes with the given test tag. */
        fun hasTestTag(tag: String): SemanticsMatcher =
            expect("testTag = '$tag'") { it.properties.testTag == tag }

        /** Matches nodes whose content description satisfies [matcher]. */
        fun hasContentDescription(
            value: String,
            substring: Boolean = false,
            ignoreCase: Boolean = false,
        ): SemanticsMatcher = expect("contentDescription matches '$value'") { node ->
            val description = node.properties.contentDescription ?: return@expect false
            if (substring) description.contains(value, ignoreCase) else description.equals(value, ignoreCase)
        }

        /** Matches nodes with a click action. */
        fun hasClickAction(): SemanticsMatcher =
            expect("has click action") { it.properties.onClick != null }

        /** Matches nodes whose semantics role is [role]. */
        fun hasRole(role: SemanticsRole): SemanticsMatcher =
            expect("role = $role") { it.properties.role == role }

        /** Matches nodes that are not disabled. */
        fun isEnabled(): SemanticsMatcher =
            expect("is enabled") { it.properties.disabled != true }

        /** Matches nodes whose semantics mark them disabled. */
        fun isNotEnabled(): SemanticsMatcher =
            expect("is disabled") { it.properties.disabled == true }

        /** Matches the node currently holding input focus. */
        fun isFocused(): SemanticsMatcher =
            expect("is focused") { it.focused || it.properties.focused }

        /** Matches nodes marked selected. */
        fun isSelected(): SemanticsMatcher =
            expect("is selected") { it.properties.selected == true }

        /** Matches nodes that expose checked or toggleable state. */
        fun isToggleable(): SemanticsMatcher =
            expect("is toggleable") { it.properties.toggleableState != null || it.properties.checked != null }

        /** Matches nodes that contain a descendant accepted by [matcher]. */
        fun hasAnyDescendant(matcher: SemanticsMatcher): SemanticsMatcher =
            expect("has any descendant matching ${matcher.description}") { node ->
                fun visit(current: SemanticsNode): Boolean =
                    current.children.any { child -> matcher.matches(child) || visit(child) }
                visit(node)
            }
    }
}

/** Returns the distinct text values exposed by this semantics node. */
fun SemanticsNode.textValues(): List<String> = textValues(includeEditableText = true)

internal fun SemanticsNode.textValues(includeEditableText: Boolean): List<String> {
    val values = LinkedHashSet<String>()
    properties.text?.let(values::add)
    if (includeEditableText) {
        properties.editableText?.let(values::add)
        properties.inputText?.let(values::add)
        editor?.text?.let(values::add)
    }
    return values.toList()
}
