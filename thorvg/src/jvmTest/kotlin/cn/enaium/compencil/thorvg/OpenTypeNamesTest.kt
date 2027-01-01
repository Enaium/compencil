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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.thorvg

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class OpenTypeNamesTest {
    @Test
    fun readsTtcFamilyNamesAndResolvesFaceByName() {
        val families = listOf(
            "Noto Sans CJK JP",
            "Noto Sans CJK KR",
            "Noto Sans CJK SC",
            "Noto Sans CJK TC",
            "Noto Sans CJK HK",
            "Noto Sans Mono CJK JP",
            "Noto Sans Mono CJK SC",
        )
        val ttc = buildTtc(families)
        val names = openTypeFamilyNames(ttc)
        assertNotNull(names)
        assertEquals(families, names)
        assertEquals(2, resolveFaceIndexByName(ttc, "CJK SC", 0))
        assertEquals(3, resolveFaceIndexByName(ttc, "CJK TC", 2))
        assertEquals(4, resolveFaceIndexByName(ttc, "CJK HK", 2))
        assertEquals(0, resolveFaceIndexByName(ttc, "CJK JP", 2))
        assertEquals(1, resolveFaceIndexByName(ttc, "CJK KR", 2))
        // The proportional SC face is preferred over the Mono SC face.
        assertEquals(2, resolveFaceIndexByName(ttc, "SC", 5))
        // Malformed or unknown data keeps the caller's fallback index.
        assertEquals(2, resolveFaceIndexByName(byteArrayOf(1, 2, 3), "CJK SC", 2))
        assertEquals(2, resolveFaceIndexByName(ttc, "Missing Family", 2))
        assertEquals(null, openTypeFamilyNames(byteArrayOf(1, 2, 3)))
    }

    private fun buildTtc(families: List<String>): ByteArray {
        val faceSize = 160
        val headerSize = 12 + families.size * 4
        val out = ByteArrayOutputStream(headerSize + families.size * faceSize)
        DataOutputStream(out).use { data ->
            data.writeBytes("ttcf")
            data.writeInt(0x00010000)
            data.writeInt(families.size)
            for (index in families.indices) {
                data.writeInt(headerSize + index * faceSize)
            }
            for ((familyIndex, family) in families.withIndex()) {
                val face = ByteArray(faceSize)
                val faceOut = ByteArrayOutputStream()
                DataOutputStream(faceOut).use { faceData ->
                    faceData.writeInt(0x00010000)
                    faceData.writeShort(1)
                    faceData.writeShort(0)
                    faceData.writeShort(0)
                    faceData.writeShort(0)
                    faceData.writeBytes("name")
                    faceData.writeInt(0)
                    faceData.writeInt(headerSize + familyIndex * faceSize + 28)
                    val nameBytes = buildNameTable(family)
                    faceData.writeInt(nameBytes.size)
                    faceData.write(nameBytes)
                }
                val bytes = faceOut.toByteArray()
                bytes.copyInto(face)
                data.write(face)
            }
        }
        return out.toByteArray()
    }

    private fun buildNameTable(family: String): ByteArray {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { data ->
            val encoded = family.toByteArray(Charsets.UTF_16BE)
            data.writeShort(0)
            data.writeShort(1)
            data.writeShort(18)
            data.writeShort(3)
            data.writeShort(1)
            data.writeShort(0x0409)
            data.writeShort(1)
            data.writeShort(encoded.size)
            data.writeShort(0)
            data.write(encoded)
        }
        return out.toByteArray()
    }
}
