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

package cn.enaium.compencil.platform.web

import org.khronos.webgl.Float32Array
import org.khronos.webgl.Uint8Array
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLVideoElement

internal expect fun openBrowserGpu(canvas: HTMLCanvasElement, preference: String): BrowserGpu

internal external interface BrowserGpu {
    val generation: Int
    fun begin(width: Int, height: Int): Boolean
    fun finish(): Boolean
    fun abandon()
    fun fallback(name: String)
    fun close()
    val limit: Int
    fun transform(a: Float, b: Float, c: Float, d: Float, tx: Float, ty: Float)
    fun blend(mode: Int)
    fun layerBlend(mode: Int)
    fun clip(x: Float, y: Float, width: Float, height: Float, tl: Float, tr: Float, br: Float, bl: Float)
    fun clipPath(x: Float, y: Float, width: Float, height: Float, evenOdd: Boolean)
    fun clipPathEdge(x1: Float, y1: Float, x2: Float, y2: Float)
    fun popClip()
    fun layerBegin(x: Float, y: Float, width: Float, height: Float, filter: Int, sigmaX: Float, sigmaY: Float, tile: Int, alpha: Float)
    fun layerProgressive(
        kind: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        falloff: Float,
        grain: Float,
        maxRadius: Float,
        stops: Float32Array,
    )
    fun layerMatrix(matrix: Float32Array)
    fun layerOffset(x: Float, y: Float)
    fun layerEnd()
    fun solid(argb: Int, alpha: Float)
    fun gradient(kind: Int, x: Float, y: Float, dx: Float, dy: Float, tile: Int, alpha: Float)
    fun stop(position: Float, argb: Int)
    fun rect(x: Float, y: Float, width: Float, height: Float, tl: Float, tr: Float, br: Float, bl: Float, border: Float)
    fun upload(id: Int, width: Int, height: Int, rgba: Uint8Array): Boolean
    fun uploadCanvas(id: Int, width: Int, height: Int, source: HTMLCanvasElement): Boolean
    fun uploadImage(id: Int, width: Int, height: Int, source: HTMLImageElement): Boolean
    fun uploadVideo(id: Int, width: Int, height: Int, source: HTMLVideoElement): Boolean
    fun release(id: Int)
    fun image(id: Int, x: Float, y: Float, width: Float, height: Float, u: Float, v: Float, uEnd: Float, vEnd: Float, linear: Boolean, mask: Boolean)
    fun beginPath()
    fun point(x: Float, y: Float, move: Boolean)
    fun fillPath(evenOdd: Boolean)
    fun backdrop(x: Float, y: Float, width: Float, height: Float, sigmaX: Float, sigmaY: Float, tile: Int)
}
