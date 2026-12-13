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

import cn.enaium.thorvg.TvgException

internal fun loadDesktopFontCandidates(osName: String, windowsDirectory: String?, read: (String) -> ByteArray?): List<ByteArray> {
    val paths = when {
        osName.startsWith("Mac", ignoreCase = true) -> listOf(
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/Library/Fonts/Arial.ttf",
            "/System/Library/Fonts/PingFang.ttc",
        )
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


/** The preferred color-emoji font path for desktop fallback, or null when the platform has no known candidate. */
internal fun loadDesktopColorFontPath(osName: String, windowsDirectory: String?): String? = when {
    osName.startsWith("Mac", ignoreCase = true) -> "/System/Library/Fonts/Apple Color Emoji.ttc"
    osName.startsWith("Linux", ignoreCase = true) -> listOf(
        "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf",
        "/usr/share/fonts/noto/NotoColorEmoji.ttf",
        "/usr/share/fonts/truetype/noto-emoji/NotoColorEmoji.ttf",
    ).first()
    osName.startsWith("Windows", ignoreCase = true) -> "${windowsDirectory ?: "C:/Windows"}/Fonts/seguiemj.ttf"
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
