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

internal fun discoverLinuxFonts(roots: List<String>): LinuxFontDiscovery {
    val cjkNames = linuxCjkFontFileNames.toSet()
    val colorNames = linuxColorFontFileNames.toSet()
    val foundCjk = HashMap<String, String>()
    val foundColor = HashMap<String, String>()
    for (path in roots) {
        val root = File(path)
        if (!root.isDirectory) continue
        try {
            root.walkTopDown().maxDepth(5).forEach { file ->
                if (!file.isFile) return@forEach
                val name = file.name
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
    )
}

internal fun findLinuxCjkFontPaths(roots: List<String>): List<String> =
    discoverLinuxFonts(roots).cjkPaths

private val discoveredLinuxFonts: LinuxFontDiscovery by lazy {
    val home = System.getProperty("user.home")
    discoverLinuxFonts(buildList {
        add("/usr/share/fonts")
        add("/usr/local/share/fonts")
        add("/run/host/fonts")
        add("/run/current-system/sw/share/fonts")
        if (!home.isNullOrEmpty()) {
            add("$home/.local/share/fonts")
            add("$home/.fonts")
        }
    })
}

/**
 * Opens the JVM desktop HarfBuzz engine from the first supported system font.
 * The engine tries the remaining candidates as explicit shaping fallbacks.
 */
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val osName = System.getProperty("os.name")
    val linuxFonts = if (osName.startsWith("Linux", ignoreCase = true)) discoveredLinuxFonts else null
    val extraCjk = when {
        osName.startsWith("Mac", ignoreCase = true) -> macPingFangAssetPaths
        else -> linuxFonts?.cjkPaths.orEmpty()
    }
    val fonts = loadDesktopFontData(osName, System.getenv("SystemRoot"), extraCjk) { path ->
        try { File(path).readBytes() } catch (_: IOException) { null } catch (_: SecurityException) { null }
    }
    fonts?.let {
        HarfBuzzTextEngine(
            it.faceSources,
            colorFontPath = loadDesktopColorFontPath(
                osName = osName,
                windowsDirectory = System.getenv("SystemRoot"),
                extraColorFontPath = linuxFonts?.colorFontPaths?.firstOrNull(),
                exists = { path -> File(path).isFile },
            ),
            italicSource = it.italicSource,
            monospaceSource = it.monospaceSource,
        )
    }
} catch (_: LinkageError) {
    null
}
