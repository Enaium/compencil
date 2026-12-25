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

import cn.enaium.compencil.ui.Key
import cn.enaium.sdl.SDLEvent
import cn.enaium.sdl.SDLKeycode
import cn.enaium.sdl.SDLKeymod
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SdlKeyMappingTest {
    private fun key(keycode: Int, modifiers: Int = 0) =
        SDLEvent.Key(0u, 1, down = true, repeat = false, keycode = keycode, scancode = 0, modifiers = modifiers).toUiKey()

    @Test
    fun letterShortcutKeysAreMappedWithModifiers() {
        assertEquals(Key.A, key(SDLKeycode.A, SDLKeymod.GUI).key)
        assertEquals(Key.C, key(SDLKeycode.C, SDLKeymod.GUI).key)
        assertEquals(Key.V, key(SDLKeycode.V, SDLKeymod.CTRL).key)
        assertEquals(Key.X, key(SDLKeycode.X, SDLKeymod.CTRL).key)
        assertEquals(Key.Y, key(SDLKeycode.Y, SDLKeymod.CTRL).key)
        assertEquals(Key.Z, key(SDLKeycode.Z, SDLKeymod.GUI or SDLKeymod.SHIFT).key)

        val metaShiftZ = key(SDLKeycode.Z, SDLKeymod.GUI or SDLKeymod.LSHIFT)
        assertTrue(metaShiftZ.isPressed)
        assertTrue(metaShiftZ.isMetaPressed)
        assertTrue(metaShiftZ.isShiftPressed)
        assertFalse(metaShiftZ.isCtrlPressed)
        assertFalse(metaShiftZ.isAltPressed)

        val altLeft = key(SDLKeycode.LEFT, SDLKeymod.ALT)
        assertEquals(Key.ArrowLeft, altLeft.key)
        assertTrue(altLeft.isAltPressed)

        val ctrlBackspace = key(SDLKeycode.BACKSPACE, SDLKeymod.CTRL)
        assertEquals(Key.Backspace, ctrlBackspace.key)
        assertTrue(ctrlBackspace.isCtrlPressed)
    }

    @Test
    fun commandWHidesWindowButOtherModifiersDoNot() {
        fun shortcut(down: Boolean = true, repeat: Boolean = false, modifier: Int = SDLKeymod.GUI) =
            SDLEvent.Key(
                0u, 1, down = down, repeat = repeat,
                keycode = SDLKeycode.W, scancode = 0, modifiers = modifier,
            ).hidesWindowOnMacShortcut()

        assertTrue(shortcut())
        assertFalse(shortcut(down = false))
        assertFalse(shortcut(repeat = true))
        assertFalse(shortcut(modifier = SDLKeymod.CTRL))
        assertTrue(shortcut(modifier = SDLKeymod.GUI or SDLKeymod.SHIFT))
    }

    @Test
    fun everySdlKeycodeIsMappedToItsOwnKey() {
        val codes = LinkedHashSet<Int>()
        SDLKeycode::class.java.declaredFields
            .filter { Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType }
            .forEach { codes.add(it.getInt(null)) }
        for (digit in SDLKeycode.KEY_0_START..SDLKeycode.KEY_0_END) codes.add(digit)
        codes.remove(SDLKeycode.UNKNOWN)

        val mapped = HashMap<Key, Int>()
        for (code in codes) {
            val key = key(code).key
            assertNotEquals(Key.Unknown, key, "SDL keycode 0x${code.toString(16)} was not mapped")
            val previous = mapped.put(key, code)
            assertNull(previous, "SDL keycodes 0x${previous?.toString(16)} and 0x${code.toString(16)} both mapped to $key")
        }
        assertEquals(Key.entries.size - 1, mapped.size, "Key enum contains entries without an SDL mapping")
    }
}
