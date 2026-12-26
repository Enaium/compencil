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

package cn.enaium.compencil.thorvg

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AndroidSystemFontTest {

    @Test
    fun fontsXmlSelectsVendorSansSerifAndCjkIndex() {
        val xml = """
            <families>
              <family name="sans-serif">
                <font weight="400" style="normal" index="0">SamsungOneUI6.ttf</font>
                <font weight="700" style="normal" index="0">SamsungOneUI6-Bold.ttf</font>
              </family>
              <family name="sans-serif" lang="zh-Hans">
                <font weight="400" style="normal" index="2">NotoSansCJK-Regular.ttc</font>
              </family>
            </families>
        """.trimIndent()
        val sources = androidSources(
            xml,
            mapOf(
                "/system/fonts/SamsungOneUI6.ttf" to byteArrayOf(1),
                "/system/fonts/SamsungOneUI6-Bold.ttf" to byteArrayOf(9),
                "/system/fonts/NotoSansCJK-Regular.ttc" to byteArrayOf(2),
            ),
        )

        assertContentEquals(byteArrayOf(1), sources[0].bytes)
        assertEquals("android", sources[0].family)
        assertTrue(sources.any { it.bytes.contentEquals(byteArrayOf(2)) && it.index == 2 })
    }

    @Test
    fun fontsXmlWinsOverHardcodedVendorOrder() {
        val sources = androidSources(
            """
                <families>
                  <family name="sans-serif">
                    <font weight="400" style="normal">HarmonyOS_Sans_SC_Regular.ttf</font>
                  </family>
                </families>
            """.trimIndent(),
            mapOf(
                "/system/fonts/HarmonyOS_Sans_SC_Regular.ttf" to byteArrayOf(1),
                "/system/fonts/SamsungOneUI6.ttf" to byteArrayOf(2),
            ),
        )

        assertContentEquals(byteArrayOf(1), sources[0].bytes)
    }

    @Test
    fun missingConfiguredFontFallsBackToVendorCandidates() {
        val sources = androidSources(
            """
                <families>
                  <family name="sans-serif">
                    <font weight="400" style="normal">MissingVendorFont.ttf</font>
                  </family>
                </families>
            """.trimIndent(),
            mapOf(
                "/system/fonts/SamsungOneUI6.ttf" to byteArrayOf(1),
                "/system/fonts/NotoSansCJK-Regular.ttc" to byteArrayOf(2),
            ),
        )

        assertContentEquals(byteArrayOf(1), sources[0].bytes)
        assertTrue(sources.any { it.bytes.contentEquals(byteArrayOf(2)) })
    }

    @Test
    fun vendorPrimaryFontsAreSupportedWithoutFontsXml() {
        val vendors = listOf(
            "SamsungOneUI6.ttf",
            "HarmonyOS_Sans_SC_Regular.ttf",
            "MiSansVF.ttf",
            "OPPOSans-Regular.ttf",
            "VivoSans-Regular.ttf",
            "OnePlusSans-Regular.ttf",
            "FlymeSans-Regular.ttf",
            "HonorSans-Regular.ttf",
            "Roboto-Regular.ttf",
        )
        for (vendor in vendors) {
            val sources = androidSources(
                null,
                mapOf(
                    "/system/fonts/$vendor" to byteArrayOf(7),
                    "/system/fonts/NotoSansCJK-Regular.ttc" to byteArrayOf(8),
                ),
            )
            assertContentEquals(byteArrayOf(7), sources[0].bytes, "vendor $vendor was not selected")
        }
    }

    @Test
    fun fullCjkVendorFontAvoidsLoadingSecondCjkCollection() {
        var cjkReads = 0
        val sources = loadAndroidFontSources { path ->
            if (path.contains("NotoSansCJK") || path.contains("DroidSansFallback")) cjkReads++
            when (path) {
                "/system/fonts/MiSansVF.ttf" -> byteArrayOf(1)
                "/system/fonts/MiSansKoreanVF.ttf" -> byteArrayOf(2)
                else -> null
            }
        }
        assertEquals(2, sources.size)
        assertContentEquals(byteArrayOf(1), sources[0].bytes)
        assertContentEquals(byteArrayOf(2), sources[1].bytes)
        assertEquals(0, cjkReads)
    }


    @Test
    fun nestedAxisTagsKeepFilenameAndWeightMapping() {
        val xml = """
            <familys>
              <family name="sans-serif">
                <font weight="400" style="normal" postScriptName="MiSansVF">MiSansVF_Overlay.ttf
                  <axis tag="wght" stylevalue="330"/>
                </font>
                <font weight="700" style="normal" postScriptName="MiSansVF">MiSansVF_Overlay.ttf
                  <axis tag="wght" stylevalue="450"/>
                </font>
              </family>
            </familys>
        """.trimIndent()
        val sources = androidSources(xml, mapOf("/system/fonts/MiSansVF_Overlay.ttf" to byteArrayOf(1)))
        assertEquals(1, sources.size)
        assertContentEquals(byteArrayOf(1), sources[0].bytes)
        assertEquals(330f, sources[0].weightAxisValues[400])
        assertEquals(450f, sources[0].weightAxisValues[700])
    }

    private fun androidSources(
        fontsXml: String?,
        files: Map<String, ByteArray>,
    ): List<HarfBuzzFontSource> = loadAndroidFontSources { path ->
        when {
            path == "/system/etc/fonts.xml" -> fontsXml?.encodeToByteArray()
            else -> files[path]
        }
    }
}
