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

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontVariation
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextGlyphRun
import cn.enaium.compencil.graphics.text.TextCluster
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLayoutMetadata
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.harfbuzz.HarfBuzz
import cn.enaium.harfbuzz.HbBlob
import cn.enaium.harfbuzz.HbBuffer
import cn.enaium.harfbuzz.HbColor
import cn.enaium.harfbuzz.HbDirection
import cn.enaium.harfbuzz.HbFace
import cn.enaium.harfbuzz.HbFont
import cn.enaium.harfbuzz.HbGlyphExtents
import cn.enaium.harfbuzz.HbOtVarAxis
import cn.enaium.harfbuzz.HbPaintOp
import cn.enaium.harfbuzz.HbPathCommand
import cn.enaium.harfbuzz.HbUnicode
import cn.enaium.harfbuzz.HbVariation
import cn.enaium.harfbuzz.drawPath
import cn.enaium.harfbuzz.hasColorPaint
import cn.enaium.harfbuzz.hasColorSvg
import cn.enaium.harfbuzz.otColorHasPng
import cn.enaium.harfbuzz.otVarAxes
import cn.enaium.harfbuzz.paintGlyph
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.TimeSource

internal fun normalizeLanguageTag(locale: String?): String? {
    if (locale.isNullOrBlank()) return null
    val cleaned = locale
        .substringBefore('.')
        .substringBefore('@')
        .trim()
        .replace('_', '-')
        .trim('-')
    if (cleaned.isEmpty()) return null
    return cleaned
}

/**
 * HarfBuzz-shaped text with HarfBuzz outline extraction and an explicit
 * fallback face chain. The local `cn.enaium.harfbuzz:harfbuzz-kmp` binding
 * supplies shaping and glyph outlines on the JVM without a JVM-side shaping
 * or TrueType outline reimplementation.
 */
