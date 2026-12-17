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
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.geometry.roundToIntCompat
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.harfbuzz.HarfBuzz
import cn.enaium.harfbuzz.HbBlob
import cn.enaium.harfbuzz.HbBuffer
import cn.enaium.harfbuzz.HbDirection
import cn.enaium.harfbuzz.HbFace
import cn.enaium.harfbuzz.HbFont
import cn.enaium.harfbuzz.HbGlyphExtents
import cn.enaium.harfbuzz.HbPaintOp
import cn.enaium.harfbuzz.HbPathCommand
import cn.enaium.harfbuzz.HbVariation
import cn.enaium.harfbuzz.drawPath
import cn.enaium.harfbuzz.hasColorPaint
import cn.enaium.harfbuzz.hasColorSvg
import cn.enaium.harfbuzz.otColorHasPng
import cn.enaium.harfbuzz.paintGlyph
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * HarfBuzz-shaped text with HarfBuzz outline extraction and an explicit
 * fallback face chain. The local `cn.enaium.harfbuzz:harfbuzz-kmp` binding
 * supplies shaping and glyph outlines on the JVM without a JVM-side shaping
 * or TrueType outline reimplementation.
 */
class HarfBuzzTextEngine(
    primaryFont: ByteArray,
    fallbackFonts: List<ByteArray> = emptyList(),
    private val colorFontPath: String? = null,
) : TextEngine, AutoCloseable {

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
    ) : AutoCloseable {
        override fun close() {
            outlineFont.close()
            font.close()
            face.close()
            blob.close()
        }
    }

    private fun createFace(
        bytes: ByteArray,
        name: String,
        family: String,
        weight: FontWeight,
        style: FontStyle,
    ): Face {
        val blob = HbBlob.fromBytes(bytes)
        val face = HbFace.create(blob)
        val font = HbFont.create(face)
        val outlineFont = HbFont.create(face).apply {
            setScale(face.upem, face.upem)
            setPpem(face.upem, face.upem)
        }
        val color = face.hasColorPaint() || face.hasColorSvg() || face.otColorHasPng()
        return Face(
            blob,
            face,
            font,
            outlineFont,
            GlyphPaths(outlineFont, isColor = color),
            color,
            name,
            family,
            weight,
            style,
        )
    }

    private val faces = (listOf(primaryFont) + fallbackFonts).mapIndexed { index, bytes ->
        createFace(
            bytes,
            if (index == 0) "primary" else "fallback-$index",
            "",
            FontWeight.Normal,
            FontStyle.Normal,
        )
    }
    private val registryFaces = HashMap<String, Face>()
    private val dynamicFaces = HashMap<String, Face>()
    private var colorFace: Face? = null
    private var colorFaceLoaded = false
    private val cache = LinkedHashMap<TextMeasureRequest, TextLayout>()
    private var registryGeneration: Long = -1L
    private var closed = false

    private fun syncRegistry() {
        val generation = ThorVgFontRegistry.generation
        if (generation == registryGeneration) return
        registryGeneration = generation
        cache.clear()
        registryFaces.values.forEach { it.close() }
        registryFaces.clear()
        dynamicFaces.values.forEach { it.close() }
        dynamicFaces.clear()
    }

    private fun colorFace(): Face? {
        if (colorFaceLoaded) return colorFace
        colorFaceLoaded = true
        val path = colorFontPath ?: return null
        colorFace = try {
            val blob = HbBlob.fromFile(path)
            val face = HbFace.create(blob)
            val font = HbFont.create(face)
            val outlineFont = HbFont.create(face).apply {
                setScale(face.upem, face.upem)
                setPpem(face.upem, face.upem)
            }
            Face(
                blob,
                face,
                font,
                outlineFont,
                GlyphPaths(outlineFont, isColor = true),
                isColor = true,
                name = "color-emoji",
                family = "emoji",
                weight = FontWeight.Normal,
                style = FontStyle.Normal,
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
            val key = buildString {
                append(registered.name)
                append('|').append(registered.weight.value)
                append('|').append(registered.style.name)
                append('|').append(bytes.contentHashCode())
                append('|').append(registryGeneration)
            }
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
        val key = buildString {
            append(candidate.name)
            append('-').append(candidate.weight.value)
            append('-').append(candidate.style.name)
            append('-').append(bytes.contentHashCode())
            append('-').append(registryGeneration)
        }
        dynamicFaces[key]?.let { return it }
        val created = try {
            createFace(bytes, candidate.name, candidate.name, candidate.weight, candidate.style)
        } catch (_: Exception) {
            return null
        }
        dynamicFaces[key] = created
        return created
    }

    private fun orderedFaces(style: TextStyle): List<Face> {
        syncRegistry()
        val family = style.fontFamily ?: return faces
        if (family == FontFamily.Default) return faces
        val preferred = ArrayList<Face>()
        for (candidate in ThorVgFontRegistry.candidates(family, style.fontWeight, style.fontStyle)) {
            val face = ensureFace(candidate) ?: continue
            if (preferred.none { it === face }) preferred.add(face)
        }
        if (preferred.isEmpty()) return faces
        val result = ArrayList<Face>(preferred.size + faces.size)
        result.addAll(preferred)
        for (face in faces) if (result.none { it === face }) result.add(face)
        return result
    }

    override fun measureAdvance(request: TextMeasureRequest): Float {
        syncRegistry()
        return shapeRequest(request).first
    }

    override fun layout(request: TextMeasureRequest): TextLayout {
        syncRegistry()
        cache[request]?.let { return it }
        val result = layoutRequest(request)
        if (cache.size >= 128) cache.remove(cache.keys.first())
        cache[request] = result
        return result
    }

    private fun layoutRequest(request: TextMeasureRequest): TextLayout {
        check(!closed) { "text engine is closed" }
        syncRegistry()
        val style = request.style
        val size = with(request.density) { style.fontSize.toPx() }.coerceAtLeast(1f)
        val maxWidth = if (request.maxWidth == Int.MAX_VALUE) Float.MAX_VALUE else request.maxWidth.toFloat()
        val rtl = request.layoutDirection == LayoutDirection.Rtl
        val letterSpacing = with(request.density) { style.letterSpacing.toPx() }
        val builder = DisplayListBuilder()
        var colorBuilder: DisplayListBuilder? = null
        val lines = ArrayList<TextLine>()
        var maxAdvance = 0f
        var maxInkBottom = 0f
        var y = 0f
        val ordered = orderedFaces(style)
        val layout = selectFace(request.text, ordered) ?: return emptyLayout(request)
        ordered.forEach { configure(it, size, style) }
        colorFace()?.let { configure(it, size, style) }
        val ascent = (layout.font.extents.ascender / 64f).coerceAtLeast(1f)
        val descent = (-layout.font.extents.descender / 64f).coerceAtLeast(0f)
        val gap = layout.font.extents.lineGap / 64f
        var lineHeight = (ascent + descent + gap).roundToInt().coerceAtLeast(1)
        if (style.lineHeight.isSpecified) {
            lineHeight = with(request.density) { style.lineHeight.toPx() }.roundToInt().coerceAtLeast(1)
        }

        val maxLines = style.maxLines.coerceAtLeast(1)
        val allLines = ArrayList<SourceLine>()
        var paragraphStart = 0
        for (paragraph in request.text.split('\n')) {
            val wrapped = wrap(paragraph, maxWidth, size, ordered, rtl, letterSpacing)
            if (wrapped.isEmpty()) {
                allLines.add(SourceLine("", paragraphStart, paragraphStart))
            } else {
                wrapped.forEach { line ->
                    allLines.add(
                        SourceLine(
                            line.text,
                            paragraphStart + line.start,
                            paragraphStart + line.end,
                        ),
                    )
                }
            }
            paragraphStart += paragraph.length + 1
        }
        val visibleLines = if (allLines.size > maxLines) {
            val kept = allLines.subList(0, maxLines).toMutableList()
            if (style.overflow == TextOverflow.Ellipsis) {
                val last = kept.last()
                kept[kept.lastIndex] = last.copy(
                    text = ellipsize(last.text, maxWidth, size, ordered, rtl, letterSpacing),
                )
            }
            kept
        } else {
            allLines
        }

        for (line in visibleLines) {
            val shaped = shapeLine(line.text, size, ordered, rtl, letterSpacing)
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
            lines.add(
                TextLine(
                    text = line.text,
                    left = left.roundToInt(),
                    top = y.roundToInt(),
                    baseline = baseline.roundToInt(),
                    width = shaped.advance.roundToInt(),
                    sourceStart = line.start,
                    sourceEnd = line.end,
                ),
            )
            var pen = left
            for ((index, glyph) in shaped.glyphs.withIndex()) {
                val x = pen + glyph.xOffset
                val scale = size / glyph.face.outline.upem
                val color = glyph.color
                if (color != null) {
                    val extents = color.extents
                    if (extents != null) {
                        val leftX = x + extents.xBearing * scale
                        val topY = baseline - glyph.yOffset - extents.yBearing * scale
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
                    val path = glyph.outline
                    if (path != null) {
                        val glyphY = baseline - glyph.yOffset
                        val transformed = path.transformed(Matrix(scale, 0f, 0f, -scale, x, glyphY))
                        if (!transformed.isEmpty) {
                            builder.drawPath(transformed, Brush.Solid(Color.White), fillType = PathFillType.NonZero)
                            maxInkBottom = maxOf(maxInkBottom, transformed.bounds().bottom)
                        }
                    }
                }
                pen += glyph.xAdvance
                if (index != shaped.glyphs.lastIndex) pen += letterSpacing
            }
            maxAdvance = maxOf(maxAdvance, shaped.advance)
            y += lineHeight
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
        val raster = SoftwareRenderer(width, height, Color.Transparent)
        raster.render(builder.build())
        val mask = ImageBitmap(width, height, raster.pixels)
        raster.close()
        val colorMask = colorBuilder?.let { commands ->
            val colorRaster = SoftwareRenderer(width, height, Color.Transparent)
            colorRaster.render(commands.build())
            ImageBitmap(width, height, colorRaster.pixels).also { colorRaster.close() }
        }
        return TextLayout(
            width = width,
            height = height,
            lines = lines,
            mask = mask,
            lineHeight = lineHeight,
            decoration = style.decoration,
            maxLineWidth = ceil(maxAdvance).toInt(),
            colorMask = colorMask,
        )
    }

    private data class SourceLine(val text: String, val start: Int, val end: Int)

    private data class ShapedGlyph(
        val face: Face,
        val outline: Path?,
        val color: ColorGlyphImage?,
        val xAdvance: Float,
        val yAdvance: Float,
        val xOffset: Float,
        val yOffset: Float,
    )

    private data class ShapedLine(val glyphs: List<ShapedGlyph>, val advance: Float)

    private fun shapeRequest(request: TextMeasureRequest): Pair<Float, Unit> {
        check(!closed) { "text engine is closed" }
        syncRegistry()
        val size = with(request.density) { request.style.fontSize.toPx() }.coerceAtLeast(1f)
        val ordered = orderedFaces(request.style)
        val face = selectFace(request.text, ordered) ?: return 0f to Unit
        ordered.forEach { configure(it, size, request.style) }
        colorFace()?.let { configure(it, size, request.style) }
        val letterSpacing = with(request.density) { request.style.letterSpacing.toPx() }
        val line = shapeLine(
            request.text.substringBefore('\n').substringBefore('\r'),
            size,
            ordered,
            request.layoutDirection == LayoutDirection.Rtl,
            letterSpacing,
        )
        return line.advance to Unit
    }

    private fun configure(face: Face, size: Float, style: TextStyle) {
        val scale = (size * 64f).roundToInt().coerceAtLeast(1)
        face.font.setScale(scale, scale)
        face.font.setPpem(size.roundToInt().coerceAtLeast(1), size.roundToInt().coerceAtLeast(1))
        val variations = style.fontVariationSettings?.settings.orEmpty().mapNotNull { setting ->
            runCatching { HbVariation.fromString("${setting.axisName}=${setting.value}") }.getOrNull()
        }
        val bold = syntheticBold(style.fontWeight.value)
        val slant = if (style.fontStyle == FontStyle.Italic) 0.2f else 0f
        face.font.setVariations(variations)
        face.font.setSyntheticBold(bold)
        face.font.setSyntheticSlant(slant)
        // Outlines are drawn from a separate upem-scaled font. Apply the same
        // style state there and invalidate cached paths when it changes.
        face.outlineFont.setVariations(variations)
        face.outlineFont.setSyntheticBold(bold)
        face.outlineFont.setSyntheticSlant(slant)
        face.outline.prepare(bold, slant, variations)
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

    private fun selectFace(text: String, availableFaces: List<Face> = faces): Face? {
        val codepoints = text.toCodePoints()
        availableFaces.firstOrNull { entry ->
            codepoints.all { cp -> entry.font.glyph(cp)?.let { it != 0 } == true }
        }?.let { return it }
        colorFace()?.let { entry ->
            if (codepoints.all { cp -> entry.font.glyph(cp)?.let { it != 0 } == true }) return entry
        }
        return availableFaces.firstOrNull() ?: faces.firstOrNull()
    }

    private fun String.toCodePoints(): IntArray {
        val result = ArrayList<Int>(length)
        var index = 0
        while (index < length) {
            val first = this[index].code
            val cp = if (first in 0xD800..0xDBFF && index + 1 < length) {
                val second = this[index + 1].code
                if (second in 0xDC00..0xDFFF) {
                    0x10000 + ((first - 0xD800) shl 10) + (second - 0xDC00)
                } else {
                    first
                }
            } else {
                first
            }
            result.add(cp)
            index += if (cp > 0xFFFF) 2 else 1
        }
        return result.toIntArray()
    }

    private fun wrap(
        paragraph: String,
        maxWidth: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
    ): List<SourceLine> {
        if (paragraph.isEmpty()) return emptyList()
        if (maxWidth <= 0f) return listOf(SourceLine("", 0, 0))
        if (maxWidth == Float.MAX_VALUE) return listOf(SourceLine(paragraph, 0, paragraph.length))
        val result = ArrayList<SourceLine>()
        var start = 0
        while (start < paragraph.length) {
            while (start < paragraph.length && paragraph[start] == ' ') start++
            if (start >= paragraph.length) break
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
                if (shapeLine(candidate, size, availableFaces, rtl, letterSpacing).advance <= maxWidth) {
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
        if (previous == ' '.code || previous == '\t'.code) return true
        if (previous == '-'.code || previous == '/'.code) return true
        if (isCjk(previous) || isCjk(next)) return true
        return false
    }

    private fun isCjk(cp: Int): Boolean = cp in 0x2E80..0x2FFF || cp in 0x3040..0x30FF ||
        cp in 0x3400..0x4DBF || cp in 0x4E00..0x9FFF || cp in 0xF900..0xFAFF ||
        cp in 0xFF00..0xFFEF || cp in 0x20000..0x2FA1F

    private fun ellipsize(
        text: String,
        maxWidth: Float,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
    ): String {
        if (maxWidth == Float.MAX_VALUE) return text + "…"
        var end = text.length
        while (end > 0) {
            val candidate = text.substring(0, end) + "…"
            if (shapeLine(candidate, size, availableFaces, rtl, letterSpacing).advance <= maxWidth) return candidate
            end = previousScalar(text, end)
        }
        return "…"
    }

    private fun shapeLine(
        text: String,
        size: Float,
        availableFaces: List<Face>,
        rtl: Boolean,
        letterSpacing: Float,
    ): ShapedLine {
        if (text.isEmpty()) return ShapedLine(emptyList(), 0f)
        val glyphs = ArrayList<ShapedGlyph>()
        var advance = 0f
        for (run in splitRuns(text, rtl, availableFaces)) {
            val shaped = shapeRun(run.text, size, run.face, run.rtl)
            glyphs.addAll(shaped.glyphs)
            advance += shaped.advance
        }
        if (letterSpacing != 0f && glyphs.size > 1) {
            advance += letterSpacing * (glyphs.size - 1)
        }
        return ShapedLine(glyphs, advance)
    }

    private data class TextRun(val face: Face, val text: String, val rtl: Boolean = false)

    /**
     * Splits a line into runs that share a fallback face, bidi level and script.
     * Clusters are kept intact so combining marks, variation selectors and ZWJ
     * emoji sequences are never handed to different fonts.
     */
    private fun splitRuns(text: String, baseRtl: Boolean, availableFaces: List<Face>): List<TextRun> {
        if (text.isEmpty()) return emptyList()
        val clusters = ArrayList<IntRange>()
        var index = 0
        while (index < text.length) {
            val start = index
            var end = nextScalar(text, index)
            while (end < text.length && isClusterContinuation(text, start, end)) {
                end = nextScalar(text, end)
            }
            clusters.add(start until end)
            index = end
        }
        val runs = ArrayList<TextRun>()
        val baseLevel = if (baseRtl) 1 else 0
        var previousScript = 0
        for (cluster in clusters) {
            val codepoints = codepoints(text, cluster)
            val face = faceForCluster(codepoints, availableFaces) ?: return emptyList()
            val level = bidiLevel(codepoints, baseLevel)
            var script = codepoints.firstOrNull()?.let(::scriptOf) ?: 0
            if (script == 0 || script < 0) script = previousScript
            previousScript = if (script > 0) script else previousScript
            val runText = text.substring(cluster.first, cluster.last + 1)
            val rtlRun = level == 1
            val last = runs.lastOrNull()
            if (last != null && last.face === face && last.rtl == rtlRun && scriptOfRun(last.text) == script) {
                runs[runs.lastIndex] = last.copy(text = last.text + runText)
            } else {
                runs.add(TextRun(face, runText, rtlRun))
            }
        }
        if (baseRtl) runs.reverse()
        return runs
    }

    private fun scriptOfRun(text: String): Int {
        var script = 0
        var index = 0
        while (index < text.length) {
            val cp = codePointAt(text, index)
            val next = scriptOf(cp)
            if (next > 0) script = next
            index += if (cp > 0xFFFF) 2 else 1
        }
        return script
    }

    private fun faceForCluster(codepoints: IntArray, availableFaces: List<Face>): Face? {
        availableFaces.firstOrNull { face -> codepoints.all { cp -> face.font.glyph(cp)?.let { it != 0 } == true } }
            ?.let { return it }
        colorFace()?.takeIf { face -> codepoints.all { cp -> face.font.glyph(cp)?.let { it != 0 } == true } }
            ?.let { return it }
        val base = codepoints.firstOrNull() ?: return availableFaces.firstOrNull() ?: faces.firstOrNull()
        return faceFor(base, availableFaces)
    }

    private fun faceFor(codepoint: Int, availableFaces: List<Face> = faces): Face? {
        for (face in availableFaces) {
            if (face.font.glyph(codepoint)?.let { it != 0 } == true) return face
        }
        return colorFace()?.takeIf { face ->
            face.font.glyph(codepoint)?.let { it != 0 } == true
        } ?: availableFaces.firstOrNull() ?: faces.firstOrNull()
    }

    private fun isClusterContinuation(text: String, clusterStart: Int, index: Int): Boolean {
        val previous = codePointAt(text, previousScalar(text, index))
        val cp = codePointAt(text, index)
        if (isCombining(cp) || cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF) return true
        if (cp == 0x200D || previous == 0x200D) return true
        if (cp in 0x1F3FB..0x1F3FF || cp == 0x20E3) return true
        if (cp in 0xE0020..0xE007F) return true
        if (cp in 0x1F1E6..0x1F1FF && previous in 0x1F1E6..0x1F1FF) {
            return clusterStart == previousScalar(text, previousScalar(text, index))
        }
        if (previous == 0x000D && cp == 0x000A) return true
        return false
    }

    private fun bidiLevel(codepoints: IntArray, baseLevel: Int): Int {
        for (cp in codepoints) {
            when (cp) {
                in 0x0590..0x08FF, in 0xFB1D..0xFDFF, in 0xFE70..0xFEFF, in 0x10800..0x10FFF -> return 1
                in 0x0041..0x005A, in 0x0061..0x007A, in 0x00C0..0x02FF,
                in 0x0370..0x052F, in 0x0900..0x1FFF, in 0x2C00..0xD7FF,
                in 0x1E00..0x1FFF -> return 0
            }
        }
        return baseLevel
    }

    private fun isCombining(cp: Int): Boolean = cp in 0x0300..0x036F ||
        cp in 0x1AB0..0x1AFF || cp in 0x1DC0..0x1DFF || cp in 0x20D0..0x20FF || cp in 0xFE20..0xFE2F

    private fun scriptOf(cp: Int): Int = when (cp) {
        in 0x0041..0x007A, in 0x00C0..0x024F, in 0x1E00..0x1EFF -> 1 // Latin
        in 0x0370..0x03FF, in 0x1F00..0x1FFF -> 2 // Greek
        in 0x0400..0x052F, in 0x2DE0..0x2DFF, in 0xA640..0xA69F -> 3 // Cyrillic
        in 0x0590..0x05FF, in 0xFB1D..0xFB4F -> 4 // Hebrew
        in 0x0600..0x06FF, in 0x0750..0x077F, in 0x08A0..0x08FF, in 0xFB50..0xFDFF, in 0xFE70..0xFEFF -> 5 // Arabic
        in 0x0900..0x097F -> 6 // Devanagari
        in 0x0E00..0x0E7F -> 7 // Thai
        in 0x2E80..0x2FFF, in 0x3400..0x4DBF, in 0x4E00..0x9FFF, in 0xF900..0xFAFF, in 0x20000..0x2FA1F -> 8 // Han
        in 0x3040..0x309F -> 9 // Hiragana
        in 0x30A0..0x30FF -> 10 // Katakana
        in 0x1100..0x11FF, in 0xAC00..0xD7AF -> 11 // Hangul
        else -> 0
    }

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

    private fun shapeRun(text: String, size: Float, face: Face, rtl: Boolean): ShapedLine {
        val buffer = HbBuffer.create()
        try {
            buffer.addText(text)
            buffer.guessSegmentProperties()
            if (rtl) buffer.direction = HbDirection.RTL
            HarfBuzz.shape(face.font, buffer)
            val infos = buffer.glyphInfos()
            val positions = buffer.glyphPositions()
            var advance = 0f
            val glyphs = ArrayList<ShapedGlyph>(infos.size)
            for (index in infos.indices) {
                val info = infos[index]
                val position = positions.getOrNull(index) ?: break
                val color = if (face.isColor) face.outline.color(info.glyphId) else null
                val outline = if (color == null) face.outline.path(info.glyphId) else null
                glyphs.add(ShapedGlyph(
                    face = face,
                    outline = outline,
                    color = color,
                    xAdvance = position.xAdvance / 64f,
                    yAdvance = position.yAdvance / 64f,
                    xOffset = position.xOffset / 64f,
                    yOffset = position.yOffset / 64f,
                ))
                advance += abs(position.xAdvance / 64f)
            }
            return ShapedLine(glyphs, advance)
        } finally {
            buffer.close()
        }
    }

    private fun emptyLayout(request: TextMeasureRequest): TextLayout {
        val width = if (request.maxWidth == Int.MAX_VALUE) 1 else request.maxWidth.coerceAtLeast(1)
        val height = if (request.maxHeight == Int.MAX_VALUE) 1 else request.maxHeight.coerceAtLeast(1)
        return TextLayout(width, height, emptyList(), ImageBitmap.transparent(width, height), 1, request.style.decoration, 0)
    }

    override fun close() {
        if (closed) return
        closed = true
        cache.clear()
        faces.forEach { it.close() }
        registryFaces.values.forEach { it.close() }
        registryFaces.clear()
        dynamicFaces.values.forEach { it.close() }
        dynamicFaces.clear()
        colorFace?.close()
        colorFace = null
    }
}

/**
 * Extracts glyph outlines through HarfBuzz's draw API. The outline font is
 * scaled to units-per-em, so path coordinates stay in font units and can be
 * shared by every text size.
 */
private class GlyphPaths(private val font: HbFont, private val isColor: Boolean) {
    val upem: Float = font.face.upem.toFloat().coerceAtLeast(1f)
    private val cache = HashMap<Int, Path?>()
    private val colorCache = HashMap<Int, ColorGlyphImage?>()
    private var preparedBold: Float? = null
    private var preparedSlant: Float? = null
    private var preparedVariations: List<HbVariation>? = null

    /** Clears cached glyph artwork when synthetic style or variation axes change. */
    fun prepare(bold: Float, slant: Float, variations: List<HbVariation>) {
        if (preparedBold == bold && preparedSlant == slant && preparedVariations == variations) return
        preparedBold = bold
        preparedSlant = slant
        preparedVariations = variations
        cache.clear()
        colorCache.clear()
    }

    fun color(glyph: Int): ColorGlyphImage? {
        if (!isColor || glyph < 0) return null
        if (colorCache.containsKey(glyph)) return colorCache[glyph]
        val result = try {
            font.paintGlyph(glyph)
                .filterIsInstance<HbPaintOp.Image>()
                .firstOrNull()
                ?.let { image ->
                    val bitmap = ThorVg.renderImage(image.bytes, image.width, image.height)
                    ColorGlyphImage(bitmap, image.extents ?: font.glyphExtents(glyph))
                }
        } catch (_: Exception) {
            null
        }
        colorCache[glyph] = result
        return result
    }

    fun path(glyph: Int): Path? {
        if (glyph < 0) return null
        if (cache.containsKey(glyph)) return cache[glyph]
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
        cache[glyph] = result
        return result
    }
}

private class ColorGlyphImage(val bitmap: ImageBitmap, val extents: HbGlyphExtents?)
