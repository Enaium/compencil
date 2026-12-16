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
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.foundation.Icon
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.BasicTextField
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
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
import cn.enaium.compencil.ui.Spacer
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.focusRequester
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.FocusRequester
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.modal
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.pointerInput
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.width

/** Default metrics and shapes for [SearchBar] and [DockedSearchBar]. */
object SearchBarDefaults {

    /** Height of the collapsed search field. */
    val InputFieldHeight: Dp = 56.dp

    /** Default shape of a collapsed search field. */
    val inputFieldShape: Shape
        @Composable get() = RoundedCornerShape(28.dp)

    /** Default shape of a collapsed docked search field. */
    val dockedShape: Shape
        @Composable get() = RoundedCornerShape(28.dp)

    /** Shape of the expanded, full-screen search surface. */
    val fullScreenShape: Shape
        @Composable get() = RectangleShape

    /** Shape of the anchored results surface of a [DockedSearchBar]. */
    val dockedResultsShape: Shape
        @Composable get() = RoundedCornerShape(4.dp)

    /**
     * The collapsed search input field, for callers building a custom search
     * container. Activating it invokes [onExpandedChange] with `true`.
     */
    @Composable
    fun InputField(
        query: String,
        onQueryChange: (String) -> Unit,
        onSearch: (String) -> Unit,
        expanded: Boolean,
        onExpandedChange: (Boolean) -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        placeholder: String? = null,
        leadingIcon: (@Composable () -> Unit)? = null,
        trailingIcon: (@Composable () -> Unit)? = null,
        shape: Shape = inputFieldShape,
    ) {
        val source = remember { MutableInteractionSource() }
        SearchField(
            input = query,
            enabled = enabled,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            source = source,
            onInputChange = onQueryChange,
            onActivate = { if (enabled) onExpandedChange(true) },
            modifier = modifier,
        )
    }
}

private val SearchIconSize = 24.dp
private val SearchTouchSize = 48.dp

/**
 * A Material 3 search bar.
 *
 * The collapsed bar is a 56dp surface in `surfaceContainerHigh` with a 28dp
 * shape. Activating it (clicking it or the caller setting [active]) presents a
 * full-screen search surface with a scrim and a back arrow. [content] is the
 * search view's content slot, normally suggestions or results.
 *
 * A [LocalPopupHost] is used to publish the full-screen surface above the page.
 * When no host is provided the surface is rendered in place, which only fills
 * the search bar's own bounds.
 *
 * Pressing Enter in the search view invokes [onSearch] with the trimmed query;
 * the search action icon does the same.
 */
@Composable
fun SearchBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSearch: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onActiveChange: (Boolean) -> Unit = {},
    shape: Shape = SearchBarDefaults.inputFieldShape,
    content: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Box(modifier) {
        SearchField(
            input = input,
            enabled = enabled,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            source = source,
            onInputChange = onInputChange,
            onActivate = { if (enabled) onActiveChange(true) },
        )
        SearchOverlaySlot(active) {
            Box(
                Modifier.fillMaxSize()
                    .background(scheme.scrim.withAlpha(0.32f))
                    .modal { onActiveChange(false) },
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = SearchBarDefaults.fullScreenShape,
                    color = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                ) {
                    Column(
                        Modifier.fillMaxSize()
                            .pointerInput { if (it.type == PointerEventType.Press) it.consume() }
                            .padding(8.dp),
                    ) {
                        SearchViewHeader(
                            input = input,
                            onInputChange = onInputChange,
                            onSearch = onSearch,
                            enabled = enabled,
                            placeholder = placeholder,
                            leadingIcon = leadingIcon,
                            trailingIcon = trailingIcon,
                            shape = shape,
                            onBack = { onActiveChange(false) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp)) {
                            content()
                        }
                    }
                }
            }
        }
    }
}

/**
 * A docked Material 3 search bar.
 *
 * The collapsed bar is identical to [SearchBar]. When active, the search view
 * is anchored to the bar's placed bounds instead of covering the screen: a
 * scrim dims the page and a 4dp results surface expands below the bar. The
 * surface uses the bar's width as its minimum width.
 */
