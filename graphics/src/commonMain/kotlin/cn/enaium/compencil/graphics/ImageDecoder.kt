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

import kotlin.concurrent.Volatile

/** Static metadata for an image source that has multiple animation frames. */
data class ImageAnimationInfo(
    val frameCount: Int,
    val durationMillis: Long,
) {
    init {
        require(frameCount >= 1) { "frameCount must be positive" }
        require(durationMillis > 0L) { "durationMillis must be positive" }
    }
}

/**
 * A backend that decodes encoded [ImageSource] data into an [ImageBitmap].
 *
 * Decoders are contributed by optional modules (for example the ThorVG module
 * registers [cn.enaium.compencil.thorvg.ThorVgImageDecoder]) so core graphics
 * remains independent of image codecs.
 */
interface ImageDecoder {

    /** Human-readable backend name, also used as the registry key. */
    val name: String

    /** Returns true when this decoder understands [source]. */
    fun supports(source: ImageSource): Boolean

    /**
     * Decodes [source] into a bitmap. [width] and [height] override the
     * intrinsic or declared dimensions.
     */
    fun decode(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap

    /** Returns animation metadata when this decoder can render individual frames. */
    fun animationInfo(source: ImageSource): ImageAnimationInfo? = null

    /** Decodes [frame] of an animated source; static decoders repeat their single image. */
    fun decodeFrame(source: ImageSource, frame: Int, width: Int? = null, height: Int? = null): ImageBitmap =
        decode(source, width, height)

    /**
     * Asynchronous decode hook for hosts whose native codec API is
     * callback-based (for example the browser's `createImageBitmap`). Decoders
     * without an async path delegate to the synchronous [decode].
     */
    suspend fun decodeAsync(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap =
        decode(source, width, height)
}

/** Process-wide registry consulted by [decode] and UI image loaders. */
object ImageDecoders {

    @Volatile
    private var decoders: List<ImageDecoder> = emptyList()

    /** Registers [decoder]; later registrations take priority over earlier ones. */
    fun register(decoder: ImageDecoder) {
        val current = decoders
        decoders = listOf(decoder) + current.filterNot { it.name == decoder.name }
    }

    fun unregister(decoder: ImageDecoder): Boolean {
        val current = decoders
        val updated = current.filterNot { it === decoder || it.name == decoder.name }
        if (updated.size == current.size) return false
        decoders = updated
        return true
    }

    fun clear() {
        decoders = emptyList()
    }

    /** Snapshot of registered decoders, highest priority first. */
    fun all(): List<ImageDecoder> = decoders

    /** Returns the first registered decoder that supports [source]. */
    fun lookup(source: ImageSource): ImageDecoder? {
        val snapshot = decoders
        return snapshot.firstOrNull { it.supports(source) }
    }

    /** Decodes [source] with the highest-priority supporting decoder. */
    fun decode(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap {
        val decoder = lookup(source) ?: throw IllegalArgumentException(
            "No ImageDecoder registered for ${source.formatName ?: "unknown"} image",
        )
        return decoder.decode(source, width, height)
    }

    /** Decodes [source], returning null when no decoder supports it. */
    fun decodeOrNull(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap? =
        lookup(source)?.decode(source, width, height)

    /** Returns animation metadata for [source] when the selected decoder supports it. */
    fun animationInfo(source: ImageSource): ImageAnimationInfo? = lookup(source)?.animationInfo(source)

    /** Decodes [frame] of [source] through the selected decoder. */
    fun decodeFrame(source: ImageSource, frame: Int, width: Int? = null, height: Int? = null): ImageBitmap {
        val decoder = lookup(source) ?: throw IllegalArgumentException(
            "No ImageDecoder registered for ${source.formatName ?: "unknown"} image",
        )
        return decoder.decodeFrame(source, frame, width, height)
    }

    /** Decodes [frame] of [source], returning null when no decoder supports it. */
    fun decodeFrameOrNull(source: ImageSource, frame: Int, width: Int? = null, height: Int? = null): ImageBitmap? =
        lookup(source)?.decodeFrame(source, frame, width, height)

    /** Decodes [source] asynchronously through the highest-priority supporting decoder. */
    suspend fun decodeAsync(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap {
        val decoder = lookup(source) ?: throw IllegalArgumentException(
            "No ImageDecoder registered for ${source.formatName ?: "unknown"} image",
        )
        return decoder.decodeAsync(source, width, height)
    }

    /** Asynchronous variant of [decodeOrNull]. */
    suspend fun decodeAsyncOrNull(source: ImageSource, width: Int? = null, height: Int? = null): ImageBitmap? =
        lookup(source)?.decodeAsync(source, width, height)
}

/** Decodes this source through the registered [ImageDecoders]. */
fun ImageSource.decode(width: Int? = null, height: Int? = null): ImageBitmap =
    ImageDecoders.decode(this, width, height)

/** Returns animation metadata for this source through the registered [ImageDecoders]. */
fun ImageSource.animationInfo(): ImageAnimationInfo? = ImageDecoders.animationInfo(this)

/** Decodes [frame] of this animated source through the registered [ImageDecoders]. */
fun ImageSource.decodeFrame(frame: Int, width: Int? = null, height: Int? = null): ImageBitmap =
    ImageDecoders.decodeFrame(this, frame, width, height)

/** Decodes this source asynchronously through the registered [ImageDecoders]. */
suspend fun ImageSource.decodeAsync(width: Int? = null, height: Int? = null): ImageBitmap =
    ImageDecoders.decodeAsync(this, width, height)

/**
 * Loads this source into an [ImageBitmap], preferring the asynchronous
 * decoder path so browser hosts can use native image decoding.
 */
suspend fun ImageSource.loadImageBitmap(width: Int? = null, height: Int? = null): ImageBitmap =
    decodeAsync(width, height)
