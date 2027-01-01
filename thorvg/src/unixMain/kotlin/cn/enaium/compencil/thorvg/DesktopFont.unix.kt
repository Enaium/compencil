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

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.pointed
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.R_OK
import platform.posix.access
import platform.posix.closedir
import platform.posix.fopen
import platform.posix.fread
import platform.posix.getenv
import platform.posix.opendir
import platform.posix.pclose
import platform.posix.popen
import platform.posix.readdir
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
actual fun loadDesktopTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine()

/** Opens the Unix desktop text engine with an explicit BCP-47 locale. */
fun loadDesktopTextEngine(locale: String?): HarfBuzzTextEngine? =
    loadDesktopHarfBuzzTextEngine(locale)

@OptIn(ExperimentalForeignApi::class)
private fun findMacFontAssets(fileName: String): List<String> {
    val root = opendir("/System/Library/AssetsV2") ?: return emptyList()
    val result = ArrayList<String>()
    try {
        while (true) {
            val entry = readdir(root) ?: break
            val familyName = entry.pointed.d_name.toKString()
            if (!familyName.startsWith("com_apple_MobileAsset_Font")) continue
            val familyPath = "/System/Library/AssetsV2/$familyName"
            val familyDir = opendir(familyPath) ?: continue
            try {
                while (true) {
                    val sub = readdir(familyDir) ?: break
                    val assetName = sub.pointed.d_name.toKString()
                    if (!assetName.endsWith(".asset")) continue
                    val candidate = "$familyPath/$assetName/AssetData/$fileName"
                    if (access(candidate, R_OK) == 0) result.add(candidate)
                }
            } finally {
                closedir(familyDir)
            }
        }
    } finally {
        closedir(root)
    }
    return result
}

@OptIn(ExperimentalForeignApi::class)
private fun systemLocaleNative(): String? =
    getenv("LC_ALL")?.toKString()?.takeIf { it.isNotBlank() }
        ?: getenv("LC_CTYPE")?.toKString()?.takeIf { it.isNotBlank() }
        ?: getenv("LANG")?.toKString()?.takeIf { it.isNotBlank() }

@OptIn(ExperimentalForeignApi::class)
private fun queryLinuxFontconfig(): Map<HarfBuzzFontCategory, LinuxFontRef> {
    val result = LinkedHashMap<HarfBuzzFontCategory, LinuxFontRef>()
    val patterns = linkedMapOf(
        HarfBuzzFontCategory.SANS to "sans-serif",
        HarfBuzzFontCategory.SERIF to "serif",
        HarfBuzzFontCategory.MONOSPACE to "monospace",
        HarfBuzzFontCategory.CURSIVE to "cursive",
    )
    for ((category, pattern) in patterns) {
        val pipe = popen("fc-match -f '%{file}\\n%{index}\\n' $pattern 2>/dev/null", "r") ?: continue
        val output = try {
            val buffer = ByteArray(512)
            val text = StringBuilder()
            while (text.length < 4096) {
                val count = buffer.usePinned {
                    fread(it.addressOf(0), 1.convert(), buffer.size.convert(), pipe).toInt()
                }
                if (count <= 0) break
                text.append(buffer.decodeToString(0, count))
            }
            text.toString()
        } finally {
            pclose(pipe)
        }
        val ref = parseLinuxFontconfigMatch(output) ?: continue
        if (access(ref.path, R_OK) == 0) result[category] = ref
    }
    return result
}

private val discoveredLinuxFonts: LinuxFontDiscovery by lazy {
    discoverLinuxFonts(queryLinuxFontconfig())
}

