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

package cn.enaium.compencil.animation

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageVector
import cn.enaium.compencil.graphics.VectorGroup
import cn.enaium.compencil.graphics.VectorPath
import cn.enaium.compencil.graphics.imageVector
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Painter
import cn.enaium.compencil.ui.VectorPainter
import cn.enaium.compencil.geometry.Rect

/** Properties an [AnimatedVectorTarget] can drive as the progress moves from 0 to 1. */
enum class AnimatedVectorProperty {
    Alpha,
    TrimPathStart,
    TrimPathEnd,
    TrimPathOffset,
    Rotation,
    ScaleX,
    ScaleY,
    TranslationX,
    TranslationY,
}

/**
 * Animates one group/path property over a progress range.
 *
 * [name] selects nodes by name; `null` matches every node that supports
 * [property]. Trim and transform values are used as absolute targets, while
 * [AnimatedVectorProperty.Alpha] multiplies the node's authored alpha.
 */
data class AnimatedVectorTarget(
    val name: String? = null,
    val property: AnimatedVectorProperty,
    val from: Float,
    val to: Float,
    val startProgress: Float = 0f,
    val endProgress: Float = 1f,
) {
    internal fun valueAt(progress: Float): Float {
        val span = endProgress - startProgress
        val local = if (span == 0f) {
            if (progress >= endProgress) 1f else 0f
        } else {
            (progress - startProgress) / span
        }
        val fraction = local.coerceIn(0f, 1f)
        return from + (to - from) * fraction
    }
}

/** Fluent builder for [AnimatedImageVector]. */
class AnimatedVectorBuilder internal constructor() {

    private val targets = ArrayList<AnimatedVectorTarget>()

