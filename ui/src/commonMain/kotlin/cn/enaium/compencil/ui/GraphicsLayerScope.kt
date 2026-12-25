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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.graphics.BlendMode
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.ImageFilter
import cn.enaium.compencil.graphics.RectangleShape
import cn.enaium.compencil.graphics.Shape

/**
 * The point around which layer transforms such as scale and rotation are
 * applied, expressed as fractions of the layer width and height.
 */
data class TransformOrigin(
    val pivotFractionX: Float,
    val pivotFractionY: Float,
) {
    companion object {
        val Center: TransformOrigin = TransformOrigin(0.5f, 0.5f)
    }
}

/** Controls how content is composited into its parent layer. */
enum class CompositingStrategy {
    /** Uses the platform default compositing behavior. */
    Auto,

    /** Always composites the layer into an offscreen buffer first. */
    Offscreen,

    /** Modulates each drawing operation's alpha instead of the layer alpha. */
    ModulateAlpha,
}

/**
 * Configuration receiver used by [Modifier.graphicsLayer] blocks and layer
 * consumers. Values are resolved against the node's density when drawn.
 */
interface GraphicsLayerScope : Density {

    var alpha: Float
    var scaleX: Float
    var scaleY: Float
    var rotationX: Float
    var rotationY: Float
    var rotationZ: Float
    var translationX: Float
    var translationY: Float
    var cameraDistance: Float
    var shadowElevation: Dp
    var shape: Shape
    var clip: Boolean
    var filter: ImageFilter?

    /** Alias for [filter] matching Compose's layer effect naming. */
    var renderEffect: ImageFilter?
    var ambientShadowColor: Color
    var spotShadowColor: Color
    var transformOrigin: TransformOrigin
    var compositingStrategy: CompositingStrategy

    /** How the layer's content is composited into its parent. */
    var blendMode: BlendMode

    /** An optional per-pixel color filter applied to the layer before [filter]. */
    var colorFilter: ColorFilter?
}

internal class GraphicsLayerScopeImpl(
    private val sourceDensity: Density,
) : GraphicsLayerScope {

    override val density: Float get() = sourceDensity.density
    override val fontScale: Float get() = sourceDensity.fontScale

    override var alpha: Float = 1f
    override var scaleX: Float = 1f
    override var scaleY: Float = 1f
    override var rotationX: Float = 0f
    override var rotationY: Float = 0f
    override var rotationZ: Float = 0f
    override var translationX: Float = 0f
    override var translationY: Float = 0f
    override var cameraDistance: Float = 8f
    override var shadowElevation: Dp = Dp.Zero
    override var shape: Shape = RectangleShape
    override var clip: Boolean = false
    override var filter: ImageFilter? = null
    override var renderEffect: ImageFilter?
        get() = filter
        set(value) { filter = value }
    override var ambientShadowColor: Color = Color.Black
    override var spotShadowColor: Color = Color.Black
    override var transformOrigin: TransformOrigin = TransformOrigin.Center
    override var compositingStrategy: CompositingStrategy = CompositingStrategy.Auto
    override var blendMode: BlendMode = BlendMode.SrcOver
    override var colorFilter: ColorFilter? = null
}

/** Resolves an element's layer values and block against the node's density. */
internal fun GraphicsLayerElement.resolveScope(density: Density): GraphicsLayerScope {
    val scope = GraphicsLayerScopeImpl(density)
    scope.alpha = alpha
    scope.filter = filter
    scope.scaleX = scaleX
    scope.scaleY = scaleY
    scope.rotationZ = rotationZ
    scope.translationX = translationX
    scope.translationY = translationY
    scope.rotationX = rotationX
    scope.rotationY = rotationY
    scope.cameraDistance = cameraDistance
    scope.transformOrigin = transformOrigin
    scope.shape = shape
    scope.clip = clip
    scope.blendMode = blendMode
    scope.block()
    return scope
}
