/*
 * Copyright © 2026 Coil Contributors
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.coil.compose

import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.ui.BitmapPainter
import cn.enaium.compencil.ui.ColorPainter
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Painter
import cn.enaium.compencil.coil.BitmapImage
import cn.enaium.compencil.coil.ColorImage
import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.PlatformContext

/** Wraps a Coil [Image] so it can be rendered by Compencil. */
class ImagePainter(
    val image: Image,
) : Painter() {

    private val delegate: Painter? = when (image) {
        is BitmapImage -> BitmapPainter(image.bitmap)
        is ColorImage -> ColorPainter(image.color)
        else -> null
    }

    override fun intrinsicSize(density: cn.enaium.compencil.geometry.Density): Size =
        when (image) {
            is ColorImage -> Size(image.width.toFloat(), image.height.toFloat())
            else -> delegate?.intrinsicSize(density) ?: Size.Zero
        }

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        delegate?.draw(scope, bounds, alpha, colorFilter, filterQuality)
    }

    override fun applyAlpha(alpha: Float): Boolean = delegate?.applyAlpha(alpha) == true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean =
        delegate?.applyColorFilter(colorFilter) == true
}

/** Convert an image into a Compencil [Painter]. */
fun Image.asPainter(
    context: PlatformContext,
    filterQuality: FilterQuality = FilterQuality.Low,
): Painter = ImagePainter(this)


/** Remember an [ImagePainter] for a stable image. */
@Composable
fun rememberImagePainter(image: Image): ImagePainter = remember(image) { ImagePainter(image) }
