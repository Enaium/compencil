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
    internal val lazySources: List<LazyHarfBuzzFontSource> = emptyList(),
    internal val diagnostics: List<String> = emptyList(),
) {
    val primary: ByteArray get() = faceSources.first().bytes
    val fallbacks: List<ByteArray> get() = faceSources.drop(1).map { it.bytes }
    val italic: ByteArray? get() = italicSource?.bytes
    val monospace: ByteArray? get() = monospaceSource?.bytes
}

/** A fontconfig match with its TTC face index. */
internal data class LinuxFontRef(
    val path: String,
    val index: Int = 0,
)

internal fun parseLinuxFontconfigMatch(output: String): LinuxFontRef? {
    val lines = output.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val path = lines.firstOrNull() ?: return null
    val index = lines.getOrNull(1)?.toIntOrNull() ?: 0
    return LinuxFontRef(path, index.coerceAtLeast(0))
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

private val linuxPrimaryFontPaths = listOf(
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/dejavu-sans-fonts/DejaVuSans.ttf",
    "/usr/share/fonts/TTF/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation2/LiberationSans-Regular.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
    "/usr/share/fonts/liberation/LiberationSans-Regular.ttf",
    "/usr/share/fonts/liberation2/LiberationSans-Regular.ttf",
    "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf",
    "/usr/share/fonts/noto/NotoSans-Regular.ttf",
    "/usr/share/fonts/opentype/noto/NotoSans-Regular.ttf",
    "/usr/share/fonts/truetype/cantarell/Cantarell-Regular.otf",
    "/usr/share/fonts/cantarell/Cantarell-Regular.otf",
    "/usr/share/fonts/truetype/ubuntu/Ubuntu-R.ttf",
    "/usr/share/fonts/Adwaita/AdwaitaSans-Regular.ttf",
)

/**
 * Common CJK filenames and directories on Linux. Platform loaders also scan
 * the standard font roots and pass any discovered paths through `extraCjkPaths`.
 */
internal val linuxCjkFontFileNames = listOf(
    "NotoSansCJK-Regular.ttc",
    "NotoSansCJK-VF.otf.ttc",
    "NotoSansCJKsc-Regular.otf",
    "NotoSansSC-Regular.otf",
    "SourceHanSansSC-Regular.otf",
    "SourceHanSansCN-Regular.otf",
    "wqy-zenhei.ttc",
    "wqy-microhei.ttc",
    "DroidSansFallbackFull.ttf",
    "DroidSansFallback.ttf",
    "NotoSerifCJK-Regular.ttc",
    "NotoSerifCJKsc-Regular.otf",
)

internal val linuxColorFontFileNames = listOf(
    "NotoColorEmoji.ttf",
)

internal val linuxMonochromeEmojiFileNames = listOf(
    "NotoEmoji-Regular.ttf",
    "NotoEmoji-Bold.ttf",
)

private val linuxColorFontPaths = listOf(
    "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf",
    "/usr/share/fonts/noto/NotoColorEmoji.ttf",
    "/usr/share/fonts/truetype/noto-emoji/NotoColorEmoji.ttf",
    "/usr/share/fonts/google-noto-emoji/NotoColorEmoji.ttf",
    "/usr/share/fonts/noto-emoji/NotoColorEmoji.ttf",
    "/usr/share/fonts/truetype/NotoColorEmoji.ttf",
)

private val linuxCjkFontPaths = listOf(
    "/usr/share/fonts/noto-cjk/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/google-noto-cjk/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/google-noto-sans-cjk-fonts/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/noto/NotoSansCJK-Regular.ttc",
    "/usr/share/fonts/noto-cjk/NotoSansCJK-VF.otf.ttc",
    "/usr/share/fonts/opentype/noto/NotoSansCJK-VF.otf.ttc",
    "/usr/share/fonts/noto-cjk/NotoSansCJKsc-Regular.otf",
    "/usr/share/fonts/opentype/noto/NotoSansCJKsc-Regular.otf",
    "/usr/share/fonts/noto-cjk/NotoSansSC-Regular.otf",
    "/usr/share/fonts/opentype/noto/NotoSansSC-Regular.otf",
    "/usr/share/fonts/truetype/noto/NotoSansSC-Regular.otf",
    "/usr/share/fonts/adobe-source-han-sans/SourceHanSansSC-Regular.otf",
    "/usr/share/fonts/adobe-source-han-sans/OTFs/SimplifiedChinese/SourceHanSansSC-Regular.otf",
    "/usr/share/fonts/opentype/adobe-source-han-sans/SourceHanSansSC-Regular.otf",
    "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
    "/usr/share/fonts/wqy-zenhei/wqy-zenhei.ttc",
    "/usr/share/fonts/wenquanyi/wqy-zenhei/wqy-zenhei.ttc",
    "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
    "/usr/share/fonts/wqy-microhei/wqy-microhei.ttc",
    "/usr/share/fonts/wenquanyi/wqy-microhei/wqy-microhei.ttc",
    "/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf",
    "/usr/share/fonts/truetype/droid/DroidSansFallback.ttf",
    "/usr/share/fonts/droid/DroidSansFallbackFull.ttf",
    "/usr/share/fonts/google-droid-sans-fonts/DroidSansFallbackFull.ttf",
    "/usr/share/fonts/noto-cjk/NotoSerifCJK-Regular.ttc",
    "/usr/share/fonts/google-noto-cjk/NotoSerifCJK-Regular.ttc",
    "/usr/share/fonts/opentype/noto/NotoSerifCJK-Regular.ttc",
    "/usr/share/fonts/truetype/noto/NotoSerifCJK-Regular.ttc",
)

/**
 * Fonts discovered by walking the standard Linux font roots. Platform loaders
 * share this shape so extra CJK and color-emoji paths can be passed to the
 * common loader before falling back to the built-in path lists.
 */
internal data class LinuxFontDiscovery(
    val cjkPaths: List<String>,
    val colorFontPaths: List<String>,
    val fontFiles: Map<String, String> = emptyMap(),
    val preferredFonts: Map<HarfBuzzFontCategory, LinuxFontRef> = emptyMap(),
)

private fun isPlausibleFontBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    fun byteAt(index: Int): Int = bytes[index].toInt() and 0xFF
    return when {
        byteAt(0) == 0 && byteAt(1) == 1 && byteAt(2) == 0 && byteAt(3) == 0 -> true
        byteAt(0) == 'O'.code && byteAt(1) == 'T'.code && byteAt(2) == 'T'.code && byteAt(3) == 'O'.code -> true
        byteAt(0) == 't'.code && byteAt(1) == 't'.code && byteAt(2) == 'c'.code && byteAt(3) == 'f'.code -> true
        byteAt(0) == 't'.code && byteAt(1) == 'r'.code && byteAt(2) == 'u'.code && byteAt(3) == 'e'.code -> true
        byteAt(0) == 't'.code && byteAt(1) == 'y'.code && byteAt(2) == 'p'.code && byteAt(3) == '1'.code -> true
        else -> false
    }
}

