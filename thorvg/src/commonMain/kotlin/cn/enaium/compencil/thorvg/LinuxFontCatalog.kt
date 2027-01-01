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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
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

/**
 * Metadata for one known Linux system font file.
 *
 * The catalog is intentionally filename based: Linux distributions install
 * the same upstream family files under different directories, and the
 * platform scanners turn discovered paths into a filename lookup table. The
 * actual bytes remain lazy until a style or script needs the face.
 */
internal data class LinuxFontVariant(
    val fileName: String,
    val weight: FontWeight = FontWeight.Normal,
    val style: FontStyle = FontStyle.Normal,
    val fixedIndex: Int? = null,
)

internal data class LinuxFontFamilySpec(
    val id: String,
    val displayName: String,
    val category: HarfBuzzFontCategory,
    val variants: List<LinuxFontVariant>,
    val scriptTags: Set<String> = emptySet(),
    /** Noto/Source Han CJK collections resolve their face by name and locale. */
    val cjkCollection: Boolean = false,
)

private data class WeightFile(val name: String, val weight: FontWeight)

private val weightFiles = listOf(
    WeightFile("Thin", FontWeight.Thin),
    WeightFile("ExtraLight", FontWeight.ExtraLight),
    WeightFile("Light", FontWeight.Light),
    WeightFile("Regular", FontWeight.Normal),
    WeightFile("Medium", FontWeight.Medium),
    WeightFile("SemiBold", FontWeight.SemiBold),
    WeightFile("Bold", FontWeight.Bold),
    WeightFile("ExtraBold", FontWeight.ExtraBold),
    WeightFile("Black", FontWeight.Black),
)

private fun regularWeightFiles(): List<WeightFile> = listOf(
    WeightFile("Regular", FontWeight.Normal),
    WeightFile("Bold", FontWeight.Bold),
)

private fun notoStyleVariants(prefix: String, ext: String = ".ttf"): List<LinuxFontVariant> {
    val result = ArrayList<LinuxFontVariant>(weightFiles.size * 2)
    for (entry in weightFiles) {
        val base = if (entry.name == "Regular") "$prefix-Regular$ext" else "$prefix-${entry.name}$ext"
        result.add(LinuxFontVariant(base, entry.weight, FontStyle.Normal))
        val italic = if (entry.name == "Regular") {
            "$prefix-Italic$ext"
        } else {
            "$prefix-${entry.name}Italic$ext"
        }
        result.add(LinuxFontVariant(italic, entry.weight, FontStyle.Italic))
    }
    return result
}

private fun notoMonoVariants(prefix: String, ext: String = ".ttf"): List<LinuxFontVariant> =
    weightFiles.map { entry ->
        LinuxFontVariant(
            if (entry.name == "Regular") "$prefix-Regular$ext" else "$prefix-${entry.name}$ext",
            entry.weight,
            FontStyle.Normal,
        )
    }

private fun simpleFamily(
    id: String,
    displayName: String,
    category: HarfBuzzFontCategory,
    files: List<String>,
    scriptTags: Set<String> = emptySet(),
    cjkCollection: Boolean = false,
): LinuxFontFamilySpec = LinuxFontFamilySpec(
    id = id,
    displayName = displayName,
    category = category,
    variants = files.map { LinuxFontVariant(it) },
    scriptTags = scriptTags,
    cjkCollection = cjkCollection,
)

private fun shellFiles(
    prefix: String,
    regular: String,
    bold: String,
    italic: String,
    boldItalic: String,
): List<LinuxFontVariant> = listOf(
    LinuxFontVariant(regular, FontWeight.Normal, FontStyle.Normal),
    LinuxFontVariant(bold, FontWeight.Bold, FontStyle.Normal),
    LinuxFontVariant(italic, FontWeight.Normal, FontStyle.Italic),
    LinuxFontVariant(boldItalic, FontWeight.Bold, FontStyle.Italic),
)

private fun notoScriptFamily(
    scriptName: String,
    stem: String,
    scriptTag: String,
): LinuxFontFamilySpec = LinuxFontFamilySpec(
    id = "noto-$stem",
    displayName = "Noto Sans $scriptName",
    category = HarfBuzzFontCategory.FALLBACK,
    variants = regularWeightFiles().map { entry ->
        LinuxFontVariant(
            if (entry.name == "Regular") "$stem-Regular.ttf" else "$stem-Bold.ttf",
            entry.weight,
            FontStyle.Normal,
        )
    },
    scriptTags = setOf(scriptTag),
)

