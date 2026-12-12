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

package cn.enaium.compencil.fluent2

import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Image as CoreImage
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.clipToBounds

/**
 * How a Fluent image is scaled into its bounds.
 *
 * The names mirror the Fluent v9 `object-fit` values: [Cover] and [Contain]
 * preserve the aspect ratio, [Fill] stretches into the bounds, and [None] keeps
 * the source pixel size.
 */
enum class FluentImageFit {
    Cover,
    Contain,
    Fill,
    None,
}

/**
 * A Fluent 2 image with an explicit fit mode.
 *
 * The image keeps its intrinsic size unless [modifier] constrains it, matching
 * the Fluent v9 image defaults. Content is clipped to the image bounds so
 * [FluentImageFit.Cover] and [FluentImageFit.None] do not paint outside them.
 * [contentDescription] publishes the image semantics when non-null, exactly as
 * the foundation image does.
 */
@Composable
fun Image(
    image: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fit: FluentImageFit = FluentImageFit.Contain,
) {
    val contentScale = when (fit) {
        FluentImageFit.Cover -> ContentScale.Crop
        FluentImageFit.Contain -> ContentScale.Fit
        FluentImageFit.Fill -> ContentScale.FillBounds
        FluentImageFit.None -> ContentScale.None
    }
    CoreImage(
        image = image,
        contentDescription = contentDescription,
        modifier = modifier.clipToBounds(),
        contentScale = contentScale,
    )
}
