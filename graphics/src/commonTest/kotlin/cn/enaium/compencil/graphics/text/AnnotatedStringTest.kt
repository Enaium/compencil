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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AnnotatedStringTest {

    @Test
    fun builderRecordsNestedStylesParagraphsAndAnnotations() {
        val value = buildAnnotatedString {
            pushParagraphStyle(ParagraphStyle(textAlign = TextAlign.Center))
            withStyle(SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold)) {
                append("Hello")
            }
            append(" ")
            withLink("https://example.com") {
                withStyle(SpanStyle(color = Color.Blue)) {
                    append("world")
                }
            }
            pop()
        }
        assertEquals("Hello world", value.text)
        assertEquals(value.length, "Hello world".length)
        assertEquals(1, value.paragraphStyles.size)
        assertEquals(TextAlign.Center, value.paragraphStyles.single().item.textAlign)
        val red = value.spanStyles.single { it.start == 0 && it.end == 5 }
        assertEquals(Color.Red, red.item.color)
        assertEquals(FontWeight.Bold, red.item.fontWeight)
        val blue = value.spanStyles.single { it.start == 6 && it.end == 11 }
        assertEquals(Color.Blue, blue.item.color)
        val link = value.getUrlAnnotations(6, 11).single()
        assertEquals("https://example.com", link.item.url)
        assertEquals(6, link.start)
        assertEquals(11, link.end)
        assertTrue(value.getStringAnnotations("missing", 0, 5).isEmpty())
    }

    @Test
    fun nestedIdenticalRangesLetTheInnerSpanWin() {
        val value = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold)) {
                withStyle(SpanStyle(color = Color.Blue)) {
                    append("x")
                }
            }
        }
        assertEquals(2, value.spanStyles.size)
        assertEquals(Color.Red, value.spanStyles.first().item.color)
        assertEquals(Color.Blue, value.spanStyles.last().item.color)
        var merged = SpanStyle()
        for (range in value.spanStyles) merged = merged.merge(range.item)
        assertEquals(Color.Blue, merged.color)
        assertEquals(FontWeight.Bold, merged.fontWeight)
    }

    @Test
    fun appendBuilderCopiesOpenRangesWithoutMutatingSource() {
        val other = AnnotatedString.Builder().apply {
            pushStyle(SpanStyle(color = Color.Red))
            append("ab")
            pushStringAnnotation("id", "1")
            append("c")
        }
        val parent = AnnotatedString.Builder().apply {
            append("pre ")
            append(other)
            append(" post")
        }
        val result = parent.toAnnotatedString()
        assertEquals("pre abc post", result.text)
        val style = result.spanStyles.single()
        assertEquals(4, style.start)
        assertEquals(7, style.end)
        assertEquals(Color.Red, style.item.color)
        val annotation = result.getStringAnnotations("id", 4, 7).single()
        assertEquals(6, annotation.start)
        assertEquals(7, annotation.end)

        other.append("d")
        other.pop()
        other.pop()
        val source = other.toAnnotatedString()
        assertEquals("abcd", source.text)
        val sourceStyle = source.spanStyles.single()
        assertEquals(0, sourceStyle.start)
        assertEquals(4, sourceStyle.end)
        assertEquals(2, source.getStringAnnotations("id", 0, 4).single().start)
        assertEquals(4, source.getStringAnnotations("id", 0, 4).single().end)
    }

    @Test
    fun builderStringAnnotationsAndSubSequenceSliceRanges() {
        val value = buildAnnotatedString {
            append("prefix ")
            pushStringAnnotation("id", "42")
            withStyle(SpanStyle(color = Color.Green)) { append("target") }
            pop()
            append(" suffix")
        }
        val annotation = value.getStringAnnotations("id", 7, 13).single()
        assertEquals("42", annotation.item.value)
        val sliced = value.subSequence(7, 13)
        assertEquals("target", sliced.text)
        assertEquals(Color.Green, sliced.spanStyles.single().item.color)
        assertEquals(0, sliced.spanStyles.single().start)
        assertEquals(6, sliced.spanStyles.single().end)
        assertEquals("42", sliced.getStringAnnotations("id", 0, 6).single().item.value)
        assertEquals(AnnotatedString("target"), AnnotatedString("target"))
        assertEquals("target", sliced.toString())
    }

    @Test
    fun stylesMergeOnlySpecifiedProperties() {
        val base = TextStyle(
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black,
            fontFamily = FontFamily.Serif,
        )
        val span = SpanStyle(color = Color.Red, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
        val merged = base.merge(span)
        assertEquals(18.sp, merged.fontSize)
        assertEquals(FontWeight.Bold, merged.fontWeight)
        assertEquals(FontStyle.Italic, merged.fontStyle)
        assertEquals(Color.Red, merged.color)
        assertEquals(FontFamily.Serif, merged.fontFamily)

        val paragraph = ParagraphStyle(textAlign = TextAlign.End, lineHeight = 24.sp)
        val withParagraph = merged.merge(paragraph)
        assertEquals(TextAlign.End, withParagraph.textAlign)
        assertEquals(24.sp, withParagraph.lineHeight)
        assertEquals(FontWeight.Bold, withParagraph.fontWeight)

        val overridden = span.merge(SpanStyle(color = Color.Blue))
        assertEquals(Color.Blue, overridden.color)
        assertEquals(FontWeight.Bold, overridden.fontWeight)
    }

    @Test
    fun fontFamiliesCarryCustomFacesByIdentityAndMetadata() {
        val regular = Font("custom-regular", FontWeight.Normal, FontStyle.Normal, byteArrayOf(1, 2, 3))
        val bold = Font("custom-bold", FontWeight.Bold, FontStyle.Normal)
        val family: FontFamily = FontFamily(listOf(regular, bold))
        assertEquals(2, family.fonts.size)
        assertEquals("custom-bold", family.fonts[1].identity)
        assertEquals(FontWeight.Bold, family.fonts[1].weight)
        assertNotNull(family.fonts[0].data)
        assertTrue(FontFamily.Default != FontFamily.SansSerif)
        assertTrue(regular == Font("custom-regular", FontWeight.Normal, FontStyle.Normal, byteArrayOf(1, 2, 3)))
    }
}