private fun cjkCollectionFamily(
    id: String,
    displayName: String,
    stem: String,
    weights: List<WeightFile>,
): LinuxFontFamilySpec = LinuxFontFamilySpec(
    id = id,
    displayName = displayName,
    category = HarfBuzzFontCategory.CJK,
    variants = weights.map { entry ->
        LinuxFontVariant(
            if (entry.name == "Regular") "$stem-Regular.ttc" else "$stem-${entry.name}.ttc",
            entry.weight,
            FontStyle.Normal,
        )
    },
    scriptTags = setOf("Hani", "Hira", "Kana", "Hang", "Bopo", "Yiii"),
    cjkCollection = true,
)

private val cjkSansWeights = listOf(
    WeightFile("Thin", FontWeight.Thin),
    WeightFile("Light", FontWeight.Light),
    WeightFile("Regular", FontWeight.Normal),
    WeightFile("Medium", FontWeight.Medium),
    WeightFile("Bold", FontWeight.Bold),
    WeightFile("Black", FontWeight.Black),
)

private val cjkSerifWeights = listOf(
    WeightFile("Light", FontWeight.Light),
    WeightFile("Regular", FontWeight.Normal),
    WeightFile("Medium", FontWeight.Medium),
    WeightFile("Bold", FontWeight.Bold),
    WeightFile("Black", FontWeight.Black),
)

private val cjkTagSet = setOf("Hani", "Hira", "Kana", "Hang", "Bopo", "Yiii")

/**
 * Ordered Linux font families. Preferred fontconfig matches override this
 * order; the list is the deterministic fallback for systems without
 * fontconfig or when a preferred family is absent.
 */