class HarfBuzzTextEngine private constructor(
    private val fontSources: List<HarfBuzzFontSource>,
    private val italicSource: HarfBuzzFontSource?,
    private val monospaceSource: HarfBuzzFontSource?,
    private val colorFontPath: String?,
    private val lazyFontSources: List<LazyHarfBuzzFontSource>,
    private val language: String?,
    private val diagnostics: List<String>,
) : TextEngine, AutoCloseable {

    /** Human-readable missing-font and fallback diagnostics collected at load time. */
    val fontDiagnostics: List<String> get() = diagnostics

    constructor(
        primaryFont: ByteArray,
        fallbackFonts: List<ByteArray> = emptyList(),
        colorFontPath: String? = null,
        italicFont: ByteArray? = null,
        monospaceFont: ByteArray? = null,
    ) : this(
        buildList {
            add(HarfBuzzFontSource(primaryFont))
            fallbackFonts.forEach { add(HarfBuzzFontSource(it)) }
        },
        italicFont?.let { HarfBuzzFontSource(it, style = FontStyle.Italic) },
        monospaceFont?.let { HarfBuzzFontSource(it, family = "monospace") },
        colorFontPath,
        emptyList(),
        null,
        emptyList(),
    )

    internal constructor(
        sources: List<HarfBuzzFontSource>,
        colorFontPath: String? = null,
        italicSource: HarfBuzzFontSource? = null,
        monospaceSource: HarfBuzzFontSource? = null,
        lazySources: List<LazyHarfBuzzFontSource> = emptyList(),
        language: String? = null,
        diagnostics: List<String> = emptyList(),
    ) : this(
        sources,
        italicSource,
        monospaceSource,
        colorFontPath,
        lazySources,
        normalizeLanguageTag(language),
        diagnostics,
    )

    internal val shapingLanguage: String? get() = language

    internal val primaryFamilyName: String? get() = fontSources.firstOrNull()?.family?.ifEmpty { null }

    private data class FaceConfigKey(
        val scale: Int,
        val ppem: Int,
        val weight: Int,
        val opticalSize: Float,
        val settings: FontVariation.Settings?,
        val bold: Float,
        val slant: Float,
    )

    private class Face(
        val blob: HbBlob,
        val face: HbFace,
        val font: HbFont,
        val outlineFont: HbFont,
        val outline: GlyphPaths,
        val isColor: Boolean,
        val name: String,
        val family: String,
        val weight: FontWeight,
        val style: FontStyle,
        val category: HarfBuzzFontCategory = HarfBuzzFontCategory.DEFAULT,
        val scriptTags: Set<String> = emptySet(),
        val order: Int = 0,
        sourceWeightAxisValues: Map<Int, Float> = emptyMap(),
        parent: Face? = null,
        val isVariant: Boolean = false,
    ) : AutoCloseable {
        private val variationAxes: List<HbOtVarAxis> =
            parent?.variationAxes ?: runCatching { face.otVarAxes() }.getOrDefault(emptyList())
        val weightAxis: HbOtVarAxis? = parent?.weightAxis ?: variationAxes.firstOrNull { it.tagString == "wght" }
        val opticalSizeAxis: HbOtVarAxis? = parent?.opticalSizeAxis ?: variationAxes.firstOrNull { it.tagString == "opsz" }
        val weightAxisValues: Map<Int, Float> = sourceWeightAxisValues
        val variants = if (isVariant) null else HashMap<FaceConfigKey, Face>(4)

        fun weightAxisValue(weight: Int): Float {
            if (weightAxisValues.isEmpty()) return weight.toFloat()
            weightAxisValues[weight]?.let { return it }
            return weightAxisValues.minByOrNull { abs(it.key - weight) }?.value ?: weight.toFloat()
        }
        var ascent: Float = 0f
        var descent: Float = 0f
        var lineGap: Float = 0f
        private val asciiCoverage = ByteArray(128)
        private val otherCoverage = HashMap<Int, Boolean>()
        private var lastCoveredText: String? = null
        private var lastCoveredResult = false
        private var lastCoveredSimple = false

        fun hasGlyph(cp: Int): Boolean {
            if (cp < 128) {
                val state = asciiCoverage[cp].toInt()
                if (state != 0) return state == 1
                val covered = font.glyph(cp)?.let { it != 0 } == true
                asciiCoverage[cp] = if (covered) 1 else 2
                return covered
            }
            val cached = otherCoverage[cp]
            if (cached != null) return cached
            val covered = font.glyph(cp)?.let { it != 0 } == true
            otherCoverage[cp] = covered
            return covered
        }

        fun covers(codepoints: IntArray): Boolean = codepoints.all(::hasGlyph)

        fun covers(text: String): Boolean {
            if (text === lastCoveredText) return lastCoveredResult
            var index = 0
            var simple = true
            while (index < text.length) {
                val first = text[index].code
                if (first < 128 && (index + 1 >= text.length || text[index + 1].code !in 0xDC00..0xDFFF)) {
                    if (first < 0x20 || first > 0x7E) simple = false
                    var state = asciiCoverage[first].toInt()
                    if (state == 0) {
                        val covered = font.glyph(first)?.let { it != 0 } == true
                        state = if (covered) 1 else 2
                        asciiCoverage[first] = state.toByte()
                    }
                    if (state == 2) {
                        lastCoveredText = text
                        lastCoveredResult = false
                        lastCoveredSimple = false
                        return false
                    }
                    index++
                    continue
                }
                simple = false
                val cp = if (first in 0xD800..0xDBFF && index + 1 < text.length) {
                    val second = text[index + 1].code
                    if (second in 0xDC00..0xDFFF) {
                        0x10000 + ((first - 0xD800) shl 10) + (second - 0xDC00)
                    } else {
                        first
                    }
                } else {
                    first
                }
                if (!hasGlyph(cp)) {
                    lastCoveredText = text
                    lastCoveredResult = false
                    lastCoveredSimple = false
                    return false
                }
                index += if (cp > 0xFFFF) 2 else 1
            }
            lastCoveredText = text
            lastCoveredResult = true
            lastCoveredSimple = simple
            return true
        }

        fun supportsSimpleAscii(text: String): Boolean {
            if (text === lastCoveredText) return lastCoveredResult && lastCoveredSimple
            for (index in text.indices) {
                val code = text[index].code
                if (code < 0x20 || code > 0x7E) return false
                var state = asciiCoverage[code].toInt()
                if (state == 0) {
                    val covered = font.glyph(code)?.let { it != 0 } == true
                    state = if (covered) 1 else 2
                    asciiCoverage[code] = state.toByte()
                }
                if (state == 2) return false
            }
            return true
        }

        override fun close() {
            if (isVariant) {
                outlineFont.close()
                font.close()
                return
            }
            variants?.values?.forEach { it.close() }
            variants?.clear()
            outlineFont.close()
            font.close()
            face.close()
            blob.close()
        }
    }

    private fun createFaceFromBlob(
        blob: HbBlob,
        name: String,
        family: String,
        weight: FontWeight,
        style: FontStyle,
        index: Int = 0,
        weightAxisValues: Map<Int, Float> = emptyMap(),
        category: HarfBuzzFontCategory = HarfBuzzFontCategory.DEFAULT,
        scriptTags: Set<String> = emptySet(),
        order: Int = 0,
        forceColor: Boolean = false,
    ): Face {
        var face: HbFace? = null
        var font: HbFont? = null
        var outlineFont: HbFont? = null
        try {
            val createdFace = HbFace.create(blob, index)
            face = createdFace
            if (createdFace.upem <= 0 || createdFace.glyphCount <= 0) {
                throw IllegalArgumentException("Invalid font face at index $index")
            }
            val createdFont = HbFont.create(createdFace)
            font = createdFont
            val createdOutline = HbFont.create(createdFace).apply {
                setScale(createdFace.upem, createdFace.upem)
                setPpem(createdFace.upem, createdFace.upem)
            }
            outlineFont = createdOutline
            val color = forceColor || createdFace.hasColorPaint() || createdFace.hasColorSvg() || createdFace.otColorHasPng()
            return Face(
                blob = blob,
                face = createdFace,
                font = createdFont,
                outlineFont = createdOutline,
                outline = GlyphPaths(createdOutline, isColor = color),
                isColor = color,
                name = name,
                family = family,
                weight = weight,
                style = style,
                category = category,
                scriptTags = scriptTags,
                order = order,
                sourceWeightAxisValues = weightAxisValues,
            )
        } catch (error: Throwable) {
            outlineFont?.close()
            font?.close()
            face?.close()
            blob.close()
            throw error
        }
    }

    private fun createFace(
        bytes: ByteArray,
        name: String,
        family: String,
        weight: FontWeight,
        style: FontStyle,
        index: Int = 0,
        weightAxisValues: Map<Int, Float> = emptyMap(),
        category: HarfBuzzFontCategory = HarfBuzzFontCategory.DEFAULT,
        scriptTags: Set<String> = emptySet(),
        order: Int = 0,
    ): Face = createFaceFromBlob(
        blob = HbBlob.fromBytes(bytes),
        name = name,
        family = family,
        weight = weight,
        style = style,
        index = index,
        weightAxisValues = weightAxisValues,
        category = category,
        scriptTags = scriptTags,
        order = order,
    )

    private val faces = fontSources.mapIndexed { index, source ->
        try {
            createFace(
                bytes = source.bytes,
                name = if (index == 0) "primary" else "fallback-$index",
                family = source.family,
                weight = source.weight,
                style = source.style,
                index = source.index,
                weightAxisValues = source.weightAxisValues,
                category = source.category,
                scriptTags = source.scriptTags,
                order = index,
            )
        } catch (_: Exception) {
            null
        }
    }.filterNotNull()
    private val italicFace: Face? = italicSource?.let {
        runCatching {
            createFace(it.bytes, "italic", it.family, it.weight, it.style, it.index, it.weightAxisValues)
        }.getOrNull()
    }
    private val monospaceFace: Face? = monospaceSource?.let {
        runCatching {
            createFace(
                it.bytes,
                "monospace",
                it.family.ifEmpty { "monospace" },
                it.weight,
                it.style,
                it.index,
                it.weightAxisValues,
            )
        }.getOrNull()
    }
    private val structured = fontSources.any { it.category != HarfBuzzFontCategory.DEFAULT } ||
        lazyFontSources.isNotEmpty()
    private val lazyFaces = HashMap<String, Face?>()
    private val registryFaces = HashMap<String, Face>()
    private val dynamicFaces = HashMap<String, Face>()
    private var colorFace: Face? = null
    private var colorFaceLoaded = false
    private val cache = LinkedHashMap<TextMeasureRequest, TextLayout>()
    private val shapeCache = LinkedHashMap<ShapeCacheKey, ShapedLine>()
    private val orderedFacesCache = LinkedHashMap<OrderedFacesKey, List<Face>>()
    private val variationCache = HashMap<String, HbVariation?>()
    private val scriptTagCache = HashMap<Int, String>()

    private data class OrderedFacesKey(
        val family: FontFamily?,
        val weight: FontWeight,
        val style: FontStyle,
    )
    private var cachedLayoutPixels = 0L
    private var registryGeneration: Long = -1L
    private var closed = false

    private fun syncRegistry() {
        val generation = ThorVgFontRegistry.generation
        if (generation == registryGeneration) return
        registryGeneration = generation
        cache.clear()
        cachedLayoutPixels = 0L
        shapeCache.clear()
        registryFaces.values.forEach { it.close() }
        registryFaces.clear()
        dynamicFaces.values.forEach { it.close() }
        dynamicFaces.clear()
        orderedFacesCache.clear()
    }

    private fun colorFace(): Face? {
        if (colorFaceLoaded) return colorFace
        colorFaceLoaded = true
        val path = colorFontPath ?: return null
        colorFace = try {
            createFaceFromBlob(
                blob = HbBlob.fromFile(path),
                name = "color-emoji",
                family = "emoji",
                weight = FontWeight.Normal,
                style = FontStyle.Normal,
                order = -1,
                forceColor = true,
            )
        } catch (_: Exception) {
            null
        }
        return colorFace
    }

    private fun ensureFace(candidate: ThorVgFontRegistry.FontCandidate): Face? {
        val registered = candidate.face
        if (registered != null) {
            val bytes = candidate.data ?: registered.data
            if (bytes.isEmpty()) return null
            // Hashing the font bytes on every lookup made each shaped line scan
            // multi-megabyte system fonts. The registry generation changes when
            // data for a name is replaced, so name/weight/style/size suffices.
            val key = "${registered.name}|${registered.weight.value}|${registered.style.name}|${bytes.size}|$registryGeneration"
            registryFaces[key]?.let { return it }
            val created = try {
                createFace(bytes, registered.name, registered.family, registered.weight, registered.style)
            } catch (_: Exception) {
                return null
            }
            registryFaces[key] = created
            return created
        }
        val bytes = candidate.data ?: return null
        if (bytes.isEmpty()) return null
        val key = "${candidate.name}-${candidate.weight.value}-${candidate.style.name}-${bytes.size}-$registryGeneration"
        dynamicFaces[key]?.let { return it }
        val created = try {
            createFace(bytes, candidate.name, candidate.name, candidate.weight, candidate.style)
        } catch (_: Exception) {
            return null
        }
        dynamicFaces[key] = created
        return created
    }

    private fun matchScore(
        weight: FontWeight,
        fontStyle: FontStyle,
        requestedWeight: FontWeight,
        requestedStyle: FontStyle,
    ): Int {
        val stylePenalty = when {
            fontStyle == requestedStyle -> 0
            requestedStyle == FontStyle.Italic && fontStyle == FontStyle.Normal -> 1
            else -> 2
        }
        return stylePenalty * 1000 + abs(weight.value - requestedWeight.value)
    }

    private fun matchScore(face: Face, style: TextStyle): Int =
        matchScore(face.weight, face.style, style.fontWeight, style.fontStyle)

    private fun matchScore(source: LazyHarfBuzzFontSource, style: TextStyle): Int =
        matchScore(source.weight, source.style, style.fontWeight, style.fontStyle)

    private fun familyCategory(family: FontFamily?): HarfBuzzFontCategory = when (family) {
        FontFamily.Serif -> HarfBuzzFontCategory.SERIF
        FontFamily.Monospace -> HarfBuzzFontCategory.MONOSPACE
        FontFamily.Cursive -> HarfBuzzFontCategory.CURSIVE
        else -> HarfBuzzFontCategory.SANS
    }

    private fun lazyKey(source: LazyHarfBuzzFontSource): String =
        "${source.path}|${source.index}|${source.weight.value}|${source.style.name}|" +
            "${source.category.name}|${source.preferredFaceName.orEmpty()}"

    private fun materializeLazy(
        source: LazyHarfBuzzFontSource,
        order: Int,
        preferredFaceOverride: String? = null,
    ): Face? {
        val key = lazyKey(source) + "|" + preferredFaceOverride.orEmpty()
        if (lazyFaces.containsKey(key)) return lazyFaces[key]
        val created = try {
            val blob = HbBlob.fromFile(source.path)
            try {
                val faceName = preferredFaceOverride ?: source.preferredFaceName
                val fallbackIndex = if (
                    preferredFaceOverride != null && preferredFaceOverride.startsWith("Mono CJK ") &&
                    source.preferredFaceName?.startsWith("CJK ") == true
                ) {
                    source.index + 5
                } else {
                    source.index
                }
                val index = faceName?.let { name ->
                    resolveFaceIndexByName(blob.toByteArray(), name, fallbackIndex)
                } ?: fallbackIndex
                createFaceFromBlob(
                    blob = blob,
                    name = source.family.ifEmpty { source.path.substringAfterLast('/') },
                    family = source.family,
                    weight = source.weight,
                    style = source.style,
                    index = index,
                    category = source.category,
                    scriptTags = source.scriptTags,
                    order = order,
                )
            } catch (error: Throwable) {
                blob.close()
                throw error
            }
        } catch (_: Exception) {
            null
        }
        lazyFaces[key] = created
        return created
    }

    private fun scriptTagOf(cp: Int): String {
        if (cp in 'A'.code..'Z'.code || cp in 'a'.code..'z'.code || cp in '0'.code..'9'.code) return "Latn"
        val cached = scriptTagCache[cp]
        if (cached != null) return cached
        val tag = runCatching { HbUnicode.scriptTag(cp) }.getOrDefault("Zyyy")
        if (scriptTagCache.size >= 4096) scriptTagCache.clear()
        scriptTagCache[cp] = tag
        return tag
    }

    private fun isEmojiCluster(codepoints: IntArray): Boolean {
        if (codepoints.any { it == 0xFE0E }) return false
        return codepoints.any { cp ->
            cp == 0xFE0F || cp == 0x200D || cp == 0x20E3 ||
                cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF ||
                cp in 0x2300..0x23FF || cp in 0x2B00..0x2BFF ||
                cp in 0x1F1E6..0x1F1FF || cp in 0x1F3FB..0x1F3FF ||
                cp in 0xE0020..0xE007F
        }
    }

    private fun isClusterIgnorable(cp: Int): Boolean =
        cp == 0x200D || cp in 0xFE00..0xFE0F || cp in 0xE0020..0xE007F ||
            cp == 0x20E3 || cp in 0x1F3FB..0x1F3FF

    private fun Face.coversCluster(codepoints: IntArray): Boolean {
        var checked = false
        for (cp in codepoints) {
            if (isClusterIgnorable(cp)) continue
            checked = true
            if (!hasGlyph(cp)) return false
        }
        return checked || codepoints.any { hasGlyph(it) }
    }

    private fun ensureLazyFaceForCodepoints(
        codepoints: IntArray,
        style: TextStyle,
        scriptHint: String? = null,
    ): Face? {
        if (lazyFontSources.isEmpty()) return null
        val significant = codepoints.filterNot(::isClusterIgnorable)
        val tags = significant.map(::scriptTagOf)
            .filter { it.isNotEmpty() && it != "Zyyy" && it != "Zinh" && it != "Zsye" }
            .toMutableSet()
        if (tags.isEmpty() && !scriptHint.isNullOrEmpty() &&
            scriptHint != "Zyyy" && scriptHint != "Zinh" && scriptHint != "Zsye"
        ) {
            tags.add(scriptHint)
        }
        val candidates = lazyFontSources.withIndex().filter {
            it.value.category == HarfBuzzFontCategory.CJK || it.value.category == HarfBuzzFontCategory.FALLBACK
        }
        val matching = if (tags.isEmpty()) {
            candidates.filter { it.value.scriptTags.isEmpty() }
        } else {
            candidates.filter { entry -> entry.value.scriptTags.any { it in tags } }
        }
        val generic = if (tags.isEmpty()) emptyList() else {
            candidates.filter { it.value.scriptTags.isEmpty() }
        }
        val emojiCluster = isEmojiCluster(codepoints)
        // CJK punctuation has Common script; keep CJK as a last resort for
        // non-emoji clusters while avoiding a 19 MB load for missing emoji.
        val cjkFallback = if (tags.isEmpty() && !emojiCluster) {
            candidates.filter { it.value.category == HarfBuzzFontCategory.CJK }
        } else {
            emptyList()
        }
        val groups = listOf(matching, generic, cjkFallback)
        val wantsSerif = style.fontFamily == FontFamily.Serif
        val ordered = groups.flatMap { group ->
            group.distinctBy { it.index }
                .sortedWith(
                    compareBy(
                        {
                            val source = it.value
                            var score = matchScore(source, style)
                            if (source.category == HarfBuzzFontCategory.CJK) {
                                val serif = source.family.contains("Serif", ignoreCase = true)
                                score += when {
                                    wantsSerif && !serif -> 10_000
                                    !wantsSerif && serif -> 2_000
                                    else -> 0
                                }
                            }
                            if (emojiCluster && source.family == "Noto Emoji") score -= 5_000
                            score
                        },
                        { it.index },
                    ),
                )
        }.distinctBy { it.index }
        for (entry in ordered) {
            val source = entry.value
            val faceNameOverride = if (
                style.fontFamily == FontFamily.Monospace &&
                source.preferredFaceName != null &&
                source.preferredFaceName.startsWith("CJK ")
            ) {
                "Mono ${source.preferredFaceName}"
            } else {
                null
            }
            val face = materializeLazy(source, fontSources.size + entry.index, faceNameOverride) ?: continue
            if (face.coversCluster(codepoints)) return face
        }
        return null
    }

    private fun familyFaces(category: HarfBuzzFontCategory, style: TextStyle): List<Face> {
        val eager = faces.filter { it.category == category }
            .sortedWith(compareBy({ matchScore(it, style) }, { it.order }))
        val lazy = lazyFontSources.withIndex()
            .filter { it.value.category == category }
            .sortedWith(compareBy({ matchScore(it.value, style) }, { it.index }))
        val selected = ArrayList<Face>(eager.size + 1)
        if (eager.isEmpty()) {
            for ((index, source) in lazy) {
                val face = materializeLazy(source, fontSources.size + index) ?: continue
                selected.add(face)
                break
            }
        } else {
            val bestEager = matchScore(eager.first(), style)
            for ((index, source) in lazy) {
                val score = matchScore(source, style)
                if (score >= bestEager) break
                val face = materializeLazy(source, fontSources.size + index) ?: continue
                selected.add(face)
                break
            }
            selected.addAll(eager)
        }
        return selected.sortedWith(compareBy({ matchScore(it, style) }, { it.order }))
    }

    private fun structuredBaseFaces(style: TextStyle): List<Face> {
        val category = familyCategory(style.fontFamily)
        val result = ArrayList<Face>()
        result.addAll(familyFaces(category, style))
        if (category != HarfBuzzFontCategory.SANS) {
            result.addAll(familyFaces(HarfBuzzFontCategory.SANS, style))
        }
        for (face in faces) {
            if (result.none { it === face }) {
                result.add(face)
            }
        }
        if (result.isEmpty()) result.addAll(faces)
        return result
    }

    private fun baseFaces(style: TextStyle): List<Face> {
        if (structured) return structuredBaseFaces(style)
        val primary = when {
            style.fontFamily == FontFamily.Monospace -> monospaceFace
            style.fontStyle == FontStyle.Italic -> italicFace
            else -> null
        } ?: return faces
        val result = ArrayList<Face>(faces.size + 1)
        result.add(primary)
        for (face in faces) if (face !== primary) result.add(face)
        return result
    }

    private fun orderedFaces(style: TextStyle): List<Face> {
        syncRegistry()
        val family = style.fontFamily
        val cacheKey = if (family != null) OrderedFacesKey(family, style.fontWeight, style.fontStyle) else null
        if (cacheKey != null) {
            orderedFacesCache[cacheKey]?.let { return it }
        }
        val base = baseFaces(style)
        if (family == null || cacheKey == null) return base
        val preferred = ArrayList<Face>()
        for (candidate in ThorVgFontRegistry.candidates(family, style.fontWeight, style.fontStyle)) {
            val face = ensureFace(candidate) ?: continue
            if (preferred.none { it === face }) preferred.add(face)
        }
        val result = if (preferred.isEmpty()) {
            base
        } else {
            val merged = ArrayList<Face>(preferred.size + base.size)
            merged.addAll(preferred)
            for (face in base) if (merged.none { it === face }) merged.add(face)
            merged
        }
        if (orderedFacesCache.size >= 32) {
            orderedFacesCache.keys.firstOrNull()?.let(orderedFacesCache::remove)
        }
        orderedFacesCache[cacheKey] = result
        return result
    }

    override fun measureAdvance(request: TextMeasureRequest): Float {
        syncRegistry()
        return shapeRequest(request).first
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        syncRegistry()
        cache.remove(request)?.let {
            cache[request] = it
            return it
        }
        val result = layoutRequest(request)
        val pixels = result.width.toLong() * result.height
        cache[request] = result
        cachedLayoutPixels += pixels
        while (cache.size > 512 || cachedLayoutPixels > 4_000_000L) {
            val oldest = cache.keys.firstOrNull() ?: break
            val removed = cache.remove(oldest) ?: break
            cachedLayoutPixels -= removed.width.toLong() * removed.height
        }
        return result
    }

    private fun truncateLines(
        lines: List<SourceLine>,
        maxLines: Int,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        ordered: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
    ): List<SourceLine> {
        val kept = lines.subList(0, maxLines).toMutableList()
        if (style.overflow == TextOverflow.Ellipsis) {
            val last = kept.last()
            val truncated = ellipsize(last.text, maxWidth, opticalSize, size, ordered, rtl, letterSpacing, style)
            kept[kept.lastIndex] = last.copy(
                text = truncated.text,
                end = last.start + truncated.keptLength,
                shaped = null,
                ellipsized = true,
            )
        }
        return kept
    }

    private fun layoutRequest(request: TextMeasureRequest): TextLayout {
        check(!closed) { "text engine is closed" }
        syncRegistry()
        val style = request.style
        val size = with(request.density) { style.fontSize.toPx() }.coerceAtLeast(1f)
        val maxWidth = if (request.maxWidth == Int.MAX_VALUE) Float.MAX_VALUE else request.maxWidth.toFloat()
        val rtl = request.layoutDirection == LayoutDirection.Rtl
        val letterSpacing = with(request.density) { style.letterSpacing.toPx() }
        var colorBuilder: DisplayListBuilder? = null
        var colorGlyphSeen = false
        val glyphCapacity = request.text.length.coerceAtMost(128).coerceAtLeast(4)
        @Suppress("UNCHECKED_CAST")
        var glyphImages = arrayOfNulls<ImageBitmap>(glyphCapacity) as Array<ImageBitmap>
        var glyphLefts = IntArray(glyphCapacity)
        var glyphTops = IntArray(glyphCapacity)
        var glyphCount = 0
        val lines = ArrayList<TextLine>(1)
        val glyphPlacement = IntArray(2)
        var maxAdvance = 0f
        var maxInkBottom = 0f
        var y = 0f
        val opticalSize = style.fontSize.value * request.density.fontScale
        val ordered = orderedFaces(style)
        val baseLayout = selectFace(request.text, ordered, style) ?: return emptyLayout(request)
        val layout = configured(baseLayout, size, opticalSize, style)
        val ascent = layout.ascent.coerceAtLeast(1f)
        val descent = layout.descent.coerceAtLeast(0f)
        val gap = layout.lineGap
        var lineHeight = (ascent + descent + gap).roundToInt().coerceAtLeast(1)
        if (style.lineHeight.isSpecified) {
            lineHeight = with(request.density) { style.lineHeight.toPx() }.roundToInt().coerceAtLeast(1)
        }

        val maxLines = style.maxLines.coerceAtLeast(1)
        val sourceText = request.text
        var truncatedLines = false
        val visibleLines: List<SourceLine>
        if (sourceText.indexOf('\n') < 0) {
            val wrapLimit = if (maxLines == Int.MAX_VALUE) Int.MAX_VALUE else maxLines + 1
            val wrapped = if (sourceText.isEmpty()) {
                emptyList()
            } else if (!rtl && wrapLimit > 1 && maxWidth != Float.MAX_VALUE &&
                ordered.firstOrNull()?.supportsSimpleAscii(sourceText) == true
            ) {
                wrapBoundedSimpleAscii(
                    sourceText, maxWidth, opticalSize, size, ordered, letterSpacing, style,
                    maxLines, wrapLimit,
                )
            } else {
                wrap(sourceText, maxWidth, opticalSize, size, ordered, rtl, letterSpacing, style, wrapLimit)
            }
            val initial = if (wrapped.isEmpty()) listOf(SourceLine("", 0, 0)) else wrapped
            truncatedLines = initial.size > maxLines
            visibleLines = if (truncatedLines) {
                truncateLines(initial, maxLines, maxWidth, opticalSize, size, ordered, rtl, letterSpacing, style)
            } else {
                initial
            }
        } else {
            val allLines = ArrayList<SourceLine>()
            var paragraphStart = 0
            for (paragraph in sourceText.split('\n')) {
                val wrapped = wrap(paragraph, maxWidth, opticalSize, size, ordered, rtl, letterSpacing, style)
                if (wrapped.isEmpty()) {
                    allLines.add(SourceLine("", paragraphStart, paragraphStart))
                } else {
                    for (line in wrapped) {
                        allLines.add(
                            SourceLine(
                                line.text,
                                paragraphStart + line.start,
                                paragraphStart + line.end,
                                line.shaped,
                            ),
                        )
                    }
                }
                paragraphStart += paragraph.length + 1
            }
            truncatedLines = allLines.size > maxLines
            visibleLines = if (truncatedLines) {
                truncateLines(allLines, maxLines, maxWidth, opticalSize, size, ordered, rtl, letterSpacing, style)
            } else {
                allLines
            }
        }
        val ellipsizedLines = if (visibleLines.any { it.ellipsized }) {
            visibleLines.mapIndexedNotNull { index, line -> if (line.ellipsized) index else null }.toSet()
        } else {
            emptySet()
        }
        val lineLefts = FloatArray(visibleLines.size)
        val lineBaselines = FloatArray(visibleLines.size)
        val lineShapes = arrayOfNulls<ShapedLine>(visibleLines.size)
        var lineIndex = 0
        var hasColorFace = false

        for (line in visibleLines) {
            val shaped = line.shaped ?: shapeLineCached(line.text, opticalSize, size, ordered, rtl, letterSpacing, style)
            if (shaped.hasColorGlyph) hasColorFace = true
            val alignWidth = if (maxWidth == Float.MAX_VALUE) shaped.advance else maxWidth
            val left = when (style.textAlign) {
                TextAlign.Center -> ((alignWidth - shaped.advance) / 2f).coerceAtLeast(0f)
                TextAlign.End -> if (rtl) 0f else (alignWidth - shaped.advance).coerceAtLeast(0f)
                TextAlign.Start, TextAlign.Justify -> if (rtl) (alignWidth - shaped.advance).coerceAtLeast(0f) else 0f
            }
            val baseline = y + ascent + if (style.lineHeight.isSpecified) {
                (lineHeight - (ascent + descent + gap)).coerceAtLeast(0f) / 2f
            } else {
                0f
            }
            val glyphBaseline = baseline.roundToInt().toFloat()
            lineLefts[lineIndex] = left
            lineBaselines[lineIndex] = glyphBaseline
            lineShapes[lineIndex] = shaped
            lineIndex++
            lines.add(
                TextLine(
                    text = line.text,
                    left = left.roundToInt(),
                    top = y.roundToInt(),
                    baseline = glyphBaseline.toInt(),
                    width = shaped.advance.roundToInt(),
                    sourceStart = line.start,
                    sourceEnd = line.end,
                ),
            )
            maxAdvance = maxOf(maxAdvance, shaped.advance)
            y += lineHeight
        }

        fun buildGlyphsNow(): TextGlyphRun {
            for (lineIdx in visibleLines.indices) {
                val shaped = lineShapes[lineIdx] ?: continue
                val glyphs = shaped.glyphs
                if (glyphs.isEmpty()) continue
                val glyphBaseline = lineBaselines[lineIdx]
                var pen = lineLefts[lineIdx]
                var configuredGlyphFace: Face? = null
                var glyphOutline: GlyphPaths? = null
                var faceIsColor = false
                var faceUpem = 1f
                val lastGlyph = glyphs.lastIndex
                for (glyphIndex in glyphs.indices) {
                    val glyph = glyphs[glyphIndex]
                    if (glyph.face !== configuredGlyphFace) {
                        val face = configured(glyph.face, size, opticalSize, style)
                        configuredGlyphFace = face
                        glyphOutline = face.outline
                        faceIsColor = face.isColor
                        faceUpem = face.outline.upem
                    }
                    val outline = glyphOutline!!
                    val x = pen + glyph.xOffset
                    val glyphY = glyphBaseline - glyph.yOffset
                    val color = if (faceIsColor) outline.color(glyph.glyphId, size) else null
                    if (color != null) {
                        colorGlyphSeen = true
                        val extents = color.extents
                        if (extents != null) {
                            val scale = size / faceUpem
                            val leftX = x + extents.xBearing * scale
                            val topY = glyphY - extents.yBearing * scale
                            val rightX = leftX + extents.width * scale
                            val bottomY = topY - extents.height * scale
                            val destination = Rect(
                                minOf(leftX, rightX),
                                minOf(topY, bottomY),
                                maxOf(leftX, rightX),
                                maxOf(topY, bottomY),
                            )
                            if (!destination.isEmpty) {
                                val images = colorBuilder ?: DisplayListBuilder().also { colorBuilder = it }
                                images.drawImage(color.bitmap, destination)
                                maxInkBottom = maxOf(maxInkBottom, destination.bottom)
                            }
                        }
                    } else {
                        val mask = outline.glyphMask(glyph.glyphId, size, x, glyphY, glyphPlacement)
                        if (mask != null && mask.width > 0 && mask.height > 0) {
                            if (glyphCount == glyphImages.size) {
                                val nextSize = glyphImages.size * 2
                                @Suppress("UNCHECKED_CAST")
                                glyphImages = glyphImages.copyOf(nextSize) as Array<ImageBitmap>
                                glyphLefts = glyphLefts.copyOf(nextSize)
                                glyphTops = glyphTops.copyOf(nextSize)
                            }
                            val left = glyphPlacement[0]
                            val top = glyphPlacement[1]
                            glyphImages[glyphCount] = mask.image()
                            glyphLefts[glyphCount] = left
                            glyphTops[glyphCount] = top
                            glyphCount++
                            maxInkBottom = maxOf(maxInkBottom, (top + mask.height).toFloat())
                        }
                    }
                    pen += glyph.xAdvance
                    if (glyphIndex != lastGlyph) pen += letterSpacing
                }
            }
            return TextGlyphRun(glyphImages, glyphLefts, glyphTops, glyphCount)
        }

        fun glyphRunFits(run: TextGlyphRun, frameWidth: Int, frameHeight: Int): Boolean {
            for (index in 0 until run.size) {
                val image = run.imageAt(index)
                val left = run.leftAt(index)
                val top = run.topAt(index)
                if (left < 0 || top < 0 ||
                    left + image.width > frameWidth ||
                    top + image.height > frameHeight
                ) return false
            }
            return true
        }

        var glyphRun: TextGlyphRun? = null
        var builtGlyphRun: TextGlyphRun? = null
        var glyphLoader: (() -> TextGlyphRun?)? = null
        if (hasColorFace) {
            val built = buildGlyphsNow()
            builtGlyphRun = built
            glyphRun = built
        }
        val alignmentBox = rtl || style.textAlign != TextAlign.Start
        val width = if (request.maxWidth == Int.MAX_VALUE || !alignmentBox) {
            ceil(maxAdvance).toInt().coerceIn(1, request.maxWidth.coerceAtLeast(1))
        } else {
            request.maxWidth.coerceAtLeast(1)
        }
        val contentHeight = ceil(maxOf(y, maxInkBottom)).toInt().coerceAtLeast(1)
        val height = if (request.maxHeight == Int.MAX_VALUE) contentHeight
        else minOf(request.maxHeight, contentHeight).coerceAtLeast(1)
        var useGlyphRun = !colorGlyphSeen
        if (glyphRun != null && useGlyphRun) {
            useGlyphRun = glyphRunFits(glyphRun, width, height)
        }
        if (!hasColorFace) {
            glyphRun = null
            glyphLoader = {
                val run = builtGlyphRun ?: buildGlyphsNow().also { builtGlyphRun = it }
                if (glyphRunFits(run, width, height)) run else null
            }
        }
        val colorCommands = colorBuilder?.build()
        val clusterLines = visibleLines
        return TextLayout.lazy(
            width = width,
            height = height,
            lines = lines,
            lineHeight = lineHeight,
            decoration = style.decoration,
            maxLineWidth = ceil(maxAdvance).toInt(),
            mask = {
                val run = builtGlyphRun ?: glyphRun ?: buildGlyphsNow().also { builtGlyphRun = it }
                val maskPixels = IntArray(width * height)
                for (index in 0 until run.size) blitGlyphMask(run, index, maskPixels, width, height)
                ImageBitmap(width, height, maskPixels)
            },
            colorMask = colorCommands?.let { commands ->
                {
                    val colorRaster = SoftwareRenderer(width, height, Color.Transparent)
                    colorRaster.render(commands)
                    ImageBitmap(width, height, colorRaster.pixels).also { colorRaster.close() }
                }
            },
            glyphs = if (useGlyphRun) glyphRun else null,
            glyphLoader = glyphLoader,
            metadata = TextLayoutMetadata(
                sourceText = request.text,
                style = style,
                maxWidth = request.maxWidth,
                maxHeight = request.maxHeight,
                isRtl = rtl,
                ellipsizedLines = ellipsizedLines,
                didOverflowWidth = request.maxWidth in 1 until Int.MAX_VALUE && maxAdvance > request.maxWidth,
                didOverflowHeight = truncatedLines || (request.maxHeight in 1 until Int.MAX_VALUE && contentHeight > request.maxHeight),
                lineClustersProvider = {
                    buildLineClusters(clusterLines, lineShapes, lineLefts, letterSpacing)
                },
            ),
        )
    }

    private fun buildLineClusters(
        sourceLines: List<SourceLine>,
        shapedLines: Array<ShapedLine?>,
        lineLefts: FloatArray,
        letterSpacing: Float,
    ): List<List<TextCluster>> {
        val result = ArrayList<List<TextCluster>>(sourceLines.size)
        for (lineIndex in sourceLines.indices) {
            val line = sourceLines[lineIndex]
            val shaped = checkNotNull(shapedLines[lineIndex]) { "Missing shaped line for cluster query" }
            val keptLength = minOf(line.text.length, (line.end - line.start).coerceAtLeast(0))
            val clusterOffset = shaped.clusterOffset
            val clusterStarts = shaped.glyphs.map { it.cluster - clusterOffset }
                .filter { it in 0 until keptLength }
                .distinct()
                .sorted()
            val clusterMap = LinkedHashMap<Int, FloatArray>()
            var pen = lineLefts[lineIndex]
            for ((index, glyph) in shaped.glyphs.withIndex()) {
                val cluster = glyph.cluster - clusterOffset
                if (cluster in 0 until keptLength) {
                    val advanceEnd = pen + glyph.xAdvance + if (index != shaped.glyphs.lastIndex) letterSpacing else 0f
                    val visualLeft = minOf(pen, advanceEnd)
                    val visualRight = maxOf(pen, advanceEnd)
                    val existing = clusterMap[cluster]
                    if (existing == null) {
                        clusterMap[cluster] = floatArrayOf(visualLeft, visualRight, if (glyph.rtl) 1f else 0f)
                    } else {
                        existing[0] = minOf(existing[0], visualLeft)
                        existing[1] = maxOf(existing[1], visualRight)
                        if (glyph.rtl) existing[2] = 1f
                    }
                }
                pen += glyph.xAdvance
                if (index != shaped.glyphs.lastIndex) pen += letterSpacing
            }
            val shapedLineClusters = ArrayList<TextCluster>(clusterMap.size)
            for ((clusterStart, bounds) in clusterMap) {
                val nextStart = clusterStarts.firstOrNull { it > clusterStart } ?: keptLength
                shapedLineClusters.add(
                    TextCluster(
                        start = line.start + clusterStart,
                        end = line.start + minOf(nextStart, keptLength),
                        left = bounds[0],
                        right = bounds[1],
                        rtl = bounds[2] != 0f,
                    ),
                )
            }
            shapedLineClusters.sortBy { it.start }
            result.add(shapedLineClusters)
        }
        return result
    }

    private data class SourceLine(
        val text: String,
        val start: Int,
        val end: Int,
        val shaped: ShapedLine? = null,
        val ellipsized: Boolean = false,
    )

    private data class ShapedGlyph(
        val face: Face,
        val glyphId: Int,
        val xAdvance: Float,
        val yAdvance: Float,
        val xOffset: Float,
        val yOffset: Float,
        val cluster: Int = 0,
        val rtl: Boolean = false,
    )

    private data class ShapedLine(
        val glyphs: List<ShapedGlyph>,
        val advance: Float,
        val clusterOffset: Int = 0,
        val hasColorGlyph: Boolean = false,
    )

    private data class ShapeCacheKey(
        val text: String,
        val opticalSize: Float,
        val size: Float,
        val weight: FontWeight,
        val style: FontStyle,
        val family: FontFamily?,
        val variations: FontVariation.Settings?,
        val rtl: Boolean,
        val letterSpacing: Float,
        val registryGeneration: Long,
    )

    private fun shapeLineCached(
        text: String,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
    ): ShapedLine {
        if (text.isEmpty()) return ShapedLine(emptyList(), 0f)
        val key = ShapeCacheKey(
            text = text,
            opticalSize = opticalSize,
            size = size,
            weight = style.fontWeight,
            style = style.fontStyle,
            family = style.fontFamily,
            variations = style.fontVariationSettings,
            rtl = rtl,
            letterSpacing = letterSpacing,
            registryGeneration = registryGeneration,
        )
        shapeCache.remove(key)?.let {
            shapeCache[key] = it
            return it
        }
        val result = shapeLine(text, size, opticalSize, availableFaces, rtl, letterSpacing, style)
        if (shapeCache.size >= 1024) {
            shapeCache.keys.firstOrNull()?.let(shapeCache::remove)
        }
        shapeCache[key] = result
        return result
    }

    private fun shapeRequest(request: TextMeasureRequest): Pair<Float, Unit> {
        check(!closed) { "text engine is closed" }
        syncRegistry()
        val size = with(request.density) { request.style.fontSize.toPx() }.coerceAtLeast(1f)
        val opticalSize = request.style.fontSize.value * request.density.fontScale
        val ordered = orderedFaces(request.style)
        selectFace(request.text, ordered, request.style) ?: return 0f to Unit
        val letterSpacing = with(request.density) { request.style.letterSpacing.toPx() }
        val line = shapeLineCached(
            request.text.substringBefore('\n').substringBefore('\r'),
            opticalSize,
            size,
            ordered,
            request.layoutDirection == LayoutDirection.Rtl,
            letterSpacing,
            request.style,
        )
        return line.advance to Unit
    }

    private fun buildVariations(face: Face, opticalSize: Float, style: TextStyle): List<HbVariation> {
        val settings = style.fontVariationSettings
        val explicitTags = HashSet<String>()
        val result = ArrayList<HbVariation>(settings?.settings?.size?.plus(2) ?: 2)
        settings?.settings.orEmpty().forEach { setting ->
            explicitTags.add(setting.axisName)
            val axis = "${setting.axisName}=${setting.value}"
            val parsed = if (variationCache.containsKey(axis)) {
                variationCache[axis]
            } else {
                runCatching { HbVariation.fromString(axis) }.getOrNull().also { variationCache[axis] = it }
            }
            if (parsed != null) result.add(parsed)
        }
        // System faces such as macOS SF Pro are variable fonts. Drive their
        // real weight and optical-size axes instead of faking bold outlines;
        // explicit FontVariationSettings still override these defaults.
        face.weightAxis?.takeIf { "wght" !in explicitTags }?.let { axis ->
            result.add(
                HbVariation(
                    axis.tag,
                    face.weightAxisValue(style.fontWeight.value).coerceIn(axis.minValue, axis.maxValue),
                ),
            )
        }
        face.opticalSizeAxis?.takeIf { "opsz" !in explicitTags }?.let { axis ->
            result.add(HbVariation(axis.tag, opticalSize.coerceIn(axis.minValue, axis.maxValue)))
        }
        return result
    }

    private fun configured(face: Face, size: Float, opticalSize: Float, style: TextStyle): Face {
        if (face.isVariant) return face
        val scale = (size * 64f).roundToInt().coerceAtLeast(1)
        val ppem = size.roundToInt().coerceAtLeast(1)
        val weight = style.fontWeight.value
        val bold = if (face.weightAxis == null && style.fontSynthesis.allowsWeight && weight != face.weight.value) {
            syntheticBold(weight)
        } else {
            0f
        }
        val slant = if (face.style == FontStyle.Italic) {
            0f
        } else if (style.fontSynthesis.allowsStyle && style.fontStyle == FontStyle.Italic) {
            0.2f
        } else {
            0f
        }
        val settings = style.fontVariationSettings
        val key = FaceConfigKey(scale, ppem, weight, opticalSize, settings, bold, slant)
        face.variants?.get(key)?.let { return it }
        val variations = buildVariations(face, opticalSize, style)
        val font = try {
            HbFont.create(face.face)
        } catch (error: Throwable) {
            return face
        }
        val outlineFont = try {
            HbFont.create(face.face).apply {
                setScale(face.face.upem, face.face.upem)
                setPpem(face.face.upem, face.face.upem)
            }
        } catch (error: Throwable) {
            font.close()
            return face
        }
        font.setScale(scale, scale)
        font.setPpem(ppem, ppem)
        if (variations.isNotEmpty()) font.setVariations(variations)
        if (bold != 0f) font.setSyntheticBold(bold)
        if (slant != 0f) font.setSyntheticSlant(slant)
        if (variations.isNotEmpty()) outlineFont.setVariations(variations)
        if (bold != 0f) outlineFont.setSyntheticBold(bold)
        if (slant != 0f) outlineFont.setSyntheticSlant(slant)
        val outline = GlyphPaths(outlineFont, face.isColor)
        outline.prepare(bold, slant, variations)
        val extents = font.extents
        val variant = Face(
            blob = face.blob,
            face = face.face,
            font = font,
            outlineFont = outlineFont,
            outline = outline,
            isColor = face.isColor,
            name = face.name,
            family = face.family,
            weight = face.weight,
            style = face.style,
            category = face.category,
            scriptTags = face.scriptTags,
            order = face.order,
            sourceWeightAxisValues = face.weightAxisValues,
            parent = face,
            isVariant = true,
        )
        variant.ascent = extents.ascender / 64f
        variant.descent = -extents.descender / 64f
        variant.lineGap = extents.lineGap / 64f
        face.variants?.put(key, variant)
        return variant
    }

    private fun syntheticBold(weight: Int): Float = when {
        weight <= 100 -> -0.015f
        weight <= 200 -> -0.01f
        weight <= 300 -> -0.005f
        weight <= 400 -> 0f
        weight <= 500 -> 0.01f
        weight <= 600 -> 0.02f
        weight <= 700 -> 0.03f
        weight <= 800 -> 0.04f
        else -> 0.05f
    }

    private fun textCodepoints(text: String): IntArray {
        if (text.isEmpty()) return IntArray(0)
        val result = ArrayList<Int>(text.length)
        var index = 0
        while (index < text.length) {
            val cp = codePointAt(text, index)
            result.add(cp)
            index += if (cp > 0xFFFF) 2 else 1
        }
        return result.toIntArray()
    }

    private fun selectFace(
        text: String,
        availableFaces: List<Face> = faces,
        style: TextStyle? = null,
    ): Face? {
        for (entry in availableFaces) {
            if (entry.covers(text)) return entry
        }
        val codepoints = textCodepoints(text)
        val emoji = isEmojiCluster(codepoints)
        if (emoji) {
            colorFace()?.takeIf { it.coversCluster(codepoints) }?.let { return it }
        }
        colorFace()?.takeIf { it.covers(text) }?.let { return it }
        if (style != null) {
            ensureLazyFaceForCodepoints(codepoints, style)?.let { return it }
        }
        if (!emoji) {
            colorFace()?.takeIf { it.coversCluster(codepoints) }?.let { return it }
        }
        return availableFaces.firstOrNull() ?: faces.firstOrNull()
    }

    private fun wrapBoundedSimpleAscii(
        paragraph: String,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        letterSpacing: Float,
        style: TextStyle,
        maxLines: Int,
        wrapLimit: Int,
    ): List<SourceLine> {
        val length = paragraph.length
        val estimatedPerLine = (maxWidth / (size * 0.65f)).toInt().coerceAtLeast(8)
        var prefixLength = (estimatedPerLine.toLong() * wrapLimit + 16L)
            .coerceAtMost(length.toLong()).toInt()
        var wrapped = wrap(
            paragraph.substring(0, prefixLength), maxWidth, opticalSize, size,
            availableFaces, false, letterSpacing, style, wrapLimit,
        )
        while (prefixLength < length && wrapped.size < wrapLimit) {
            val produced = wrapped.size.coerceAtLeast(1)
            val scaled = (prefixLength.toLong() * wrapLimit / produced + 16L)
                .coerceAtLeast(prefixLength.toLong() + 16L)
            prefixLength = scaled.coerceAtMost(length.toLong()).toInt()
            wrapped = wrap(
                paragraph.substring(0, prefixLength), maxWidth, opticalSize, size,
                availableFaces, false, letterSpacing, style, wrapLimit,
            )
        }
        if (prefixLength < length && wrapped.size >= wrapLimit) {
            // Keep the visible lines and one marker line so truncation is detected.
            if (wrapped.size > wrapLimit) return wrapped.subList(0, wrapLimit)
        }
        return wrapped
    }

    private fun wrap(
        paragraph: String,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
        shapeLimit: Int = Int.MAX_VALUE,
    ): List<SourceLine> {
        if (paragraph.isEmpty()) return emptyList()
        if (maxWidth <= 0f) return listOf(SourceLine("", 0, 0))
        if (maxWidth == Float.MAX_VALUE) return listOf(SourceLine(paragraph, 0, paragraph.length))
        val trimmed = if (paragraph.isNotEmpty() && paragraph[paragraph.length - 1].isWhitespace()) {
            paragraph.trimEnd()
        } else {
            paragraph
        }
        if (trimmed.isEmpty()) return emptyList()
        val shaped = shapeLineCached(trimmed, opticalSize, size, availableFaces, rtl, letterSpacing, style)
        if (shaped.advance <= maxWidth) {
            return listOf(SourceLine(trimmed, 0, paragraph.length, shaped))
        }
        if (!rtl) {
            wrapFromShaped(paragraph, trimmed, shaped, maxWidth, opticalSize, size, availableFaces, rtl, letterSpacing, style, shapeLimit)
                ?.let { return it }
        }
        return wrapBinarySearch(paragraph, maxWidth, opticalSize, size, availableFaces, rtl, letterSpacing, style)
    }

    /**
     * Wraps using the glyph advances of a single paragraph shaping pass. The
     * legacy binary search reshaped every candidate line prefix, which turned a
     * multi-line paragraph into dozens of HarfBuzz calls on first layout.
     */
    private fun wrapFromShaped(
        paragraph: String,
        trimmed: String,
        shaped: ShapedLine,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
        shapeLimit: Int,
    ): List<SourceLine>? {
        val glyphs = shaped.glyphs
        // Group glyphs that share a cluster so ligatures and combining marks
        // never split across a candidate line boundary.
        val clusters = IntArray(glyphs.size)
        val widths = FloatArray(glyphs.size)
        var clusterCount = 0
        var index = 0
        var previousCluster = -1
        while (index < glyphs.size) {
            val cluster = glyphs[index].cluster
            if (cluster < previousCluster) return null
            previousCluster = cluster
            var advance = 0f
            while (index < glyphs.size && glyphs[index].cluster == cluster) {
                advance += kotlin.math.abs(glyphs[index].xAdvance)
                index++
            }
            clusters[clusterCount] = cluster
            widths[clusterCount] = advance
            clusterCount++
        }
        val result = ArrayList<SourceLine>()
        var start = 0
        var groupStart = 0
        while (start < paragraph.length) {
            while (start < paragraph.length && paragraph[start] == ' ') start++
            if (start >= trimmed.length) break
            while (groupStart < clusterCount && clusters[groupStart] < start) groupStart++
            // Find the furthest cluster that fits within maxWidth. The whole
            // paragraph is shaped once, so remaining lines reuse those advances.
            var width = 0f
            var glyphCount = 0
            var bestEnd = start
            var fitsAll = false
            for (group in groupStart until clusterCount) {
                val cluster = clusters[group]
                val next = if (group + 1 < clusterCount) clusters[group + 1] else trimmed.length
                val step = widths[group] + if (glyphCount > 0) letterSpacing else 0f
                if (width + step > maxWidth) break
                width += step
                glyphCount++
                bestEnd = next.coerceAtMost(trimmed.length)
                if (group == clusterCount - 1) fitsAll = true
            }
            if (fitsAll && bestEnd >= trimmed.length) {
                val candidate = paragraph.substring(start).trimEnd()
                val lineShape = if (result.size < shapeLimit) {
                    sliceShapedLine(shaped, start, start + candidate.length, letterSpacing)
                } else {
                    null
                }
                result.add(SourceLine(candidate, start, paragraph.length, lineShape))
                break
            }
            if (bestEnd <= start) {
                bestEnd = nextScalar(trimmed, start)
            }
            var breakAt = start
            var scan = bestEnd
            while (scan > start) {
                if (isBreakOpportunity(paragraph, scan)) {
                    breakAt = scan
                    break
                }
                scan = previousScalar(paragraph, scan)
            }
            if (breakAt <= start) breakAt = bestEnd
            var candidate = paragraph.substring(start, breakAt.coerceAtMost(paragraph.length)).trimEnd()
            while (candidate.isEmpty() && breakAt < trimmed.length) {
                breakAt = nextScalar(paragraph, breakAt)
                candidate = paragraph.substring(start, breakAt.coerceAtMost(paragraph.length)).trimEnd()
            }
            if (candidate.isEmpty()) {
                breakAt = nextScalar(paragraph, start).coerceAtMost(paragraph.length)
                candidate = paragraph.substring(start, breakAt).trimEnd()
            }
            val sourceEnd = if (breakAt >= trimmed.length) paragraph.length else breakAt
            val lineShape = if (result.size < shapeLimit) {
                sliceShapedLine(shaped, start, start + candidate.length, letterSpacing)
            } else {
                null
            }
            result.add(SourceLine(candidate, start, sourceEnd, lineShape))
            if (result.size >= shapeLimit) break
            start = breakAt
        }
        return result
    }

    private fun sliceShapedLine(
        shaped: ShapedLine,
        start: Int,
        end: Int,
        letterSpacing: Float,
    ): ShapedLine {
        val source = shaped.glyphs
        var lo = 0
        var hi = source.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (source[mid].cluster < start) lo = mid + 1 else hi = mid
        }
        val from = lo
        hi = source.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (source[mid].cluster < end) lo = mid + 1 else hi = mid
        }
        val to = lo
        if (from >= to) return ShapedLine(emptyList(), 0f, start, shaped.hasColorGlyph)
        var advance = 0f
        for (index in from until to) {
            advance += kotlin.math.abs(source[index].xAdvance)
        }
        val count = to - from
        if (letterSpacing != 0f && count > 1) {
            advance += letterSpacing * (count - 1)
        }
        val glyphs = if (from == 0 && to == source.size) source else source.subList(from, to)
        return ShapedLine(glyphs, advance, start, shaped.hasColorGlyph)
    }

    private fun wrapBinarySearch(
        paragraph: String,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
    ): List<SourceLine> {
        val result = ArrayList<SourceLine>()
        var start = 0
        while (start < paragraph.length) {
            while (start < paragraph.length && paragraph[start] == ' ') start++
            if (start >= paragraph.length) break
            val fullText = paragraph.substring(start).trimEnd()
            if (shapeLineCached(fullText, opticalSize, size, availableFaces, rtl, letterSpacing, style).advance <= maxWidth) {
                result.add(SourceLine(fullText, start, paragraph.length))
                break
            }
            val boundaries = ArrayList<Int>()
            boundaries.add(start)
            var index = start
            while (index < paragraph.length) {
                index = nextScalar(paragraph, index)
                boundaries.add(index)
            }
            var low = 1
            var high = boundaries.lastIndex
            var best = start
            while (low <= high) {
                val middle = (low + high) ushr 1
                val candidate = paragraph.substring(start, boundaries[middle]).trimEnd()
                if (shapeLineCached(candidate, opticalSize, size, availableFaces, rtl, letterSpacing, style).advance <= maxWidth) {
                    best = boundaries[middle]
                    low = middle + 1
                } else {
                    high = middle - 1
                }
            }
            if (best <= start) {
                best = boundaries.getOrElse(1) { paragraph.length }
            }
            if (best >= paragraph.length) {
                val text = paragraph.substring(start).trimEnd()
                result.add(SourceLine(text, start, paragraph.length))
                break
            }
            var breakAt = start
            for (position in boundaries) {
                if (position > best) break
                if (position > start && isBreakOpportunity(paragraph, position)) breakAt = position
            }
            if (breakAt <= start) breakAt = best
            val text = paragraph.substring(start, breakAt).trimEnd()
            result.add(SourceLine(text, start, breakAt))
            start = breakAt
        }
        return result
    }

    private fun isBreakOpportunity(text: String, position: Int): Boolean {
        if (position <= 0 || position >= text.length) return true
        val previousIndex = previousScalar(text, position)
        val previous = codePointAt(text, previousIndex)
        val next = codePointAt(text, position)
        if (isNoBreakBefore(next) || isNoBreakAfter(previous)) return false
        if (previous == 0x200B || previous == 0x00AD) return true
        if (next == 0x200B || next == 0x2060 || previous == 0x2060) return false
        if (previous in 0x00A0..0x00A0 || next in 0x00A0..0x00A0) return false
        if (previous == 0x202F || next == 0x202F) return false
        if (previous == ' '.code || previous == '\t'.code) return true
        if (previous == '-'.code || previous == '/'.code) return true
        if (isCjk(previous) || isCjk(next)) return true
        return false
    }

    private fun isNoBreakBefore(cp: Int): Boolean = when (cp) {
        ')'.code, ']'.code, '}'.code, ','.code, '.'.code, '!'.code, '?'.code, ':'.code, ';'.code,
        '%'.code, 0x00B0, 0x3001, 0x3002, 0xFF0C, 0xFF0E, 0xFF01, 0xFF1F, 0xFF1A, 0xFF1B,
        0xFF09, 0x3011, 0x300B, 0x300D, 0x300F, 0x3009, 0x3015, 0xFF3D, 0xFF5D -> true
        else -> false
    }

    private fun isNoBreakAfter(cp: Int): Boolean = when (cp) {
        '('.code, '['.code, '{'.code, 0xFF08, 0x3010, 0x300A, 0x300C, 0x300E, 0x3008, 0x3014,
        0xFF3B, 0xFF5B -> true
        else -> false
    }

    private fun isCjk(cp: Int): Boolean = cp in 0x2E80..0x2FFF || cp in 0x3040..0x30FF ||
        cp in 0x3400..0x4DBF || cp in 0x4E00..0x9FFF || cp in 0xF900..0xFAFF ||
        cp in 0xFF00..0xFFEF || cp in 0x20000..0x2FA1F

    private data class EllipsizedText(val text: String, val keptLength: Int)

    private fun ellipsize(
        text: String,
        maxWidth: Float,
        opticalSize: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
    ): EllipsizedText {
        if (maxWidth == Float.MAX_VALUE) return EllipsizedText(text + "…", text.length)
        var end = text.length
        while (end > 0) {
            val candidate = text.substring(0, end) + "…"
            if (shapeLineCached(candidate, opticalSize, size, availableFaces, rtl, letterSpacing, style).advance <= maxWidth) {
                return EllipsizedText(candidate, end)
            }
            end = previousScalar(text, end)
        }
        return EllipsizedText("…", 0)
    }

    private fun shapeLine(
        text: String,
        size: Float,
        opticalSize: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
        style: TextStyle,
    ): ShapedLine {
        if (text.isEmpty()) return ShapedLine(emptyList(), 0f)
        val primary = availableFaces.firstOrNull()
        if (!rtl && primary != null && primary.supportsSimpleAscii(text)) {
            val configuredPrimary = configured(primary, size, opticalSize, style)
            val shaped = shapeRun(text, size, configuredPrimary, false, "Latn")
            var advance = shaped.advance
            if (letterSpacing != 0f && shaped.glyphs.size > 1) {
                advance += letterSpacing * (shaped.glyphs.size - 1)
            }
            return ShapedLine(shaped.glyphs, advance, hasColorGlyph = shaped.hasColorGlyph)
        }
        val glyphs = ArrayList<ShapedGlyph>()
        var advance = 0f
        var hasColor = false
        for (run in splitRuns(text, rtl, availableFaces, style)) {
            val configuredRunFace = configured(run.face, size, opticalSize, style)
            val shaped = shapeRun(run.text, size, configuredRunFace, run.rtl, run.script)
            if (shaped.hasColorGlyph) hasColor = true
            for (glyph in shaped.glyphs) {
                glyphs.add(glyph.copy(cluster = run.start + glyph.cluster))
            }
            advance += shaped.advance
        }
        if (letterSpacing != 0f && glyphs.size > 1) {
            advance += letterSpacing * (glyphs.size - 1)
        }
        return ShapedLine(glyphs, advance, hasColorGlyph = hasColor)
    }

    private data class TextRun(
        val face: Face,
        val text: String,
        val rtl: Boolean = false,
        val start: Int = 0,
        val level: Int = 0,
        val script: String = "",
    )

    /**
     * Splits a line into runs that share a fallback face, bidi level and script.
     * Clusters are kept intact so combining marks, variation selectors and ZWJ
     * emoji sequences are never handed to different fonts.
     */
    private fun splitRuns(
        text: String,
        baseRtl: Boolean,
        availableFaces: List<Face>,
        style: TextStyle,
    ): List<TextRun> {
        if (text.isEmpty()) return emptyList()
        val runs = ArrayList<TextRun>()
        val levels = resolveBidiLevels(text, baseRtl)
        val fallbackLevel = if (baseRtl) 1 else 0
        var previousScript = ""
        var runStart = 0
        var runEnd = 0
        var runFace: Face? = null
        var runRtl = false
        var runScript = ""
        var runLevel = 0
        var index = 0
        while (index < text.length) {
            val clusterStart = index
            var clusterEnd = nextScalar(text, index)
            while (clusterEnd < text.length && isClusterContinuation(text, clusterStart, clusterEnd)) {
                clusterEnd = nextScalar(text, clusterEnd)
            }
            val codepoints = codepoints(text, clusterStart until clusterEnd)
            val level = levels.getOrElse(clusterStart) { fallbackLevel }
            val script = scriptTagForCluster(codepoints, previousScript)
            val face = faceForCluster(codepoints, availableFaces, style, script) ?: return emptyList()
            if (script.isNotEmpty()) previousScript = script
            val rtlRun = level % 2 == 1
            if (runFace != null && runFace === face && runRtl == rtlRun &&
                runScript == script && runLevel == level
            ) {
                runEnd = clusterEnd
            } else {
                if (runFace != null) {
                    runs.add(
                        TextRun(
                            face = runFace,
                            text = text.substring(runStart, runEnd),
                            rtl = runRtl,
                            start = runStart,
                            level = runLevel,
                            script = runScript,
                        ),
                    )
                }
                runStart = clusterStart
                runEnd = clusterEnd
                runFace = face
                runRtl = rtlRun
                runScript = script
                runLevel = level
            }
            index = clusterEnd
        }
        if (runFace != null) {
            runs.add(
                TextRun(
                    face = runFace,
                    text = text.substring(runStart, runEnd),
                    rtl = runRtl,
                    start = runStart,
                    level = runLevel,
                    script = runScript,
                ),
            )
        }
        if (runs.size > 1) {
            val minOdd = runs.map { it.level }.filter { it % 2 == 1 }.minOrNull() ?: return runs
            val maxLevel = runs.maxOf { it.level }
            for (level in maxLevel downTo minOdd) {
                var start = 0
                while (start < runs.size) {
                    if (runs[start].level >= level) {
                        var end = start + 1
                        while (end < runs.size && runs[end].level >= level) end++
                        if (end - start > 1) runs.subList(start, end).reverse()
                        start = end
                    } else {
                        start++
                    }
                }
            }
        }
        return runs
    }

    private fun scriptTagForCluster(codepoints: IntArray, previousScript: String): String {
        if (isEmojiCluster(codepoints)) return ""
        var fallback = ""
        for (cp in codepoints) {
            if (isClusterIgnorable(cp)) continue
            val tag = scriptTagOf(cp)
            if (tag.isNotEmpty() && tag != "Zyyy" && tag != "Zinh" && tag != "Zsye") return tag
            if (tag == "Zyyy" || tag == "Zsye") fallback = previousScript
        }
        return fallback.ifEmpty { previousScript }
    }

    private fun faceForCluster(
        codepoints: IntArray,
        availableFaces: List<Face>,
        style: TextStyle,
        scriptHint: String = "",
    ): Face? {
        val emoji = isEmojiCluster(codepoints)
        if (emoji) {
            colorFace()?.takeIf { it.coversCluster(codepoints) }?.let { return it }
        }
        availableFaces.firstOrNull { it.coversCluster(codepoints) }?.let { return it }
        if (!emoji) {
            colorFace()?.takeIf { it.coversCluster(codepoints) }?.let { return it }
        }
        ensureLazyFaceForCodepoints(codepoints, style, scriptHint)?.let { return it }
        val base = codepoints.firstOrNull() ?: return availableFaces.firstOrNull() ?: faces.firstOrNull()
        return faceFor(base, availableFaces, style, scriptHint)
    }

    private fun faceFor(
        codepoint: Int,
        availableFaces: List<Face> = faces,
        style: TextStyle? = null,
        scriptHint: String? = null,
    ): Face? {
        availableFaces.firstOrNull { it.hasGlyph(codepoint) }?.let { return it }
        colorFace()?.takeIf { it.hasGlyph(codepoint) }?.let { return it }
        if (style != null) {
            ensureLazyFaceForCodepoints(intArrayOf(codepoint), style, scriptHint)?.let { return it }
        }
        return availableFaces.firstOrNull() ?: faces.firstOrNull()
    }

    private fun isClusterContinuation(text: String, clusterStart: Int, index: Int): Boolean {
        val previousIndex = previousScalar(text, index)
        val previous = codePointAt(text, previousIndex)
        val cp = codePointAt(text, index)
        if (isCombining(cp) || cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF) return true
        if (cp == 0x200D || previous == 0x200D) return true
        if (cp in 0x1F3FB..0x1F3FF || cp == 0x20E3) return true
        if (cp in 0xE0020..0xE007F) return true
        if (cp in 0x1F1E6..0x1F1FF && previous in 0x1F1E6..0x1F1FF) {
            // Pair two regional indicators, then start a new cluster for the
            // next flag so adjacent flags do not merge into one run.
            return previousIndex == clusterStart
        }
        if (previous == 0x000D && cp == 0x000A) return true
        return false
    }

    private fun isCombining(cp: Int): Boolean = cp in 0x0300..0x036F ||
        cp in 0x1AB0..0x1AFF || cp in 0x1DC0..0x1DFF || cp in 0x20D0..0x20FF || cp in 0xFE20..0xFE2F

    private fun nextScalar(text: String, index: Int): Int {
        val first = text[index].code
        return index + if (first in 0xD800..0xDBFF && index + 1 < text.length &&
            text[index + 1].code in 0xDC00..0xDFFF
        ) 2 else 1
    }

    private fun previousScalar(text: String, index: Int): Int {
        if (index <= 0) return 0
        val previous = text[index - 1].code
        return if (previous in 0xDC00..0xDFFF && index >= 2 && text[index - 2].code in 0xD800..0xDBFF) {
            index - 2
        } else {
            index - 1
        }
    }

    private fun codePointAt(text: String, index: Int): Int {
        val first = text[index].code
        if (first in 0xD800..0xDBFF && index + 1 < text.length) {
            val second = text[index + 1].code
            if (second in 0xDC00..0xDFFF) return 0x10000 + ((first - 0xD800) shl 10) + (second - 0xDC00)
        }
        return first
    }

    private fun codepoints(text: String, range: IntRange): IntArray {
        val result = ArrayList<Int>(4)
        var index = range.first
        while (index <= range.last) {
            val cp = codePointAt(text, index)
            result.add(cp)
            index += if (cp > 0xFFFF) 2 else 1
        }
        return result.toIntArray()
    }

    private fun appendCodePoint(builder: StringBuilder, cp: Int) {
        if (cp <= 0xFFFF) {
            builder.append(cp.toChar())
        } else {
            val value = cp - 0x10000
            builder.append((0xD800 + (value shr 10)).toChar())
            builder.append((0xDC00 + (value and 0x3FF)).toChar())
        }
    }

    private fun mirrorRtlText(text: String): String {
        if (text.isEmpty()) return text
        val builder = StringBuilder(text.length)
        var index = 0
        while (index < text.length) {
            val cp = codePointAt(text, index)
            val length = if (cp > 0xFFFF) 2 else 1
            val mirrored = runCatching { HbUnicode.mirroring(cp) }.getOrDefault(0)
            val target = if (mirrored > 0 && mirrored != cp) mirrored else cp
            val targetLength = if (target > 0xFFFF) 2 else 1
            if (targetLength == length) {
                appendCodePoint(builder, target)
            } else {
                builder.append(text, index, index + length)
            }
            index += length
        }
        return builder.toString()
    }

    private var reusableShapeBuffer: HbBuffer? = null

    private fun shapeRun(
        text: String,
        size: Float,
        face: Face,
        rtl: Boolean,
        script: String = "",
    ): ShapedLine {
        val buffer = reusableShapeBuffer ?: HbBuffer.create().also { reusableShapeBuffer = it }
        buffer.reset()
        try {
            val shapedText = if (rtl) mirrorRtlText(text) else text
            buffer.addUtf16(shapedText)
            buffer.guessSegmentProperties()
            buffer.direction = if (rtl) HbDirection.RTL else HbDirection.LTR
            if (script.isNotEmpty() && script != "Zyyy" && script != "Zinh" && script != "Zsye") {
                runCatching { buffer.setScript(script) }
            }
            language?.let { buffer.language = it }
            HarfBuzz.shape(face.font, buffer)
            val raw = readRawGlyphData(buffer)
            if (raw != null) {
                val infos = raw.infos
                val positions = raw.positions
                var advance = 0f
                val glyphs = ArrayList<ShapedGlyph>(raw.count)
                for (index in 0 until raw.count) {
                    val info = index * 6
                    val position = index * 5
                    val xAdvance = positions[position] / 64f
                    glyphs.add(ShapedGlyph(
                        face = face,
                        glyphId = infos[info],
                        xAdvance = xAdvance,
                        yAdvance = positions[position + 1] / 64f,
                        xOffset = positions[position + 2] / 64f,
                        yOffset = positions[position + 3] / 64f,
                        cluster = infos[info + 1],
                        rtl = rtl,
                    ))
                    advance += abs(xAdvance)
                }
                return ShapedLine(glyphs, advance, hasColorGlyph = face.isColor)
            }
            val infos = buffer.glyphInfos()
            val positions = buffer.glyphPositions()
            var advance = 0f
            val glyphs = ArrayList<ShapedGlyph>(infos.size)
            for (index in infos.indices) {
                val info = infos[index]
                if (index >= positions.size) break
                val position = positions[index]
                val xAdvance = position.xAdvance / 64f
                glyphs.add(ShapedGlyph(
                    face = face,
                    glyphId = info.glyphId,
                    xAdvance = xAdvance,
                    yAdvance = position.yAdvance / 64f,
                    xOffset = position.xOffset / 64f,
                    yOffset = position.yOffset / 64f,
                    cluster = info.cluster,
                    rtl = rtl,
                ))
                advance += abs(xAdvance)
            }
            return ShapedLine(glyphs, advance, hasColorGlyph = face.isColor)
        } finally {
            buffer.clearContents()
        }
    }

    private fun emptyLayout(request: TextMeasureRequest): TextLayout {
        val width = if (request.maxWidth == Int.MAX_VALUE) 1 else request.maxWidth.coerceAtLeast(1)
        val height = if (request.maxHeight == Int.MAX_VALUE) 1 else request.maxHeight.coerceAtLeast(1)
        return TextLayout(
            width,
            height,
            emptyList(),
            ImageBitmap.transparent(width, height),
            1,
            request.style.decoration,
            0,
            metadata = TextLayoutMetadata(
                sourceText = request.text,
                style = request.style,
                maxWidth = request.maxWidth,
                maxHeight = request.maxHeight,
                isRtl = request.layoutDirection == LayoutDirection.Rtl,
            ),
        )
    }

    override fun close() {
        if (closed) return
        closed = true
        cache.clear()
        shapeCache.clear()
        reusableShapeBuffer?.close()
        reusableShapeBuffer = null
        faces.forEach { it.close() }
        registryFaces.values.forEach { it.close() }
        registryFaces.clear()
        dynamicFaces.values.forEach { it.close() }
        dynamicFaces.clear()
        lazyFaces.values.forEach { it?.close() }
        lazyFaces.clear()
        italicFace?.close()
        monospaceFace?.close()
        colorFace?.close()
        colorFace = null
    }
}

