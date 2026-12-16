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

package cn.enaium.compencil.material3

import cn.enaium.compencil.animation.animateColorAsState
import cn.enaium.compencil.animation.animateDpAsState
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.ImageVector
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.LocalPopupHost
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.PointerEventType
import cn.enaium.compencil.ui.PopupLayout
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.border
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.rotate
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight

/**
 * The scope of [ExposedDropdownMenuBox].
 *
 * Apply [menuAnchor] to the read-only field so the box records its placed
 * bounds, and call [ExposedDropdownMenu] anywhere in the scope's content.
 */
interface ExposedDropdownMenuBoxScope {

    /** Reports the bounds of the decorated field and anchors its menu to it. */
    @Composable
    fun Modifier.menuAnchor(enabled: Boolean = true): Modifier

    /**
     * The exposed menu surface.
     *
     * [expanded] is caller-owned: the menu never changes it itself. Item clicks
     * run caller code; callers dismiss by setting `expanded = false` or from
     * [onDismissRequest].
     */
    @Composable
    fun ExposedDropdownMenu(
        expanded: Boolean,
        onDismissRequest: () -> Unit,
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    )
}

private class ExposedDropdownMenuBoxScopeImpl : ExposedDropdownMenuBoxScope {

    val anchor = mutableStateOf(Rect.Empty)

    @Composable
    override fun Modifier.menuAnchor(enabled: Boolean): Modifier =
        if (enabled) onPlaced { if (anchor.value != it) anchor.value = it } else this

    @Composable
    override fun ExposedDropdownMenu(
        expanded: Boolean,
        onDismissRequest: () -> Unit,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val scheme = MaterialTheme.colorScheme
        val overlay: @Composable () -> Unit = {
            Box(Modifier.fillMaxSize().modal(onDismissRequest)) {
                PopupLayout(anchor = anchor.value) {
                    Surface(
                        modifier = modifier,
                        shape = MaterialTheme.shapes.extraSmall,
                        color = scheme.surfaceContainer,
                        contentColor = scheme.onSurface,
                        shadowElevation = 3.dp,
                    ) {
                        MenuFixedWidth(anchor.value.width) {
                            Layout(
                                Modifier.padding(vertical = 8.dp)
                                    .pointerInput { if (it.type == PointerEventType.Press) it.consume() },
                                ExposedMenuColumnPolicy,
                            ) {
                                content()
                            }
                        }
                    }
                }
            }
        }
        MenuOverlaySlot(expanded, overlay)
    }
}

/**
 * Anchors an [ExposedDropdownMenu] to the field decorated with
 * [ExposedDropdownMenuBoxScope.menuAnchor].
 */
@Composable
fun ExposedDropdownMenuBox(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ExposedDropdownMenuBoxScope.() -> Unit,
) {
    val scope = remember { ExposedDropdownMenuBoxScopeImpl() }
    Box(modifier) {
        scope.content()
    }
}

/** A read-only dropdown field matching the outlined text field visual language. */
@Composable
fun SelectField(
    value: String,
    onClick: () -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val source = remember { MutableInteractionSource() }
    val focused = source.isFocused.value
    val disabledColor = scheme.onSurface.withAlpha(0.38f)
    val floating = label != null && value.isNotEmpty()
    val labelColor = animateColorAsState(
        when {
            !enabled -> disabledColor
            focused -> scheme.primary
            else -> scheme.onSurfaceVariant
        },
        ControlMotion,
    ).value
    val strokeColor = animateColorAsState(
        when {
            !enabled -> scheme.onSurface.withAlpha(0.12f)
            focused -> scheme.primary
            else -> scheme.outline
        },
        ControlMotion,
    ).value
    val stroke = animateDpAsState(if (focused) 2.dp else 1.dp, ControlMotion).value
    val valueColor = if (enabled) scheme.onSurface else disabledColor
    val body: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .then(SelectFieldHeight)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.Center,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isNotEmpty()) {
                    Text(value, style = typography.bodyLarge, color = valueColor, maxLines = 1)
                }
            }
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalContentColor provides if (enabled) scheme.onSurfaceVariant else disabledColor,
                ) {
                    if (trailingIcon != null) {
                        trailingIcon()
                    } else {
                        ExposedDropdownMenuDefaults.TrailingIcon()
                    }
                }
            }
        }
    }
    val interaction = modifier
        .clickable(enabled, source, onClick = onClick)
        .hoverable(enabled, source)
        .focusable(enabled, source)
        .semantics {
            role = SemanticsRole.Button
            this.label = label ?: value
            if (label != null) stateDescription = value
            disabled = !enabled
        }
    OutlinedFieldFrame(
        modifier = interaction,
        label = label,
        floating = floating,
        labelColor = labelColor,
        stroke = stroke,
        strokeColor = strokeColor,
        labelRestInset = 16.dp,
        body = body,
    )
}

