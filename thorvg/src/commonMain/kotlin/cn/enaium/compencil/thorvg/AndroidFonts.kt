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

import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import kotlin.math.abs

/**
 * Vendor system UI fonts used when `/system/etc/fonts.xml` is unavailable or
 * does not identify a readable `sans-serif` family. Android's own fonts.xml
 * remains authoritative when it can be read; this list keeps older and heavily
 * customized ROMs working as well.
 */
internal val androidPrimaryFonts = listOf(
    "SamsungOneUI7.ttf",
    "SamsungOneUI6.ttf",
    "SamsungOneUI5.ttf",
    "SamsungOneUI4.ttf",
    "SamsungOneUI3.ttf",
    "SamsungOneUI2.ttf",
    "SamsungOneUI.ttf",
    "SECRoboto-Regular.ttf",
    "SECRobotoLight-Regular.ttf",
    "HarmonyOS_Sans_SC_Regular.ttf",
    "HarmonyOS_Sans_Regular.ttf",
    "HarmonyOS_Sans_SC.ttf",
    "MiSansLatinVF.ttf",
    "MiSansVF.ttf",
    "MiSans-Regular.ttf",
    "OPPOSans-Regular.ttf",
    "OPPOSans-R.ttf",
    "OPPOSans4.0.ttf",
    "OPPOSans4.0-Regular.ttf",
    "OPPOSans3.0.ttf",
    "OPPOSans3.0-Regular.ttf",
    "OPPOSans2.0-Regular.ttf",
    "OPPOSans2.0.ttf",
    "OPPOSans.ttf",
    "VivoSans-Regular.ttf",
    "VIVOSans-Regular.ttf",
    "VivoSans-R.ttf",
    "VivoSansVF.ttf",
    "OnePlusSans-Regular.ttf",
    "OnePlusSans.ttf",
    "OnePlusSansVF.ttf",
    "FlymeSans-Regular.ttf",
    "FlymeSansVF.ttf",
    "FlymeSans.ttf",
    "HonorSans-Regular.ttf",
    "HonorSansVF.ttf",
    "Roboto-Regular.ttf",
    "RobotoStatic-Regular.ttf",
    "NotoSans-Regular.ttf",
    "DroidSans.ttf",
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJKsc-Regular.otf",
    "DroidSansFallback.ttf",
)

private val androidCjkFallbackNames = listOf(
    "MiSansVF.ttf",
    "HarmonyOS_Sans_SC_Regular.ttf",
    "HarmonyOS_Sans_SC.ttf",
    "OPPOSans-Regular.ttf",
    "OPPOSans-R.ttf",
    "VivoSans-Regular.ttf",
    "VIVOSans-Regular.ttf",
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJKsc-Regular.otf",
    "NotoSansSC-Regular.otf",
    "NotoSansCJK-VF.otf.ttc",
    "DroidSansFallbackFull.ttf",
    "DroidSansFallback.ttf",
)

private val androidKoreanFallbackNames = listOf(
    "MiSansKoreanVF.ttf",
    "NotoSansKR-Regular.otf",
    "NotoSansKR-VF.ttf",
    "NotoSansCJK-Regular.ttc",
)

private val androidScriptFallbackNames = listOf(
    "NotoNaskhArabic-Regular.ttf",
    "NotoNaskhArabicUI-Regular.ttf",
    "NotoSansArabic-Regular.ttf",
    "NotoSansArabicUI-Regular.ttf",
    "NotoSansHebrew-Regular.ttf",
    "NotoSansDevanagari-Regular.ttf",
    "NotoSansDevanagari-VF.ttf",
    "NotoSansBengali-Regular.ttf",
    "NotoSansBengali-VF.ttf",
    "NotoSansTamil-Regular.ttf",
    "NotoSansTamil-VF.ttf",
    "NotoSansThai-Regular.ttf",
    "NotoSansMyanmar-Regular.ttf",
    "NotoSansKhmer-Regular.ttf",
    "NotoSansEthiopic-Regular.ttf",
)

private val androidFontConfigPaths = listOf(
    "/system/etc/fonts.xml",
    "/product/etc/fonts.xml",
    "/system_ext/etc/fonts.xml",
    "/vendor/etc/fonts.xml",
    "/odm/etc/fonts.xml",
)

private val androidKnownFullFaces = setOf(
    "MiSansVF.ttf",
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJKsc-Regular.otf",
    "NotoSansSC-Regular.otf",
    "NotoSansCJK-VF.otf.ttc",
    "HarmonyOS_Sans_SC_Regular.ttf",
    "HarmonyOS_Sans_SC.ttf",
)

