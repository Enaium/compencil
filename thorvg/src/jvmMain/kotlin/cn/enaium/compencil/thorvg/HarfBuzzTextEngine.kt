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

/**
 * Opens the JVM desktop HarfBuzz engine from the first supported system font.
 * The engine tries the remaining candidates as explicit shaping fallbacks.
 */
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val osName = System.getProperty("os.name")
    val extraCjk = if (osName.startsWith("Mac", ignoreCase = true)) macPingFangAssetPaths else emptyList()
    val fonts = loadDesktopFontData(osName, System.getenv("SystemRoot"), extraCjk) { path ->
        try { File(path).readBytes() } catch (_: IOException) { null } catch (_: SecurityException) { null }
    }
    fonts?.let {
        HarfBuzzTextEngine(
            it.faceSources,
            colorFontPath = loadDesktopColorFontPath(osName, System.getenv("SystemRoot")),
            italicSource = it.italicSource,
            monospaceSource = it.monospaceSource,
        )
    }
} catch (_: LinkageError) {
    null
}
