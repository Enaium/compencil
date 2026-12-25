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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.DpSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.WindowSession
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import cn.enaium.compencil.ui.BackHandler
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Dialog
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.background
import cn.enaium.compencil.ui.clickable
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.Popup
import cn.enaium.compencil.ui.PopupPositionProvider
import cn.enaium.compencil.ui.PopupProperties
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.ui.rememberPopupPositionProvider

/** The session hosting the current window composition, if one is available. */
val LocalWindowSession = staticCompositionLocalOf<WindowSession?> { null }

/** Position of a desktop window on its display. */
sealed interface WindowPosition {
    data object PlatformDefault : WindowPosition
    data class Aligned(val alignment: Alignment) : WindowPosition
    data class Absolute(val x: Dp, val y: Dp) : WindowPosition
}

/** Window display placement. */
enum class WindowPlacement {
    PlatformDefault,
    Floating,
    Maximized,
    Fullscreen,
}

/** Mutable state for a desktop [Window]. */
class WindowState(
    initialSize: DpSize = DpSize(1280.dp, 800.dp),
    initialPosition: WindowPosition = WindowPosition.PlatformDefault,
    initialPlacement: WindowPlacement = WindowPlacement.PlatformDefault,
) {
    var size by mutableStateOf(initialSize)
    var position by mutableStateOf(initialPosition)
    var placement by mutableStateOf(initialPlacement)
    var isMinimized by mutableStateOf(false)
    var title by mutableStateOf("Untitled")
}

/** Remembers a [WindowState] with the requested initial size and placement. */
@Composable
fun rememberWindowState(
    size: DpSize = DpSize(1280.dp, 800.dp),
    position: WindowPosition = WindowPosition.PlatformDefault,
    placement: WindowPlacement = WindowPlacement.PlatformDefault,
): WindowState = remember { WindowState(size, position, placement) }

/** Receiver of [Window] content. */
interface FrameWindowScope

private object FrameWindowScopeImpl : FrameWindowScope

/** Receiver of [DialogWindow] content. */
interface DialogWindowScope

private object DialogWindowScopeImpl : DialogWindowScope

/** The receiver of [application] content. */
interface ApplicationScope {
    /** Requests the application event loop to exit. */
    fun exitApplication()
}

/** Runs a single-window Compencil desktop application with an explicit title. */
fun application(
    title: String,
    width: Int = 1280,
    height: Int = 800,
    resizable: Boolean = true,
    content: @Composable () -> Unit,
) {
    SdlWindowHost().run(WindowConfig(title, width, height, resizable), content)
}

/** Runs a desktop application with an [ApplicationScope] and default window. */
fun application(
    exitProcessOnExit: Boolean = true,
    content: @Composable ApplicationScope.() -> Unit,
) {
    val host = SdlWindowHost()
    val scope = object : ApplicationScope {
        override fun exitApplication() {
            host.requestExit()
        }
    }
    host.run(WindowConfig("Compencil", 1280, 800, resizable = true)) {
        scope.content()
    }
}

/**
 * A desktop window content frame.
 *
 * When hosted by [SdlWindowHost], the state's size and title are forwarded to
 * the native session. In a single-window [application] it composes directly
 * into the active window.
 */
@Composable
fun Window(
    onCloseRequest: () -> Unit = {},
    state: WindowState = rememberWindowState(),
    visible: Boolean = true,
    title: String = "Untitled",
    resizable: Boolean = true,
    content: @Composable FrameWindowScope.() -> Unit,
) {
    if (!visible) return
    val session = LocalWindowSession.current
    val density = LocalDensity.current
    val widthPx = with(density) { state.size.width.roundToPx() }.coerceAtLeast(1)
    val heightPx = with(density) { state.size.height.roundToPx() }.coerceAtLeast(1)
    LaunchedEffect(session, title, widthPx, heightPx, resizable, state.placement) {
        state.title = title
        session?.updateConfig(WindowConfig(title, widthPx, heightPx, resizable))
    }
    BackHandler(enabled = true, onBack = onCloseRequest)
    Box(Modifier) {
        FrameWindowScopeImpl.content()
    }
}

