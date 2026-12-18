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

import cn.enaium.compencil.animation.AnimatableFloat
import cn.enaium.compencil.animation.FastOutSlowInEasing
import cn.enaium.compencil.animation.animateFloatAsState
import cn.enaium.compencil.animation.tween
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.IntOffset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.lerp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.CornerSize
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.LocalContentColor
import cn.enaium.compencil.ui.MeasurePolicy
import cn.enaium.compencil.ui.LocalTextStyle
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.MutableInteractionSource
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.clip
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.fillMaxHeight
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.focusable
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.hoverable
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import cn.enaium.compencil.ui.shadow
import cn.enaium.compencil.ui.size
import cn.enaium.compencil.ui.weight
import cn.enaium.compencil.ui.widthIn

/** The maximum width of a Material 3 navigation drawer. */
private val DrawerMaxWidth = 360.dp

/** The drawer panel squares its start edge and rounds the end edge by 16dp. */
private val DrawerShape = RoundedCornerShape(
    topStart = CornerSize.Absolute(0.dp),
    topEnd = CornerSize.Absolute(16.dp),
    bottomEnd = CornerSize.Absolute(16.dp),
    bottomStart = CornerSize.Absolute(0.dp),
)

/** The fully rounded 56dp tall active indicator behind a drawer item. */
private val DrawerItemShape = RoundedCornerShape(28.dp)

/**
 * A Material 3 navigation drawer panel.
 *
 * The panel is at most 360dp wide, fills the available height, uses the
 * `surfaceContainer` role (the closest role to `surfaceContainerLow` exposed by
 * [ColorScheme]) and insets its destinations by 12dp on every edge. The rounded
 * corners sit on the end edge so the panel reads as an attached sheet.
 *
 * This composable draws only the panel. Wrap it in [ModalNavigationDrawer],
 * [DismissibleNavigationDrawer] or [PermanentNavigationDrawer] to place it
 * against page content.
 */
@Composable
fun NavigationDrawer(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .widthIn(max = DrawerMaxWidth)
            .fillMaxWidth()
            .fillMaxHeight()
            .shadow(1.dp, DrawerShape)
            .clip(DrawerShape)
            .background(containerColor)
            .padding(12.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

/**
 * A single destination row inside a [NavigationDrawer].
 *
 * The row is 56dp tall, stretches to the drawer's content width and uses a
 * fully rounded active indicator in `secondaryContainer`. Icons occupy a 24dp
 * slot and the label uses [Typography.labelLarge]. A selected item paints
 * `onSecondaryContainer` content; an unselected item uses `onSurfaceVariant`.
 */
@Composable
fun NavigationDrawerItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val layer = animateFloatAsState(
        when {
            !enabled -> 0f
            source.isPressed.value -> 0.12f
            source.isHovered.value -> 0.08f
            else -> 0f
        },
        tween(150),
    ).value
    val selection = animateFloatAsState(if (selected) 1f else 0f, tween(150)).value
    val container = if (!enabled) {
        scheme.onSurface.withAlpha(0.12f)
    } else {
        lerp(Color.Transparent, scheme.secondaryContainer, selection)
    }
    val contentColor = if (!enabled) {
        scheme.onSurface.withAlpha(0.38f)
    } else {
        lerp(scheme.onSurfaceVariant, scheme.onSecondaryContainer, selection)
    }
    val overlay = contentColor.withAlpha(layer)
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(DrawerItemShape)
            .background(container, DrawerItemShape)
            .let { base -> if (overlay.isTransparent) base else base.background(overlay, DrawerItemShape) }
            .clickable(enabled, source, onClick = onClick)
            .hoverable(enabled, source)
            .focusable(enabled, source)
            .padding(horizontal = 12.dp)
            .semantics {
                role = SemanticsRole.Button
                this.label = label
                this.selected = selected
                this.disabled = !enabled
                this.onClick = onClick
            },
        horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Center,
    ) {
        icon?.let {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalContentColor provides contentColor, content = it)
            }
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
        )
        badge?.let {
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalTextStyle provides MaterialTheme.typography.labelMedium,
                    content = it,
                )
            }
        }
    }
}

/**
 * A modal navigation drawer over page [content].
 *
 * The drawer is placed at the leading edge above a 32% scrim. Tapping the scrim
 * or pressing Escape invokes [onDismissRequest]. The drawer panel is a
 * window-level modal [Popup] above the retained page content.
 */
