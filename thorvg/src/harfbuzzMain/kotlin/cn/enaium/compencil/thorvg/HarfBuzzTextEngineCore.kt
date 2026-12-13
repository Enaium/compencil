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
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextEngine
import cn.enaium.compencil.graphics.text.TextLayout
import cn.enaium.compencil.graphics.text.TextLine
import cn.enaium.compencil.graphics.text.TextMeasureRequest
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
    ) : AutoCloseable {
        override fun close() {
            outlineFont.close()
            font.close()
            face.close()
            blob.close()
        }
    }

    private val faces = (listOf(primaryFont) + fallbackFonts).map { bytes ->
        val blob = HbBlob.fromBytes(bytes)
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
            GlyphPaths(outlineFont, isColor = face.hasColorPaint() || face.hasColorSvg() || face.otColorHasPng()),
            face.hasColorPaint() || face.hasColorSvg() || face.otColorHasPng(),
        )
    }
    private var colorFace: Face? = null
    private var colorFaceLoaded = false
    private val cache = LinkedHashMap<TextMeasureRequest, TextLayout>()
    private var closed = false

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
            Face(blob, face, font, outlineFont, GlyphPaths(outlineFont, isColor = true), isColor = true)
        } catch (_: Exception) {
            null
        }
        return colorFace
    }

    override fun measureAdvance(request: TextMeasureRequest): Float = shapeRequest(request).first

    override fun layout(request: TextMeasureRequest): TextLayout {
        cache[request]?.let { return it }
        val result = layoutRequest(request)
        if (cache.size >= 128) cache.remove(cache.keys.first())
        cache[request] = result
        return result
    }

    private fun layoutRequest(request: TextMeasureRequest): TextLayout {
        check(!closed) { "text engine is closed" }
        val style = request.style
        val size = with(request.density) { style.fontSize.toPx() }.coerceAtLeast(1f)
        val maxWidth = if (request.maxWidth == Int.MAX_VALUE) Float.MAX_VALUE else request.maxWidth.toFloat()
        val rtl = request.layoutDirection == LayoutDirection.Rtl
        val builder = DisplayListBuilder()
        var colorBuilder: DisplayListBuilder? = null
        val lines = ArrayList<TextLine>()
        var maxAdvance = 0f
        var y = 0f
        var lineHeight = 1
        val layout = selectFace(request.text) ?: return emptyLayout(request)
        configure(layout, size)
        val fallbackLayouts = faces.filter { it !== layout }.map { it.also { f -> configure(f, size) } }
        val paragraphs = request.text.split('\n')
        for (paragraph in paragraphs) {
            val wrapped = wrap(paragraph, maxWidth, size, layout, fallbackLayouts, rtl)
            if (wrapped.isEmpty()) {
                lines.add(TextLine("", 0, y.roundToInt(), (y + lineHeight).roundToInt(), 0, 0, 0))
                y += lineHeight
                continue
            }
            for (lineText in wrapped) {
                val shaped = shapeLine(lineText, size, layout, fallbackLayouts, rtl)
                val ascent = (layout.font.extents.ascender / 64f).coerceAtLeast(1f)
                val descent = (-layout.font.extents.descender / 64f).coerceAtLeast(0f)
                val gap = layout.font.extents.lineGap / 64f
                lineHeight = (ascent + descent + gap).roundToInt().coerceAtLeast(1)
                if (style.lineHeight.isSpecified) {
                    lineHeight = with(request.density) { style.lineHeight.toPx() }.roundToInt().coerceAtLeast(1)
                }
                val alignWidth = if (maxWidth == Float.MAX_VALUE) shaped.advance else maxWidth
                val left = when (style.textAlign) {
                    TextAlign.Center -> ((alignWidth - shaped.advance) / 2f).coerceAtLeast(0f)
                    TextAlign.End -> (alignWidth - shaped.advance).coerceAtLeast(0f)
                    TextAlign.Start, TextAlign.Justify -> 0f
                }
                val baseline = y + ascent + if (style.lineHeight.isSpecified) {
                    (lineHeight - (ascent + descent + gap)).coerceAtLeast(0f) / 2f
                } else 0f
                lines.add(TextLine(
                    text = lineText,
                    left = left.roundToInt(),
                    top = y.roundToInt(),
                    baseline = baseline.roundToInt(),
                    width = shaped.advance.roundToInt(),
                    sourceStart = 0,
                    sourceEnd = lineText.length,
                ))
                var pen = left
                for (glyph in shaped.glyphs) {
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
                            }
                        }
                    } else {
                        val path = glyph.outline
                        if (path != null) {
                            val glyphY = baseline - glyph.yOffset
                            val transformed = path.transformed(Matrix(scale, 0f, 0f, -scale, x, glyphY))
                            if (!transformed.isEmpty) {
                                builder.drawPath(transformed, Brush.Solid(Color.White), fillType = PathFillType.NonZero)
                            }
                        }
                    }
                    pen += glyph.xAdvance
                }
                maxAdvance = maxOf(maxAdvance, shaped.advance)
                y += lineHeight
            }
        }
        val alignmentBox = rtl || style.textAlign != TextAlign.Start
        val width = if (request.maxWidth == Int.MAX_VALUE || !alignmentBox) {
            ceil(maxAdvance).toInt().coerceIn(1, request.maxWidth.coerceAtLeast(1))
        } else {
            request.maxWidth.coerceAtLeast(1)
        }
        val height = if (request.maxHeight == Int.MAX_VALUE) ceil(y).toInt().coerceAtLeast(1)
        else minOf(request.maxHeight, ceil(y).toInt().coerceAtLeast(1))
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
            lines = lines.take(style.maxLines.coerceAtLeast(1)),
            mask = mask,
            lineHeight = lineHeight,
            decoration = style.decoration,
            maxLineWidth = ceil(maxAdvance).toInt(),
            colorMask = colorMask,
        )
    }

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
        val size = with(request.density) { request.style.fontSize.toPx() }.coerceAtLeast(1f)
        val face = selectFace(request.text) ?: return 0f to Unit
        configure(face, size)
        val line = shapeLine(
            request.text.substringBefore('\n').substringBefore('\r'), size, face,
            faces.filter { it !== face }.also { list -> list.forEach { configure(it, size) } },
            request.layoutDirection == LayoutDirection.Rtl,
        )
        return line.advance to Unit
    }

    private fun configure(face: Face, size: Float) {
        val scale = (size * 64f).roundToInt().coerceAtLeast(1)
        face.font.setScale(scale, scale)
        face.font.setPpem(size.roundToInt().coerceAtLeast(1), size.roundToInt().coerceAtLeast(1))
    }

    private fun selectFace(text: String): Face? {
        val codepoints = text.toCodePoints()
        faces.firstOrNull { entry ->
            codepoints.all { cp -> entry.font.glyph(cp)?.let { it != 0 } == true }
        }?.let { return it }
        colorFace()?.let { entry ->
            if (codepoints.all { cp -> entry.font.glyph(cp)?.let { it != 0 } == true }) return entry
        }
        return faces.firstOrNull()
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
        primary: Face,
        fallbacks: List<Face>,
        rtl: Boolean,
    ): List<String> {
        if (paragraph.isEmpty()) return emptyList()
        if (maxWidth == Float.MAX_VALUE) return listOf(paragraph)
        val result = ArrayList<String>()
        var current = StringBuilder()
        for (word in paragraph.split(' ')) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            val advance = shapeLine(candidate, size, primary, fallbacks, rtl).advance
            if (current.isNotEmpty() && advance > maxWidth) {
                result.add(current.toString())
                current = StringBuilder(word)
            } else {
                current = StringBuilder(candidate)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun shapeLine(
        text: String,
        size: Float,
        primary: Face,
        fallbacks: List<Face>,
        rtl: Boolean,
    ): ShapedLine {
        if (text.isEmpty()) return ShapedLine(emptyList(), 0f)
        val glyphs = ArrayList<ShapedGlyph>()
        var advance = 0f
        for (run in splitRuns(text)) {
            val shaped = shapeRun(run.text, size, run.face, rtl)
            glyphs.addAll(shaped.glyphs)
            advance += shaped.advance
        }
        return ShapedLine(glyphs, advance)
    }

    private data class TextRun(val face: Face, val text: String)

    private fun splitRuns(text: String): List<TextRun> {
        if (text.isEmpty()) return emptyList()
        val result = ArrayList<TextRun>()
        var runStart = 0
        var runFace: Face? = null
        var index = 0
        while (index < text.length) {
            val first = text[index].code
            val step = if (first in 0xD800..0xDBFF && index + 1 < text.length &&
                text[index + 1].code in 0xDC00..0xDFFF
            ) 2 else 1
            val codepoint = if (step == 2) {
                0x10000 + ((first - 0xD800) shl 10) + (text[index + 1].code - 0xDC00)
            } else {
                first
            }
            val selected = faceFor(codepoint) ?: faces.first()
            if (runFace == null) {
                runFace = selected
            } else if (selected !== runFace) {
                result.add(TextRun(runFace!!, text.substring(runStart, index)))
                runStart = index
                runFace = selected
            }
            index += step
        }
        runFace?.let { result.add(TextRun(it, text.substring(runStart))) }
        return result
    }

    private fun faceFor(codepoint: Int): Face? {
        for (face in faces) {
            if (face.font.glyph(codepoint)?.let { it != 0 } == true) return face
        }
        return colorFace()?.takeIf { face ->
            face.font.glyph(codepoint)?.let { it != 0 } == true
        } ?: faces.firstOrNull()
    }

    private fun shapeRun(text: String, size: Float, face: Face, rtl: Boolean): ShapedLine {
        configure(face, size)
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
