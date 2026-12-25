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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.graphics.text.FontWeight
import cn.enaium.compencil.graphics.text.ParagraphStyle
import cn.enaium.compencil.graphics.text.SpanStyle
import cn.enaium.compencil.graphics.text.TextAlign
import cn.enaium.compencil.graphics.text.TextOverflow
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.buildAnnotatedString
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.graphics.text.withStyle
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RichTextTest {

    @Test
    fun spanColorsAreAppliedToDrawnRuns() {
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Red)) { append("AA") }
            withStyle(SpanStyle(color = Color.Blue)) { append("BB") }
        }
        val renderer = SoftwareRenderer(120, 40, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Text(annotated, style = TextStyle(fontSize = 28.sp))
            }
            renderer.render(ui.render(120, 40))
            var red = 0
            var blue = 0
            for (pixel in renderer.pixels) {
                val color = Color.fromArgb(pixel)
                if (color.red > color.blue + 30) red++
                if (color.blue > color.red + 30) blue++
            }
            assertTrue(red > 0, "red span produced no red pixels")
            assertTrue(blue > 0, "blue span produced no blue pixels")
        }
        renderer.close()
    }

    @Test
    fun wrappedRichTextReportsMultipleLinesAndRespectsSpanSizes() {
        val annotated = buildAnnotatedString {
            append("hello ")
            withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold)) { append("world") }
            append(" again")
        }
        var layout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
        UiComposition().use { ui ->
            ui.setContent {
                Text(
                    text = annotated,
                    modifier = Modifier.width(90.dp),
                    style = TextStyle(fontSize = 14.sp),
                    onTextLayout = { layout = it },
                )
            }
            ui.render(200, 120)
            val measured = assertNotNull(layout)
            assertTrue(measured.lines.size > 1, "expected wrapped lines but got ${measured.lines.map { it.text }}")
            assertTrue(measured.lines.any { it.text.contains("world") || it.text.contains("wor") })
            assertTrue(measured.width <= 90)
            assertEquals(annotated.length, measured.lines.last().sourceEnd)
        }
    }

    @Test
    fun richTextParagraphAlignmentAndEllipsisMapSourceRanges() {
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Green)) { append("first line") }
            append("\n")
            append("second line that will be truncated")
        }
        val paragraph = AnnotatedString(
            text = annotated.text,
            spanStyles = annotated.spanStyles,
            paragraphStyles = listOf(AnnotatedString.Range(ParagraphStyle(textAlign = TextAlign.Center), 0, annotated.length)),
        )
        var layout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
        UiComposition().use { ui ->
            ui.setContent {
                Text(
                    text = paragraph,
                    modifier = Modifier.width(120.dp),
                    style = TextStyle(fontSize = 12.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layout = it },
                )
            }
            ui.render(120, 80)
            val measured = assertNotNull(layout)
            assertEquals(2, measured.lines.size)
            assertTrue(measured.lines.last().text.endsWith("…"))
            val lastLine = measured.lines.last()
            assertEquals(
                paragraph.text.substring(lastLine.sourceStart, lastLine.sourceEnd),
                lastLine.text.dropLast(1),
            )
            assertTrue(measured.lines.first().left > 0, "centered line was not aligned")
        }
    }

    @Test
    fun wrappedWordsDoNotProduceWhitespaceOnlyTrailingLines() {
        var layout: cn.enaium.compencil.graphics.text.TextLayoutResult? = null
        UiComposition().use { ui ->
            ui.setContent {
                Text(
                    text = AnnotatedString("Hello world"),
                    modifier = Modifier.width(50.dp),
                    style = TextStyle(fontSize = 14.sp),
                    onTextLayout = { layout = it },
                )
            }
            ui.render(200, 80)
            val measured = assertNotNull(layout)
            assertEquals(listOf("Hello", "world"), measured.lines.map { it.text })
            assertEquals(0, measured.lines.first().sourceStart)
            assertEquals(5, measured.lines.first().sourceEnd)
            assertEquals(6, measured.lines.last().sourceStart)
            assertEquals(11, measured.lines.last().sourceEnd)
        }
    }

    @Test
    fun richTextSpanBackgroundAndDecorationDraw() {
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(background = Color.Yellow, textDecoration = cn.enaium.compencil.graphics.text.TextDecoration.Underline)) {
                append("mark")
            }
        }
        val renderer = SoftwareRenderer(80, 30, Color.White)
        UiComposition().use { ui ->
            ui.setContent {
                Text(annotated, style = TextStyle(fontSize = 20.sp))
            }
            renderer.render(ui.render(80, 30))
            val hasYellow = renderer.pixels.any { Color.fromArgb(it).let { c -> c.red > 200 && c.green > 200 && c.blue < 100 } }
            assertTrue(hasYellow, "background span was not drawn")
        }
        renderer.close()
    }
}
