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

import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SavedStateCodecTest {

    @Test
    fun roundTripsNestedProviderAndRememberSaveableMaps() {
        val state: SavedState = linkedMapOf(
            "cn.enaium.compencil.ui.hostState" to mapOf(
                "cn.enaium.compencil.lifecycle.viewmodel.provider" to listOf(
                    "text",
                    42,
                    2L,
                    1.5f,
                    2.5,
                    true,
                    'x',
                    mapOf("nested" to listOf("value", 7)),
                ),
            ),
            "cn.enaium.compencil.ui.saveableState" to mapOf(
                listOf("path", 1) to listOf("saved", 5),
            ),
        )

        val decoded = SavedStateCodec.decode(SavedStateCodec.encode(state))

        assertEquals(state, decoded)
    }

    @Test
    fun roundTripsPrimitiveArrays() {
        val state: SavedState = mapOf(
            "bytes" to byteArrayOf(1, 2, 3),
            "shorts" to shortArrayOf(4, 5),
            "ints" to intArrayOf(6, 7),
            "longs" to longArrayOf(8L, 9L),
            "floats" to floatArrayOf(1f, 2f),
            "doubles" to doubleArrayOf(3.0, 4.0),
            "booleans" to booleanArrayOf(true, false),
            "chars" to charArrayOf('a', 'b'),
            "objects" to arrayOf<Any?>("x", 1, null),
        )

        val decoded = SavedStateCodec.decode(SavedStateCodec.encode(state)) ?: error("decode failed")

        assertContentEquals(byteArrayOf(1, 2, 3), decoded["bytes"] as ByteArray)
        assertContentEquals(shortArrayOf(4, 5), decoded["shorts"] as ShortArray)
        assertContentEquals(intArrayOf(6, 7), decoded["ints"] as IntArray)
        assertContentEquals(longArrayOf(8L, 9L), decoded["longs"] as LongArray)
        assertContentEquals(floatArrayOf(1f, 2f), decoded["floats"] as FloatArray)
        assertContentEquals(doubleArrayOf(3.0, 4.0), decoded["doubles"] as DoubleArray)
        assertContentEquals(booleanArrayOf(true, false), decoded["booleans"] as BooleanArray)
        assertContentEquals(charArrayOf('a', 'b'), decoded["chars"] as CharArray)
        assertEquals(listOf("x", 1, null), (decoded["objects"] as Array<*>).toList())
    }

    @Test
    fun roundTripsNestedSavedStateHandles() {
        val nested = SavedStateHandle(mapOf("count" to 7, "labels" to listOf("a", "b")))
        val state: SavedState = mapOf("nested" to nested)

        val decoded = SavedStateCodec.decode(SavedStateCodec.encode(state)) ?: error("decode failed")

        assertEquals(
            mapOf("count" to 7, "labels" to listOf("a", "b")),
            decoded["nested"],
        )
    }

    @Test
    fun rejectsUnknownValuesAndCorruptInput() {
        assertFailsWith<IllegalArgumentException> {
            SavedStateCodec.encode(mapOf("unsupported" to Any()))
        }
        assertNull(SavedStateCodec.decode(byteArrayOf(1, 2, 3)))
        assertNull(SavedStateCodec.decode(SavedStateCodec.encode(emptyMap()).copyOf(3)))
    }
}