@OptIn(ExperimentalForeignApi::class)
private fun discoverLinuxFonts(
    preferredFonts: Map<HarfBuzzFontCategory, LinuxFontRef>,
): LinuxFontDiscovery {
    val home = getenv("HOME")?.toKString()
    val roots = buildList {
        add("/usr/share/fonts")
        add("/usr/local/share/fonts")
        add("/run/host/fonts")
        add("/run/current-system/sw/share/fonts")
        if (!home.isNullOrEmpty()) {
            add("$home/.local/share/fonts")
            add("$home/.fonts")
        }
        val xdgData = getenv("XDG_DATA_HOME")?.toKString()
        if (!xdgData.isNullOrBlank()) add("$xdgData/fonts")
        val xdgDirs = getenv("XDG_DATA_DIRS")?.toKString()
        xdgDirs?.split(':')?.forEach { dir -> if (dir.isNotBlank()) add("$dir/fonts") }
        val xdgConfig = getenv("XDG_CONFIG_HOME")?.toKString()
        if (!xdgConfig.isNullOrBlank()) add("$xdgConfig/fonts")
    }
    val knownNames = linuxKnownFontFileNames
    val cjkNames = linuxCjkFontFileNames.toSet()
    val colorNames = linuxColorFontFileNames.toSet()
    val foundFiles = HashMap<String, String>()
    val foundCjk = HashMap<String, String>()
    val foundColor = HashMap<String, String>()
    fun visit(dir: String, depth: Int) {
        if (depth > 5) return
        val handle = opendir(dir) ?: return
        try {
            while (true) {
                val entry = readdir(handle) ?: break
                val name = entry.pointed.d_name.toKString()
                if (name == "." || name == "..") continue
                val path = "$dir/$name"
                if (name in knownNames || name in cjkNames || name in colorNames) {
                    if (access(path, R_OK) == 0) {
                        if (name in knownNames && name !in foundFiles) foundFiles[name] = path
                        if (name in cjkNames && name !in foundCjk) foundCjk[name] = path
                        if (name in colorNames && name !in foundColor) foundColor[name] = path
                    }
                    continue
                }
                val child = opendir(path)
                if (child != null) {
                    closedir(child)
                    visit(path, depth + 1)
                }
            }
        } finally {
            closedir(handle)
        }
    }
    for (root in roots) visit(root, 0)
    return LinuxFontDiscovery(
        cjkPaths = linuxCjkFontFileNames.mapNotNull(foundCjk::get),
        colorFontPaths = linuxColorFontFileNames.mapNotNull(foundColor::get),
        fontFiles = foundFiles,
        preferredFonts = preferredFonts,
    )
}

@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine(null)

@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
fun loadDesktopHarfBuzzTextEngine(locale: String?): HarfBuzzTextEngine? = try {
    val osName = Platform.osFamily.name
    val linux = osName.startsWith("Linux", ignoreCase = true)
    val linuxFonts = if (linux) discoveredLinuxFonts else null
    val resolvedLocale = locale ?: if (linux) systemLocaleNative() else null
    val extraCjk = when {
        osName.startsWith("Mac", ignoreCase = true) -> findMacFontAssets("PingFang.ttc")
        else -> linuxFonts?.cjkPaths.orEmpty()
    }
    val fonts = loadDesktopFontData(
        osName = osName,
        windowsDirectory = null,
        extraCjkPaths = extraCjk,
        linuxDiscovery = linuxFonts,
        locale = resolvedLocale,
    ) { path ->
        readFont(fopen(path, "rb"))
    }
    fonts?.let {
        val colorPath = loadDesktopColorFontPath(
            osName = osName,
            windowsDirectory = null,
            extraColorFontPath = linuxFonts?.colorFontPaths?.firstOrNull(),
            exists = { path -> access(path, R_OK) == 0 },
        )
        val diagnostics = it.diagnostics.toMutableList()
        if (linux && colorPath == null) {
            val monochrome = it.lazySources.any { source ->
                source.family == "Noto Emoji" ||
                    linuxMonochromeEmojiFileNames.any { name -> source.path.substringAfterLast('/') == name }
            }
            diagnostics.add(
                if (monochrome) {
                    "No color emoji font found (install Noto Color Emoji); using monochrome emoji fallback."
                } else {
                    "No emoji font found (install Noto Color Emoji)."
                },
            )
        }
        HarfBuzzTextEngine(
            it.faceSources,
            colorFontPath = colorPath,
            italicSource = it.italicSource,
            monospaceSource = it.monospaceSource,
            lazySources = it.lazySources,
            language = resolvedLocale,
            diagnostics = diagnostics,
        )
    }
} catch (_: Exception) {
    null
}
