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
import kotlinx.cinterop.pointed
import kotlinx.cinterop.toKString
import platform.posix.R_OK
import platform.posix.access
import platform.posix.closedir
import platform.posix.fopen
import platform.posix.opendir
import platform.posix.readdir
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
actual fun loadDesktopTextEngine(): HarfBuzzTextEngine? = loadDesktopHarfBuzzTextEngine()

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

@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
fun loadDesktopHarfBuzzTextEngine(): HarfBuzzTextEngine? = try {
    val osName = Platform.osFamily.name
    val extraCjk = if (osName.startsWith("Mac", ignoreCase = true)) {
        findMacFontAssets("PingFang.ttc")
    } else {
        emptyList()
    }
    val fonts = loadDesktopFontData(osName, null, extraCjk) { path ->
        readFont(fopen(path, "rb"))
    }
    fonts?.let {
        HarfBuzzTextEngine(
            it.faceSources,
            colorFontPath = loadDesktopColorFontPath(osName, null),
            italicSource = it.italicSource,
            monospaceSource = it.monospaceSource,
        )
    }
} catch (_: Exception) {
    null
}
