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

package cn.enaium.compencil.graphics.text

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Sp

/**
 * A font face description used by [FontFamily.Custom].
 *
 * [identity] is either a name registered with a text backend (for example
 * through ThorVG's font registry) or a stable identifier for embedded [data].
 * The [data] bytes are optional; engines that cannot load a face ignore it and
 * fall back to their default font.
 */
class Font(
    val identity: String,
    val weight: FontWeight = FontWeight.Normal,
    val style: FontStyle = FontStyle.Normal,
    val data: ByteArray? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Font) return false
        return identity == other.identity &&
            weight == other.weight &&
            style == other.style &&
            data.contentEquals(other.data)
    }

    override fun hashCode(): Int {
        var result = identity.hashCode()
        result = 31 * result + weight.hashCode()
        result = 31 * result + style.hashCode()
        result = 31 * result + (data?.contentHashCode() ?: 0)
        return result
    }

    override fun toString(): String = "Font(identity=$identity, weight=$weight, style=$style, data=${data?.size ?: 0})"

    companion object {
        /** Builds a font reference whose bytes are loaded through [FontResources]. */
        fun resource(
            resource: String,
            weight: FontWeight = FontWeight.Normal,
            style: FontStyle = FontStyle.Normal,
        ): Font = Font(
            identity = FontResources.identity(resource),
            weight = weight,
            style = style,
            data = FontResources.load(resource),
        )
    }
}

/** A family of font faces. Named families resolve to platform/registered fallbacks. */
sealed class FontFamily {

    /** The custom faces of this family, if it was created with [Custom]/[invoke]. */
    open val fonts: List<Font> get() = emptyList()

    data object Default : FontFamily()

    data object SansSerif : FontFamily()

    data object Serif : FontFamily()

    data object Monospace : FontFamily()

    data object Cursive : FontFamily()

    /** A family made of explicitly supplied faces. */
    class Custom(fonts: List<Font>) : FontFamily() {
        override val fonts: List<Font> = fonts.toList()

        override fun equals(other: Any?): Boolean = other is Custom && other.fonts == fonts

        override fun hashCode(): Int = fonts.hashCode()

        override fun toString(): String = "FontFamily.Custom($fonts)"
    }

    companion object {
        operator fun invoke(fonts: List<Font>): FontFamily = Custom(fonts)

        operator fun invoke(vararg fonts: Font): FontFamily = Custom(fonts.toList())
    }
}

/**
 * Styling for a range of characters in an [AnnotatedString].
 *
 * Unspecified properties ([Color] null, [Sp.Unspecified] sizes, null font
 * weight/style) inherit from the containing [TextStyle]. Later spans merged
 * over earlier spans override only the properties they set.
 */
data class SpanStyle(
    val color: Color? = null,
    val background: Color? = null,
    val fontSize: Sp = Sp.Unspecified,
    val fontWeight: FontWeight? = null,
    val fontStyle: FontStyle? = null,
    val letterSpacing: Sp = Sp.Unspecified,
    val lineHeight: Sp = Sp.Unspecified,
    val textDecoration: TextDecoration? = null,
    val fontFamily: FontFamily? = null,
    val fontSynthesis: FontSynthesis? = null,
) {

    fun merge(other: SpanStyle?): SpanStyle {
        if (other == null) return this
        return SpanStyle(
            color = other.color ?: color,
            background = other.background ?: background,
            fontSize = if (other.fontSize.isSpecified) other.fontSize else fontSize,
            fontWeight = other.fontWeight ?: fontWeight,
            fontStyle = other.fontStyle ?: fontStyle,
            letterSpacing = if (other.letterSpacing.isSpecified) other.letterSpacing else letterSpacing,
            lineHeight = if (other.lineHeight.isSpecified) other.lineHeight else lineHeight,
            textDecoration = other.textDecoration ?: textDecoration,
            fontFamily = other.fontFamily ?: fontFamily,
            fontSynthesis = other.fontSynthesis ?: fontSynthesis,
        )
    }

    operator fun plus(other: SpanStyle): SpanStyle = merge(other)
}

