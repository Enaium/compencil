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

import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.ui.ClipboardManager
import cn.enaium.compencil.ui.LocalClipboardManager
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.sdl.SDL
import cn.enaium.sdl.SDLInitFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SdlClipboardManagerTest {
    @Test
    fun clipboardManagerReadsAndWritesSdlSystemClipboard() {
        SDL.setHint("SDL_VIDEODRIVER", "dummy")
        assertTrue(SDL.init(SDLInitFlags.VIDEO), SDL.error())
        try {
            val manager = SdlClipboardManager()
            manager.setText(AnnotatedString("compencil-system-clipboard"))
            assertEquals("compencil-system-clipboard", SDL.getClipboardText())
            assertEquals("compencil-system-clipboard", manager.getText()?.text)

            assertTrue(SDL.setClipboardText("external-clipboard"))
            assertEquals("external-clipboard", manager.getText()?.text)

            assertTrue(SDL.setClipboardText(""))
            assertNull(manager.getText())
        } finally {
            SDL.quit()
        }
    }

    @Test
    fun compositionProvidesTheSuppliedClipboardManager() {
        val manager = SdlClipboardManager()
        UiComposition(clipboardManager = manager).use { ui ->
            var current: ClipboardManager? = null
            ui.setContent { current = LocalClipboardManager.current }
            ui.render(20, 20)
            assertSame(manager, current)
        }
    }
}