private val SelectFieldHeight = MaterialSizeLimits(minHeight = 56.dp)

/** Defaults for exposed dropdown menus and their fields. */
object ExposedDropdownMenuDefaults {

    /** A 24dp dropdown arrow for the field's trailing icon slot. */
    @Composable
    fun TrailingIcon(expanded: Boolean = false) {
        val rotation = animateFloatAsState(if (expanded) 180f else 0f, ControlMotion).value
        Icon(
            image = DropdownArrowIcon,
            contentDescription = null,
            modifier = Modifier.size(24.dp).rotate(rotation),
            tint = LocalContentColor.current,
        )
    }
}

private val DropdownArrowIcon = materialStrokeIcon("ArrowDropDown") {
    moveTo(7f, 10f)
    lineTo(12f, 15f)
    lineTo(17f, 10f)
}

/** Measures its content at exactly [widthPx], clamped to the parent's bounds. */
@Composable
private fun MenuFixedWidth(widthPx: Float, content: @Composable () -> Unit) {
    Layout(Modifier, MeasurePolicy { scope, children, constraints ->
        val width = widthPx.toInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        val child = children.single().measure(
            Constraints(width, width, constraints.minHeight, constraints.maxHeight),
        )
        scope.layout(width, child.height, child::place)
    }) {
        content()
    }
}

private class MenuOverlayRegistration {
    var content: (@Composable () -> Unit)? = null
}

/** Publishes [overlay] through [LocalPopupHost] while [expanded]. */
@Composable
private fun MenuOverlaySlot(expanded: Boolean, overlay: @Composable () -> Unit) {
    val host = LocalPopupHost.current
    if (host == null) {
        if (expanded) PopupAppear { overlay() }
        return
    }
    val registration = remember { MenuOverlayRegistration() }
    SideEffect {
        if (expanded) {
            val entry: @Composable () -> Unit = { PopupAppear { overlay() } }
            registration.content = entry
            host.show(entry)
        } else {
            val mine = registration.content
            if (mine != null && host.content === mine) host.dismiss()
            registration.content = null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val mine = registration.content
            if (mine != null && host.content === mine) host.dismiss()
            registration.content = null
        }
    }
}

private val ExposedMenuColumnPolicy = MeasurePolicy { scope, children, constraints ->
    val minWidth = constraints.minWidth.coerceAtMost(constraints.maxWidth)
    val first = children.map { child ->
        child.measure(Constraints(minWidth, constraints.maxWidth, 0, constraints.maxHeight))
    }
    val width = (first.maxOfOrNull { it.width } ?: minWidth).coerceIn(minWidth, constraints.maxWidth)
    val measured = children.map { child ->
        child.measure(Constraints(width, width, 0, constraints.maxHeight))
    }
    val measuredHeight = measured.sumOf { it.height }
    scope.layout(width, measuredHeight.coerceAtMost(constraints.maxHeight)) { originX, originY ->
        var y = originY
        for (child in measured) {
            child.place(originX, y)
            y += child.height
        }
    }
}