/**
 * Extracts glyph outlines through HarfBuzz's draw API. The outline font is
 * scaled to units-per-em, so path coordinates stay in font units and can be
 * shared by every text size.
 */
internal fun harfBuzzCompositeBlendMode(mode: Int): BlendMode = when (mode) {
    0 -> BlendMode.Clear
    1 -> BlendMode.Src
    2 -> BlendMode.SrcOver
    3 -> BlendMode.SrcIn
    4 -> BlendMode.SrcOut
    5 -> BlendMode.SrcAtop
    6 -> BlendMode.Xor
    7 -> BlendMode.Plus
    8 -> BlendMode.Screen
    9 -> BlendMode.Overlay
    10 -> BlendMode.Darken
    11 -> BlendMode.Lighten
    12 -> BlendMode.ColorDodge
    13 -> BlendMode.ColorBurn
    14 -> BlendMode.HardLight
    15 -> BlendMode.SoftLight
    16 -> BlendMode.Difference
    17 -> BlendMode.Exclusion
    18 -> BlendMode.Multiply
    19 -> BlendMode.Hue
    20 -> BlendMode.Saturation
    21 -> BlendMode.Color
    22 -> BlendMode.Luminosity
    else -> BlendMode.SrcOver
}

private data class GlyphStyleKey(val bold: Float, val slant: Float, val variations: List<HbVariation>)