@Composable
fun ModalNavigationDrawer(
    open: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrimColor: Color = MaterialTheme.colorScheme.scrim.withAlpha(0.32f),
    drawerContent: @Composable () -> Unit,
    content: @Composable () -> Unit = {},
) {
    val mounted = remember { mutableStateOf(open) }
    val progress = remember { AnimatableFloat(if (open) 1f else 0f) }
    LaunchedEffect(open) {
        if (open) {
            mounted.value = true
            progress.animateTo(1f, tween(220, FastOutSlowInEasing))
        } else if (mounted.value) {
            progress.animateTo(0f, tween(180, FastOutSlowInEasing))
            mounted.value = false
        }
    }
    Box(modifier.fillMaxSize()) {
        content()
        if (mounted.value) {
            val visible = progress.value.value.coerceIn(0f, 1f)
            val drawerWidth = remember { mutableStateOf(0f) }
            val slidePx = drawerWidth.value * (1f - visible)
            val positionProvider = PopupPositionProvider { _, window, direction, popup ->
                IntOffset(
                    x = if (direction.isRtl) window.width - popup.width + slidePx.roundToIntCompat()
                    else -slidePx.roundToIntCompat(),
                    y = (window.height - popup.height) / 2,
                )
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = onDismissRequest,
                properties = PopupProperties(
                    focusable = true,
                    scrimAlpha = visible,
                    scrimColor = scrimColor,
                ),
            ) {
                Box(
                    Modifier.onPlaced {
                        val width = it.size.width.toFloat()
                        if (drawerWidth.value != width) drawerWidth.value = width
                    },
                ) {
                    drawerContent()
                }
            }
        }
    }
}

/**
 * A non-modal navigation drawer that occupies layout space beside [content].
 *
 * When [open] is false the drawer is removed from the tree and the content
 * keeps the full width. Visibility is driven by [open]; there are no drag
 * gestures, so an app typically flips [open] from a navigation affordance.
 */
@Composable
fun DismissibleNavigationDrawer(
    open: Boolean,
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val mounted = remember { mutableStateOf(open) }
    val progress = remember { AnimatableFloat(if (open) 1f else 0f) }
    LaunchedEffect(open) {
        if (open) {
            mounted.value = true
            progress.animateTo(1f, tween(220, FastOutSlowInEasing))
        } else if (mounted.value) {
            progress.animateTo(0f, tween(180, FastOutSlowInEasing))
            mounted.value = false
        }
    }
    Layout(modifier.fillMaxSize().clipToBounds(), MeasurePolicy { scope, children, constraints ->
        val isMounted = mounted.value
        val drawer = if (isMounted) children[0].measure(constraints.loosen()) else null
        val bounded = constraints.hasBoundedWidth
        val drawerWidth = drawer?.width ?: 0
        val reserved = if (bounded) {
            (drawerWidth * progress.value.value.coerceIn(0f, 1f)).roundToIntCompat()
        } else 0
        val contentPlaceable = children[if (isMounted) 1 else 0].measure(
            if (bounded) Constraints(
                (constraints.maxWidth - reserved).coerceAtLeast(0),
                (constraints.maxWidth - reserved).coerceAtLeast(0),
                constraints.minHeight,
                constraints.maxHeight,
            ) else Constraints(0, constraints.maxWidth, constraints.minHeight, constraints.maxHeight),
        )
        val width = if (bounded) constraints.maxWidth
        else constraints.constrainWidth(drawerWidth + contentPlaceable.width)
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight
        else constraints.constrainHeight(maxOf(drawer?.height ?: 0, contentPlaceable.height))
        scope.layout(width, height) { x, y ->
            if (drawer != null) {
                val drawerX = if (scope.layoutDirection.isRtl) width - reserved else reserved - drawerWidth
                drawer.place(x + drawerX, y)
            }
            val contentX = if (scope.layoutDirection.isRtl) 0 else reserved
            contentPlaceable.place(x + contentX, y)
        }
    }) {
        if (mounted.value) {
            Box(Modifier.fillMaxHeight()) { drawerContent() }
        }
        Box(Modifier.fillMaxHeight()) { content() }
    }
}

/**
 * A permanent navigation drawer that always occupies space beside [content].
 *
 * The drawer keeps its maximum 360dp width and the content fills the remaining
 * width. This is the layout used by expanded windows where no scrim is needed.
 */
@Composable
fun PermanentNavigationDrawer(
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier.fillMaxSize()) {
        drawerContent()
        Box(Modifier.weight(1f).fillMaxHeight()) { content() }
    }
}