/** Styling applying to a whole paragraph in an [AnnotatedString]. */
data class ParagraphStyle(
    val textAlign: TextAlign? = null,
    val lineHeight: Sp = Sp.Unspecified,
    val lineHeightStyle: LineHeightStyle? = null,
) {

    fun merge(other: ParagraphStyle?): ParagraphStyle {
        if (other == null) return this
        return ParagraphStyle(
            textAlign = other.textAlign ?: textAlign,
            lineHeight = if (other.lineHeight.isSpecified) other.lineHeight else lineHeight,
            lineHeightStyle = other.lineHeightStyle ?: lineHeightStyle,
        )
    }

    operator fun plus(other: ParagraphStyle): ParagraphStyle = merge(other)
}

/** Applies a [SpanStyle] over this text style. */
fun TextStyle.merge(spanStyle: SpanStyle): TextStyle = copy(
    fontSize = if (spanStyle.fontSize.isSpecified) spanStyle.fontSize else fontSize,
    fontWeight = spanStyle.fontWeight ?: fontWeight,
    fontStyle = spanStyle.fontStyle ?: fontStyle,
    letterSpacing = if (spanStyle.letterSpacing.isSpecified) spanStyle.letterSpacing else letterSpacing,
    lineHeight = if (spanStyle.lineHeight.isSpecified) spanStyle.lineHeight else lineHeight,
    decoration = spanStyle.textDecoration ?: decoration,
    fontFamily = spanStyle.fontFamily ?: fontFamily,
    color = spanStyle.color ?: color,
    fontSynthesis = spanStyle.fontSynthesis ?: fontSynthesis,
)

/** Applies a [ParagraphStyle] over this text style. */
fun TextStyle.merge(paragraphStyle: ParagraphStyle): TextStyle = copy(
    textAlign = paragraphStyle.textAlign ?: textAlign,
    lineHeight = if (paragraphStyle.lineHeight.isSpecified) paragraphStyle.lineHeight else lineHeight,
    lineHeightStyle = paragraphStyle.lineHeightStyle ?: lineHeightStyle,
)