private class GlyphMaskKey(
    var style: GlyphStyleKey,
    var size: Float,
    var glyph: Int,
    var fractionX: Int,
    var fractionY: Int,
) {
    override fun equals(other: Any?): Boolean =
        other is GlyphMaskKey && style == other.style && size == other.size &&
            glyph == other.glyph && fractionX == other.fractionX && fractionY == other.fractionY

    override fun hashCode(): Int {
        var result = style.hashCode()
        result = 31 * result + size.hashCode()
        result = 31 * result + glyph
        result = 31 * result + fractionX
        result = 31 * result + fractionY
        return result
    }
}

private class CachedGlyphMask(
    val alpha: ByteArray,
    val width: Int,
    val height: Int,
    val left: Int,
    val top: Int,
) {
    private var bitmap: ImageBitmap? = null

    fun image(): ImageBitmap {
        bitmap?.let { return it }
        val pixels = IntArray(alpha.size)
        for (index in alpha.indices) {
            pixels[index] = ((alpha[index].toInt() and 0xFF) shl 24) or 0x00FFFFFF
        }
        return ImageBitmap(width, height, pixels).seal().also { bitmap = it }
    }
}

private const val GLYPH_SUBPIXEL_STEPS = 1
private const val GLYPH_MASK_CAPACITY = 8192
private const val GLYPH_MASK_PIXEL_BUDGET = 8_000_000L