    fun target(
        name: String? = null,
        property: AnimatedVectorProperty,
        from: Float,
        to: Float,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder {
        targets.add(AnimatedVectorTarget(name, property, from, to, startProgress, endProgress))
        return this
    }

    fun alpha(
        name: String? = null,
        from: Float = 0f,
        to: Float = 1f,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder = target(name, AnimatedVectorProperty.Alpha, from, to, startProgress, endProgress)

    fun trimPath(
        name: String? = null,
        from: Float = 0f,
        to: Float = 1f,
        property: AnimatedVectorProperty = AnimatedVectorProperty.TrimPathEnd,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder = target(name, property, from, to, startProgress, endProgress)

    fun rotation(
        name: String? = null,
        from: Float = 0f,
        to: Float = 360f,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder = target(name, AnimatedVectorProperty.Rotation, from, to, startProgress, endProgress)

    fun scale(
        name: String? = null,
        fromX: Float = 1f,
        toX: Float = 1f,
        fromY: Float = 1f,
        toY: Float = 1f,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder {
        target(name, AnimatedVectorProperty.ScaleX, fromX, toX, startProgress, endProgress)
        target(name, AnimatedVectorProperty.ScaleY, fromY, toY, startProgress, endProgress)
        return this
    }

    fun translation(
        name: String? = null,
        fromX: Float = 0f,
        toX: Float = 0f,
        fromY: Float = 0f,
        toY: Float = 0f,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedVectorBuilder {
        target(name, AnimatedVectorProperty.TranslationX, fromX, toX, startProgress, endProgress)
        target(name, AnimatedVectorProperty.TranslationY, fromY, toY, startProgress, endProgress)
        return this
    }

    internal fun build(image: ImageVector): AnimatedImageVector =
        AnimatedImageVector(image, targets.toList())
}

/** An [ImageVector] plus a list of progress-driven property targets. */
class AnimatedImageVector(
    val image: ImageVector,
    val targets: List<AnimatedVectorTarget> = emptyList(),
) {

    /** Builds the vector with every target evaluated at [progress] (typically `0..1`). */
    fun evaluate(progress: Float): ImageVector {
        if (targets.isEmpty()) return image
        return imageVector(
            name = image.name,
            defaultWidth = image.defaultWidth,
            defaultHeight = image.defaultHeight,
            viewportWidth = image.viewportWidth,
            viewportHeight = image.viewportHeight,
        ) {
            addEvaluatedGroup(image.root, progress, targets)
        }
    }

    fun withTarget(target: AnimatedVectorTarget): AnimatedImageVector =
        AnimatedImageVector(image, targets + target)

    fun withTarget(
        name: String? = null,
        property: AnimatedVectorProperty,
        from: Float,
        to: Float,
        startProgress: Float = 0f,
        endProgress: Float = 1f,
    ): AnimatedImageVector = withTarget(
        AnimatedVectorTarget(name, property, from, to, startProgress, endProgress),
    )

    companion object {

        fun of(image: ImageVector, vararg targets: AnimatedVectorTarget): AnimatedImageVector =
            AnimatedImageVector(image, targets.toList())
    }
}

fun animatedImageVector(
    image: ImageVector,
    block: AnimatedVectorBuilder.() -> Unit,
): AnimatedImageVector = AnimatedVectorBuilder().apply(block).build(image)

private fun AnimatedVectorTarget.matches(name: String): Boolean = this.name == null || this.name == name

private fun ImageVector.Builder.addEvaluatedGroup(
    group: VectorGroup,
    progress: Float,
    targets: List<AnimatedVectorTarget>,
) {
    var rotation = group.rotation
    var scaleX = group.scaleX
    var scaleY = group.scaleY
    var translationX = group.translationX
    var translationY = group.translationY
    var alpha = group.alpha
    for (target in targets) {
        if (!target.matches(group.name)) continue
        val value = target.valueAt(progress)
        when (target.property) {
            AnimatedVectorProperty.Alpha -> alpha *= value.coerceIn(0f, 1f)
            AnimatedVectorProperty.Rotation -> rotation = value
            AnimatedVectorProperty.ScaleX -> scaleX = value
            AnimatedVectorProperty.ScaleY -> scaleY = value
            AnimatedVectorProperty.TranslationX -> translationX = value
            AnimatedVectorProperty.TranslationY -> translationY = value
            else -> Unit
        }
    }
    group(
        name = group.name,
        rotate = rotation,
        pivotX = group.pivotX,
        pivotY = group.pivotY,
        scaleX = scaleX,
        scaleY = scaleY,
        translationX = translationX,
        translationY = translationY,
        clipPathData = group.clipPathData,
        alpha = alpha.coerceIn(0f, 1f),
    ) {
        for (child in group.children) {
            when (child) {
                is VectorGroup -> addEvaluatedGroup(child, progress, targets)
                is VectorPath -> addEvaluatedPath(child, progress, targets)
            }
        }
    }
}

private fun ImageVector.Builder.addEvaluatedPath(
    path: VectorPath,
    progress: Float,
    targets: List<AnimatedVectorTarget>,
) {
    var fillAlpha = path.fillAlpha
    var strokeAlpha = path.strokeAlpha
    var trimStart = path.trimPathStart
    var trimEnd = path.trimPathEnd
    var trimOffset = path.trimPathOffset
    for (target in targets) {
        if (!target.matches(path.name)) continue
        val value = target.valueAt(progress)
        when (target.property) {
            AnimatedVectorProperty.Alpha -> {
                val scaled = value.coerceIn(0f, 1f)
                fillAlpha *= scaled
                strokeAlpha *= scaled
            }
            AnimatedVectorProperty.TrimPathStart -> trimStart = value.coerceIn(0f, 1f)
            AnimatedVectorProperty.TrimPathEnd -> trimEnd = value.coerceIn(0f, 1f)
            AnimatedVectorProperty.TrimPathOffset -> trimOffset = value
            else -> Unit
        }
    }
    path(
        name = path.name,
        fill = path.fill,
        fillAlpha = fillAlpha.coerceIn(0f, 1f),
        stroke = path.stroke,
        strokeAlpha = strokeAlpha.coerceIn(0f, 1f),
        strokeLineWidth = path.strokeLineWidth,
        strokeLineCap = path.strokeLineCap,
        strokeLineJoin = path.strokeLineJoin,
        strokeLineMiter = path.strokeLineMiter,
        trimPathStart = trimStart,
        trimPathEnd = trimEnd,
        trimPathOffset = trimOffset,
        pathFillType = path.pathFillType,
        pathBuilder = { addPathNodes(path.pathData) },
    )
}

/**
 * Animated progress state for an [AnimatedImageVector].
 *
 * The value is an [Animatable] so starting a new animation cancels the previous
 * one and [snapTo] keeps the state observable.
 */
class AnimatedVectorState internal constructor(
    val animatedImageVector: AnimatedImageVector,
    initialProgress: Float = 0f,
) {

    private val animation = Animatable(initialProgress, FloatConverter)

    val progress: State<Float> get() = animation.asState()

    val value: Float get() = animation.value

    val targetProgress: Float get() = animation.targetValue

    val isRunning: Boolean get() = animation.isRunning

    fun snapTo(progress: Float) = animation.snapTo(progress)

    fun stop() = animation.stop()

    suspend fun animateTo(
        targetProgress: Float,
        animationSpec: AnimationSpec = spring(),
    ): AnimationResult<Float, AnimationVector1D> = animation.animateTo(targetProgress, animationSpec)
}

@Composable
fun rememberAnimatedVectorState(
    animatedImageVector: AnimatedImageVector,
    initialProgress: Float = 0f,
): AnimatedVectorState = remember(animatedImageVector, initialProgress) {
    AnimatedVectorState(animatedImageVector, initialProgress)
}

/** A [Painter] that renders an [AnimatedImageVector] at its current [progress]. */
class AnimatedVectorPainter(
    val animatedImageVector: AnimatedImageVector,
    progress: Float = 0f,
) : Painter() {

    var progress: Float = progress

    private var cachedProgress: Float = Float.NaN
    private var cachedPainter: VectorPainter? = null

    override fun intrinsicSize(density: Density): Size = with(density) {
        Size(
            animatedImageVector.image.defaultWidth.toPx(),
            animatedImageVector.image.defaultHeight.toPx(),
        )
    }

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
        val current = progress
        if (cachedPainter == null || cachedProgress != current) {
            cachedPainter = VectorPainter(animatedImageVector.evaluate(current))
            cachedProgress = current
        }
        cachedPainter?.draw(scope, bounds, alpha, colorFilter, filterQuality)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true
}

@Composable
fun rememberAnimatedVectorPainter(
    animatedImageVector: AnimatedImageVector,
    progress: State<Float>,
): AnimatedVectorPainter {
    val current = progress.value
    val painter = remember(animatedImageVector) { AnimatedVectorPainter(animatedImageVector, current) }
    painter.progress = current
    return painter
}

@Composable
fun rememberAnimatedVectorPainter(
    animatedImageVector: AnimatedImageVector,
    progress: Float,
): AnimatedVectorPainter = remember(animatedImageVector, progress) {
    AnimatedVectorPainter(animatedImageVector, progress)
}

@Composable
private fun AnimatedVectorImage(
    painter: AnimatedVectorPainter,
    modifier: Modifier,
    contentDescription: String?,
    alignment: Alignment,
    contentScale: ContentScale,
    alpha: Float,
    colorFilter: ColorFilter?,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
    )
}

/** Renders an [AnimatedImageVector] at a fixed progress in `0..1`. */
@Composable
fun AnimatedVector(
    animatedImageVector: AnimatedImageVector,
    progress: Float,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    AnimatedVectorImage(
        rememberAnimatedVectorPainter(animatedImageVector, progress),
        modifier,
        contentDescription,
        alignment,
        contentScale,
        alpha,
        colorFilter,
    )
}

/** Renders an [AnimatedImageVector] observing a progress [State]. */
@Composable
fun AnimatedVector(
    animatedImageVector: AnimatedImageVector,
    progress: State<Float>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    AnimatedVectorImage(
        rememberAnimatedVectorPainter(animatedImageVector, progress),
        modifier,
        contentDescription,
        alignment,
        contentScale,
        alpha,
        colorFilter,
    )
}

/** Renders an [AnimatedVectorState] using its observable progress. */
@Composable
fun AnimatedVector(
    state: AnimatedVectorState,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    AnimatedVectorImage(
        rememberAnimatedVectorPainter(state.animatedImageVector, state.progress),
        modifier,
        contentDescription,
        alignment,
        contentScale,
        alpha,
        colorFilter,
    )
}
