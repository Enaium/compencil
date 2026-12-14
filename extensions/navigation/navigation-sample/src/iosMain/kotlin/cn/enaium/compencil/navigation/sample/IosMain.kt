/*
 * Copyright © 2025 The Android Open Source Project
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package cn.enaium.compencil.navigation.sample

import cn.enaium.compencil.geometry.InsetsPx
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.AppleTextEngine
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.ui.WindowInsets
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.useContents
import platform.UIKit.UIApplication
import platform.UIKit.UIScreen
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import sdl3.SDL_RunApp

/** Entry point callable from the NavigationSample Xcode application. */
class NavigationIosLauncher {
    fun run() {
        SDL_RunApp(0, null, navigationEntry, null)
    }
}

private fun sdlNavigationEntry(argc: Int, argv: CPointer<CPointerVar<ByteVar>>?): Int {
    runNavigation()
    return 0
}

private val navigationEntry = staticCFunction(::sdlNavigationEntry)

private fun runNavigation() {
    val engine = AppleTextEngine()
    val scale = UIScreen.mainScreen.scale.toFloat()
    val config = UIScreen.mainScreen.bounds.useContents {
        WindowConfig("Compencil Navigation", size.width.toInt(), size.height.toInt())
    }
    val app = SdlApplication(contentDensity = scale)
    app.onRendererReady = { updateSafeInsets(app, scale) }
    app.run(config) {
        CompositionLocalProvider(LocalTextEngine provides engine) {
            NavigationSample()
        }
    }
}

private fun updateSafeInsets(app: SdlApplication, scale: Float) {
    val sceneWindows = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
    val windows = sceneWindows + UIApplication.sharedApplication.windows.filterIsInstance<UIWindow>()
    val window = windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() ?: return
    val insets = window.safeAreaInsets.useContents {
        WindowInsets(
            systemBars = InsetsPx(
                left = left.toFloat() * scale,
                top = top.toFloat() * scale,
                right = right.toFloat() * scale,
                bottom = bottom.toFloat() * scale,
            ),
        )
    }
    app.updateWindowInsets(insets)
}
