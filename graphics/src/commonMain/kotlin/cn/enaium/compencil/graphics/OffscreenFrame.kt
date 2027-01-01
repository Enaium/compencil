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

/** Native graphics API that produced an offscreen frame. */
enum class OffscreenGraphicsApi {
    OPEN_GL,
    OPEN_GL_ES,
    VULKAN,
    METAL,
    D3D11,
    CPU,
}

/** Pixel layout of an offscreen frame. YUV formats stay planar and are converted on the GPU. */
enum class OffscreenPixelFormat {
    RGBA8,
    BGRA8,
    RGB10A2,
    RGBA16F,
    NV12,
    P010,
    I420,
    ;

    val isYuv: Boolean get() = this == NV12 || this == P010 || this == I420
}

/** Primaries of an offscreen color encoding. */
enum class OffscreenColorPrimaries {
    BT601,
    BT709,
    BT2020,
    DISPLAY_P3,
}

/** Transfer function of an offscreen frame. */
enum class OffscreenTransferFunction {
    SRGB,
    LINEAR,
    PQ,
    HLG,
}

/** Whether luma/chroma values use studio (limited) or full range. */
enum class OffscreenColorRange {
    LIMITED,
    FULL,
}

/** Color metadata carried with every external frame. */
data class OffscreenColorInfo(
    val primaries: OffscreenColorPrimaries = OffscreenColorPrimaries.BT709,
    val transfer: OffscreenTransferFunction = OffscreenTransferFunction.SRGB,
    val range: OffscreenColorRange = OffscreenColorRange.FULL,
    val alphaPremultiplied: Boolean = false,
) {
    val isHdr: Boolean
        get() = transfer == OffscreenTransferFunction.PQ || transfer == OffscreenTransferFunction.HLG
}

/** Pixel dimensions of an offscreen frame. */
data class OffscreenFrameSize(val width: Int, val height: Int) {
    init {
        require(width > 0 && height > 0) { "Offscreen frame dimensions must be positive: ${width}x$height" }
    }
}

/** Metadata for one frame, independent of the graphics resource holding its pixels. */
data class OffscreenFrameInfo(
    val size: OffscreenFrameSize,
    val format: OffscreenPixelFormat = OffscreenPixelFormat.RGBA8,
    val colorInfo: OffscreenColorInfo = OffscreenColorInfo(),
    val presentationTimeNanos: Long = 0L,
    val durationNanos: Long = 0L,
    val rotationDegrees: Int = 0,
    val pixelAspectRatio: Float = 1f,
) {
    init {
        require(rotationDegrees in 0..359) { "rotationDegrees must be in 0..359: $rotationDegrees" }
        require(pixelAspectRatio.isFinite() && pixelAspectRatio > 0f) {
            "pixelAspectRatio must be finite and positive: $pixelAspectRatio"
        }
        require(durationNanos >= 0L) { "durationNanos must be non-negative: $durationNanos" }
    }

    val isHdr: Boolean get() = colorInfo.isHdr

    /** Size after applying [rotationDegrees] in quarter turns. */
    val orientedSize: OffscreenFrameSize
        get() = if (rotationDegrees % 180 == 90) {
            OffscreenFrameSize(size.height, size.width)
        } else {
            size
        }
}

/**
 * Synchronization hooks for GPU-backed external textures.
 *
 * Consumers call [markConsumerSubmitted] after submitting GPU commands that
 * sample the texture. Pools call [awaitProducerAvailable] before reusing the
 * backing resource for a new frame. Implementations may use a GPU fence so the
 * producer can wait on the consumer's GPU command stream.
 */
interface ExternalTextureSync {
    /** Called on a consumer rendering context after sampling commands are queued. */
    fun markConsumerSubmitted()

    /** Called on a producer context before overwriting the texture. Blocks until pending consumers finish. */
    fun awaitProducerAvailable()

    /** Called on a producer context after rendering into the texture, before it is published. */
    fun markProducerSubmitted() {}

    /** Called on a consumer context before sampling a newly published texture. */
    fun awaitProducerReady() {}

    /** Releases synchronization state. Called on the owning context when the pool closes. */
    fun close()
}

/** A GPU or CPU resource that backs an [ExternalFrame]. */
sealed interface ExternalImageHandle {
    val graphicsApi: OffscreenGraphicsApi
    val resourceId: Long