private val cjkCollectionPrefixes = listOf("NotoSansCJK", "NotoSerifCJK")

private fun isNotoCjkCollection(path: String): Boolean {
    val fileName = path.substringAfterLast('/')
    val collection = fileName.endsWith(".ttc", ignoreCase = true) || fileName.endsWith(".otc", ignoreCase = true)
    return collection && cjkCollectionPrefixes.any { fileName.startsWith(it, ignoreCase = true) }
}

private fun linuxCjkFallbackIndex(region: String): Int = when (region) {
    "JP" -> 0
    "KR" -> 1
    "SC" -> 2
    "TC" -> 3
    "HK" -> 4
    else -> 2
}

private fun resolveLinuxCjkIndex(
    path: String,
    bytes: ByteArray,
    locale: String?,
    spec: LinuxFontFamilySpec?,
): Int {
    val region = linuxCjkRegion(locale)
    val fallback = linuxCjkFallbackIndex(region)
    val names = openTypeFamilyNames(bytes)
    if (!names.isNullOrEmpty()) {
        if (spec?.cjkCollection == true || (spec == null && isNotoCjkCollection(path))) {
            val match = names.indexOfFirst { name ->
                name != null && !name.contains("Mono", ignoreCase = true) &&
                    (name.contains("CJK $region", ignoreCase = true) ||
                        name.endsWith(" $region", ignoreCase = true))
            }
            if (match >= 0) return match
        }
        val displayName = spec?.displayName.orEmpty()
        if (displayName.isNotEmpty() && path.endsWith(".ttc", ignoreCase = true)) {
            val match = names.indexOfFirst { name ->
                name != null && !name.contains("Mono", ignoreCase = true) &&
                    name.contains(displayName, ignoreCase = true)
            }
            if (match >= 0) return match
        }
    }
    return if (spec?.cjkCollection == true || (spec == null && isNotoCjkCollection(path))) fallback else 0
}