/** A modal dialog window presented over the current window. */
@Composable
fun DialogWindow(
    onCloseRequest: () -> Unit = {},
    state: WindowState = rememberWindowState(),
    visible: Boolean = true,
    title: String = "Untitled",
    resizable: Boolean = false,
    content: @Composable DialogWindowScope.() -> Unit,
) {
    if (!visible) return
    LaunchedEffect(title) { state.title = title }
    Dialog(onDismissRequest = onCloseRequest) {
        Box(Modifier) {
            DialogWindowScopeImpl.content()
        }
    }
}

/** Receiver of [MenuBar] entries. */
interface MenuBarScope {
    @Composable
    fun Menu(text: String, content: @Composable MenuScope.() -> Unit)
}

/** Receiver of menu entries. */
interface MenuScope {
    @Composable
    fun Item(text: String, enabled: Boolean = true, onClick: () -> Unit)
}

private class MenuBarScopeImpl : MenuBarScope {
    val menus = ArrayList<Pair<String, @Composable MenuScope.() -> Unit>>()

    @Composable
    override fun Menu(text: String, content: @Composable MenuScope.() -> Unit) {
        menus.add(text to content)
    }
}

/**
 * A lightweight in-window menu bar. Desktop hosts without a native menu bar can
 * use it to expose File/Edit-style commands inside the application frame.
 */
@Composable
fun MenuBar(content: @Composable MenuBarScope.() -> Unit) {
    val scope = remember { MenuBarScopeImpl() }
    scope.menus.clear()
    scope.content()
    val open = remember { mutableStateOf<String?>(null) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(Color(0xFFF3F3F3u))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.Center,
    ) {
        for ((label, menuContent) in scope.menus) {
            val expanded = open.value == label
            Box(
                Modifier
                    .clickable { open.value = if (expanded) null else label }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(label)
                if (expanded) {
                    Popup(
                        popupPositionProvider = PopupPositionProvider { _, _, _, _ ->
                            cn.enaium.compencil.geometry.IntOffset(0, 28)
                        },
                        onDismissRequest = { open.value = null },
                        properties = PopupProperties(focusable = true, scrimAlpha = 0f),
                    ) {
                        Box(Modifier.background(Color.White).padding(4.dp)) {
                            val menuScope = object : MenuScope {
                                @Composable
                                override fun Item(text: String, enabled: Boolean, onClick: () -> Unit) {
                                    Box(
                                        Modifier
                                            .clickable(enabled = enabled) {
                                                open.value = null
                                                onClick()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(text)
                                    }
                                }
                            }
                            menuScope.menuContent()
                        }
                    }
                }
            }
        }
    }
}

/** Receiver of [Tray] items. */
interface TrayScope {
    @Composable
    fun Item(text: String, onClick: () -> Unit)
}

/**
 * In-window fallback for a desktop tray icon. SDL has no cross-platform tray
 * API, so this renders a compact action surface in the current window.
 */
@Composable
fun Tray(
    onAction: () -> Unit = {},
    content: @Composable TrayScope.() -> Unit = {},
) {
    val open = remember { mutableStateOf(false) }
    Box(Modifier) {
        Box(
            Modifier
                .clickable { open.value = !open.value; onAction() }
                .background(Color(0x22000000u))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("Tray")
        }
        if (open.value) {
            Box(Modifier.background(Color.White).padding(4.dp)) {
                val scope = object : TrayScope {
                    @Composable
                    override fun Item(text: String, onClick: () -> Unit) {
                        Box(
                            Modifier
                                .clickable {
                                    open.value = false
                                    onClick()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(text)
                        }
                    }
                }
                scope.content()
            }
        }
    }
}