/** A styled string carrying span, paragraph and annotation ranges. */
class AnnotatedString(
    val text: String,
    val spanStyles: List<Range<SpanStyle>> = emptyList(),
    val paragraphStyles: List<Range<ParagraphStyle>> = emptyList(),
    val annotations: List<Range<Annotation>> = emptyList(),
) : CharSequence {

    override val length: Int get() = text.length

    override fun get(index: Int): Char = text[index]

    override fun subSequence(startIndex: Int, endIndex: Int): AnnotatedString {
        val start = startIndex.coerceIn(0, text.length)
        val end = endIndex.coerceIn(start, text.length)
        if (start == 0 && end == text.length) return this
        return AnnotatedString(
            text = text.substring(start, end),
            spanStyles = sliceRanges(spanStyles, start, end),
            paragraphStyles = sliceRanges(paragraphStyles, start, end),
            annotations = sliceRanges(annotations, start, end),
        )
    }

    /** Returns the plain string for a half-open range of this annotated text. */
    fun substring(start: Int, end: Int): String = text.substring(start.coerceIn(0, text.length), end.coerceIn(start.coerceIn(0, text.length), text.length))

    /**
     * The string annotations with the given [tag] whose ranges overlap
     * [start]..[end]. Returned ranges keep their original offsets.
     */
    fun getStringAnnotations(tag: String, start: Int, end: Int): List<Range<StringAnnotation>> =
        annotations.filter { it.item is StringAnnotation && (it.item as StringAnnotation).tag == tag }
            .filter { overlaps(it.start, it.end, start, end) }
            .map { Range(it.item as StringAnnotation, it.start, it.end) }

    /** The URL annotations overlapping [start]..[end]. */
    fun getUrlAnnotations(start: Int, end: Int): List<Range<UrlAnnotation>> =
        annotations.filter { it.item is UrlAnnotation }
            .filter { overlaps(it.start, it.end, start, end) }
            .map { Range(it.item as UrlAnnotation, it.start, it.end) }

    /** The text-to-speech annotations overlapping [start]..[end]. */
    fun getTtsAnnotations(start: Int, end: Int): List<Range<TtsAnnotation>> =
        annotations.filter { it.item is TtsAnnotation }
            .filter { overlaps(it.start, it.end, start, end) }
            .map { Range(it.item as TtsAnnotation, it.start, it.end) }

    /** All annotations overlapping [start]..[end]. */
    fun getAnnotations(start: Int, end: Int): List<Range<Annotation>> =
        annotations.filter { overlaps(it.start, it.end, start, end) }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AnnotatedString) return false
        return text == other.text &&
            spanStyles == other.spanStyles &&
            paragraphStyles == other.paragraphStyles &&
            annotations == other.annotations
    }

    override fun hashCode(): Int {
        var result = text.hashCode()
        result = 31 * result + spanStyles.hashCode()
        result = 31 * result + paragraphStyles.hashCode()
        result = 31 * result + annotations.hashCode()
        return result
    }

    override fun toString(): String = text

    private fun overlaps(itemStart: Int, itemEnd: Int, start: Int, end: Int): Boolean {
        if (start >= end) return itemStart == start && itemEnd == end
        return itemStart < end && itemEnd > start
    }

    /** A typed item attached to a half-open range of the string. */
    data class Range<T>(val item: T, val start: Int, val end: Int)

    /** Marker interface for annotations attached to ranges. */
    sealed interface Annotation

    /** Builds a styled [AnnotatedString]. */
    class Builder {
        private data class Tagged<T>(val range: Range<T>, val order: Int)

        private val text = StringBuilder()
        private val spans = ArrayList<Tagged<SpanStyle>>()
        private val paragraphs = ArrayList<Tagged<ParagraphStyle>>()
        private val annotationRanges = ArrayList<Tagged<Annotation>>()
        private var nextOrder = 0

        private sealed interface Open {
            val start: Int
            val order: Int
            class Style(val style: SpanStyle, override val start: Int, override val order: Int) : Open
            class Paragraph(val style: ParagraphStyle, override val start: Int, override val order: Int) : Open
            class AnnotationRange(val item: Annotation, override val start: Int, override val order: Int) : Open
        }

        private val open = ArrayList<Open>()

        constructor(capacity: Int = 16) {
            // Capacity is advisory; the builder grows dynamically.
        }

        constructor(annotatedString: AnnotatedString) {
            text.append(annotatedString.text)
            annotatedString.spanStyles.forEach { spans.add(Tagged(it, nextOrder++)) }
            annotatedString.paragraphStyles.forEach { paragraphs.add(Tagged(it, nextOrder++)) }
            annotatedString.annotations.forEach { annotationRanges.add(Tagged(it, nextOrder++)) }
        }

        val length: Int get() = text.length

        fun append(text: String) {
            this.text.append(text)
        }

        fun append(char: Char) {
            text.append(char)
        }

        fun append(annotatedString: AnnotatedString) {
            val offset = text.length
            text.append(annotatedString.text)
            annotatedString.spanStyles.forEach {
                spans.add(Tagged(Range(it.item, it.start + offset, it.end + offset), nextOrder++))
            }
            annotatedString.paragraphStyles.forEach {
                paragraphs.add(Tagged(Range(it.item, it.start + offset, it.end + offset), nextOrder++))
            }
            annotatedString.annotations.forEach {
                annotationRanges.add(Tagged(Range(it.item, it.start + offset, it.end + offset), nextOrder++))
            }
        }

        fun append(other: Builder) {
            val offset = text.length
            val otherEnd = other.text.length
            val copiedSpans = ArrayList<Tagged<SpanStyle>>(other.spans.size + other.open.size)
            copiedSpans.addAll(other.spans)
            other.open.forEach { entry ->
                if (entry is Open.Style && entry.start < otherEnd) {
                    copiedSpans.add(Tagged(Range(entry.style, entry.start, otherEnd), entry.order))
                }
            }
            val copiedParagraphs = ArrayList<Tagged<ParagraphStyle>>(other.paragraphs.size + other.open.size)
            copiedParagraphs.addAll(other.paragraphs)
            other.open.forEach { entry ->
                if (entry is Open.Paragraph && entry.start < otherEnd) {
                    copiedParagraphs.add(Tagged(Range(entry.style, entry.start, otherEnd), entry.order))
                }
            }
            val copiedAnnotations = ArrayList<Tagged<Annotation>>(other.annotationRanges.size + other.open.size)
            copiedAnnotations.addAll(other.annotationRanges)
            other.open.forEach { entry ->
                if (entry is Open.AnnotationRange && entry.start < otherEnd) {
                    copiedAnnotations.add(Tagged(Range(entry.item, entry.start, otherEnd), entry.order))
                }
            }
            text.append(other.text)
            copiedSpans.sortedBy { it.order }.forEach {
                spans.add(Tagged(Range(it.range.item, it.range.start + offset, it.range.end + offset), nextOrder++))
            }
            copiedParagraphs.sortedBy { it.order }.forEach {
                paragraphs.add(Tagged(Range(it.range.item, it.range.start + offset, it.range.end + offset), nextOrder++))
            }
            copiedAnnotations.sortedBy { it.order }.forEach {
                annotationRanges.add(Tagged(Range(it.range.item, it.range.start + offset, it.range.end + offset), nextOrder++))
            }
        }

        fun pushStyle(style: SpanStyle) {
            open.add(Open.Style(style, text.length, nextOrder++))
        }

        fun pushParagraphStyle(style: ParagraphStyle) {
            open.add(Open.Paragraph(style, text.length, nextOrder++))
        }

        fun pushAnnotation(annotation: Annotation) {
            open.add(Open.AnnotationRange(annotation, text.length, nextOrder++))
        }

        fun pushStringAnnotation(tag: String, annotation: String) {
            pushAnnotation(StringAnnotation(tag, annotation))
        }

        fun pushUrlAnnotation(url: String) {
            pushAnnotation(UrlAnnotation(url))
        }

        fun pushTtsAnnotation(annotation: String) {
            pushAnnotation(TtsAnnotation(annotation))
        }

        fun pop() {
            if (open.isEmpty()) return
            when (val entry = open.removeAt(open.lastIndex)) {
                is Open.Style -> if (entry.start < text.length) {
                    spans.add(Tagged(Range(entry.style, entry.start, text.length), entry.order))
                }
                is Open.Paragraph -> if (entry.start < text.length) {
                    paragraphs.add(Tagged(Range(entry.style, entry.start, text.length), entry.order))
                }
                is Open.AnnotationRange -> if (entry.start < text.length) {
                    annotationRanges.add(Tagged(Range(entry.item, entry.start, text.length), entry.order))
                }
            }
        }

        fun addStyle(style: SpanStyle, start: Int, end: Int) {
            val clipped = clip(start, end) ?: return
            spans.add(Tagged(Range(style, clipped.first, clipped.second), nextOrder++))
        }

        fun addParagraphStyle(style: ParagraphStyle, start: Int, end: Int) {
            val clipped = clip(start, end) ?: return
            paragraphs.add(Tagged(Range(style, clipped.first, clipped.second), nextOrder++))
        }

        fun addAnnotation(annotation: Annotation, start: Int, end: Int) {
            val clipped = clip(start, end) ?: return
            annotationRanges.add(Tagged(Range(annotation, clipped.first, clipped.second), nextOrder++))
        }

        fun addStringAnnotation(tag: String, annotation: String, start: Int, end: Int) =
            addAnnotation(StringAnnotation(tag, annotation), start, end)

        /** Appends an inline content placeholder identified by [id]. */
        fun appendInlineContent(id: String, alternateText: String = "") {
            val start = text.length
            text.append(alternateText)
            addStringAnnotation(INLINE_CONTENT_TAG, id, start, text.length)
        }

        fun addUrlAnnotation(url: String, start: Int, end: Int) =
            addAnnotation(UrlAnnotation(url), start, end)

        fun addTtsAnnotation(annotation: String, start: Int, end: Int) =
            addAnnotation(TtsAnnotation(annotation), start, end)

        private fun clip(start: Int, end: Int): Pair<Int, Int>? {
            val from = start.coerceIn(0, text.length)
            val to = end.coerceIn(from, text.length)
            return if (from < to) from to to else null
        }

        fun toAnnotatedString(): AnnotatedString {
            val end = text.length
            val allSpans = ArrayList<Tagged<SpanStyle>>(spans.size + open.size)
            allSpans.addAll(spans)
            val allParagraphs = ArrayList<Tagged<ParagraphStyle>>(paragraphs.size + open.size)
            allParagraphs.addAll(paragraphs)
            val allAnnotations = ArrayList<Tagged<Annotation>>(annotationRanges.size + open.size)
            allAnnotations.addAll(annotationRanges)
            open.forEach { entry ->
                if (entry.start < end) {
                    when (entry) {
                        is Open.Style -> allSpans.add(Tagged(Range(entry.style, entry.start, end), entry.order))
                        is Open.Paragraph -> allParagraphs.add(Tagged(Range(entry.style, entry.start, end), entry.order))
                        is Open.AnnotationRange -> allAnnotations.add(Tagged(Range(entry.item, entry.start, end), entry.order))
                    }
                }
            }
            fun <T> ordered(entries: List<Tagged<T>>): List<Range<T>> =
                entries.sortedWith(
                    compareBy<Tagged<T>> { it.range.start }
                        .thenByDescending { it.range.end }
                        .thenBy { it.order },
                ).map { it.range }
            return AnnotatedString(
                text.toString(),
                ordered(allSpans),
                ordered(allParagraphs),
                ordered(allAnnotations),
            )
        }
    }
}

