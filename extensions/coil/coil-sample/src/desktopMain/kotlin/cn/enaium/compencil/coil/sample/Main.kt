/*
 * Copyright © 2026 Coil Contributors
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

package cn.enaium.compencil.coil.sample

import cn.enaium.compencil.graphics.text.BitmapTextEngine
import cn.enaium.compencil.platform.WindowConfig
import cn.enaium.compencil.platform.sdl.SdlApplication
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.LocalTextEngine

fun main() = runCoilSample()

fun runCoilSample(contentDensity: Float? = null, contentFontScale: Float = 1f) {
    loadDesktopTextEngine().use { engine ->
        SdlApplication(contentDensity = contentDensity, contentFontScale = contentFontScale).run(WindowConfig("Compencil Coil", 760, 680)) {
            CompositionLocalProvider(LocalTextEngine provides (engine ?: BitmapTextEngine)) {
                CoilSample()
            }
        }
    }
}
