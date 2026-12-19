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
) {
    /**
     * Fast identity key: the same immutable path instance at the same scale
     * always rasterizes to the same mask. Translation and rotation are applied
     * by the device shader, so they do not invalidate the cached mask and the
     * expensive bounds/flatten pass is skipped entirely on a hit.
     */
    private data class IdentityKey(val path: Path, val fillType: PathFillType, val scale: Float)

    private data class GeometryKey(
        val fillType: PathFillType,
        val width: Int,
        val height: Int,
        val scale: Float,
        val nodes: List<PathNode>,
    )

    private val identityEntries = LinkedHashMap<IdentityKey, PathMask?>()
    private val geometryEntries = LinkedHashMap<GeometryKey, PathMask?>()

    fun get(path: Path, fillType: PathFillType, transform: Matrix): PathMask? {
        if (path.isEmpty) return null
        val determinant = abs(transform.a * transform.d - transform.b * transform.c)
        if (determinant <= 0.00001f) return null
        // Never under-sample zoomed paths: keep the mask at the actual transform
        // scale and let the maxDimension check send truly large paths to the GPU
        // vector shader instead of upscaling a low-resolution mask.
        val initialScale = sqrt(determinant).coerceAtLeast(0.5f)
        val identity = IdentityKey(path, fillType, initialScale)
        val cachedIdentity = identityEntries.remove(identity)
        if (cachedIdentity != null) {
            identityEntries[identity] = cachedIdentity
            return cachedIdentity
        }

        val bounds = path.bounds()
        if (bounds.isEmpty) return null
        val scale = initialScale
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
        // crisp strokes into wide, blurry edges. Large paths stay on the GPU
        // vector path instead of being cached at reduced resolution.
        if (width > maxDimension || height > maxDimension) return null
        val rect = Rect(left / scale, top / scale, right / scale, bottom / scale)

        val nodes = path.toAbsoluteNodes()
        val geometry = GeometryKey(fillType, width, height, scale, nodes)
        if (geometryEntries.containsKey(geometry)) {
            val cached = geometryEntries.remove(geometry)
            if (cached != null) {
                geometryEntries[geometry] = cached
                identityEntries[identity] = cached
                trim(identityEntries)
                trim(geometryEntries)
                return cached
            }
            val mask = rasterize(path, fillType, rect, width, height, scale)
            if (mask != null) {
                geometryEntries[geometry] = mask
                identityEntries[identity] = mask
                trim(identityEntries)
                trim(geometryEntries)
                return mask
            }
            geometryEntries.remove(geometry)
            return null
        }

        // Complex paths are far more expensive in the per-pixel shader than a
        // one-off CPU mask rasterization, so do not wait for a second sighting.
        if (isComplex(nodes, width, height)) {
            val mask = rasterize(path, fillType, rect, width, height, scale)
            if (mask != null) {
                identityEntries[identity] = mask
                geometryEntries[geometry] = mask
                trim(identityEntries)
                trim(geometryEntries)
                return mask
            }
        }

        identityEntries[identity] = null
        geometryEntries[geometry] = null
        trim(identityEntries)
        trim(geometryEntries)
        return null
    }

    private fun isComplex(nodes: List<PathNode>, width: Int, height: Int): Boolean {
        var edges = 0
        for (node in nodes) {
            edges += when (node) {
                is PathNode.MoveTo, PathNode.Close -> 0
                is PathNode.CubicTo, is PathNode.ReflectiveCurveTo,
                is PathNode.ArcTo, is PathNode.RelativeArcTo,
                is PathNode.RelativeCubicTo, is PathNode.RelativeReflectiveCurveTo -> 8
                is PathNode.QuadTo, is PathNode.ReflectiveQuadTo,
                is PathNode.RelativeQuadTo, is PathNode.RelativeReflectiveQuadTo -> 4
                else -> 1
            }
        }
        return edges >= 6 && width.toLong() * height.toLong() * edges >= 6000L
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
        return PathMask(ImageBitmap(width, height, raster.pixels), rect)
    }

    private fun trim(entries: LinkedHashMap<*, PathMask?>) {
        while (entries.size > maxEntries) {
            val iterator = entries.keys.iterator()
            iterator.next()
            iterator.remove()
        }
    }
}
