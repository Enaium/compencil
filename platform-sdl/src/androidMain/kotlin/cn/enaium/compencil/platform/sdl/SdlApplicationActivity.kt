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

import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.WindowManager
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.runtime.Composable
import org.libsdl.app.SDLActivity

/** Android entry point for a Compencil window. Declare the concrete activity in the app manifest. */
abstract class SdlApplicationActivity : SDLActivity() {
    protected abstract val windowConfig: WindowConfig
    protected open val rendererPreference: SdlRendererPreference = SdlRendererPreference.Auto

    @Composable
    protected abstract fun Content()

    final override fun getLibraries(): Array<String> = arrayOf("sdl_jni")

    final override fun main() {
        SdlApplication(rendererPreference).run(windowConfig) { Content() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (mBrokenLibraries) return
        val mode = window.attributes.softInputMode
        window.setSoftInputMode((mode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val layout = mLayout
        if (Build.VERSION.SDK_INT >= 30) {
            // On an edge-to-edge window the entire SDL layout (surface and IME proxy) shares these insets.
            window.setDecorFitsSystemWindows(false)
            val types = WindowInsets.Type.ime() or WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            fun fit(insets: WindowInsets) {
                val padding = insets.getInsets(types)
                layout.setPadding(padding.left, padding.top, padding.right, padding.bottom)
            }
            var insetAnimations = 0
            layout.setOnApplyWindowInsetsListener { _, insets ->
                // Android dispatches the final insets before the animation's first frame.
                if (insetAnimations == 0) fit(insets)
                insets
            }
            layout.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                override fun onPrepare(animation: WindowInsetsAnimation) {
                    if (animation.typeMask and types != 0) insetAnimations++
                }

                override fun onProgress(insets: WindowInsets, runningAnimations: MutableList<WindowInsetsAnimation>): WindowInsets {
                    fit(insets)
                    return insets
                }

                override fun onEnd(animation: WindowInsetsAnimation) {
                    if (animation.typeMask and types != 0 && --insetAnimations == 0) layout.requestApplyInsets()
                }
            })
            layout.requestApplyInsets()
        } else {
            // Older windows may already resize the content. Only subtract overlap still inside the SDL layout.
            val visible = Rect()
            val origin = IntArray(2)
            layout.viewTreeObserver.addOnGlobalLayoutListener {
                layout.getWindowVisibleDisplayFrame(visible)
                layout.getLocationOnScreen(origin)
                layout.setPadding(
                    (visible.left - origin[0]).coerceIn(0, layout.width),
                    (visible.top - origin[1]).coerceIn(0, layout.height),
                    (origin[0] + layout.width - visible.right).coerceIn(0, layout.width),
                    (origin[1] + layout.height - visible.bottom).coerceIn(0, layout.height),
                )
            }
        }
    }
}