private fun linuxCjkFamilyName(path: String, spec: LinuxFontFamilySpec?, locale: String?): String {
    val region = linuxCjkRegion(locale)
    if (spec != null) {
        return if (spec.cjkCollection) "${spec.displayName} $region" else spec.displayName
    }
    val fileName = path.substringAfterLast('/')
    return when {
        fileName.startsWith("NotoSansCJK") -> "Noto Sans CJK $region"
        fileName.startsWith("NotoSansSC") -> "Noto Sans SC"
        fileName.startsWith("NotoSerifCJK") -> "Noto Serif CJK $region"
        fileName.startsWith("NotoSerifCJKsc") -> "Noto Serif CJK SC"
        fileName.startsWith("wqy-zenhei") -> "WenQuanYi Zen Hei"
        fileName.startsWith("wqy-microhei") -> "WenQuanYi Micro Hei"
        fileName.startsWith("DroidSansFallback") -> "Droid Sans Fallback"
        fileName.startsWith("SourceHanSans") -> "Source Han Sans SC"
        else -> ""
    }
}

private fun linuxCjkSource(
    path: String,
    bytes: ByteArray,
    locale: String? = null,
): HarfBuzzFontSource {
    val fileName = path.substringAfterLast('/')
    val spec = linuxVariantForFile(fileName)?.first
    val variant = linuxVariantForFile(fileName)?.second
    val index = resolveLinuxCjkIndex(path, bytes, locale, spec)
    val family = linuxCjkFamilyName(path, spec, locale)
    return HarfBuzzFontSource(
        bytes = bytes,
        index = index,
        weight = variant?.weight ?: FontWeight.Normal,
        style = variant?.style ?: FontStyle.Normal,
        family = family,
        category = HarfBuzzFontCategory.CJK,
        scriptTags = spec?.scriptTags ?: setOf("Hani", "Hira", "Kana", "Hang", "Bopo", "Yiii"),
    )
}

private fun preferredFaceNameFor(
    spec: LinuxFontFamilySpec,
    fileName: String,
    locale: String?,
): String? {
    val region = linuxCjkRegion(locale)
    return when {
        spec.cjkCollection -> "CJK $region"
        spec.category == HarfBuzzFontCategory.CJK && fileName.endsWith(".ttc", ignoreCase = true) -> spec.displayName
        else -> null
    }
}

private fun fallbackIndexFor(spec: LinuxFontFamilySpec, locale: String?): Int {
    val region = linuxCjkRegion(locale)
    return when {
        spec.cjkCollection -> linuxCjkFallbackIndex(region)
        else -> 0
    }
}

private fun linuxFamilyDisplayName(
    spec: LinuxFontFamilySpec,
    locale: String?,
): String = if (spec.cjkCollection) "${spec.displayName} ${linuxCjkRegion(locale)}" else spec.displayName

private fun loadLinuxFontSources(
    extraCjkPaths: List<String>,
    read: (String) -> ByteArray?,
    locale: String? = null,
): List<HarfBuzzFontSource> {
    val primary = readFirstWithPath(linuxPrimaryFontPaths, read)
    val cjk = readFirstWithPath((extraCjkPaths + linuxCjkFontPaths).distinct(), read)
    if (primary == null && cjk == null) return emptyList()
    val sources = ArrayList<HarfBuzzFontSource>(2)
    if (primary != null) {
        val fileName = primary.first.substringAfterLast('/')
        val spec = linuxVariantForFile(fileName)?.first
        val variant = linuxVariantForFile(fileName)?.second
        sources.add(
            HarfBuzzFontSource(
                bytes = primary.second,
                index = variant?.fixedIndex ?: 0,
                weight = variant?.weight ?: FontWeight.Normal,
                style = variant?.style ?: FontStyle.Normal,
                family = spec?.displayName.orEmpty(),
                category = HarfBuzzFontCategory.SANS,
            ),
        )
        if (cjk != null && cjk.first != primary.first) {
            sources.add(linuxCjkSource(cjk.first, cjk.second, locale))
        }
    } else if (cjk != null) {
        sources.add(linuxCjkSource(cjk.first, cjk.second, locale))
    }
    return sources
}

