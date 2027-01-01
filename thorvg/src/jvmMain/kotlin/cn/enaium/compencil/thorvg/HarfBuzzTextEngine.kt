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

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

private val macPingFangAssetPaths: List<String> by lazy {
    val root = File("/System/Library/AssetsV2")
    if (!root.isDirectory) return@lazy emptyList()
    val result = ArrayList<String>()
    root.listFiles()?.forEach { familyDir ->
        if (!familyDir.isDirectory || !familyDir.name.startsWith("com_apple_MobileAsset_Font")) return@forEach
        familyDir.listFiles()?.forEach { asset ->
            if (!asset.isDirectory || !asset.name.endsWith(".asset")) return@forEach
            val candidate = File(File(asset, "AssetData"), "PingFang.ttc")
            if (candidate.isFile) result.add(candidate.absolutePath)
        }
    }
    result
}

internal fun discoverLinuxFonts(
    roots: List<String>,
    preferredFonts: Map<HarfBuzzFontCategory, LinuxFontRef> = emptyMap(),
): LinuxFontDiscovery {
    val knownNames = linuxKnownFontFileNames
    val cjkNames = linuxCjkFontFileNames.toSet()
    val colorNames = linuxColorFontFileNames.toSet()
    val foundFiles = HashMap<String, String>()
    val foundCjk = HashMap<String, String>()
    val foundColor = HashMap<String, String>()
    for (path in roots) {
        val root = File(path)
        if (!root.isDirectory) continue
        try {
            root.walkTopDown().maxDepth(5).forEach { file ->
                if (!file.isFile) return@forEach
                val name = file.name
                if (name in knownNames && name !in foundFiles) foundFiles[name] = file.absolutePath
                if (name in cjkNames && name !in foundCjk) foundCjk[name] = file.absolutePath
                if (name in colorNames && name !in foundColor) foundColor[name] = file.absolutePath
            }
        } catch (_: SecurityException) {
            // Ignore unreadable user/system font roots and continue with the rest.
        }
    }
    return LinuxFontDiscovery(
        cjkPaths = linuxCjkFontFileNames.mapNotNull(foundCjk::get),
        colorFontPaths = linuxColorFontFileNames.mapNotNull(foundColor::get),
        fontFiles = foundFiles,
        preferredFonts = preferredFonts,
    )
}

internal fun findLinuxCjkFontPaths(roots: List<String>): List<String> =
    discoverLinuxFonts(roots).cjkPaths

private fun queryLinuxFontconfig(): Map<HarfBuzzFontCategory, LinuxFontRef> {
    val result = LinkedHashMap<HarfBuzzFontCategory, LinuxFontRef>()
    val patterns = linkedMapOf(
        HarfBuzzFontCategory.SANS to "sans-serif",
        HarfBuzzFontCategory.SERIF to "serif",
        HarfBuzzFontCategory.MONOSPACE to "monospace",
        HarfBuzzFontCategory.CURSIVE to "cursive",
    )
    for ((category, pattern) in patterns) {
        try {
            val process = ProcessBuilder("fc-match", "-f", "%{file}\n%{index}\n", pattern)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
            if (!process.waitFor(1500, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly()
                continue
            }
            if (process.exitValue() != 0) continue
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val ref = parseLinuxFontconfigMatch(output) ?: continue
            if (File(ref.path).isFile) result[category] = ref
        } catch (_: IOException) {
            // fontconfig is optional; continue with the catalog fallback.
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            break
        } catch (_: SecurityException) {
            // Restricted environments may disallow launching fc-match.
        }
    }
    return result
}

private fun systemLocaleJvm(): String? =
    System.getenv("LC_ALL")?.takeIf { it.isNotBlank() }
        ?: System.getenv("LC_CTYPE")?.takeIf { it.isNotBlank() }
        ?: System.getenv("LANG")?.takeIf { it.isNotBlank() }

private val discoveredLinuxFonts: LinuxFontDiscovery by lazy {
    val home = System.getProperty("user.home")
    val roots = buildList {
        add("/usr/share/fonts")
        add("/usr/local/share/fonts")
        add("/run/host/fonts")
        add("/run/current-system/sw/share/fonts")
        if (!home.isNullOrEmpty()) {
            add("$home/.local/share/fonts")
            add("$home/.fonts")
        }
        val xdgData = System.getenv("XDG_DATA_HOME")
        if (!xdgData.isNullOrEmpty()) add("$xdgData/fonts")
        val xdgDirs = System.getenv("XDG_DATA_DIRS")
        xdgDirs?.split(':')?.forEach { dir -> if (dir.isNotBlank()) add("$dir/fonts") }
        val userConfig = System.getenv("XDG_CONFIG_HOME")
        if (!userConfig.isNullOrEmpty()) add("$userConfig/fonts")
    }
    discoverLinuxFonts(roots, queryLinuxFontconfig())
}

/**
 * Opens the JVM desktop HarfBuzz engine from the first supported system font.
 * The engine tries the remaining candidates as explicit shaping fallbacks.
 */
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine(null)

/**
 * Opens the Linux desktop engine with an explicit BCP-47 locale for CJK face
 * selection and HarfBuzz language features. A null locale reads the process
 * environment (`LC_ALL`, `LC_CTYPE`, `LANG`).
 */
fun loadDesktopHarfBuzzTextEngine(locale: String?): HarfBuzzTextEngine? = try {
    val osName = System.getProperty("os.name")
    val linux = osName.startsWith("Linux", ignoreCase = true)
    val linuxFonts = if (linux) discoveredLinuxFonts else null
    val resolvedLocale = locale ?: systemLocaleJvm()
    val extraCjk = when {
        osName.startsWith("Mac", ignoreCase = true) -> macPingFangAssetPaths
        else -> linuxFonts?.cjkPaths.orEmpty()
    }
    val fonts = loadDesktopFontData(
        osName = osName,
        windowsDirectory = System.getenv("SystemRoot"),
        extraCjkPaths = extraCjk,
        linuxDiscovery = linuxFonts,
        locale = resolvedLocale,
    ) { path ->
        try { File(path).readBytes() } catch (_: IOException) { null } catch (_: SecurityException) { null }
    }
    fonts?.let {
        val colorPath = loadDesktopColorFontPath(
            osName = osName,
            windowsDirectory = System.getenv("SystemRoot"),
            extraColorFontPath = linuxFonts?.colorFontPaths?.firstOrNull(),
            exists = { path -> File(path).isFile },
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
} catch (_: LinkageError) {
    null
} catch (_: Exception) {
    null
}
