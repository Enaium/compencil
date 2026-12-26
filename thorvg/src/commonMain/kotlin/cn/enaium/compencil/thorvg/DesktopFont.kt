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
import cn.enaium.thorvg.TvgException

internal class DesktopFontData(
    internal val faceSources: List<HarfBuzzFontSource>,
    internal val italicSource: HarfBuzzFontSource? = null,
    internal val monospaceSource: HarfBuzzFontSource? = null,
) {
    val primary: ByteArray get() = faceSources.first().bytes
    val fallbacks: List<ByteArray> get() = faceSources.drop(1).map { it.bytes }
    val italic: ByteArray? get() = italicSource?.bytes
    val monospace: ByteArray? get() = monospaceSource?.bytes
}

private val macLegacyCjkFontPaths = listOf(
    "/System/Library/Fonts/PingFang.ttc",
    "/System/Library/Fonts/Hiragino Sans GB.ttc",
    "/System/Library/Fonts/STHeiti Light.ttc",
)

private val macBroadFontPaths = listOf(
    "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
    "/System/Library/Fonts/Supplemental/Arial.ttf",
    "/Library/Fonts/Arial.ttf",
)

private val macPrimaryFontPaths = listOf(
    "/System/Library/Fonts/SFNS.ttf",
    "/System/Library/Fonts/HelveticaNeue.ttc",
    "/System/Library/Fonts/Helvetica.ttc",
)

private fun readFirst(paths: List<String>, read: (String) -> ByteArray?): ByteArray? =
    readFirstWithPath(paths, read)?.second

private fun readFirstWithPath(
    paths: List<String>,
    read: (String) -> ByteArray?,
): Pair<String, ByteArray>? {
    for (path in paths) {
        val bytes = read(path)?.takeIf { it.isNotEmpty() }
        if (bytes != null) return path to bytes
    }
    return null
}

internal fun loadDesktopFontCandidates(osName: String, windowsDirectory: String?, read: (String) -> ByteArray?): List<ByteArray> {
    if (osName.contains("Android", ignoreCase = true)) {
        return loadAndroidFontCandidates(read)
    }
    if (osName.startsWith("Mac", ignoreCase = true)) {
        // SF Pro covers Latin/Greek/Cyrillic, PingFang covers CJK, and
        // Arial Unicode is the broad-script last resort. Read only the first
        // available face in each group so startup does not load every CJK TTC.
        return listOfNotNull(
            readFirst(macPrimaryFontPaths, read),
            readFirst(macLegacyCjkFontPaths, read),
            readFirst(macBroadFontPaths, read),
        )
    }
    val paths = when {
        osName.startsWith("Linux", ignoreCase = true) -> listOf(
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/dejavu-sans-fonts/DejaVuSans.ttf",
            "/usr/share/fonts/TTF/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation2/LiberationSans-Regular.ttf",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
        )
        osName.startsWith("Windows", ignoreCase = true) -> {
            val dir = windowsDirectory ?: "C:/Windows"
            listOf("$dir/Fonts/arial.ttf", "$dir/Fonts/segoeui.ttf", "$dir/Fonts/msyh.ttc", "$dir/Fonts/simsun.ttc")
        }
        else -> return emptyList()
    }
    return paths.mapNotNull { path -> read(path)?.takeIf { it.isNotEmpty() } }
}

/**
 * Loads the system UI face chain, keeping italic and monospace faces separate
 * so the HarfBuzz engine can resolve them by text style instead of only using
 * them as missing-glyph fallbacks. On macOS the primary face is SF Pro
 * (`SFNS.ttf`), not Arial, so desktop text matches native applications.
 */
internal fun loadDesktopFontData(
    osName: String,
    windowsDirectory: String?,
    extraCjkPaths: List<String> = emptyList(),
    read: (String) -> ByteArray?,
): DesktopFontData? {
    if (osName.contains("Android", ignoreCase = true)) {
        val sources = loadAndroidFontSources(read)
        if (sources.isEmpty()) return null
        return DesktopFontData(sources)
    }
    if (!osName.startsWith("Mac", ignoreCase = true)) {
        val candidates = loadDesktopFontCandidates(osName, windowsDirectory, read)
        if (candidates.isEmpty()) return null
        return DesktopFontData(candidates.map { HarfBuzzFontSource(it) })
    }
    val primary = readFirst(macPrimaryFontPaths, read) ?: return null
    val sources = ArrayList<HarfBuzzFontSource>(3)
    sources.add(HarfBuzzFontSource(primary))
    val cjk = readFirstWithPath(extraCjkPaths + macLegacyCjkFontPaths, read)
    if (cjk != null) {
        val pingFang = cjk.first.endsWith("/PingFang.ttc")
        // PingFang collections order HK, MO, TC, SC per weight; SC Regular is
        // index 3 and renders Simplified Chinese with system UI shapes.
        sources.add(
            HarfBuzzFontSource(
                cjk.second,
                index = if (pingFang) 3 else 0,
                weight = FontWeight.Normal,
                family = if (pingFang) "PingFang SC" else "",
            ),
        )
    }
    readFirst(macBroadFontPaths, read)?.let { sources.add(HarfBuzzFontSource(it)) }
    val italic = read("/System/Library/Fonts/SFNSItalic.ttf")?.takeIf { it.isNotEmpty() }
    val monospace = read("/System/Library/Fonts/SFNSMono.ttf")?.takeIf { it.isNotEmpty() }
    return DesktopFontData(
        faceSources = sources,
        italicSource = italic?.let { HarfBuzzFontSource(it, style = FontStyle.Italic) },
        monospaceSource = monospace?.let { HarfBuzzFontSource(it, family = "monospace") },
    )
}

/** The preferred color-emoji font path for desktop fallback, or null when the platform has no known candidate. */
internal fun loadDesktopColorFontPath(osName: String, windowsDirectory: String?): String? = when {
    osName.startsWith("Mac", ignoreCase = true) -> "/System/Library/Fonts/Apple Color Emoji.ttc"
    osName.startsWith("Linux", ignoreCase = true) -> listOf(
        "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf",
        "/usr/share/fonts/noto/NotoColorEmoji.ttf",
        "/usr/share/fonts/truetype/noto-emoji/NotoColorEmoji.ttf",
    ).first()
    osName.startsWith("Windows", ignoreCase = true) -> "${windowsDirectory ?: "C:/Windows"}/Fonts/seguiemj.ttf"
    osName.contains("Android", ignoreCase = true) -> "/system/fonts/NotoColorEmoji.ttf"
    else -> null
}

internal fun loadDesktopFont(osName: String, windowsDirectory: String?, read: (String) -> ByteArray?): ThorVgTextEngine? {
    for (bytes in loadDesktopFontCandidates(osName, windowsDirectory, read)) {
        try {
            return ThorVgTextEngine(bytes, "compencil-desktop")
        } catch (_: TvgException) {
            // A readable file can still contain a face that the ThorVG loader cannot use.
        }
    }
    return null
}
