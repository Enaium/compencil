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

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Converts an external frame to a CPU RGBA bitmap when the backing handle is
 * readable without a backend-specific GPU import.
 *
 * OpenGL handles remain zero-copy in backends that share the GL context. CPU
 * handles are returned directly; planar YUV handles (NV12, P010, I420) and
 * HDR color metadata (PQ/HLG) are decoded into RGBA8/sRGB pixels here. Custom
 * handles may expose an [ImageBitmap] payload as a portable CPU fallback.
 */
fun ExternalFrame.toImageBitmap(): ImageBitmap? = when (val handle = handle) {
    is ExternalImageHandle.Cpu -> handle.image
    is ExternalImageHandle.Yuv -> convertYuvFrame(this, handle)
    is ExternalImageHandle.Custom -> when (val payload = handle.payload) {
        is ImageBitmap -> payload
        is ExternalFrameCpuPixels -> pixelsFromArgb(
            payload.width,
            payload.height,
            payload.argb,
            info.rotationDegrees,
        )
        is ExternalImageProvider -> payload.readCpuPixels()?.let { pixels ->
            pixelsFromArgb(pixels.width, pixels.height, pixels.argb, info.rotationDegrees)
        }
        else -> null
    }
    else -> null
}

/** Portable CPU pixel payload for [ExternalImageHandle.Custom]. */
data class ExternalFrameCpuPixels(
    val width: Int,
    val height: Int,
    val argb: IntArray,
)

/**
 * Platform hook for custom external handles (for example a browser canvas or
 * a native GPU readback bridge) to provide CPU pixels when no backend-specific
 * zero-copy import exists.
 */
fun interface ExternalImageProvider {
    fun readCpuPixels(): ExternalFrameCpuPixels?
}

private fun pixelsFromArgb(width: Int, height: Int, pixels: IntArray, rotationDegrees: Int): ImageBitmap {
    require(width > 0 && height > 0 && pixels.size >= width * height) { "Invalid CPU frame pixels" }
    if (rotationDegrees % 360 == 0 && pixels.size == width * height) {
        return ImageBitmap(width, height, pixels.copyOf())
    }
    return rotatePixels(width, height, IntArray(width * height) { pixels[it] }, rotationDegrees)
}

private fun rotatePixels(width: Int, height: Int, pixels: IntArray, rotationDegrees: Int): ImageBitmap {
    val rotation = ((rotationDegrees % 360) + 360) % 360
    if (rotation == 0) return ImageBitmap(width, height, pixels)
    val rotatedWidth = if (rotation % 180 == 90) height else width
    val rotatedHeight = if (rotation % 180 == 90) width else height
    val output = IntArray(rotatedWidth * rotatedHeight)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val source = pixels[y * width + x]
            val (dx, dy) = when (rotation) {
                90 -> (height - 1 - y) to x
                180 -> (width - 1 - x) to (height - 1 - y)
                270 -> y to (width - 1 - x)
                else -> x to y
            }
            output[dy * rotatedWidth + dx] = source
        }
    }
    return ImageBitmap(rotatedWidth, rotatedHeight, output)
}

