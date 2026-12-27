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

package cn.enaium.compencil.coil

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.jvm.JvmOverloads

/**
 * An image that can be rendered by a Compencil painter.
 *
 * The Compencil port intentionally keeps this type small. Decoded images are
 * [BitmapImage]s and are adapted to a Compencil `BitmapPainter` by
 * `cn.enaium.compencil.coil.compose.ImagePainter`.
 */
interface Image {

    /** Size of the image in memory, in bytes. */
    val size: Long

    /** Intrinsic width in pixels, or -1 when unavailable. */
    val width: Int

    /** Intrinsic height in pixels, or -1 when unavailable. */
    val height: Int

    /** Whether the same image instance can be drawn by several targets. */
    val shareable: Boolean
}

/** An [Image] backed by a Compencil [ImageBitmap]. */
class BitmapImage(
    val bitmap: ImageBitmap,
    override val shareable: Boolean = true,
) : Image {

    override val size: Long = bitmap.width.toLong() * bitmap.height.toLong() * 4L

    override val width: Int get() = bitmap.width

    override val height: Int get() = bitmap.height

    override fun equals(other: Any?): Boolean =
        this === other || (other is BitmapImage && bitmap === other.bitmap && shareable == other.shareable)

    override fun hashCode(): Int = 31 * bitmap.hashCode() + shareable.hashCode()

    override fun toString(): String = "BitmapImage(width=$width, height=$height)"
}

/** A solid color placeholder image with an intrinsic size. */
class ColorImage(
    val color: Color,
    override val width: Int = 1,
    override val height: Int = 1,
    override val shareable: Boolean = true,
) : Image {

    override val size: Long = width.toLong() * height.toLong() * 4L

    override fun equals(other: Any?): Boolean =
        this === other || (other is ColorImage &&
            color == other.color &&
            width == other.width &&
            height == other.height &&
            shareable == other.shareable)

    override fun hashCode(): Int {
        var result = color.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + shareable.hashCode()
        return result
    }

    override fun toString(): String =
        "ColorImage(color=$color, width=$width, height=$height, shareable=$shareable)"
}

/** Convert this bitmap into a [BitmapImage]. */
@JvmOverloads
fun ImageBitmap.asImage(shareable: Boolean = true): BitmapImage = BitmapImage(this, shareable)

/** Return the backing bitmap when this image is a [BitmapImage]. */
fun Image.toImageBitmap(): ImageBitmap? = (this as? BitmapImage)?.bitmap

/** Convert this image into an [ImageBitmap], filling newly allocated bitmaps as needed. */
@JvmOverloads
fun Image.toBitmap(
    width: Int = this.width,
    height: Int = this.height,
): ImageBitmap {
    val targetWidth = width.coerceAtLeast(1)
    val targetHeight = height.coerceAtLeast(1)
    if (this is BitmapImage &&
        bitmap.width == targetWidth &&
        bitmap.height == targetHeight
    ) {
        return bitmap
    }
    val argb = when (this) {
        is ColorImage -> color.toArgb()
        else -> 0
    }
    return ImageBitmap.filled(targetWidth, targetHeight, argb)
}