@Composable
fun DockedSearchBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSearch: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onActiveChange: (Boolean) -> Unit = {},
    shape: Shape = SearchBarDefaults.dockedShape,
    content: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    Box(modifier) {
        val bar = Modifier.onPlaced { if (anchor.value != it) anchor.value = it }
        SearchField(
            input = input,
            enabled = enabled,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            source = source,
            modifier = bar,
            onInputChange = onInputChange,
            onActivate = { if (enabled) onActiveChange(true) },
        )
        SearchOverlaySlot(active) {
            Box(
                Modifier.fillMaxSize()
                    .background(scheme.scrim.withAlpha(0.32f))
                    .modal { onActiveChange(false) },
            ) {
                PopupLayout(anchor = anchor.value, gap = 4.dp) {
                    Surface(
                        shape = SearchBarDefaults.dockedResultsShape,
                        color = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                        shadowElevation = 3.dp,
                    ) {
                        AnchoredWidth(anchor.value.width) {
                            Column(
                                Modifier.fillMaxWidth()
                                    .pointerInput { if (it.type == PointerEventType.Press) it.consume() }
                                    .padding(8.dp),
                            ) {
                                SearchViewHeader(
                                    input = input,
                                    onInputChange = onInputChange,
                                    onSearch = onSearch,
                                    enabled = enabled,
                                    placeholder = placeholder,
                                    leadingIcon = leadingIcon,
                                    trailingIcon = trailingIcon,
                                    shape = shape,
                                    onBack = { onActiveChange(false) },
                                )
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                                    content()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    input: String,
    enabled: Boolean,
    placeholder: String?,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    shape: Shape,
    source: MutableInteractionSource,
    onInputChange: (String) -> Unit,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val disabledColor = scheme.onSurface.withAlpha(0.38f)
    val textColor = if (enabled) scheme.onSurface else disabledColor
    val hintColor = if (enabled) scheme.onSurfaceVariant else disabledColor
    val showHint = input.isEmpty()
    val layer = stateLayerAlpha(source, enabled)
    val container = animateColorAsState(
        if (enabled) scheme.onSurface.withAlpha(layer).compositeOver(scheme.surfaceContainerHigh)
        else scheme.onSurface.withAlpha(0.04f),
        tween(150),
    ).value
    Row(
        modifier
            .fillMaxWidth()
            .height(SearchBarDefaults.InputFieldHeight)
            .clip(shape)
            .background(container, shape)
            .clickable(enabled, source, onClick = onActivate)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .semantics {
                role = SemanticsRole.TextField
                label = placeholder ?: input.ifEmpty { "Search" }
                disabled = !enabled
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Center,
    ) {
        SearchIconSlot(
            icon = leadingIcon,
            fallback = { Icon(Icons.Search, contentDescription = null, modifier = Modifier.size(SearchIconSize)) },
            color = hintColor,
        )
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Text(
                if (showHint) placeholder.orEmpty() else input,
                style = typography.bodyLarge,
                color = if (showHint) hintColor else textColor,
                maxLines = 1,
            )
        }
        if (trailingIcon != null) {
            Spacer(Modifier.width(4.dp))
            SearchIconSlot(icon = trailingIcon, fallback = null, color = hintColor)
        } else if (input.isNotEmpty() && enabled) {
            Spacer(Modifier.width(4.dp))
            SearchClearButton(onClick = { onInputChange("") })
        }
    }
}

@Composable
private fun SearchViewHeader(
    input: String,
    onInputChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    enabled: Boolean,
    placeholder: String?,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    shape: Shape,
    onBack: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(SearchBarDefaults.InputFieldHeight), verticalAlignment = Alignment.Center) {
        SearchBackButton(onClick = onBack)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth()
                    .height(SearchBarDefaults.InputFieldHeight)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.Center,
            ) {
                val hintColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface.withAlpha(0.38f)
                SearchIconSlot(
                    icon = leadingIcon,
                    fallback = {
                        Icon(Icons.Search, contentDescription = null, modifier = Modifier.size(SearchIconSize))
                    },
                    color = hintColor,
                )
                Spacer(Modifier.width(12.dp))
                SearchEditor(input, onInputChange, onSearch, enabled, placeholder)
                if (trailingIcon != null) {
                    Spacer(Modifier.width(4.dp))
                    SearchIconSlot(icon = trailingIcon, fallback = null, color = hintColor)
                } else if (input.isNotEmpty() && enabled) {
                    Spacer(Modifier.width(4.dp))
                    SearchClearButton(onClick = { onInputChange("") })
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        SearchActionButton(enabled = enabled, onClick = { onSearch(input.trim()) })
    }
}

@Composable
private fun SearchEditor(
    input: String,
    onInputChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    enabled: Boolean,
    placeholder: String?,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    // The editor is measured as multi-line so Enter reaches onValueChange; the
    // newline is stripped and this counter forces the node back to [input].
    val reset = remember { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val focusedOnce = remember { mutableStateOf(false) }
    val bodyLarge = MaterialTheme.typography.bodyLarge
    val textStyle = remember(reset.value) { bodyLarge }
    BasicTextField(
        value = input,
        onValueChange = { text ->
            val newline = text.indexOf('\n')
            if (newline >= 0) {
                val query = text.replace("\n", "").replace("\r", "")
                onInputChange(query)
                onSearch(query.trim())
                reset.value += 1
            } else {
                onInputChange(text)
            }
        },
        modifier = Modifier.weight(1f).focusRequester(focusRequester).onPlaced {
            if (!focusedOnce.value) {
                focusedOnce.value = true
                focusRequester.requestFocus()
            }
        },
        enabled = enabled,
        textStyle = textStyle,
        singleLine = false,
        interactionSource = source,
        cursorColor = scheme.primary,
        textColor = if (enabled) scheme.onSurface else scheme.onSurface.withAlpha(0.38f),
        placeholder = placeholder,
    )
}

@Composable
private fun SearchIconSlot(
    icon: (@Composable () -> Unit)?,
    fallback: (@Composable () -> Unit)?,
    color: Color,
) {
    val content = icon ?: fallback ?: return
    CompositionLocalProvider(LocalContentColor provides color) {
        Box(Modifier.size(SearchIconSize), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun SearchClearButton(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, true)
    Box(
        Modifier.size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(layer), CircleShape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source)
            .semantics { role = SemanticsRole.Button; label = "Clear search" },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            Icon(Icons.Close, contentDescription = "Clear search", modifier = Modifier.size(SearchIconSize))
        }
    }
}

@Composable
private fun SearchBackButton(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val layer = stateLayerAlpha(source, true)
    Box(
        Modifier.size(SearchTouchSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.withAlpha(layer), CircleShape)
            .clickable(interactionSource = source, onClick = onClick)
            .hoverable(interactionSource = source)
            .focusable(interactionSource = source)
            .semantics { role = SemanticsRole.Button; label = "Close search" },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            Icon(Icons.ArrowBack, contentDescription = "Close search", modifier = Modifier.size(SearchIconSize))
        }
    }
}

@Composable
private fun SearchActionButton(enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.withAlpha(0.38f)
    val layer = stateLayerAlpha(source, enabled)
    Box(
        Modifier.size(SearchTouchSize)
            .clip(CircleShape)
            .background(if (enabled) color.withAlpha(layer) else Color.Transparent, CircleShape)
            .let { base ->
                if (enabled) base.clickable(interactionSource = source, onClick = onClick)
                    .hoverable(interactionSource = source)
                    .focusable(interactionSource = source)
                    .semantics { role = SemanticsRole.Button; label = "Search" }
                else base
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            Icon(Icons.Search, contentDescription = "Search", modifier = Modifier.size(SearchIconSize))
        }
    }
}

private class SearchOverlayRegistration {
    var content: (@Composable () -> Unit)? = null
}

/**
 * Publishes [overlay] to the nearest [LocalPopupHost] while [expanded], or
 * composes it in place when no host is available.
 */
@Composable
private fun SearchOverlaySlot(expanded: Boolean, overlay: @Composable () -> Unit) {
    val host = LocalPopupHost.current
    if (host == null) {
        if (expanded) PopupAppear { overlay() }
        return
    }
    val registration = remember { SearchOverlayRegistration() }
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

/** Measures its content at exactly [widthPx], clamped to the parent's bounds. */
@Composable
private fun AnchoredWidth(widthPx: Float, content: @Composable () -> Unit) {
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