private fun convertYuvFrame(frame: ExternalFrame, handle: ExternalImageHandle.Yuv): ImageBitmap? {
    val format = frame.format
    if (!format.isYuv) return null
    val width = handle.width
    val height = handle.height
    val planes = handle.planes
    val luma = planes[0]
    val chromaU: ByteArray
    val chromaV: ByteArray
    val uStride: Int
    val vStride: Int
    val interleaved: Boolean
    when (format) {
        OffscreenPixelFormat.I420 -> {
            val uStrideDefault = (width + 1) / 2
            val vStrideDefault = uStrideDefault
            uStride = handle.strides.getOrNull(1) ?: uStrideDefault
            vStride = handle.strides.getOrNull(2) ?: vStrideDefault
            chromaU = planes[1]
            chromaV = planes[2]
            interleaved = false
            if (luma.size < lumaRowBytes(format, width) * height) return null
            if (chromaU.size < uStride * ((height + 1) / 2)) return null
            if (chromaV.size < vStride * ((height + 1) / 2)) return null
        }
        OffscreenPixelFormat.NV12, OffscreenPixelFormat.P010 -> {
            uStride = handle.strides.getOrNull(1) ?: if (format == OffscreenPixelFormat.P010) width * 2 else width
            vStride = uStride
            chromaU = planes[1]
            chromaV = planes[1]
            interleaved = true
            val bytesPerSample = if (format == OffscreenPixelFormat.P010) 2 else 1
            if (luma.size < width * height * bytesPerSample) return null
            if (chromaU.size < uStride * ((height + 1) / 2)) return null
        }
        else -> return null
    }
    val lumaStride = handle.strides.getOrNull(0) ?: lumaRowBytes(format, width)
    val bytesPerSample = if (format == OffscreenPixelFormat.P010) 2 else 1
    val pixels = IntArray(width * height)
    val colorInfo = frame.colorInfo
    for (y in 0 until height) {
        for (x in 0 until width) {
            val lumaRaw = sample(
                luma,
                y * lumaStride + x * bytesPerSample,
                bytesPerSample,
                format == OffscreenPixelFormat.P010,
            )
            val chromaY = y / 2
            val chromaX = x / 2
            val uRaw: Int
            val vRaw: Int
            if (interleaved) {
                val offset = if (format == OffscreenPixelFormat.P010) {
                    chromaY * uStride + chromaX * 4
                } else {
                    chromaY * uStride + chromaX * 2
                }
                if (offset + bytesPerSample * 2 > chromaU.size) return null
                uRaw = sample(chromaU, offset, bytesPerSample, format == OffscreenPixelFormat.P010)
                vRaw = sample(chromaU, offset + bytesPerSample, bytesPerSample, format == OffscreenPixelFormat.P010)
            } else {
                uRaw = sample(chromaU, chromaY * uStride + chromaX * bytesPerSample, bytesPerSample, format == OffscreenPixelFormat.P010)
                vRaw = sample(chromaV, chromaY * vStride + chromaX * bytesPerSample, bytesPerSample, format == OffscreenPixelFormat.P010)
            }
            val lumaNorm = lumaRaw.toFloat() / lumaMax(format)
            val uNorm = uRaw.toFloat() / lumaMax(format)
            val vNorm = vRaw.toFloat() / lumaMax(format)
            var lumaValue = lumaNorm
            var cb = uNorm - 0.5f
            var cr = vNorm - 0.5f
            if (colorInfo.range == OffscreenColorRange.LIMITED) {
                lumaValue = (lumaNorm - 16f / 255f) * (255f / 219f)
                cb *= 255f / 224f
                cr *= 255f / 224f
            }
            val (kr, kb) = when (colorInfo.primaries) {
                OffscreenColorPrimaries.BT601 -> 0.299f to 0.114f
                OffscreenColorPrimaries.BT709, OffscreenColorPrimaries.DISPLAY_P3 -> 0.2126f to 0.0722f
                OffscreenColorPrimaries.BT2020 -> 0.2627f to 0.0593f
            }
            val kg = 1f - kr - kb
            var r = lumaValue + 2f * (1f - kr) * cr
            var g = lumaValue - (2f * kb * (1f - kb) / kg) * cb - (2f * kr * (1f - kr) / kg) * cr
            var b = lumaValue + 2f * (1f - kb) * cb
            // HDR transfer functions are decoded to linear light, tone-mapped
            // into the display-referred range, then encoded to sRGB.
            if (colorInfo.transfer == OffscreenTransferFunction.PQ) {
                r = pqToSdr(r); g = pqToSdr(g); b = pqToSdr(b)
            } else if (colorInfo.transfer == OffscreenTransferFunction.HLG) {
                r = hlgToSdr(r); g = hlgToSdr(g); b = hlgToSdr(b)
            } else if (colorInfo.transfer == OffscreenTransferFunction.LINEAR) {
                r = linearToSrgb(r); g = linearToSrgb(g); b = linearToSrgb(b)
            } else if (colorInfo.primaries == OffscreenColorPrimaries.BT2020) {
                val mapped = bt2020To709(r, g, b)
                r = linearToSrgb(mapped.first); g = linearToSrgb(mapped.second); b = linearToSrgb(mapped.third)
            }
            pixels[y * width + x] = pack(r, g, b, 1f)
        }
    }
    return rotatePixels(width, height, pixels, frame.info.rotationDegrees)
}

private fun lumaRowBytes(format: OffscreenPixelFormat, width: Int): Int =
    if (format == OffscreenPixelFormat.P010) width * 2 else width

private fun lumaMax(format: OffscreenPixelFormat): Float =
    if (format == OffscreenPixelFormat.P010) 1023f else 255f

private fun sample(bytes: ByteArray, offset: Int, width: Int, tenBit: Boolean): Int {
    if (offset !in bytes.indices) return 0
    if (!tenBit) return bytes[offset].toInt() and 0xFF
    val low = bytes[offset].toInt() and 0xFF
    val high = if (offset + 1 < bytes.size) bytes[offset + 1].toInt() and 0x03 else 0
    return ((high shl 8) or low) and 0x3FF
}

private fun pack(r: Float, g: Float, b: Float, alpha: Float): Int {
    val rr = (r.coerceIn(0f, 1f) * 255f).roundToInt()
    val gg = (g.coerceIn(0f, 1f) * 255f).roundToInt()
    val bb = (b.coerceIn(0f, 1f) * 255f).roundToInt()
    val aa = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
    return (aa shl 24) or (rr shl 16) or (gg shl 8) or bb
}

private fun pqToSdr(value: Float): Float {
    val clamped = value.coerceIn(0f, 1f)
    val m1 = 0.1593017578125
    val m2 = 78.84375
    val c1 = 0.8359375
    val c2 = 18.8515625
    val c3 = 18.6875
    val p = clamped.toDouble().pow(1.0 / m2)
    val luminance = (maxOf(p - c1, 0.0) / maxOf(c2 - c3 * p, 1e-6)).pow(1.0 / m1)
    val normalized = (luminance / 10.0).toFloat()
    return linearToSrgb(tonemap(normalized))
}

private fun hlgToSdr(value: Float): Float {
    val clamped = value.coerceIn(0f, 1f)
    val a = 0.17883277f
    val b = 0.28466892f
    val c = 0.55991073f
    val linear = if (clamped <= 0.5f) clamped * clamped / 3f else (kotlin.math.exp((clamped - c) / a) + b) / 12f
    return linearToSrgb(tonemap(linear * 2f))
}

private fun tonemap(linear: Float): Float = linear / (1f + linear)

private fun linearToSrgb(value: Float): Float {
    val v = value.coerceIn(0f, 1f)
    return if (v <= 0.0031308f) v * 12.92f else 1.055f * v.pow(1f / 2.4f) - 0.055f
}

private fun bt2020To709(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val rr = r.coerceIn(0f, 1f)
    val gg = g.coerceIn(0f, 1f)
    val bb = b.coerceIn(0f, 1f)
    return Triple(
        1.6605f * rr - 0.5876f * gg - 0.0728f * bb,
        -0.1246f * rr + 1.1329f * gg - 0.0083f * bb,
        -0.0182f * rr - 0.1006f * gg + 1.1187f * bb,
    )
}