private fun blitGlyphMask(
    run: TextGlyphRun,
    index: Int,
    target: IntArray,
    targetWidth: Int,
    targetHeight: Int,
) {
    val image = run.imageAt(index)
    val left = run.leftAt(index)
    val top = run.topAt(index)
    val x0 = maxOf(0, left)
    val y0 = maxOf(0, top)
    val x1 = minOf(targetWidth, left + image.width)
    val y1 = minOf(targetHeight, top + image.height)
    if (x0 >= x1 || y0 >= y1) return
    val pixels = image.pixels
    val maskWidth = image.width
    val count = x1 - x0
    for (y in y0 until y1) {
        var sourceIndex = (y - top) * maskWidth + (x0 - left)
        var targetIndex = y * targetWidth + x0
        val end = targetIndex + count
        while (targetIndex < end) {
            val source = (pixels[sourceIndex++] ushr 24) and 0xFF
            if (source != 0) {
                val existing = (target[targetIndex] ushr 24) and 0xFF
                val combined = if (existing == 0) {
                    source
                } else {
                    source + existing - (source * existing + 127) / 255
                }
                target[targetIndex] = (combined.coerceAtMost(255) shl 24) or 0x00FFFFFF
            }
            targetIndex++
        }
    }
}

private const val GLYPH_SUBSAMPLES = 4

