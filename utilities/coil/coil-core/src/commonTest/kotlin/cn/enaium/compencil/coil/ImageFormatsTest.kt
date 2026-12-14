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

package cn.enaium.compencil.coil

import cn.enaium.compencil.coil.decode.ImageFormat
import cn.enaium.compencil.coil.decode.ImageSize
import cn.enaium.compencil.coil.decode.computeTargetSize
import cn.enaium.compencil.coil.decode.detectImageFormat
import cn.enaium.compencil.coil.decode.readImageSize
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageFormatsTest {

    @Test
    fun readsPngDimensions() {
        val bytes = pngHeader(width = 12, height = 7)
        assertEquals(ImageFormat.PNG, detectImageFormat(bytes, null))
        assertEquals(ImageSize(12, 7), readImageSize(bytes, ImageFormat.PNG))
    }

    @Test
    fun readsSvgDimensions() {
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"48\" height=\"32\"/>"
            .encodeToByteArray()
        assertEquals(ImageFormat.SVG, detectImageFormat(svg, null))
        assertEquals(ImageSize(48, 32), readImageSize(svg, ImageFormat.SVG))
    }

    @Test
    fun computesFitAndFillTargets() {
        val requested = Size(40, 40)
        assertEquals(
            ImageSize(40, 20),
            computeTargetSize(100, 50, requested, Scale.FIT, Precision.EXACT),
        )
        assertEquals(
            ImageSize(80, 40),
            computeTargetSize(100, 50, requested, Scale.FILL, Precision.EXACT),
        )
        assertEquals(
            ImageSize(100, 50),
            computeTargetSize(100, 50, Size(200, 200), Scale.FIT, Precision.INEXACT),
        )
    }

    private fun pngHeader(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(24)
        bytes[0] = 0x89.toByte()
        bytes[1] = 'P'.code.toByte()
        bytes[2] = 'N'.code.toByte()
        bytes[3] = 'G'.code.toByte()
        bytes[16] = (width ushr 24).toByte()
        bytes[17] = (width ushr 16).toByte()
        bytes[18] = (width ushr 8).toByte()
        bytes[19] = width.toByte()
        bytes[20] = (height ushr 24).toByte()
        bytes[21] = (height ushr 16).toByte()
        bytes[22] = (height ushr 8).toByte()
        bytes[23] = height.toByte()
        return bytes
    }
}