private fun availableLinuxVariants(
    family: LinuxFontFamilySpec,
    files: Map<String, String>,
): List<Pair<LinuxFontVariant, String>> = family.variants.mapNotNull { variant ->
    files[variant.fileName]?.let { variant to it }
}

private fun loadLinuxFontData(
    extraCjkPaths: List<String>,
    discovery: LinuxFontDiscovery,
    locale: String?,
    read: (String) -> ByteArray?,
): DesktopFontData? {
    val files = discovery.fontFiles
    val eager = ArrayList<HarfBuzzFontSource>(2)
    val lazy = ArrayList<LazyHarfBuzzFontSource>()
    val usedPaths = HashSet<String>()

    fun lazySource(
        path: String,
        family: LinuxFontFamilySpec?,
        variant: LinuxFontVariant?,
        category: HarfBuzzFontCategory,
        displayName: String,
        index: Int = variant?.fixedIndex ?: 0,
        preferredFaceName: String? = null,
    ): LazyHarfBuzzFontSource = LazyHarfBuzzFontSource(
        path = path,
        index = index,
        weight = variant?.weight ?: FontWeight.Normal,
        style = variant?.style ?: FontStyle.Normal,
        family = displayName,
        category = category,
        scriptTags = family?.scriptTags.orEmpty(),
        preferredFaceName = preferredFaceName,
    )

    fun addFamilyLazy(
        spec: LinuxFontFamilySpec,
        category: HarfBuzzFontCategory,
        skipPath: String? = null,
    ) {
        val display = linuxFamilyDisplayName(spec, locale)
        for ((variant, path) in availableLinuxVariants(spec, files)) {
            if (path == skipPath || !usedPaths.add(path)) continue
            lazy.add(
                lazySource(
                    path = path,
                    family = spec,
                    variant = variant,
                    category = category,
                    displayName = display,
                    index = fallbackIndexFor(spec, locale),
                    preferredFaceName = preferredFaceNameFor(spec, variant.fileName, locale),
                ),
            )
        }
    }

    fun selectPrimaryFamily(category: HarfBuzzFontCategory): Pair<LinuxFontFamilySpec?, LinuxFontRef?> {
        val preferred = discovery.preferredFonts[category]
        if (preferred != null) {
            val fileName = preferred.path.substringAfterLast('/')
            val spec = linuxVariantForFile(fileName)?.first
            return spec to preferred
        }
        val spec = linuxFamiliesFor(category).firstOrNull { family ->
            family.variants.any { it.fileName in files }
        }
        return spec to null
    }

    // Load the default sans primary eagerly; keep all other weights and
    // fallback families as lazy file references.
    var primaryLoaded = false
    val (sansFamily, sansPreferred) = selectPrimaryFamily(HarfBuzzFontCategory.SANS)
    if (sansFamily != null) {
        val available = availableLinuxVariants(sansFamily, files).sortedBy {
            if (it.first.style == FontStyle.Normal && it.first.weight == FontWeight.Normal) 0 else 1
        }
        var loadedPath: String? = null
        for ((variant, path) in available) {
            val bytes = read(path)?.takeIf { it.isNotEmpty() && isPlausibleFontBytes(it) } ?: continue
            val isCjk = sansFamily.cjkCollection || sansFamily.category == HarfBuzzFontCategory.CJK
            val index = if (isCjk) {
                resolveLinuxCjkIndex(path, bytes, locale, sansFamily)
            } else {
                variant.fixedIndex ?: 0
            }
            eager.add(
                HarfBuzzFontSource(
                    bytes = bytes,
                    index = index,
                    weight = variant.weight,
                    style = variant.style,
                    family = linuxFamilyDisplayName(sansFamily, locale),
                    category = HarfBuzzFontCategory.SANS,
                    scriptTags = sansFamily.scriptTags,
                ),
            )
            usedPaths.add(path)
            loadedPath = path
            primaryLoaded = true
            break
        }
        addFamilyLazy(sansFamily, HarfBuzzFontCategory.SANS, skipPath = loadedPath)
    }
    if (!primaryLoaded && sansPreferred != null) {
        val bytes = read(sansPreferred.path)?.takeIf { it.isNotEmpty() && isPlausibleFontBytes(it) }
        if (bytes != null) {
            val fileName = sansPreferred.path.substringAfterLast('/')
            val spec = linuxVariantForFile(fileName)?.first
            val variant = linuxVariantForFile(fileName)?.second
            val isCjk = spec?.cjkCollection == true || isNotoCjkCollection(sansPreferred.path)
            eager.add(
                HarfBuzzFontSource(
                    bytes = bytes,
                    index = if (isCjk) resolveLinuxCjkIndex(sansPreferred.path, bytes, locale, spec) else sansPreferred.index,
                    weight = variant?.weight ?: FontWeight.Normal,
                    style = variant?.style ?: FontStyle.Normal,
                    family = spec?.displayName ?: fileName.substringBeforeLast('.').replaceFirstChar { it.uppercase() },
                    category = HarfBuzzFontCategory.SANS,
                    scriptTags = spec?.scriptTags.orEmpty(),
                ),
            )
            usedPaths.add(sansPreferred.path)
            primaryLoaded = true
        }
    }
    if (!primaryLoaded) {
        // A minimal system may only provide a serif, mono, or CJK face.
        val categories = listOf(
            HarfBuzzFontCategory.SERIF,
            HarfBuzzFontCategory.MONOSPACE,
            HarfBuzzFontCategory.CURSIVE,
            HarfBuzzFontCategory.CJK,
        )
        for (category in categories) {
            val family = linuxFamiliesFor(category).firstOrNull { spec ->
                spec.variants.any { it.fileName in files }
            } ?: continue
            val available = availableLinuxVariants(family, files).sortedBy {
                if (it.first.style == FontStyle.Normal && it.first.weight == FontWeight.Normal) 0 else 1
            }
            var loadedPath: String? = null
            for ((variant, path) in available) {
                val bytes = read(path)?.takeIf { it.isNotEmpty() && isPlausibleFontBytes(it) } ?: continue
                eager.add(
                    HarfBuzzFontSource(
                        bytes = bytes,
                        index = if (family.cjkCollection || family.category == HarfBuzzFontCategory.CJK) {
                            resolveLinuxCjkIndex(path, bytes, locale, family)
                        } else {
                            0
                        },
                        weight = variant.weight,
                        style = variant.style,
                        family = linuxFamilyDisplayName(family, locale),
                        category = HarfBuzzFontCategory.SANS,
                        scriptTags = family.scriptTags,
                    ),
                )
                usedPaths.add(path)
                loadedPath = path
                primaryLoaded = true
                break
            }
            addFamilyLazy(family, HarfBuzzFontCategory.SANS, skipPath = loadedPath)
            if (primaryLoaded) break
        }
    }
    if (!primaryLoaded) {
        val fallback = readFirstWithPath((extraCjkPaths + linuxCjkFontPaths).distinct(), read)
        if (fallback != null && isPlausibleFontBytes(fallback.second)) {
            eager.add(linuxCjkSource(fallback.first, fallback.second, locale))
            usedPaths.add(fallback.first)
            primaryLoaded = true
        }
    }
    if (!primaryLoaded && lazy.isEmpty()) return null

    // Serif, monospace, and cursive families are loaded only when requested.
    for (category in listOf(
        HarfBuzzFontCategory.SERIF,
        HarfBuzzFontCategory.MONOSPACE,
        HarfBuzzFontCategory.CURSIVE,
    )) {
        val (family, preferred) = selectPrimaryFamily(category)
        if (family != null && availableLinuxVariants(family, files).isNotEmpty()) {
            addFamilyLazy(family, category)
        } else if (preferred != null && usedPaths.add(preferred.path)) {
            val fileName = preferred.path.substringAfterLast('/')
            lazy.add(
                lazySource(
                    path = preferred.path,
                    family = null,
                    variant = null,
                    category = category,
                    displayName = fileName.substringBeforeLast('.').replaceFirstChar { it.uppercase() },
                    index = preferred.index,
                ),
            )
        }
    }

    // CJK fallback family: first available catalog family, otherwise extra
    // paths passed by the platform loader.
    val cjkFamilies = linuxFamiliesFor(HarfBuzzFontCategory.CJK).filter { family ->
        family.variants.any { it.fileName in files }
    }
    if (cjkFamilies.isNotEmpty()) {
        for (family in cjkFamilies) addFamilyLazy(family, HarfBuzzFontCategory.CJK)
    } else {
        for (path in extraCjkPaths) {
            if (!usedPaths.add(path)) continue
            val spec = linuxVariantForFile(path.substringAfterLast('/'))?.first
            val variant = linuxVariantForFile(path.substringAfterLast('/'))?.second
            val fileName = path.substringAfterLast('/')
            lazy.add(
                lazySource(
                    path = path,
                    family = spec,
                    variant = variant,
                    category = HarfBuzzFontCategory.CJK,
                    displayName = linuxCjkFamilyName(path, spec, locale),
                    index = fallbackIndexFor(spec ?: LinuxFontFamilySpec("", "", HarfBuzzFontCategory.CJK, emptyList()), locale),
                    preferredFaceName = preferredFaceNameFor(
                        spec ?: LinuxFontFamilySpec("", "", HarfBuzzFontCategory.CJK, emptyList()),
                        fileName,
                        locale,
                    ),
                ),
            )
        }
    }

    // Script and symbol fallback families remain lazy until a glyph is needed.
    for (family in linuxFamiliesFor(HarfBuzzFontCategory.FALLBACK)) {
        addFamilyLazy(family, HarfBuzzFontCategory.FALLBACK)
    }
    for (fileName in linuxMonochromeEmojiFileNames) {
        val path = files[fileName] ?: continue
        if (!usedPaths.add(path)) continue
        val weight = if (fileName.contains("Bold", ignoreCase = true)) FontWeight.Bold else FontWeight.Normal
        lazy.add(
            LazyHarfBuzzFontSource(
                path = path,
                weight = weight,
                family = "Noto Emoji",
                category = HarfBuzzFontCategory.FALLBACK,
                scriptTags = emptySet(),
            ),
        )
    }

    val diagnostics = ArrayList<String>()
    if (eager.isEmpty()) {
        diagnostics.add("Primary system font could not be loaded; using fallback faces.")
    }
    val hasCjk = eager.any { it.category == HarfBuzzFontCategory.CJK || "Hani" in it.scriptTags } ||
        lazy.any { it.category == HarfBuzzFontCategory.CJK }
    if (!hasCjk) {
        diagnostics.add("No CJK fallback font found (install Noto Sans CJK or WenQuanYi).")
    }
    val hasMono = lazy.any { it.category == HarfBuzzFontCategory.MONOSPACE } ||
        eager.any { it.category == HarfBuzzFontCategory.MONOSPACE }
    if (!hasMono) {
        diagnostics.add("No monospace font found; FontFamily.Monospace may fall back to proportional text.")
    }
    val hasSerif = lazy.any { it.category == HarfBuzzFontCategory.SERIF } ||
        eager.any { it.category == HarfBuzzFontCategory.SERIF }
    if (!hasSerif) {
        diagnostics.add("No serif font found; FontFamily.Serif may fall back to sans.")
    }
    val hasCursive = lazy.any { it.category == HarfBuzzFontCategory.CURSIVE } ||
        eager.any { it.category == HarfBuzzFontCategory.CURSIVE }
    if (!hasCursive) {
        diagnostics.add("No cursive font found; FontFamily.Cursive may fall back to sans.")
    }
    return DesktopFontData(eager, lazySources = lazy, diagnostics = diagnostics)
}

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
    if (osName.startsWith("Linux", ignoreCase = true)) {
        return loadLinuxFontSources(emptyList(), read).map { it.bytes }
    }
    val paths = when {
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
    linuxDiscovery: LinuxFontDiscovery? = null,
    locale: String? = null,
    read: (String) -> ByteArray?,
): DesktopFontData? {
    if (osName.contains("Android", ignoreCase = true)) {
        val sources = loadAndroidFontSources(read)
        if (sources.isEmpty()) return null
        return DesktopFontData(sources)
    }
    if (osName.startsWith("Linux", ignoreCase = true)) {
        if (linuxDiscovery != null) {
            loadLinuxFontData(extraCjkPaths, linuxDiscovery, locale, read)?.let { return it }
        }
        val sources = loadLinuxFontSources(extraCjkPaths, read, locale)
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
internal fun loadDesktopColorFontPath(
    osName: String,
    windowsDirectory: String?,
    extraColorFontPath: String? = null,
    exists: (String) -> Boolean = { true },
): String? = when {
    osName.startsWith("Mac", ignoreCase = true) -> "/System/Library/Fonts/Apple Color Emoji.ttc"
    osName.startsWith("Linux", ignoreCase = true) ->
        (listOfNotNull(extraColorFontPath) + linuxColorFontPaths).firstOrNull(exists)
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
