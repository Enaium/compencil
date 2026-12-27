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

package cn.enaium.compencil.coil.decode

import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.isOriginal
import cn.enaium.compencil.coil.size.pxOrElse
import cn.enaium.compencil.coil.util.IntPair
import cn.enaium.compencil.coil.util.isMinOrMax
import kotlin.jvm.JvmStatic

/** A collection of useful utility methods for decoding images. */
object DecodeUtils {

    /**
     * Calculate the `BitmapFactory.Options.inSampleSize` given the source dimensions of the image
     * ([srcWidth] and [srcHeight]), the output dimensions ([dstWidth], [dstHeight]), and the [scale].
     */
    @JvmStatic
    fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        scale: Scale,
    ): Int {
        val widthInSampleSize = (srcWidth / dstWidth).takeHighestOneBit()
        val heightInSampleSize = (srcHeight / dstHeight).takeHighestOneBit()
        return when (scale) {
            Scale.FILL -> minOf(widthInSampleSize, heightInSampleSize)
            Scale.FIT -> maxOf(widthInSampleSize, heightInSampleSize)
        }.coerceAtLeast(1)
    }

    @Deprecated(
        message = "Migrate to the variant that accepts a 'maxSize'.",
        replaceWith = ReplaceWith("computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)"),
        level = DeprecationLevel.WARNING,
    )
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        scale: Scale,
    ) = computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)

    /**
     * Calculate the percentage to multiply the source dimensions by to fit/fill the destination
     * dimensions while preserving aspect ratio.
     */
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        scale: Scale,
        maxSize: Size,
    ): Double {
        val widthPercent = dstWidth / srcWidth.toDouble()
        val heightPercent = dstHeight / srcHeight.toDouble()
        var percent = when (scale) {
            Scale.FILL -> maxOf(widthPercent, heightPercent)
            Scale.FIT -> minOf(widthPercent, heightPercent)
        }
        if (maxSize.width is Dimension.Pixels) {
            val maxWidthPercent = maxSize.width.px / srcWidth.toDouble()
            percent = percent.coerceAtMost(maxWidthPercent)
        }
        if (maxSize.height is Dimension.Pixels) {
            val maxHeightPercent = maxSize.height.px / srcHeight.toDouble()
            percent = percent.coerceAtMost(maxHeightPercent)
        }
        return percent
    }

    @Deprecated(
        message = "Migrate to the variant that accepts a 'maxSize'.",
        replaceWith = ReplaceWith("computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)"),
        level = DeprecationLevel.WARNING,
    )
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Float,
        srcHeight: Float,
        dstWidth: Float,
        dstHeight: Float,
        scale: Scale,
    ) = computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)

    /** @see computeSizeMultiplier */
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Float,
        srcHeight: Float,
        dstWidth: Float,
        dstHeight: Float,
        scale: Scale,
        maxSize: Size,
    ): Float {
        val widthPercent = dstWidth / srcWidth
        val heightPercent = dstHeight / srcHeight
        var percent = when (scale) {
            Scale.FILL -> maxOf(widthPercent, heightPercent)
            Scale.FIT -> minOf(widthPercent, heightPercent)
        }
        if (maxSize.width is Dimension.Pixels) {
            val maxWidthPercent = maxSize.width.px / srcWidth
            percent = percent.coerceAtMost(maxWidthPercent)
        }
        if (maxSize.height is Dimension.Pixels) {
            val maxHeightPercent = maxSize.height.px / srcHeight
            percent = percent.coerceAtMost(maxHeightPercent)
        }
        return percent
    }

    @Deprecated(
        message = "Migrate to the variant that accepts a 'maxSize'.",
        replaceWith = ReplaceWith("computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)"),
        level = DeprecationLevel.WARNING,
    )
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Double,
        srcHeight: Double,
        dstWidth: Double,
        dstHeight: Double,
        scale: Scale,
    ) = computeSizeMultiplier(srcWidth, srcHeight, dstWidth, dstHeight, scale, Size.ORIGINAL)

    /** @see computeSizeMultiplier */
    @JvmStatic
    fun computeSizeMultiplier(
        srcWidth: Double,
        srcHeight: Double,
        dstWidth: Double,
        dstHeight: Double,
        scale: Scale,
        maxSize: Size,
    ): Double {
        val widthPercent = dstWidth / srcWidth
        val heightPercent = dstHeight / srcHeight
        var percent = when (scale) {
            Scale.FILL -> maxOf(widthPercent, heightPercent)
            Scale.FIT -> minOf(widthPercent, heightPercent)
        }
        if (maxSize.width is Dimension.Pixels) {
            val maxWidthPercent = maxSize.width.px / srcWidth
            percent = percent.coerceAtMost(maxWidthPercent)
        }
        if (maxSize.height is Dimension.Pixels) {
            val maxHeightPercent = maxSize.height.px / srcHeight
            percent = percent.coerceAtMost(maxHeightPercent)
        }
        return percent
    }

    /**
     * Parse [targetSize] and return the destination dimensions that the source image should be
     * scaled into. The returned dimensions can be passed to [computeSizeMultiplier] to get the
     * final size multiplier.
     */
    @JvmStatic
    fun computeDstSize(
        srcWidth: Int,
        srcHeight: Int,
        targetSize: Size,
        scale: Scale,
        maxSize: Size,
    ): IntPair {
        var dstWidth: Int
        var dstHeight: Int
        if (targetSize.isOriginal) {
            dstWidth = srcWidth
            dstHeight = srcHeight
        } else {
            dstWidth = targetSize.width.toPx(scale)
            dstHeight = targetSize.height.toPx(scale)
        }
        if (maxSize.width is Dimension.Pixels && !dstWidth.isMinOrMax()) {
            dstWidth = dstWidth.coerceAtMost(maxSize.width.px)
        }
        if (maxSize.height is Dimension.Pixels && !dstHeight.isMinOrMax()) {
            dstHeight = dstHeight.coerceAtMost(maxSize.height.px)
        }
        return IntPair(dstWidth, dstHeight)
    }

    private fun Dimension.toPx(scale: Scale): Int = pxOrElse {
        when (scale) {
            Scale.FILL -> Int.MIN_VALUE
            Scale.FIT -> Int.MAX_VALUE
        }
    }
}
