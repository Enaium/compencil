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

package cn.enaium.compencil.theme

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.DisposableEffect
import cn.enaium.compencil.runtime.SideEffect
import cn.enaium.compencil.runtime.compositionLocalOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/** The platform appearance visible to this subtree. */
val LocalSystemAppearance = compositionLocalOf { SystemAppearance.Light }

/** The application theme state, or null outside a [ThemeProvider]. */
val LocalThemeState = staticCompositionLocalOf<ThemeState?> { null }

/** The requested mode of the nearest [ThemeProvider]. */
val LocalThemeMode = staticCompositionLocalOf<ThemeMode?> { null }

/** Provides [themeState] and its resolved mode to [content]. */
@Composable
fun ThemeProvider(
    themeState: ThemeState,
    content: @Composable () -> Unit,
) {
    val mode = themeState.mode
    CompositionLocalProvider(
        LocalThemeState provides themeState,
        LocalThemeMode provides mode,
        content = content,
    )
}

/**
 * Remembers a [ThemeState] that follows [LocalSystemAppearance].
 *
 * The state starts with the system appearance visible on first composition and
 * is synchronized whenever the host publishes a new appearance.
 */
@Composable
fun rememberThemeState(initialMode: ThemeMode = ThemeMode.System): ThemeState {
    val systemAppearance = LocalSystemAppearance.current
    val state = remember { ThemeState(initialMode, systemAppearance) }
    SideEffect {
        if (state.systemAppearance != systemAppearance) {
            state.systemAppearance = systemAppearance
        }
    }
    return state
}

/**
 * Remembers a theme state driven by an explicit [provider].
 *
 * This overload is useful for hosts that expose appearance as a callback
 * instead of publishing [LocalSystemAppearance]. The provider must deliver
 * callbacks on the UI thread.
 */
@Composable
fun rememberThemeState(
    initialMode: ThemeMode = ThemeMode.System,
    provider: SystemAppearanceProvider,
): ThemeState {
    val state = remember(provider) { ThemeState(initialMode, provider.current()) }
    DisposableEffect(provider) {
        val observer = provider.observe { next ->
            if (state.systemAppearance != next) state.systemAppearance = next
        }
        val current = provider.current()
        if (state.systemAppearance != current) state.systemAppearance = current
        onDispose { observer.close() }
    }
    return state
}