/** Annotation tag used by [AnnotatedString.Builder.appendInlineContent]. */
const val INLINE_CONTENT_TAG: String = "cn.enaium.compencil.inlineContent"

/** A string annotation identified by a tag. */
data class StringAnnotation(val tag: String, val value: String) : AnnotatedString.Annotation

/** A text-to-speech annotation. */
data class TtsAnnotation(val value: String) : AnnotatedString.Annotation

/** A URL annotation. */
data class UrlAnnotation(val url: String) : AnnotatedString.Annotation

/**
 * Builds an [AnnotatedString] by appending text and styles in [builder].
 */
inline fun buildAnnotatedString(builder: AnnotatedString.Builder.() -> Unit): AnnotatedString =
    AnnotatedString.Builder().apply(builder).toAnnotatedString()

/** Builds an [AnnotatedString] with an initial text builder capacity. */
inline fun buildAnnotatedString(capacity: Int, builder: AnnotatedString.Builder.() -> Unit): AnnotatedString =
    AnnotatedString.Builder(capacity).apply(builder).toAnnotatedString()

/** Runs [block] with [style] pushed on this builder. */
inline fun AnnotatedString.Builder.withStyle(style: SpanStyle, block: AnnotatedString.Builder.() -> Unit) {
    pushStyle(style)
    try {
        block()
    } finally {
        pop()
    }
}

