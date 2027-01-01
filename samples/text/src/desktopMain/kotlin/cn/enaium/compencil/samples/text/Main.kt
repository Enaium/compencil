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

package cn.enaium.compencil.samples.text

import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.ui.LocalTextEngine
import cn.enaium.compencil.thorvg.loadDesktopTextEngine

fun main() = runTextShowcase()

fun runTextShowcase(
    contentDensity: Float? = null,
    contentFontScale: Float = 1f,
    initialSavedState: SavedState? = null,
) {
    loadDesktopTextEngine().use { engine ->
        SdlApplication(
            contentDensity = contentDensity,
            contentFontScale = contentFontScale,
            initialSavedState = initialSavedState,
        ).run(WindowConfig(TextShowcaseTitle, 720, 920)) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                TextShowcaseApp(fontWarnings = engine?.fontDiagnostics.orEmpty())
            }
        }
    }
}
