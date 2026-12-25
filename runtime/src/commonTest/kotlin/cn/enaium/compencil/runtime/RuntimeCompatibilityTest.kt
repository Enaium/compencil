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

package cn.enaium.compencil.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RuntimeCompatibilityTest {

    @Test
    fun compositionContextExposesLocalMapAndControlledCompositionMethods() {
        val local = compositionLocalOf { "default" }
        var captured: CompositionLocalContext? = null
        val recomposer = Recomposer()
        val composition = recomposer.createComposition {
            CompositionLocalProvider(local provides "provided") {
                captured = currentCompositionLocalContext
            }
        }
        try {
            assertTrue(composition is Composition)
            assertFalse(composition.hasInvalidations())
            val map = assertNotNull(captured).compositionLocals
            assertEquals("provided", map[local]?.value)
            assertTrue(map.contains(local))
            composition.setContent {
                CompositionLocalProvider(local provides "updated") {
                    captured = currentCompositionLocalContext
                }
            }
            assertEquals("updated", assertNotNull(captured).compositionLocals[local]?.value)
            composition.applyChanges()
            composition.recompose()
            composition.dispose()
            assertEquals(Recomposer.State.ShutDown, recomposer.state.value)
        } finally {
            composition.dispose()
        }
    }

    @Test
    fun saversRoundTripListsMapsAndAutoValues() {
        val list = listSaver<Int, Int>(
            save = { listOf(it + 1) },
            restore = { it.first() - 1 },
        )
        assertEquals(listOf(2), list.saveValue(1))
        assertEquals(1, list.restore(listOf(2)))

        val map = mapSaver<Int, Int>(
            save = { mapOf("value" to it * 2) },
            restore = { it["value"]!! / 2 },
        )
        assertEquals(6, map.restore(mapOf("value" to 12)))
        assertEquals(mapOf("value" to 8), map.saveValue(4))

        val auto = autoSaver<Int>()
        assertEquals(7, auto.saveValue(7))
        assertEquals(7, auto.restore(7))
        val scope = object : SaverScope {
            override fun canBeSaved(value: Any): Boolean = value is Int
        }
        assertTrue(scope.canBeSaved(1))
        assertFalse(scope.canBeSaved("not an int"))
    }

    @Test
    fun composerChangedReportsFirstPassThenOnlyActualChanges() {
        val value = mutableStateOf(1)
        val results = ArrayList<Boolean>()
        Recomposer().use { recomposer ->
            val scope = recomposer.createScope {
                results.add(currentComposer.changed(value.value))
            }
            scope.recomposeNow()
            scope.recomposeNow()
            value.value = 2
            scope.recomposeNow()
            scope.recomposeNow()
        }
        assertEquals(listOf(true, false, true, false), results)
    }
}