    /**
     * An OpenGL texture in the renderer's share group. When [framebufferId] is
     * non-zero, a producer can render into that attachment before publishing.
     * [flipY] flips the vertical texture coordinate to match top-left UI coordinates.
     */
    data class OpenGl(
        val textureId: Int,
        val target: Int = GlTexture2D,
        val framebufferId: Int = 0,
        val flipY: Boolean = true,
        val sync: ExternalTextureSync? = null,
        val contextId: Long = 0L,
    ) : ExternalImageHandle {
        init {
            require(textureId > 0) { "OpenGL texture id must be positive: $textureId" }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.OPEN_GL
        override val resourceId: Long get() = textureId.toLong()

        companion object {
            const val GlTexture2D: Int = 0x0DE1
        }
    }

    /** A Vulkan image and view imported by a future Vulkan external-memory backend. */
    data class Vulkan(
        val image: Long,
        val imageView: Long,
        val layout: Int = 0,
    ) : ExternalImageHandle {
        init {
            require(image != 0L) { "Vulkan image handle must not be zero" }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.VULKAN
        override val resourceId: Long get() = image
    }

    /** A Metal texture handle for a future Metal backend. */
    data class Metal(val texture: Long) : ExternalImageHandle {
        init {
            require(texture != 0L) { "Metal texture handle must not be zero" }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.METAL
        override val resourceId: Long get() = texture
    }

    /** A D3D11 shared texture handle for a future D3D11 backend. */
    data class D3D11(val textureHandle: Long) : ExternalImageHandle {
        init {
            require(textureHandle != 0L) { "D3D11 texture handle must not be zero" }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.D3D11
        override val resourceId: Long get() = textureHandle
    }

    /**
     * Planar YUV pixels carried in CPU memory. Rendering converts them through
     * the frame's color info and range, matching the GPU YUV path.
     */
    data class Yuv(
        val width: Int,
        val height: Int,
        val format: OffscreenPixelFormat,
        val planes: List<ByteArray>,
        val strides: List<Int> = emptyList(),
    ) : ExternalImageHandle {
        init {
            require(format.isYuv) { "Yuv handle requires a YUV OffscreenPixelFormat: $format" }
            require(width > 0 && height > 0) { "YUV dimensions must be positive: ${width}x$height" }
            require(planes.size == if (format == OffscreenPixelFormat.I420) 3 else 2) {
                "Unexpected plane count for $format: ${planes.size}"
            }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.CPU
        override val resourceId: Long get() = planes.sumOf { it.size.toLong() }
    }

    /** CPU fallback backed directly by an [ImageBitmap]; no conversion occurs in the surface component. */
    data class Cpu(
        val image: ImageBitmap,
        val rowStrideBytes: Int = image.width * 4,
    ) : ExternalImageHandle {
        init {
            require(rowStrideBytes >= image.width * 4) {
                "rowStrideBytes must be at least ${image.width * 4}: $rowStrideBytes"
            }
        }

        override val graphicsApi: OffscreenGraphicsApi get() = OffscreenGraphicsApi.CPU
        override val resourceId: Long get() = image.hashCode().toLong()
    }

    /** Opaque extension point for platform-specific graphics APIs. */
    data class Custom(
        override val graphicsApi: OffscreenGraphicsApi,
        override val resourceId: Long,
        val payload: Any? = null,
    ) : ExternalImageHandle
}

/** A texture consumable by Compencil's display list and renderers. */
interface ExternalTexture {
    val width: Int
    val height: Int
    val format: OffscreenPixelFormat
    val colorInfo: OffscreenColorInfo
    val resourceId: Long
}

/**
 * One submitted offscreen frame.
 *
 * The handle is borrowed while a lease is held. Producers must not overwrite
 * it until the corresponding lease is released and, for GPU resources, any
 * [ExternalTextureSync] fence recorded by consumers has completed.
 */
data class ExternalFrame(
    val info: OffscreenFrameInfo,
    val handle: ExternalImageHandle,
    val sequence: Long = 0L,
) : ExternalTexture {
    override val width: Int get() = info.size.width
    override val height: Int get() = info.size.height
    override val format: OffscreenPixelFormat get() = info.format
    override val colorInfo: OffscreenColorInfo get() = info.colorInfo
    override val resourceId: Long get() = handle.resourceId
}

/**
 * Ownership token for an [ExternalFrame].
 *
 * [release] is idempotent. Consumers should release only after the frame is no
 * longer needed by the UI or its GPU command stream.
 */
interface ExternalFrameLease {
    val frame: ExternalFrame
    val isReleased: Boolean
    fun release()
}

/** Default idempotent, thread-safe lease implementation. */
class ManagedExternalFrameLease(
    override val frame: ExternalFrame,
    private val onRelease: () -> Unit = {},
) : ExternalFrameLease {
    private val released = kotlinx.atomicfu.atomic(false)

    override val isReleased: Boolean get() = released.value

    override fun release() {
        if (released.compareAndSet(false, true)) onRelease()
    }
}

/** Cancellation handle returned when subscribing to an [ExternalFrameSource]. */
fun interface ExternalFrameListenerHandle {
    fun cancel()
}

/**
 * A source of externally rendered frames.
 *
 * Implementations may call listeners from a producer thread; listeners should
 * schedule UI invalidation and must not perform heavy rendering work.
 */
interface ExternalFrameSource {
    /** Metadata of the latest published frame, if one is available. */
    val latestFrameInfo: OffscreenFrameInfo? get() = null

    /** Monotonically increasing sequence number of the latest published frame. */
    val frameSequence: Long get() = 0L

    /** Acquires the latest available frame. The caller owns the returned lease. */
    fun acquireLatestFrame(): ExternalFrameLease?

    /** Subscribes to frame publication notifications. */
    fun addFrameAvailableListener(listener: () -> Unit): ExternalFrameListenerHandle
}

/** Optional backend abstraction for renderers that import external textures. */
interface ExternalTextureBackend {
    /** Imports [frame] into the backend. The default reuses the frame itself. */
    fun importFrame(frame: ExternalFrame): ExternalTexture = frame

    /** Releases a texture previously returned by [importFrame]. */
    fun releaseTexture(texture: ExternalTexture) = Unit
}
