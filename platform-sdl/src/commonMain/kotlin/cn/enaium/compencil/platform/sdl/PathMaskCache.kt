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

package cn.enaium.compencil.platform.sdl

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Matrix
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.Brush
import cn.enaium.compencil.graphics.DisplayListBuilder
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.graphics.Path
import cn.enaium.compencil.graphics.PathFillType
import cn.enaium.compencil.graphics.PathNode
import cn.enaium.compencil.graphics.transformed
import cn.enaium.compencil.renderer.SoftwareRenderer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

internal class PathMask(val image: ImageBitmap, val rect: Rect)

/**
 * Solid vector paths are small, but evaluating their flattened edges per pixel in
 * the general shader is expensive on mobile GPUs. Rasterize the path once into an
 * alpha mask and draw it through the image path instead.
 *
 * Two identities are cached: the path instance (icons reuse a cached path) and the
 * absolute node list (compatibility layers often rebuild an equivalent path every
 * frame). A geometry must be seen twice before rasterization so unique per-frame
 * paths keep using the shader instead of churning masks.
 */
internal class PathMaskCache(
    private val maxEntries: Int = 96,
    private val maxDimension: Int = 256,
    private val firstSightingMaxArea: Int = 0,
) {
    /**
     * Fast identity key: the same immutable path instance at the same scale
     * always rasterizes to the same mask. Translation and rotation are applied
     * by the device shader, so they do not invalidate the cached mask and the
     * expensive bounds/flatten pass is skipped entirely on a hit.
     */
    private data class IdentityKey(val path: Path, val fillType: PathFillType, val scale: Float, val version: Int)

    private data class LineKey(val dx: Float, val dy: Float, val width: Float)

    private data class LineMaskKey(val dx: Float, val dy: Float, val width: Float, val scale: Float)

    private class GeometryKey(
        val fillType: PathFillType,
        val width: Int,
        val height: Int,
        val scale: Float,
        val nodes: List<PathNode>,
    ) {
        private val hash = ((fillType.hashCode() * 31 + width) * 31 + height) * 31 +
            scale.hashCode()
        private val fullHash = hash * 31 + nodes.hashCode()
        override fun hashCode(): Int = fullHash
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is GeometryKey) return false
            return hash == other.hash && fillType == other.fillType && width == other.width &&
                height == other.height && scale == other.scale && nodes == other.nodes
        }
    }

    private val identityEntries = LinkedHashMap<IdentityKey, PathMask?>()
    private val geometryEntries = LinkedHashMap<GeometryKey, PathMask>()
    private val pendingGeometry = LinkedHashMap<GeometryKey, Int>()
    private val pathScales = LinkedHashMap<Path, Float>()
    private val pathVersions = LinkedHashMap<Path, Int>()
    private val pathSeen = LinkedHashMap<Path, Int>()
    private class FastIdentity(
        val path: Path,
        val fillType: PathFillType,
        val scale: Float,
        val version: Int,
        val mask: PathMask?,
    )

    private val fastIdentities = arrayOfNulls<FastIdentity>(1024)
    private val linePaths = LinkedHashMap<LineKey, Path>()
    private val lineMasks = LinkedHashMap<LineMaskKey, PathMask>()
    private var frame = -1

    private fun fastIdentity(path: Path, fillType: PathFillType, scale: Float, version: Int): FastIdentity? {
        val entry = fastIdentities[path.hashCode() and 1023] ?: return null
        if (entry.path !== path || entry.fillType != fillType || entry.scale != scale ||
            entry.version != version
        ) return null
        return entry
    }

    private fun cacheIdentity(path: Path, fillType: PathFillType, scale: Float, version: Int, mask: PathMask?) {
        fastIdentities[path.hashCode() and 1023] = FastIdentity(path, fillType, scale, version, mask)
    }

    /** Starts a new device frame so duplicate animated paths in one frame cannot rasterize. */
    fun beginFrame() {
        frame++
    }

    /**
     * Returns a cached stroke quad path in line-local coordinates. Diagonal
     * lines are drawn under a translation transform so scroll movement does
     * not create a new path mask every frame.
     */
    fun linePath(dx: Float, dy: Float, width: Float): Path {
        val key = LineKey(dx, dy, width)
        linePaths.remove(key)?.let {
            linePaths[key] = it
            return it
        }
        val length = sqrt(dx * dx + dy * dy)
        val half = width * 0.5f
        val result = if (length <= 0.0001f) {
            Path()
        } else {
            val normal = Offset(-dy, dx) * (half / length)
            Path().moveTo(normal.x, normal.y)
                .lineTo(dx + normal.x, dy + normal.y)
                .lineTo(dx - normal.x, dy - normal.y)
                .lineTo(-normal.x, -normal.y)
                .close()
        }
        while (linePaths.size >= 96) linePaths.remove(linePaths.keys.first())
        linePaths[key] = result
        return result
    }

    /**
     * Builds an anti-aliased mask for a butt-capped stroke quad analytically.
     * Diagonal lines therefore stay on the batched mask-image GPU pipeline
     * without paying the general path rasterizer or a generic shader batch.
     */
    fun lineMask(dx: Float, dy: Float, width: Float, scale: Float): PathMask? {
        val length = sqrt(dx * dx + dy * dy)
        if (length <= 0.0001f || width <= 0f || scale <= 0f) return null
        val key = LineMaskKey(dx, dy, width, scale)
        lineMasks.remove(key)?.let {
            lineMasks[key] = it
            return it
        }
        val ux = dx / length
        val uy = dy / length
        val half = width * 0.5f
        val nx = -uy * half
        val ny = ux * half
        val minX = minOf(minOf(nx, dx + nx), minOf(dx - nx, -nx))
        val maxX = maxOf(maxOf(nx, dx + nx), maxOf(dx - nx, -nx))
        val minY = minOf(minOf(ny, dy + ny), minOf(dy - ny, -ny))
        val maxY = maxOf(maxOf(ny, dy + ny), maxOf(dy - ny, -ny))
        val left = floor(minX * scale).toInt() - 1
        val top = floor(minY * scale).toInt() - 1
        val right = ceil(maxX * scale).toInt() + 1
        val bottom = ceil(maxY * scale).toInt() + 1
        val maskWidth = (right - left).coerceAtLeast(1)
        val maskHeight = (bottom - top).coerceAtLeast(1)
        if (maskWidth > maxDimension || maskHeight > maxDimension) return null
        val rect = Rect(left / scale, top / scale, right / scale, bottom / scale)
        val pixels = IntArray(maskWidth * maskHeight)
        val lengthPx = length * scale
        val halfPx = half * scale
        val invScale = 1f / scale
        var index = 0
        for (y in 0 until maskHeight) {
            val py = rect.top + (y + 0.5f) * invScale
            for (x in 0 until maskWidth) {
                val px = rect.left + (x + 0.5f) * invScale
                val along = (px * ux + py * uy) * scale
                val across = (px * -uy + py * ux) * scale
                val acrossCoverage = (halfPx + 0.5f - abs(across)).coerceIn(0f, 1f)
                if (acrossCoverage > 0f) {
                    val alongCoverage = (minOf(along, lengthPx - along) + 0.5f).coerceIn(0f, 1f)
                    val coverage = acrossCoverage * alongCoverage
                    if (coverage > 0f) {
                        val alpha = (coverage * 255f + 0.5f).toInt().coerceIn(0, 255)
                        if (alpha > 0) pixels[index] = (alpha shl 24) or 0x00ffffff
                    }
                }
                index++
            }
        }
        val mask = PathMask(ImageBitmap(maskWidth, maskHeight, pixels).seal(), rect)
        while (lineMasks.size >= maxEntries * 2) lineMasks.remove(lineMasks.keys.first())
        lineMasks[key] = mask
        return mask
    }

    fun get(path: Path, fillType: PathFillType, transform: Matrix): PathMask? {
        val immutable = path.isImmutable
        if (path.isEmpty) return null
        val determinant = abs(transform.a * transform.d - transform.b * transform.c)
        if (determinant <= 0.00001f) return null
        // Never under-sample zoomed paths: keep the mask at the actual transform
        // scale and let the maxDimension check send truly large paths to the GPU
        // vector shader instead of upscaling a low-resolution mask.
        val initialScale = ceil(sqrt(determinant).coerceAtLeast(0.5f) * 2f) * 0.5f
        val version = path.geometryVersion
        fastIdentity(path, fillType, initialScale, version)?.let { return it.mask }
        if (frame >= 0 && !immutable) {
            val knownScale = pathScales[path]
            if (knownScale != null) {
                if (knownScale < 0f) return null
                if (abs(knownScale - initialScale) > 0.001f) {
                    pathScales[path] = initialScale
                    pathVersions[path] = version
                    return null
                }
                val knownVersion = pathVersions[path]
                if (knownVersion != null && knownVersion != version) {
                    pathScales[path] = -1f
                    return null
                }
            }
            val seen = pathSeen[path]
            if (seen == null || seen == frame) {
                if (seen == null) {
                    if (pathSeen.size >= maxEntries * 2) {
                        val iterator = pathSeen.keys.iterator()
                        iterator.next()
                        iterator.remove()
                    }
                    pathSeen[path] = frame
                }
                return null
            }
            if (knownScale == null) {
                if (pathScales.size >= maxEntries * 2) {
                    val iterator = pathScales.keys.iterator()
                    val evicted = iterator.next()
                    iterator.remove()
                    pathVersions.remove(evicted)
                }
                pathScales[path] = initialScale
                pathVersions[path] = version
            }
        }
        val identity = IdentityKey(path, fillType, initialScale, version)
        if (identityEntries.containsKey(identity)) {
            val cachedIdentity = identityEntries.remove(identity)
            identityEntries[identity] = cachedIdentity
            cacheIdentity(path, fillType, initialScale, version, cachedIdentity)
            return cachedIdentity
        }

        val bounds = path.bounds()
        if (bounds.isEmpty) return null
        val scale = initialScale
        if (frame >= 0) {
            val maskWidth = (ceil(bounds.right * scale).toInt() - floor(bounds.left * scale).toInt() + 2)
            val maskHeight = (ceil(bounds.bottom * scale).toInt() - floor(bounds.top * scale).toInt() + 2)
            if (maskWidth * maskHeight < 16) return null
        }
        // Snap the mask to whole mask pixels on the render target grid. Snapping
        // keeps every texel aligned with a device pixel, avoiding half-texel
        // bilinear blur when the mask is sampled. Add a one-pixel transparent
        // border so antialiased path edges are never clipped by the mask bounds.
        val left = floor(bounds.left * scale).toInt() - 1
        val top = floor(bounds.top * scale).toInt() - 1
        val right = ceil(bounds.right * scale).toInt() + 1
        val bottom = ceil(bounds.bottom * scale).toInt() + 1
        val width = (right - left).coerceAtLeast(1)
        val height = (bottom - top).coerceAtLeast(1)
        // Downscaling a mask and then sampling it with bilinear filtering turns
        // crisp strokes into wide, blurry edges. Simple large paths stay on the GPU
        // vector path; dense outlines (such as cut-corner borders) are cheaper as one
        // cached coverage mask than as thousands of per-pixel vector edges.
        val large = width > maxDimension || height > maxDimension
        if (large && (width > maxDimension * 3 || height > maxDimension * 3)) {
            identityEntries[identity] = null
            cacheIdentity(path, fillType, initialScale, version, null)
            trim(identityEntries)
            return null
        }
        val rect = Rect(left / scale, top / scale, right / scale, bottom / scale)

        val nodes = path.toAbsoluteNodes()
        val complex = isComplex(nodes, width, height)
        if (large && !complex) {
            identityEntries[identity] = null
            cacheIdentity(path, fillType, initialScale, version, null)
            trim(identityEntries)
            return null
        }
        val geometry = GeometryKey(fillType, width, height, scale, nodes)
        geometryEntries[geometry]?.let { cached ->
            identityEntries[identity] = cached
            cacheIdentity(path, fillType, initialScale, version, cached)
            trim(identityEntries)
            return cached
        }
        if (immutable && frame >= 0) {
            val mask = rasterize(path, fillType, rect, width, height, scale)
            if (mask != null) {
                geometryEntries[geometry] = mask
                identityEntries[identity] = mask
                cacheIdentity(path, fillType, initialScale, version, mask)
                trim(identityEntries)
                trimGeometry()
                return mask
            }
            return null
        }
        val pending = pendingGeometry[geometry]
        if (pending != null) {
            if (frame >= 0 && pending < 8) {
                pendingGeometry[geometry] = pending + 1
                return null
            }
            pendingGeometry.remove(geometry)
            val mask = rasterize(path, fillType, rect, width, height, scale)
            if (mask != null) {
                geometryEntries[geometry] = mask
                identityEntries[identity] = mask
                cacheIdentity(path, fillType, initialScale, version, mask)
                trim(identityEntries)
                trimGeometry()
                return mask
            }
            return null
        }

        // Small simple paths are cheap to rasterize once for the general shader's
        // first frame. Complex paths wait for a second identical sighting so
        // animated geometry (progress arcs, scaling marks) stays on the GPU
        // vector path instead of rasterizing a fresh mask every frame.
        if (frame < 0 && !complex && firstSightingMaxArea > 0 && width * height <= firstSightingMaxArea) {
            val mask = rasterize(path, fillType, rect, width, height, scale)
            if (mask != null) {
                identityEntries[identity] = mask
                geometryEntries[geometry] = mask
                cacheIdentity(path, fillType, initialScale, version, mask)
                trim(identityEntries)
                trimGeometry()
                return mask
            }
        }

        pendingGeometry[geometry] = 1
        trimPending()
        return null
    }

    private fun isComplex(nodes: List<PathNode>, width: Int, height: Int): Boolean {
        var edges = 0
        var curved = false
        for (node in nodes) {
            edges += when (node) {
                is PathNode.MoveTo, PathNode.Close -> 0
                is PathNode.CubicTo, is PathNode.ReflectiveCurveTo,
                is PathNode.ArcTo, is PathNode.RelativeArcTo,
                is PathNode.RelativeCubicTo, is PathNode.RelativeReflectiveCurveTo -> {
                    curved = true
                    8
                }
                is PathNode.QuadTo, is PathNode.ReflectiveQuadTo,
                is PathNode.RelativeQuadTo, is PathNode.RelativeReflectiveQuadTo -> {
                    curved = true
                    4
                }
                else -> 1
            }
        }
        return curved || edges >= 5 || nodes.size > 8
    }

    private fun rasterize(
        path: Path,
        fillType: PathFillType,
        rect: Rect,
        width: Int,
        height: Int,
        scale: Float,
    ): PathMask? {
        val matrix = Matrix.translation(-rect.left * scale, -rect.top * scale) *
            Matrix.scale(scale, scale)
        val maskPath = path.transformed(matrix)
        val builder = DisplayListBuilder()
        builder.drawPath(maskPath, Brush.Solid(Color.White), 1f, fillType)
        val list = builder.build()
        if (list.isEmpty) return null
        val raster = SoftwareRenderer(width, height, Color.Transparent)
        raster.render(list)
        return PathMask(ImageBitmap(width, height, raster.pixels).seal(), rect)
    }

    private fun trim(entries: LinkedHashMap<*, PathMask?>) {
        while (entries.size > maxEntries) {
            val iterator = entries.keys.iterator()
            iterator.next()
            iterator.remove()
        }
    }

    private fun trimGeometry() {
        while (geometryEntries.size > maxEntries) {
            val iterator = geometryEntries.keys.iterator()
            iterator.next()
            iterator.remove()
        }
    }

    private fun trimPending() {
        while (pendingGeometry.size > maxEntries * 2) {
            val iterator = pendingGeometry.keys.iterator()
            iterator.next()
            iterator.remove()
        }
    }
}