/** Runs [block] with [style] pushed as a paragraph style on this builder. */
inline fun AnnotatedString.Builder.withParagraphStyle(
    style: ParagraphStyle,
    block: AnnotatedString.Builder.() -> Unit,
) {
    pushParagraphStyle(style)
    try {
        block()
    } finally {
        pop()
    }
}

/** Runs [block] with a [StringAnnotation] pushed on this builder. */
inline fun AnnotatedString.Builder.withAnnotation(
    tag: String,
    annotation: String,
    block: AnnotatedString.Builder.() -> Unit,
) {
    pushStringAnnotation(tag, annotation)
    try {
        block()
    } finally {
        pop()
    }
}

/** Runs [block] with a [UrlAnnotation] pushed on this builder. */
inline fun AnnotatedString.Builder.withLink(url: String, block: AnnotatedString.Builder.() -> Unit) {
    pushUrlAnnotation(url)
    try {
        block()
    } finally {
        pop()
    }
}

private fun <T> sliceRanges(ranges: List<AnnotatedString.Range<T>>, start: Int, end: Int): List<AnnotatedString.Range<T>> {
    if (ranges.isEmpty()) return emptyList()
    val result = ArrayList<AnnotatedString.Range<T>>(ranges.size)
    for (range in ranges) {
        val from = maxOf(range.start, start)
        val to = minOf(range.end, end)
        if (from < to) result.add(AnnotatedString.Range(range.item, from - start, to - start))
    }
    return result
}