private data class ColorCacheKey(val glyph: Int, val size: Float)

private data class GlyphOutlineKey(val style: GlyphStyleKey, val glyph: Int, val size: Float)

private class FlattenedGlyph(
    val edgeX0: FloatArray,
    val edgeSlope: FloatArray,
    val edgeMinY: FloatArray,
    val edgeMaxY: FloatArray,
    val edgeDir: IntArray,
    val edgeCount: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

private class GlyphPaths(private val font: HbFont, private val isColor: Boolean) {
    val upem: Float = font.face.upem.toFloat().coerceAtLeast(1f)
    private val pathCaches = HashMap<GlyphStyleKey, HashMap<Int, Path?>>()
    private val outlineCache = LinkedHashMap<GlyphOutlineKey, FlattenedGlyph?>()
    private val colorCaches = HashMap<GlyphStyleKey, HashMap<ColorCacheKey, ColorGlyphImage?>>()
    private val maskCache = LinkedHashMap<GlyphMaskKey, CachedGlyphMask>()
    private var cachedMaskPixels = 0L
    private var styleKey = GlyphStyleKey(0f, 0f, emptyList())
    private val maskProbe = GlyphMaskKey(styleKey, 0f, -1, 0, 0)
    private val fastMaskSlot = IntArray(1024) { -1 }
    private val fastMaskSize = FloatArray(1024)
    private val fastMaskKnown = BooleanArray(1024)
    private val fastMaskValues = arrayOfNulls<CachedGlyphMask>(1024)
    private var scratchCrossX = Array(GLYPH_SUBSAMPLES) { FloatArray(0) }
    private var scratchCrossDir = Array(GLYPH_SUBSAMPLES) { IntArray(0) }
    private var scratchCoverage = FloatArray(0)

    /**
     * Switches the active style instead of invalidating all cached artwork.
     * Bold and regular text alternate constantly across a page, so clearing
     * caches on every style change made every glyph miss.
     */
    fun prepare(bold: Float, slant: Float, variations: List<HbVariation>) {
        val key = GlyphStyleKey(bold, slant, variations)
        if (styleKey != key) {
            styleKey = key
            fastMaskKnown.fill(false)
        }
    }

    fun color(glyph: Int, size: Float): ColorGlyphImage? {
        if (!isColor || glyph < 0) return null
        val style = styleKey
        val colors = colorCaches.getOrPut(style) { HashMap() }
        val key = ColorCacheKey(glyph, size)
        if (colors.containsKey(key)) return colors[key]
        val result = try {
            val ops = font.paintGlyph(glyph)
            val image = ops.singleOrNull() as? HbPaintOp.Image
            if (image != null) {
                val bitmap = ThorVg.renderImage(image.bytes, image.width, image.height)
                ColorGlyphImage(bitmap, image.extents ?: font.glyphExtents(glyph))
            } else {
                renderVectorColorGlyph(glyph, size, ops)
            }
        } catch (_: Exception) {
            null
        }
        if (colors.size >= 256) {
            colors.keys.firstOrNull()?.let(colors::remove)
        }
        colors[key] = result
        return result
    }

    /**
     * Rasterizes COLR/CPAL vector paint operations (for example Android's
     * NotoColorEmoji) into the same bitmap contract used by bitmap color
     * glyphs. HarfBuzz emits paint callbacks in font units; the display list
     * applies font-unit -> bitmap-pixel transforms and clips in order.
     */
    private fun renderVectorColorGlyph(
        glyph: Int,
        size: Float,
        ops: List<HbPaintOp>,
    ): ColorGlyphImage? {
        if (ops.isEmpty()) return null
        val extents = font.glyphExtents(glyph) ?: return null
        val boundsWidth = abs(extents.width).toFloat()
        val boundsHeight = abs(extents.height).toFloat()
        if (boundsWidth <= 0f || boundsHeight <= 0f) return null
        val scale = (size / upem).coerceAtLeast(0.01f)
        val bitmapWidth = ceil(boundsWidth * scale).toInt().coerceAtLeast(1)
        val bitmapHeight = ceil(boundsHeight * scale).toInt().coerceAtLeast(1)
        val rootBuilder = DisplayListBuilder()
        val root = Matrix(
            a = scale,
            b = 0f,
            c = 0f,
            d = -scale,
            tx = -extents.xBearing * scale,
            ty = extents.yBearing * scale,
        )
        rootBuilder.pushTransform(root)
        val clipStack = ArrayList<ColorClip>()
        var insideClipPath = false
        var pendingClipPath: Path? = null
        var currentBrush: Brush = Brush.Solid(Color.Black)
        var colorGlyphPath: Path? = null

        /*
         * COLRv1 paint groups are isolated layers. Each frame builds a
         * nested display list in device-composited coordinates; on PopGroup
         * the group is rasterized once at bitmap resolution and composited
         * with its composite mode. This keeps group contents from blending
         * directly into the backdrop and makes nested groups transitive.
         */
        class ColorFrame(
            val builder: DisplayListBuilder,
            var matrix: Matrix,
            val startMatrix: Matrix,
            val matrixStack: ArrayList<Matrix>,
            val groupMode: BlendMode,
        )
        val frames = ArrayList<ColorFrame>()
        frames.add(ColorFrame(rootBuilder, root, root, ArrayList(), BlendMode.SrcOver))
        fun current(): ColorFrame = frames.last()

        fun colorOf(color: HbColor): Color =
            Color.fromArgb(color.alpha, color.red, color.green, color.blue)

        fun paintCurrentClip(brush: Brush) {
            val target = current().builder
            val clip = clipStack.lastOrNull()
            val clipPath = clip?.path
            val clipRect = clip?.rect
            if (clipPath != null) {
                target.drawPath(clipPath, brush, fillType = clip.fillType, blendMode = BlendMode.SrcOver)
            } else if (clipRect != null) {
                target.drawRect(clipRect, brush, blendMode = BlendMode.SrcOver)
            } else {
                colorGlyphPath?.let { target.drawPath(it, brush, blendMode = BlendMode.SrcOver) }
            }
        }

        for (op in ops) {
            when (op) {
                is HbPaintOp.PushTransform -> {
                    val matrix = Matrix(op.xx, op.yx, op.xy, op.yy, op.dx, op.dy)
                    if (!matrix.isIdentity) {
                        val frame = current()
                        frame.builder.pushTransform(matrix)
                        frame.matrixStack.add(frame.matrix)
                        frame.matrix *= matrix
                    }
                }
                HbPaintOp.PopTransform -> {
                    val frame = current()
                    if (frame.matrixStack.isNotEmpty()) {
                        frame.builder.popTransform()
                        frame.matrix = frame.matrixStack.removeAt(frame.matrixStack.lastIndex)
                    }
                }
                is HbPaintOp.PushClipGlyph -> {
                    val clipPath = path(op.glyph)
                    val pushed = clipPath != null && !clipPath.isEmpty
                    clipStack.add(ColorClip(path = clipPath, pushed = pushed))
                    if (pushed) current().builder.pushClipPath(clipPath)
                }
                is HbPaintOp.PushClipRectangle -> {
                    val left = minOf(op.xMin, op.xMax)
                    val right = maxOf(op.xMin, op.xMax)
                    val top = minOf(op.yMin, op.yMax)
                    val bottom = maxOf(op.yMin, op.yMax)
                    val rect = Rect(left, top, right, bottom)
                    val pushed = rect.width > 0f && rect.height > 0f
                    clipStack.add(ColorClip(rect = rect, pushed = pushed))
                    if (pushed) current().builder.pushClip(rect)
                }
                HbPaintOp.PushClipPathStart -> {
                    insideClipPath = true
                    pendingClipPath = Path()
                }
                HbPaintOp.PushClipPathEnd -> {
                    insideClipPath = false
                    val clipPath = pendingClipPath
                    pendingClipPath = null
                    val pushed = clipPath != null && !clipPath.isEmpty
                    clipStack.add(ColorClip(path = clipPath, pushed = pushed))
                    if (pushed) current().builder.pushClipPath(clipPath)
                }
                HbPaintOp.PopClip -> {
                    if (clipStack.isNotEmpty()) {
                        val clip = clipStack.removeAt(clipStack.lastIndex)
                        if (clip.pushed) current().builder.popClip()
                    }
                }
                is HbPaintOp.ColorGlyph -> {
                    colorGlyphPath = path(op.glyph)
                }
                is HbPaintOp.FillGlyph -> {
                    val fillPath = if (op.isForeground) colorGlyphPath else path(op.glyph)
                    if (fillPath != null) {
                        current().builder.drawPath(
                            fillPath,
                            Brush.Solid(colorOf(op.color)),
                            blendMode = BlendMode.SrcOver,
                        )
                    }
                }
                is HbPaintOp.Color -> {
                    currentBrush = Brush.Solid(colorOf(op.color))
                    paintCurrentClip(currentBrush)
                }
                is HbPaintOp.LinearGradient -> {
                    val colors = op.colorLine.stops.map { colorOf(it.color) }
                    if (colors.isNotEmpty()) {
                        currentBrush = Brush.Linear(
                            start = Offset(op.x0, op.y0),
                            end = Offset(op.x1, op.y1),
                            colors = colors,
                            stops = op.colorLine.stops.map { it.offset },
                        )
                        paintCurrentClip(currentBrush)
                    }
                }
                is HbPaintOp.RadialGradient -> {
                    val colors = op.colorLine.stops.map { colorOf(it.color) }
                    if (colors.isNotEmpty()) {
                        currentBrush = Brush.Radial(
                            center = Offset(op.x1, op.y1),
                            radius = op.r1.coerceAtLeast(0.01f),
                            colors = colors,
                            stops = op.colorLine.stops.map { it.offset },
                        )
                        paintCurrentClip(currentBrush)
                    }
                }
                is HbPaintOp.SweepGradient -> {
                    val colors = op.colorLine.stops.map { colorOf(it.color) }
                    if (colors.isNotEmpty()) {
                        currentBrush = Brush.Sweep(
                            center = Offset(op.x0, op.y0),
                            colors = colors,
                            stops = op.colorLine.stops.map { it.offset },
                        )
                        paintCurrentClip(currentBrush)
                    }
                }
                is HbPaintOp.DrawPath -> {
                    val target = if (insideClipPath) {
                        pendingClipPath ?: Path().also { pendingClipPath = it }
                    } else {
                        null
                    }
                    if (target != null) {
                        when (val command = op.command) {
                            is HbPathCommand.MoveTo -> target.moveTo(command.x, command.y)
                            is HbPathCommand.LineTo -> target.lineTo(command.x, command.y)
                            is HbPathCommand.QuadTo -> target.quadTo(command.controlX, command.controlY, command.x, command.y)
                            is HbPathCommand.CubicTo -> target.cubicTo(
                                command.control1X, command.control1Y,
                                command.control2X, command.control2Y,
                                command.x, command.y,
                            )
                            HbPathCommand.ClosePath -> target.close()
                        }
                    }
                }
                is HbPaintOp.Image -> {
                    val bitmap = runCatching { ThorVg.renderImage(op.bytes, op.width, op.height) }.getOrNull()
                    val imageExtents = op.extents ?: font.glyphExtents(glyph)
                    if (bitmap != null && imageExtents != null) {
                        val left = imageExtents.xBearing.toFloat()
                        val top = imageExtents.yBearing.toFloat()
                        val right = left + imageExtents.width
                        val bottom = top - imageExtents.height
                        current().builder.drawImage(
                            image = bitmap,
                            destination = Rect(
                                minOf(left, right),
                                minOf(top, bottom),
                                maxOf(left, right),
                                maxOf(top, bottom),
                            ),
                            blendMode = BlendMode.SrcOver,
                        )
                    }
                }
                HbPaintOp.PushGroup -> {
                    val parent = current()
                    val childBuilder = DisplayListBuilder()
                    childBuilder.pushTransform(parent.matrix)
                    frames.add(ColorFrame(
                        builder = childBuilder,
                        matrix = parent.matrix,
                        startMatrix = parent.matrix,
                        matrixStack = ArrayList(),
                        groupMode = BlendMode.SrcOver,
                    ))
                }
                is HbPaintOp.PushGroupFor -> {
                    val parent = current()
                    val childBuilder = DisplayListBuilder()
                    childBuilder.pushTransform(parent.matrix)
                    frames.add(ColorFrame(
                        builder = childBuilder,
                        matrix = parent.matrix,
                        startMatrix = parent.matrix,
                        matrixStack = ArrayList(),
                        groupMode = harfBuzzCompositeBlendMode(op.mode),
                    ))
                }
                is HbPaintOp.PopGroup -> {
                    if (frames.size > 1) {
                        val group = frames.removeAt(frames.lastIndex)
                        val parent = current()
                        val groupList = group.builder.build()
                        if (!groupList.isEmpty) {
                            val raster = SoftwareRenderer(bitmapWidth, bitmapHeight, Color.Transparent)
                            try {
                                raster.render(groupList)
                                val image = ImageBitmap(bitmapWidth, bitmapHeight, raster.pixels.copyOf())
                                val inverse = group.startMatrix.inverted()
                                val pushInverse = inverse != null && !inverse.isIdentity
                                if (pushInverse) parent.builder.pushTransform(inverse)
                                parent.builder.drawImage(
                                    image = image,
                                    destination = Rect(0f, 0f, bitmapWidth.toFloat(), bitmapHeight.toFloat()),
                                    blendMode = group.groupMode,
                                )
                                if (pushInverse) parent.builder.popTransform()
                            } finally {
                                raster.close()
                            }
                        }
                    }
                }
            }
        }
        val list = current().builder.build()
        if (list.isEmpty) return null
        val renderer = SoftwareRenderer(bitmapWidth, bitmapHeight, Color.Transparent)
        try {
            renderer.render(list)
            return ColorGlyphImage(
                bitmap = ImageBitmap(bitmapWidth, bitmapHeight, renderer.pixels.copyOf()),
                extents = extents,
            )
        } finally {
            renderer.close()
        }
    }

    fun path(glyph: Int): Path? {
        if (glyph < 0) return null
        val style = styleKey
        val paths = pathCaches.getOrPut(style) { HashMap() }
        if (paths.containsKey(glyph)) return paths[glyph]
        val commands = try {
            font.drawPath(glyph)
        } catch (_: Exception) {
            emptyList()
        }
        val path = Path()
        for (command in commands) {
            when (command) {
                is HbPathCommand.MoveTo -> path.moveTo(command.x, command.y)
                is HbPathCommand.LineTo -> path.lineTo(command.x, command.y)
                is HbPathCommand.QuadTo -> path.quadTo(command.controlX, command.controlY, command.x, command.y)
                is HbPathCommand.CubicTo -> path.cubicTo(
                    command.control1X, command.control1Y,
                    command.control2X, command.control2Y,
                    command.x, command.y,
                )
                HbPathCommand.ClosePath -> path.close()
            }
        }
        val result = if (path.isEmpty) null else path
        paths[glyph] = result
        return result
    }

    fun glyphMask(glyph: Int, size: Float, x: Float, y: Float, placement: IntArray): CachedGlyphMask? {
        if (glyph < 0) return null
        val originX = floor(x + 0.5f).toInt()
        val originY = floor(y + 0.5f).toInt()
        val fractionX = 0
        val fractionY = 0
        val slot = glyph and 1023
        val mask: CachedGlyphMask
        if (fastMaskSlot[slot] == glyph && fastMaskSize[slot] == size && fastMaskKnown[slot]) {
            val cached = fastMaskValues[slot]
            if (cached == null) return null
            placement[0] = originX + cached.left
            placement[1] = originY + cached.top
            return cached
        }
        val probe = maskProbe
        probe.style = styleKey
        probe.size = size
        probe.glyph = glyph
        probe.fractionX = fractionX
        probe.fractionY = fractionY
        var resolved = maskCache[probe]
        if (resolved == null) {
            resolved = rasterizeGlyph(
                glyph = glyph,
                size = size,
                fractionX = 0f,
                fractionY = 0f,
            )
            cacheMask(GlyphMaskKey(styleKey, size, glyph, fractionX, fractionY), resolved)
        }
        fastMaskSlot[slot] = glyph
        fastMaskSize[slot] = size
        fastMaskKnown[slot] = true
        if (resolved.width == 0 || resolved.height == 0) {
            fastMaskValues[slot] = null
            return null
        }
        fastMaskValues[slot] = resolved
        placement[0] = originX + resolved.left
        placement[1] = originY + resolved.top
        return resolved
    }

    private fun cacheMask(key: GlyphMaskKey, mask: CachedGlyphMask) {
        maskCache[key] = mask
        cachedMaskPixels += mask.width.toLong() * mask.height
        while (maskCache.size > GLYPH_MASK_CAPACITY || cachedMaskPixels > GLYPH_MASK_PIXEL_BUDGET) {
            val oldest = maskCache.keys.firstOrNull() ?: break
            val removed = maskCache.remove(oldest) ?: break
            cachedMaskPixels -= removed.width.toLong() * removed.height
        }
    }

    private fun flattenedOutline(path: Path, glyph: Int, size: Float): FlattenedGlyph? {
        val key = GlyphOutlineKey(styleKey, glyph, size)
        if (outlineCache.containsKey(key)) return outlineCache[key]
        val scale = size / upem
        val pathBounds = path.bounds()
        val result = if (pathBounds.isEmpty) {
            null
        } else {
            val polygons = path.flatten(0.3f / scale)
            var edgeCapacity = 0
            for (polygon in polygons) {
                val count = polygon.size / 2
                if (count >= 3) edgeCapacity += count
            }
            if (edgeCapacity > 0) {
                val edgeX0 = FloatArray(edgeCapacity)
                val edgeSlope = FloatArray(edgeCapacity)
                val edgeMinY = FloatArray(edgeCapacity)
                val edgeMaxY = FloatArray(edgeCapacity)
                val edgeDir = IntArray(edgeCapacity)
                var edges = 0
                for (polygon in polygons) {
                    val count = polygon.size / 2
                    if (count < 3) continue
                    var previous = count - 1
                    for (index in 0 until count) {
                        val ax = polygon[previous * 2] * scale
                        val ay = -polygon[previous * 2 + 1] * scale
                        val bx = polygon[index * 2] * scale
                        val by = -polygon[index * 2 + 1] * scale
                        if (ay != by) {
                            val slope = (bx - ax) / (by - ay)
                            edgeX0[edges] = ax - ay * slope
                            edgeSlope[edges] = slope
                            edgeMinY[edges] = minOf(ay, by)
                            edgeMaxY[edges] = maxOf(ay, by)
                            edgeDir[edges] = if (by > ay) 1 else -1
                            edges++
                        }
                        previous = index
                    }
                }
                if (edges > 0) {
                    FlattenedGlyph(
                        edgeX0, edgeSlope, edgeMinY, edgeMaxY, edgeDir, edges,
                        pathBounds.left * scale,
                        -pathBounds.bottom * scale,
                        pathBounds.right * scale,
                        -pathBounds.top * scale,
                    )
                } else {
                    null
                }
            } else {
                null
            }
        }
        if (outlineCache.size >= 4096) outlineCache.keys.firstOrNull()?.let(outlineCache::remove)
        outlineCache[key] = result
        return result
    }

    private fun rasterizeGlyph(glyph: Int, size: Float, fractionX: Float, fractionY: Float): CachedGlyphMask {
        val path = path(glyph) ?: return EMPTY_GLYPH_MASK
        val outline = flattenedOutline(path, glyph, size) ?: return EMPTY_GLYPH_MASK
        val boundsLeft = outline.left + fractionX
        val boundsTop = outline.top + fractionY
        val left = floor(boundsLeft).toInt()
        val top = floor(boundsTop).toInt()
        val width = ceil(outline.right + fractionX).toInt() - left
        val height = ceil(outline.bottom + fractionY).toInt() - top
        if (width <= 0 || height <= 0) return EMPTY_GLYPH_MASK
        val offsetX = fractionX - left
        val offsetY = fractionY - top
        val edges = outline.edgeCount
        val alpha = ByteArray(width * height)
        if (scratchCoverage.size < width) scratchCoverage = FloatArray(width)
        val coverage = scratchCoverage
        val subCrossX = scratchCrossX
        val subCrossDir = scratchCrossDir
        for (subsample in 0 until GLYPH_SUBSAMPLES) {
            if (subCrossX[subsample].size < edges) {
                val capacity = maxOf(edges, subCrossX[subsample].size * 2, 16)
                scratchCrossX[subsample] = FloatArray(capacity)
                scratchCrossDir[subsample] = IntArray(capacity)
            }
        }
        val subCounts = IntArray(GLYPH_SUBSAMPLES)
        val rowWeight = 1f / GLYPH_SUBSAMPLES
        val halfStep = rowWeight * 0.5f
        val edgeX0 = outline.edgeX0
        val edgeSlope = outline.edgeSlope
        val edgeMinY = outline.edgeMinY
        val edgeMaxY = outline.edgeMaxY
        val edgeDir = outline.edgeDir
        for (y in 0 until height) {
            coverage.fill(0f)
            subCounts.fill(0)
            val rowTop = y.toFloat()
            val rowBottom = rowTop + 1f
            for (edge in 0 until edges) {
                val minY = edgeMinY[edge]
                val maxY = edgeMaxY[edge]
                if (maxY + offsetY <= rowTop || minY + offsetY >= rowBottom) continue
                val slope = edgeSlope[edge]
                val x0 = edgeX0[edge] + offsetX - offsetY * slope
                val direction = edgeDir[edge]
                val shiftedMinY = minY + offsetY
                val shiftedMaxY = maxY + offsetY
                var sy = rowTop + halfStep
                for (subsample in 0 until GLYPH_SUBSAMPLES) {
                    if (sy >= shiftedMinY && sy < shiftedMaxY) {
                        val crossings = subCounts[subsample]
                        subCrossX[subsample][crossings] = x0 + sy * slope
                        subCrossDir[subsample][crossings] = direction
                        subCounts[subsample] = crossings + 1
                    }
                    sy += rowWeight
                }
            }
            for (subsample in 0 until GLYPH_SUBSAMPLES) {
                val crossings = subCounts[subsample]
                if (crossings == 0) continue
                val crossX = subCrossX[subsample]
                val crossDir = subCrossDir[subsample]
                for (index in 1 until crossings) {
                    val x = crossX[index]
                    val direction = crossDir[index]
                    var cursor = index - 1
                    while (cursor >= 0 && crossX[cursor] > x) {
                        crossX[cursor + 1] = crossX[cursor]
                        crossDir[cursor + 1] = crossDir[cursor]
                        cursor--
                    }
                    crossX[cursor + 1] = x
                    crossDir[cursor + 1] = direction
                }
                var winding = 0
                var inside = false
                var spanStart = 0f
                for (index in 0 until crossings) {
                    val wasInside = inside
                    winding += crossDir[index]
                    inside = winding != 0
                    val crossingX = crossX[index]
                    if (!wasInside && inside) {
                        spanStart = crossingX
                    } else if (wasInside && !inside) {
                        val spanLeft = maxOf(spanStart, 0f)
                        val spanRight = minOf(crossingX, width.toFloat())
                        if (spanRight > spanLeft) {
                            val first = floor(spanLeft).toInt().coerceIn(0, width - 1)
                            val last = floor(spanRight).toInt().coerceIn(0, width - 1)
                            if (first == last) {
                                coverage[first] += (spanRight - spanLeft) * rowWeight
                            } else {
                                coverage[first] += ((first + 1).toFloat() - spanLeft) * rowWeight
                                for (pixelX in first + 1 until last) coverage[pixelX] += rowWeight
                                coverage[last] += (spanRight - last.toFloat()) * rowWeight
                            }
                        }
                    }
                }
            }
            val row = y * width
            for (x in 0 until width) {
                val value = coverage[x].coerceAtMost(1f)
                if (value > 0f) {
                    alpha[row + x] = (value * 255f).roundToInt().coerceIn(0, 255).toByte()
                }
            }
        }
        return CachedGlyphMask(alpha, width, height, left, top)
    }

    companion object {
        private val EMPTY_GLYPH_MASK = CachedGlyphMask(ByteArray(0), 0, 0, 0, 0)
    }
}

private class ColorClip(
    val path: Path? = null,
    val rect: Rect? = null,
    val fillType: PathFillType = PathFillType.NonZero,
    val pushed: Boolean = false,
)

private class ColorGlyphImage(val bitmap: ImageBitmap, val extents: HbGlyphExtents?)