private data class AndroidFontConfigEntry(
    val fileName: String,
    val index: Int,
    val weight: Int,
    val style: String,
    val family: String,
    val lang: String,
    val order: Int,
    val weightAxisValue: Float? = null,
)

private val familyTag = Regex("""<family\b([^>]*)>([\s\S]*?)</family>""")
private val fontTag = Regex("""<font\b([^>]*?)(?:/>|>([\s\S]*?)</font>)""")
private val axisTag = Regex("""<axis\b([^>]*?)/?>""")
private val xmlAttribute = Regex("""([\w-]+)\s*=\s*"([^"]*)"""")

internal fun loadAndroidFontCandidates(read: (String) -> ByteArray?): List<ByteArray> =
    loadAndroidFontSources(read).map { it.bytes }

/**
 * Resolves the Android system UI face chain. It first follows the active
 * `/system/etc/fonts.xml` (including vendor `sans-serif` entries such as
 * SamsungOne UI, HarmonyOS Sans, OPPO Sans, vivo Sans, Flyme, Honor Sans,
 * OnePlus Sans, MiSans, and AOSP Roboto), then falls back to a broad vendor
 * filename list for older or locked-down ROMs.
 *
 * Only the selected primary face, one CJK face, and small script fallback
 * faces are read, so large CJK collections are not all loaded into memory.
 */
internal fun loadAndroidFontSources(read: (String) -> ByteArray?): List<HarfBuzzFontSource> {
    val cache = HashMap<String, ByteArray?>()
    fun readFile(fileName: String): ByteArray? {
        if (cache.containsKey(fileName)) return cache[fileName]
        val path = if (fileName.startsWith("/")) fileName else "/system/fonts/$fileName"
        val bytes = read(path)?.takeIf { it.isNotEmpty() }
        cache[fileName] = bytes
        return bytes
    }

    val config = ArrayList<AndroidFontConfigEntry>()
    var order = 0
    for (configPath in androidFontConfigPaths) {
        val xml = read(configPath)?.takeIf { it.isNotEmpty() }?.decodeToString() ?: continue
        familyTag.findAll(xml).forEach { familyMatch ->
            val familyAttrs = parseXmlAttributes(familyMatch.groupValues[1])
            val family = familyAttrs["name"] ?: ""
            val lang = familyAttrs["lang"] ?: ""
            fontTag.findAll(familyMatch.groupValues[2]).forEach { fontMatch ->
                val attrs = parseXmlAttributes(fontMatch.groupValues[1])
                val body = fontMatch.groupValues[2]
                val fileName = attrs["font"]
                    ?: attrs["filename"]
                    ?: body.substringBefore('<').trim()
                if (fileName.isEmpty()) return@forEach
                val weightAxisValue = axisTag.findAll(body).firstNotNullOfOrNull { axisMatch ->
                    val axisAttrs = parseXmlAttributes(axisMatch.groupValues[1])
                    if (axisAttrs["tag"] == "wght") {
                        (axisAttrs["stylevalue"] ?: axisAttrs["styleValue"])?.toFloatOrNull()
                    } else {
                        null
                    }
                }
                config.add(
                    AndroidFontConfigEntry(
                        fileName = fileName,
                        index = attrs["index"]?.toIntOrNull() ?: 0,
                        weight = attrs["weight"]?.toIntOrNull() ?: 400,
                        style = attrs["style"] ?: "normal",
                        family = family,
                        lang = lang,
                        order = order++,
                        weightAxisValue = weightAxisValue,
                    ),
                )
            }
        }
    }

    val sources = ArrayList<HarfBuzzFontSource>()
    val usedFiles = HashSet<String>()
    var primaryName = ""

    fun addSource(
        fileName: String,
        index: Int = 0,
        weight: FontWeight = FontWeight.Normal,
        style: FontStyle = FontStyle.Normal,
        weightAxisValues: Map<Int, Float> = emptyMap(),
    ): Boolean {
        val bytes = readFile(fileName) ?: return false
        val sourceKey = "$fileName#$index"
        if (!usedFiles.add(sourceKey)) return false
        sources.add(
            HarfBuzzFontSource(
                bytes = bytes,
                index = index,
                weight = weight,
                style = style,
                family = "android",
                weightAxisValues = weightAxisValues,
            ),
        )
        return true
    }

    fun weightOf(value: Int): FontWeight =
        FontWeight.entries.minByOrNull { abs(it.value - value) } ?: FontWeight.Normal

    fun axisValuesFor(family: String, fileName: String): Map<Int, Float> =
        config.asSequence()
            .filter { it.family == family && it.fileName == fileName && it.weightAxisValue != null }
            .associate { it.weight to it.weightAxisValue!! }

    fun isLoaded(fileName: String): Boolean =
        usedFiles.any { it.substringBefore('#') == fileName }

    // Prefer the active sans-serif family from fonts.xml, including OEM
    // replacements that do not appear in any hardcoded list.
    val configuredPrimary = config
        .filter { it.family.equals("sans-serif", ignoreCase = true) && it.lang.isBlank() }
        .sortedWith(
            compareBy(
                { if (it.style.equals("normal", ignoreCase = true)) 0 else 1 },
                { abs(it.weight - 400) },
                { -it.order },
            ),
        )
    for (entry in configuredPrimary) {
        if (addSource(
                entry.fileName,
                entry.index,
                weightOf(entry.weight),
                weightAxisValues = axisValuesFor(entry.family, entry.fileName),
            )
        ) {
            primaryName = entry.fileName
            break
        }
    }
    if (sources.isEmpty()) {
        for (name in androidPrimaryFonts) {
            if (addSource(name)) {
                primaryName = name
                break
            }
        }
    }
    if (sources.isEmpty()) return emptyList()

    // A full CJK Android face already supplies Latin and CJK; avoid loading a
    // second multi-megabyte CJK collection in that common case.
    val needsCjk = primaryName !in androidKnownFullFaces &&
        !primaryName.contains("NotoSansCJK", ignoreCase = true) &&
        !primaryName.contains("NotoSansSC", ignoreCase = true) &&
        !primaryName.contains("MiSansVF", ignoreCase = true)

    if (needsCjk) {
        val configuredCjk = config
            .filter {
                it.style.equals("normal", ignoreCase = true) &&
                    (it.lang.startsWith("zh", ignoreCase = true) ||
                        it.lang.startsWith("ja", ignoreCase = true) ||
                        it.lang.startsWith("ko", ignoreCase = true))
            }
            .sortedWith(
                compareBy(
                    {
                        when {
                            it.lang.startsWith("zh-Hans", ignoreCase = true) ||
                                it.lang.startsWith("zh-CN", ignoreCase = true) -> 0
                            it.lang.startsWith("zh", ignoreCase = true) -> 1
                            it.lang.startsWith("ja", ignoreCase = true) -> 2
                            else -> 3
                        }
                    },
                    { abs(it.weight - 400) },
                    { it.order },
                ),
            )
        for (entry in configuredCjk) {
            if (addSource(
                    entry.fileName,
                    entry.index,
                    weightOf(entry.weight),
                    weightAxisValues = axisValuesFor(entry.family, entry.fileName),
                )
            ) break
        }
        if (sources.size == 1) {
            for (cjkName in androidCjkFallbackNames) {
                if (addSource(cjkName)) break
            }
        }
    }

    // Some vendor CJK faces (for example MiSansVF) cover Chinese and
    // Japanese but not Hangul. Resolve the configured Korean family, then
    // fall back to Korean system fonts, without duplicating an already loaded
    // CJK collection.
    val configuredKorean = config
        .filter {
            it.style.equals("normal", ignoreCase = true) &&
                it.lang.split(',').any { tag -> tag.trim().startsWith("ko", ignoreCase = true) }
        }
        .sortedWith(compareBy({ abs(it.weight - 400) }, { it.order }))
    var koreanLoaded = false
    for (entry in configuredKorean) {
        if (isLoaded(entry.fileName)) {
            koreanLoaded = true
            break
        }
        if (addSource(
                entry.fileName,
                entry.index,
                weightOf(entry.weight),
                weightAxisValues = axisValuesFor(entry.family, entry.fileName),
            )
        ) {
            koreanLoaded = true
            break
        }
    }
    if (!koreanLoaded) {
        for (name in androidKoreanFallbackNames) {
            if (isLoaded(name)) break
            if (addSource(name)) break
        }
    }

    // Small Noto script fallbacks keep Arabic, Hebrew, Indic, and Thai text
    // working when the primary UI face only covers Latin.
    for (fallback in androidScriptFallbackNames) {
        addSource(fallback)
    }
    return sources
}

private fun parseXmlAttributes(value: String): Map<String, String> {
    val result = HashMap<String, String>()
    xmlAttribute.findAll(value).forEach { match ->
        result[match.groupValues[1]] = match.groupValues[2]
    }
    return result
}
