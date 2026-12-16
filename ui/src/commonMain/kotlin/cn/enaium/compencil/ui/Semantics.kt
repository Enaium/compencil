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

import cn.enaium.compencil.geometry.Rect

enum class SemanticsRole {
    Button,
    Checkbox,
    RadioButton,
    Switch,
    Slider,
    TextField,
    Tab,
    Image,
    Link,
    Dialog,
    Menu,
    MenuItem,
    Table,
    Row,
    Cell,
    ColumnHeader,
}

/**
 * The accessibility and test contract of a UI node.
 */
data class SemanticsProperties(
    val role: SemanticsRole? = null,
    val label: String? = null,
    val contentDescription: String? = null,
    val stateDescription: String? = null,
    val selected: Boolean? = null,
    val disabled: Boolean? = null,
    val checked: Boolean? = null,
    val toggleableState: Boolean? = null,
    val onClick: (() -> Unit)? = null,
)

/** A node in the semantics tree. */
data class SemanticsNode(
    val tag: String,
    val bounds: Rect,
    val properties: SemanticsProperties,
    val children: List<SemanticsNode> = emptyList(),
    val id: Long = 0,
    val focused: Boolean = false,
    val requestFocus: (() -> Unit)? = null,
    val editor: TextInputState? = null,
)

/** A mutable builder for [SemanticsProperties]. */
class SemanticsConfiguration {

    var role: SemanticsRole? = null
    var label: String? = null
    var contentDescription: String? = null
    var stateDescription: String? = null
    var selected: Boolean? = null
    var disabled: Boolean? = null
    var checked: Boolean? = null
    var toggleableState: Boolean? = null
    var onClick: (() -> Unit)? = null

    internal fun build(): SemanticsProperties = SemanticsProperties(
        role = role,
        label = label,
        contentDescription = contentDescription,
        stateDescription = stateDescription,
        selected = selected,
        disabled = disabled,
        checked = checked,
        toggleableState = toggleableState,
        onClick = onClick,
    )
}

internal class ModalElement(
    val onDismissRequest: () -> Unit,
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
) : ModifierElement

/** Restricts focus, semantics, and pointer dispatch to the topmost modal subtree. */
fun Modifier.modal(onDismissRequest: () -> Unit): Modifier = then(ModalElement(onDismissRequest))

/**
 * Restricts focus, semantics, and pointer dispatch to the topmost modal subtree,
 * with independent control over back and outside-press dismissal.
 */
fun Modifier.modal(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
): Modifier = then(ModalElement(onDismissRequest, dismissOnBackPress, dismissOnClickOutside))
