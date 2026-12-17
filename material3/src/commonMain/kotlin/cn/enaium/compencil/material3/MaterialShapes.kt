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

package cn.enaium.compencil.material3

import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.CircleShape
import cn.enaium.compencil.graphics.GenericShape
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.RoundedCornerShape
import cn.enaium.compencil.graphics.Shape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Material 3 Expressive shape library.
 *
 * Each member is a reusable [Shape] that creates an outline for the measured
 * size. The family shapes are path-backed so they can be applied to any
 * component that accepts a `shape` parameter.
 */
object MaterialShapes {

    val Circle: Shape = CircleShape

    val Square: Shape = RectangleShape

    val Slanted: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        val slant = min(w, h) * 0.22f
        Path()
            .moveTo(0f, h)
            .lineTo(slant, 0f)
            .lineTo(w, 0f)
            .lineTo(w - slant, h)
            .close()
    }

    val Arch: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        val crown = min(h, w * 0.5f)
        Path()
            .moveTo(0f, h)
            .lineTo(0f, crown)
            .cubicTo(0f, crown * 0.45f, w * 0.22f, 0f, w * 0.5f, 0f)
            .cubicTo(w * 0.78f, 0f, w, crown * 0.45f, w, crown)
            .lineTo(w, h)
            .close()
    }

    val Fan: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        Path()
            .moveTo(w * 0.5f, h)
            .lineTo(0f, h * 0.36f)
            .cubicTo(0f, h * 0.14f, w * 0.22f, 0f, w * 0.5f, 0f)
            .cubicTo(w * 0.78f, 0f, w, h * 0.14f, w, h * 0.36f)
            .close()
    }

    val Arrow: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        Path()
            .moveTo(0f, h * 0.28f)
            .lineTo(w * 0.45f, h * 0.28f)
            .lineTo(w * 0.45f, 0f)
            .lineTo(w, h * 0.5f)
            .lineTo(w * 0.45f, h)
            .lineTo(w * 0.45f, h * 0.72f)
            .lineTo(0f, h * 0.72f)
            .close()
    }

    val SemiCircle: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        Path()
            .moveTo(0f, h)
            .lineTo(0f, h * 0.5f)
            .cubicTo(0f, h * 0.22f, w * 0.22f, 0f, w * 0.5f, 0f)
            .cubicTo(w * 0.78f, 0f, w, h * 0.22f, w, h * 0.5f)
            .lineTo(w, h)
            .close()
    }

    val Oval: Shape = RoundedCornerShape(50)

    val Pill: Shape = RoundedCornerShape(50)

    val Triangle: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        Path()
            .moveTo(w * 0.5f, 0f)
            .lineTo(w, h)
            .lineTo(0f, h)
            .close()
    }

    val Diamond: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        Path()
            .moveTo(w * 0.5f, 0f)
            .lineTo(w, h * 0.5f)
            .lineTo(w * 0.5f, h)
            .lineTo(0f, h * 0.5f)
            .close()
    }

    val Clover: Shape = materialCurveShape { w, h ->
        Path()
            .moveTo(w * 0.5f, h * 0.28f)
            .cubicTo(w * 0.38f, -h * 0.12f, -w * 0.12f, h * 0.38f, w * 0.28f, h * 0.5f)
            .cubicTo(-w * 0.12f, h * 0.62f, w * 0.38f, h * 1.12f, w * 0.5f, h * 0.72f)
            .cubicTo(w * 0.62f, h * 1.12f, w * 1.12f, h * 0.62f, w * 0.72f, h * 0.5f)
            .cubicTo(w * 1.12f, h * 0.38f, w * 0.62f, -h * 0.12f, w * 0.5f, h * 0.28f)
            .close()
    }

    val Sunny: Shape = materialCurveShape { w, h ->
        val cx = w * 0.5f
        val cy = h * 0.5f
        val points = 24
        val path = Path()
        for (i in 0 until points) {
            val angle = i.toFloat() / points * 2f * PI.toFloat() - PI.toFloat() / 2f
            val radius = if (i % 2 == 0) min(w, h) * 0.5f else min(w, h) * 0.4f
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    val Cookie4Sided: Shape = RoundedCornerShape(24.dp)

    val Cookie6Sided: Shape = RoundedCornerShape(16.dp)

    val Cookie7Sided: Shape = RoundedCornerShape(20.dp)

    val Cookie9Sided: Shape = RoundedCornerShape(18.dp)

    val Cookie12Sided: Shape = RoundedCornerShape(14.dp)

    val Burst: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outer = min(w, h) * 0.5f
        val inner = outer * 0.68f
        val spikes = 12
        val path = Path()
        for (i in 0 until spikes * 2) {
            val angle = i.toFloat() / (spikes * 2) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val radius = if (i % 2 == 0) outer else inner
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    val SoftBurst: Shape = GenericShape { size, _, _ ->
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outer = min(w, h) * 0.5f
        val inner = outer * 0.82f
        val spikes = 10
        val path = Path()
        for (i in 0 until spikes * 2) {
            val angle = i.toFloat() / (spikes * 2) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val radius = if (i % 2 == 0) outer else inner
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
}

private fun materialCurveShape(builder: (Float, Float) -> Path): Shape =
    GenericShape { size, _, _ -> builder(size.width, size.height) }