internal val linuxFontFamilies: List<LinuxFontFamilySpec> = buildList {
    // Sans-serif primary families.
    add(
        LinuxFontFamilySpec(
            id = "noto-sans",
            displayName = "Noto Sans",
            category = HarfBuzzFontCategory.SANS,
            variants = notoStyleVariants("NotoSans"),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "dejavu-sans",
            displayName = "DejaVu Sans",
            category = HarfBuzzFontCategory.SANS,
            variants = listOf(
                LinuxFontVariant("DejaVuSans.ttf"),
                LinuxFontVariant("DejaVuSans-Bold.ttf", FontWeight.Bold),
                LinuxFontVariant("DejaVuSans-Oblique.ttf", style = FontStyle.Italic),
                LinuxFontVariant("DejaVuSans-BoldOblique.ttf", FontWeight.Bold, FontStyle.Italic),
                LinuxFontVariant("DejaVuSans-ExtraLight.ttf", FontWeight.ExtraLight),
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "liberation-sans",
            displayName = "Liberation Sans",
            category = HarfBuzzFontCategory.SANS,
            variants = shellFiles(
                "liberation-sans",
                "LiberationSans-Regular.ttf",
                "LiberationSans-Bold.ttf",
                "LiberationSans-Italic.ttf",
                "LiberationSans-BoldItalic.ttf",
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "cantarell",
            displayName = "Cantarell",
            category = HarfBuzzFontCategory.SANS,
            variants = shellFiles(
                "cantarell",
                "Cantarell-Regular.otf",
                "Cantarell-Bold.otf",
                "Cantarell-Italic.otf",
                "Cantarell-BoldItalic.otf",
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "ubuntu",
            displayName = "Ubuntu",
            category = HarfBuzzFontCategory.SANS,
            variants = listOf(
                LinuxFontVariant("Ubuntu-R.ttf"),
                LinuxFontVariant("Ubuntu-B.ttf", FontWeight.Bold),
                LinuxFontVariant("Ubuntu-I.ttf", style = FontStyle.Italic),
                LinuxFontVariant("Ubuntu-BI.ttf", FontWeight.Bold, FontStyle.Italic),
                LinuxFontVariant("Ubuntu-L.ttf", FontWeight.Light),
                LinuxFontVariant("Ubuntu-LI.ttf", FontWeight.Light, FontStyle.Italic),
                LinuxFontVariant("Ubuntu-M.ttf", FontWeight.Medium),
                LinuxFontVariant("Ubuntu-MI.ttf", FontWeight.Medium, FontStyle.Italic),
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "adwaita",
            displayName = "Adwaita Sans",
            category = HarfBuzzFontCategory.SANS,
            variants = shellFiles(
                "adwaita",
                "AdwaitaSans-Regular.ttf",
                "AdwaitaSans-Bold.ttf",
                "AdwaitaSans-Italic.ttf",
                "AdwaitaSans-BoldItalic.ttf",
            ),
        ),
    )

    // Serif families.
    add(
        LinuxFontFamilySpec(
            id = "noto-serif",
            displayName = "Noto Serif",
            category = HarfBuzzFontCategory.SERIF,
            variants = notoStyleVariants("NotoSerif"),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "dejavu-serif",
            displayName = "DejaVu Serif",
            category = HarfBuzzFontCategory.SERIF,
            variants = shellFiles(
                "dejavu-serif",
                "DejaVuSerif.ttf",
                "DejaVuSerif-Bold.ttf",
                "DejaVuSerif-Italic.ttf",
                "DejaVuSerif-BoldItalic.ttf",
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "liberation-serif",
            displayName = "Liberation Serif",
            category = HarfBuzzFontCategory.SERIF,
            variants = shellFiles(
                "liberation-serif",
                "LiberationSerif-Regular.ttf",
                "LiberationSerif-Bold.ttf",
                "LiberationSerif-Italic.ttf",
                "LiberationSerif-BoldItalic.ttf",
            ),
        ),
    )

    // Monospace families.
    add(
        LinuxFontFamilySpec(
            id = "noto-sans-mono",
            displayName = "Noto Sans Mono",
            category = HarfBuzzFontCategory.MONOSPACE,
            variants = notoMonoVariants("NotoSansMono"),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "dejavu-sans-mono",
            displayName = "DejaVu Sans Mono",
            category = HarfBuzzFontCategory.MONOSPACE,
            variants = listOf(
                LinuxFontVariant("DejaVuSansMono.ttf"),
                LinuxFontVariant("DejaVuSansMono-Bold.ttf", FontWeight.Bold),
                LinuxFontVariant("DejaVuSansMono-Oblique.ttf", style = FontStyle.Italic),
                LinuxFontVariant("DejaVuSansMono-BoldOblique.ttf", FontWeight.Bold, FontStyle.Italic),
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "liberation-mono",
            displayName = "Liberation Mono",
            category = HarfBuzzFontCategory.MONOSPACE,
            variants = shellFiles(
                "liberation-mono",
                "LiberationMono-Regular.ttf",
                "LiberationMono-Bold.ttf",
                "LiberationMono-Italic.ttf",
                "LiberationMono-BoldItalic.ttf",
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "ubuntu-mono",
            displayName = "Ubuntu Mono",
            category = HarfBuzzFontCategory.MONOSPACE,
            variants = shellFiles(
                "ubuntu-mono",
                "UbuntuMono-R.ttf",
                "UbuntuMono-B.ttf",
                "UbuntuMono-I.ttf",
                "UbuntuMono-BI.ttf",
            ),
        ),
    )

    // Cursive families.
    add(
        LinuxFontFamilySpec(
            id = "z003",
            displayName = "Z003",
            category = HarfBuzzFontCategory.CURSIVE,
            variants = listOf(
                LinuxFontVariant("Z003-MediumItalic.otf", style = FontStyle.Italic),
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "urw-chancery",
            displayName = "URW Chancery L",
            category = HarfBuzzFontCategory.CURSIVE,
            variants = listOf(
                LinuxFontVariant("URWChanceryL-MediItal.ttf", style = FontStyle.Italic),
                LinuxFontVariant("URWChanceryL-MediItal.otf", style = FontStyle.Italic),
            ),
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "comic-neue",
            displayName = "Comic Neue",
            category = HarfBuzzFontCategory.CURSIVE,
            variants = shellFiles(
                "comic-neue",
                "ComicNeue-Regular.ttf",
                "ComicNeue-Bold.ttf",
                "ComicNeue-Italic.ttf",
                "ComicNeue-BoldItalic.ttf",
            ),
        ),
    )

    // CJK fallback families, ordered by preference and coverage.
    add(
        LinuxFontFamilySpec(
            id = "noto-sans-cjk",
            displayName = "Noto Sans CJK",
            category = HarfBuzzFontCategory.CJK,
            variants = cjkSansWeights.map { entry ->
                val file = if (entry.name == "Regular") "NotoSansCJK-Regular.ttc" else "NotoSansCJK-${entry.name}.ttc"
                LinuxFontVariant(file, entry.weight, FontStyle.Normal)
            } + LinuxFontVariant("NotoSansCJK-VF.otf.ttc"),
            scriptTags = cjkTagSet,
            cjkCollection = true,
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "noto-sans-sc",
            displayName = "Noto Sans SC",
            category = HarfBuzzFontCategory.CJK,
            variants = listOf(
                LinuxFontVariant("NotoSansSC-Regular.otf"),
                LinuxFontVariant("NotoSansSC-Bold.otf", FontWeight.Bold),
                LinuxFontVariant("NotoSansSC-Black.otf", FontWeight.Black),
                LinuxFontVariant("NotoSansSC-Light.otf", FontWeight.Light),
                LinuxFontVariant("NotoSansSC-Medium.otf", FontWeight.Medium),
            ),
            scriptTags = cjkTagSet,
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "source-han-sans",
            displayName = "Source Han Sans SC",
            category = HarfBuzzFontCategory.CJK,
            variants = listOf(
                LinuxFontVariant("SourceHanSansSC-Regular.otf"),
                LinuxFontVariant("SourceHanSansCN-Regular.otf"),
                LinuxFontVariant("SourceHanSansSC-Bold.otf", FontWeight.Bold),
                LinuxFontVariant("SourceHanSansCN-Bold.otf", FontWeight.Bold),
            ),
            scriptTags = cjkTagSet,
        ),
    )
    add(
        LinuxFontFamilySpec(
            id = "noto-sans-cjk-sc",
            displayName = "Noto Sans CJK SC",
            category = HarfBuzzFontCategory.CJK,
            variants = listOf(
                LinuxFontVariant("NotoSansCJKsc-Regular.otf"),
                LinuxFontVariant("NotoSansCJKsc-Bold.otf", FontWeight.Bold),
            ),
            scriptTags = cjkTagSet,
        ),
    )
    add(cjkCollectionFamily("noto-serif-cjk", "Noto Serif CJK", "NotoSerifCJK", cjkSerifWeights))
    add(
        LinuxFontFamilySpec(
            id = "noto-serif-cjk-sc",
            displayName = "Noto Serif CJK SC",
            category = HarfBuzzFontCategory.CJK,
            variants = listOf(
                LinuxFontVariant("NotoSerifCJKsc-Regular.otf"),
                LinuxFontVariant("NotoSerifCJKsc-Bold.otf", FontWeight.Bold),
            ),
            scriptTags = cjkTagSet,
        ),
    )
    add(
        simpleFamily(
            "wqy-zenhei",
            "WenQuanYi Zen Hei",
            HarfBuzzFontCategory.CJK,
            listOf("wqy-zenhei.ttc"),
            scriptTags = cjkTagSet,
        ),
    )
    add(
        simpleFamily(
            "wqy-microhei",
            "WenQuanYi Micro Hei",
            HarfBuzzFontCategory.CJK,
            listOf("wqy-microhei.ttc"),
            scriptTags = cjkTagSet,
        ),
    )
    add(
        simpleFamily(
            "droid-sans-fallback",
            "Droid Sans Fallback",
            HarfBuzzFontCategory.CJK,
            listOf("DroidSansFallbackFull.ttf", "DroidSansFallback.ttf"),
            scriptTags = cjkTagSet,
        ),
    )

    // Script-level fallbacks, loaded only when a codepoint needs them.
    add(notoScriptFamily("Arabic", "NotoSansArabic", "Arab"))
    add(notoScriptFamily("Arabic UI", "NotoSansArabicUI", "Arab"))
    add(notoScriptFamily("Hebrew", "NotoSansHebrew", "Hebr"))
    add(notoScriptFamily("Devanagari", "NotoSansDevanagari", "Deva"))
    add(notoScriptFamily("Devanagari UI", "NotoSansDevanagariUI", "Deva"))
    add(notoScriptFamily("Bengali", "NotoSansBengali", "Beng"))
    add(notoScriptFamily("Gurmukhi", "NotoSansGurmukhi", "Guru"))
    add(notoScriptFamily("Gujarati", "NotoSansGujarati", "Gujr"))
    add(notoScriptFamily("Oriya", "NotoSansOriya", "Orya"))
    add(notoScriptFamily("Tamil", "NotoSansTamil", "Taml"))
    add(notoScriptFamily("Telugu", "NotoSansTelugu", "Telu"))
    add(notoScriptFamily("Kannada", "NotoSansKannada", "Knda"))
    add(notoScriptFamily("Malayalam", "NotoSansMalayalam", "Mlym"))
    add(notoScriptFamily("Sinhala", "NotoSansSinhala", "Sinh"))
    add(notoScriptFamily("Thai", "NotoSansThai", "Thai"))
    add(notoScriptFamily("Lao", "NotoSansLao", "Laoo"))
    add(notoScriptFamily("Tibetan", "NotoSansTibetan", "Tibt"))
    add(notoScriptFamily("Myanmar", "NotoSansMyanmar", "Mymr"))
    add(notoScriptFamily("Khmer", "NotoSansKhmer", "Khmr"))
    add(notoScriptFamily("Georgian", "NotoSansGeorgian", "Geor"))
    add(notoScriptFamily("Armenian", "NotoSansArmenian", "Armn"))
    add(notoScriptFamily("Ethiopic", "NotoSansEthiopic", "Ethi"))
    add(notoScriptFamily("Mongolian", "NotoSansMongolian", "Mong"))
    add(notoScriptFamily("Thaana", "NotoSansThaana", "Thaa"))
    add(notoScriptFamily("Syriac", "NotoSansSyriac", "Syrc"))
    add(notoScriptFamily("NKo", "NotoSansNKo", "Nkoo"))
    add(notoScriptFamily("Adlam", "NotoSansAdlam", "Adlm"))
    add(notoScriptFamily("Cherokee", "NotoSansCherokee", "Cher"))
    add(notoScriptFamily("Canadian Aboriginal", "NotoSansCanadianAboriginal", "Cans"))
    add(notoScriptFamily("Tifinagh", "NotoSansTifinagh", "Tfng"))

    // Broad symbols/math faces are the last-resort fallback.
    add(
        simpleFamily(
            "noto-symbols",
            "Noto Sans Symbols",
            HarfBuzzFontCategory.FALLBACK,
            listOf("NotoSansSymbols-Regular.ttf"),
        ),
    )
    add(
        simpleFamily(
            "noto-symbols2",
            "Noto Sans Symbols 2",
            HarfBuzzFontCategory.FALLBACK,
            listOf("NotoSansSymbols2-Regular.ttf"),
        ),
    )
    add(
        simpleFamily(
            "noto-math",
            "Noto Sans Math",
            HarfBuzzFontCategory.FALLBACK,
            listOf("NotoSansMath-Regular.ttf"),
        ),
    )
}

internal val linuxKnownFontFileNames: Set<String> by lazy {
    buildSet {
        for (family in linuxFontFamilies) {
            for (variant in family.variants) add(variant.fileName)
        }
        addAll(linuxCjkFontFileNames)
        addAll(linuxColorFontFileNames)
        addAll(linuxMonochromeEmojiFileNames)
    }
}

private val linuxVariantIndex: Map<String, Pair<LinuxFontFamilySpec, LinuxFontVariant>> by lazy {
    buildMap {
        for (family in linuxFontFamilies) {
            for (variant in family.variants) {
                if (variant.fileName !in this) put(variant.fileName, family to variant)
            }
        }
    }
}

internal fun linuxVariantForFile(fileName: String): Pair<LinuxFontFamilySpec, LinuxFontVariant>? =
    linuxVariantIndex[fileName]

internal fun linuxFamiliesFor(category: HarfBuzzFontCategory): List<LinuxFontFamilySpec> =
    linuxFontFamilies.filter { it.category == category }

/** Returns the preferred Noto CJK face index for the current locale. */
internal fun linuxCjkRegion(locale: String?): String {
    val normalized = locale.orEmpty().lowercase().replace('_', '-')
    val language = normalized.substringBefore('-')
    val subtag = normalized.substringAfter('-', "")
    return when (language) {
        "ja" -> "JP"
        "ko" -> "KR"
        "zh" -> when {
            subtag.contains("tw") || subtag.contains("hant") -> "TC"
            subtag.contains("hk") || subtag.contains("mo") -> "HK"
            else -> "SC"
        }
        else -> "SC"
    }
}
