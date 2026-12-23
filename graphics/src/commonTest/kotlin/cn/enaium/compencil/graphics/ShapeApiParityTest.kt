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
package cn.enaium.compencil.graphics

import cn.enaium.compencil.geometry.CornerRadius
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ShapeApiParityTest {

    @Test
    fun cornerSizeFactoriesMatchCompose() {
        assertEquals(CornerSize.Absolute(8.dp), CornerSize(8.dp))
        assertEquals(CornerSize.Percent(50), CornerSize(50))
        val pixels = CornerSize(6f)
        assertIs<CornerSize.Pixels>(pixels)
        assertEquals(6f, pixels.toPx(Size(100f, 50f), Density.Default))
        assertEquals(CornerSize.Absolute(Dp.Zero), ZeroCornerSize)
    }

    @Test
    fun roundedCornerShapeFactoriesApplyAllCorners() {
        val dp = RoundedCornerShape(8.dp)
        assertEquals(CornerSize.Absolute(8.dp), dp.topStart)
        assertEquals(CornerSize.Absolute(8.dp), dp.topEnd)
        assertEquals(CornerSize.Absolute(8.dp), dp.bottomEnd)
        assertEquals(CornerSize.Absolute(8.dp), dp.bottomStart)

        val percent = RoundedCornerShape(50)
        assertEquals(CornerSize.Percent(50), percent.topStart)
        assertEquals(CornerSize.Percent(50), percent.bottomStart)

        val pixels = RoundedCornerShape(6f)
        assertIs<CornerSize.Pixels>(pixels.topStart)
        assertEquals(CornerSize.Pixels(6f), pixels.topEnd)

        val corner = RoundedCornerShape(CornerSize.Absolute(3.dp))
        assertEquals(CornerSize.Absolute(3.dp), corner.bottomStart)

        val mixed = RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 6.dp,
            bottomEnd = 8.dp,
            bottomStart = 10.dp,
        )
        assertEquals(CornerSize.Absolute(4.dp), mixed.topStart)
        assertEquals(CornerSize.Absolute(6.dp), mixed.topEnd)
        assertEquals(CornerSize.Absolute(8.dp), mixed.bottomEnd)
        assertEquals(CornerSize.Absolute(10.dp), mixed.bottomStart)

        val mixedPercent = RoundedCornerShape(
            topStartPercent = 10,
            topEndPercent = 20,
            bottomEndPercent = 30,
            bottomStartPercent = 40,
        )
        assertEquals(CornerSize.Percent(40), mixedPercent.bottomStart)

        val outline = RoundedCornerShape(6f).createOutline(
            Size(40f, 40f),
            LayoutDirection.Ltr,
            Density.Default,
        ) as Outline.RoundedRectangle
        assertEquals(CornerRadius.all(6f), outline.cornerRadius)

        assertEquals(RoundedCornerShape(8.dp), RoundedCornerShape(CornerSize.Absolute(8.dp)))
        assertEquals(RoundedCornerShape(50), RoundedCornerShape(CornerSize.Percent(50)))

        val dpOutline = RoundedCornerShape(10.dp).createOutline(
            Size(40f, 40f),
            LayoutDirection.Ltr,
            Density(2f, 1f),
        ) as Outline.RoundedRectangle
        assertEquals(CornerRadius.all(20f), dpOutline.cornerRadius)
    }

    @Test
    fun cutCornerShapeFactoriesAndOutlineMatchCompose() {
        val dp = CutCornerShape(8.dp)
        assertEquals(CornerSize.Absolute(8.dp), dp.topStart)
        assertEquals(CornerSize.Absolute(8.dp), dp.bottomStart)
        assertEquals(CornerSize.Percent(50), CutCornerShape(50).topEnd)
        assertEquals(CornerSize.Pixels(6f), CutCornerShape(6f).bottomEnd)
        assertEquals(CornerSize.Absolute(3.dp), CutCornerShape(CornerSize.Absolute(3.dp)).topEnd)

        val mixed = CutCornerShape(
            topStart = 4.dp,
            topEnd = 6.dp,
            bottomEnd = 8.dp,
            bottomStart = 10.dp,
        )
        assertEquals(CornerSize.Absolute(10.dp), mixed.bottomStart)
        assertEquals(CutCornerShape(8.dp), CutCornerShape(CornerSize.Absolute(8.dp)))

        val outline = CutCornerShape(5f).createOutline(
            Size(40f, 20f),
            LayoutDirection.Ltr,
            Density.Default,
        ) as Outline.Arbitrary
        val nodes = outline.path.toAbsoluteNodes()
        assertEquals(PathNode.MoveTo(5f, 0f), nodes[0])
        assertEquals(PathNode.LineTo(35f, 0f), nodes[1])
        assertEquals(PathNode.LineTo(40f, 5f), nodes[2])
        assertEquals(PathNode.LineTo(40f, 15f), nodes[3])
        assertEquals(PathNode.LineTo(35f, 20f), nodes[4])
        assertEquals(PathNode.LineTo(5f, 20f), nodes[5])
        assertEquals(PathNode.LineTo(0f, 15f), nodes[6])
        assertEquals(PathNode.LineTo(0f, 5f), nodes[7])
        assertIs<PathNode.Close>(nodes[8])
        assertEquals(Size(40f, 20f), Size(outline.bounds.width, outline.bounds.height))

        val rtl = CutCornerShape(topStart = 4f, topEnd = 12f, bottomEnd = 8f, bottomStart = 16f)
            .createOutline(Size(30f, 30f), LayoutDirection.Rtl, Density.Default) as Outline.Arbitrary
        val rtlNodes = rtl.path.toAbsoluteNodes()
        assertEquals(PathNode.MoveTo(12f, 0f), rtlNodes[0])
        assertEquals(PathNode.LineTo(26f, 0f), rtlNodes[1])
        assertTrue(rtlNodes.first() is PathNode.MoveTo)
    }
}

