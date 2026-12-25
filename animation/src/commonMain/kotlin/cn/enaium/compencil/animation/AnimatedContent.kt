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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Layout
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.key
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.scale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Receiver passed to the content of [AnimatedContent]. */
class AnimatedContentScope

/** Describes how outgoing and incoming content enter and exit an [AnimatedContent]. */
data class ContentTransform(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val sizeTransform: SizeTransform? = null,
)

infix fun EnterTransition.togetherWith(exit: ExitTransition): ContentTransform = ContentTransform(this, exit)

/** Replaces the [SizeTransform] of this content transform. */
infix fun ContentTransform.using(sizeTransform: SizeTransform?): ContentTransform =
    copy(sizeTransform = sizeTransform)

/**
 * Defines how [AnimatedContent] resizes its container between content sizes.
 *
 * [clip] clips content to the animated container bounds. [createAnimationSpec]
 * receives the initial and target content sizes and returns the spec used for
 * the size animation.
 */
interface SizeTransform {

    val clip: Boolean

    fun createAnimationSpec(initialSize: IntSize, targetSize: IntSize): AnimationSpec
}

/** Creates a [SizeTransform] with a configurable clip flag and animation spec factory. */
fun SizeTransform(
    clip: Boolean = true,
    sizeAnimationSpec: (initialSize: IntSize, targetSize: IntSize) -> AnimationSpec =
        { _, _ -> AnimatedContentDefaults.SizeAnimationSpec },
): SizeTransform = object : SizeTransform {
    override val clip: Boolean = clip

    override fun createAnimationSpec(initialSize: IntSize, targetSize: IntSize): AnimationSpec =
        sizeAnimationSpec(initialSize, targetSize)

    override fun toString(): String = "SizeTransform(clip=$clip)"
}

/** Receiver used by [AnimatedContent]'s transition specification. */
class AnimatedContentTransitionScope<S>(
    val initialState: S,
    val targetState: S,
)

/**
 * Animates between content for successive target states.
 *
 * The incoming and outgoing layers use the [ContentTransform] supplied by
 * [transitionSpec], or a fade based on [animationSpec] by default.
 */
@Composable
fun <S> AnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    animationSpec: AnimationSpec = tween(300),
    transitionSpec: (AnimatedContentTransitionScope<S>.() -> ContentTransform)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    label: String = "AnimatedContent",
    contentKey: (S) -> Any? = { it },
    content: @Composable AnimatedContentScope.(S) -> Unit,
) {
    val scope = AnimatedContentScope()
    val animation = remember { AnimatedContentAnimation(targetState) }
    val sizeController = remember { AnimatedContentSizeController() }
    val latestTransitionSpec = rememberUpdatedState(transitionSpec)
    LaunchedEffect(targetState, animationSpec) {
        val previous = animation.currentTarget
        val transform = latestTransitionSpec.value?.let { spec ->
            AnimatedContentTransitionScope(previous, targetState).spec()
        } ?: ContentTransform(fadeIn(animationSpec), fadeOut(animationSpec))
        val sizeTransform = transform.sizeTransform
        if (previous != targetState) {
            if (sizeTransform != null) {
                val fromSize = sizeController.lastLayoutSize
                val targetSize = sizeController.begin(sizeTransform, fromSize)
                coroutineScope {
                    launch {
                        animateContentSize(sizeController, sizeTransform, fromSize, targetSize)
                    }
                    animation.animateTo(targetState, transform)
                }
                sizeController.clear()
            } else {
                sizeController.clear()
                animation.animateTo(targetState, transform)
            }
        } else {
            animation.animateTo(targetState, transform)
        }
    }
    val layerStates = animation.layers.map { it.state }
    val targetLayerState = animation.currentTarget
    val clip = sizeController.clip
    Layout(
        modifier = modifier.then(if (clip) Modifier.clipToBounds() else Modifier),
        measurePolicy = { layoutScope, measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            var naturalWidth = constraints.minWidth
            var naturalHeight = constraints.minHeight
            for (placeable in placeables) {
                if (placeable.width > naturalWidth) naturalWidth = placeable.width
                if (placeable.height > naturalHeight) naturalHeight = placeable.height
            }
            val targetIndex = layerStates.indexOfLast { it == targetLayerState }
            val targetPlaceable = placeables.getOrNull(targetIndex)
            val measuredTarget = if (targetPlaceable != null) {
                IntSize(targetPlaceable.width, targetPlaceable.height)
            } else {
                IntSize(naturalWidth, naturalHeight)
            }
            sizeController.reportTarget(measuredTarget)
            val overrideSize = sizeController.overrideSize
            val width = constraints.constrainWidth(overrideSize?.width ?: naturalWidth)
            val height = constraints.constrainHeight(overrideSize?.height ?: naturalHeight)
            sizeController.lastLayoutSize = IntSize(width, height)
            layoutScope.layout(width, height) { originX, originY ->
                val container = IntSize(width, height)
                for (index in placeables.indices) {
                    val placeable = placeables[index]
                    val offset = contentAlignment.align(
                        IntSize(placeable.width, placeable.height),
                        container,
                        layoutScope.layoutDirection,
                    )
                    placeable.place(originX + offset.x, originY + offset.y)
                }
            }
        },
    ) {
        for (layer in animation.layers) {
            key(contentKey(layer.state)) {
                val total = animation.totalDurationMillis
                val progress = animation.progress
                Box(
                    Modifier
                        .graphicsLayer {
                            alpha = layer.alpha(progress, total)
                            val scale = layer.scale(progress, total)
                            scaleX = scale
                            scaleY = scale
                        }
                        .offset(x = layer.offsetX(progress, total), y = layer.offsetY(progress, total)),
                ) {
                    scope.content(layer.state)
                }
            }
        }
    }
}

/** Default transform used when an [AnimatedContent] caller requests one. */
object AnimatedContentDefaults {
    /** Default animation used by [SizeTransform]. */
    val SizeAnimationSpec: AnimationSpec
        get() = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f)

    /** Default [SizeTransform] used when constructing one without a custom spec. */
    val SizeTransform: SizeTransform
        get() = SizeTransform()

    val ContentTransform: ContentTransform
        get() = ContentTransform(fadeIn(), fadeOut())
}

private class AnimatedContentSizeController {

    var overrideSize: IntSize? by mutableStateOf(null)
        private set
    var clip: Boolean by mutableStateOf(false)
        private set
    var lastLayoutSize: IntSize = IntSize.Zero
    private var pendingTarget: CompletableDeferred<IntSize>? = null

    fun begin(transform: SizeTransform, from: IntSize): CompletableDeferred<IntSize> {
        clip = transform.clip
        overrideSize = from
        return CompletableDeferred<IntSize>().also { pendingTarget = it }
    }

    fun reportTarget(size: IntSize) {
        val pending = pendingTarget ?: return
        if (!pending.isCompleted) {
            pending.complete(size)
            pendingTarget = null
        }
    }

    fun update(size: IntSize) {
        overrideSize = size
    }

    fun clear() {
        pendingTarget = null
        overrideSize = null
        clip = false
    }
}

private suspend fun animateContentSize(
    controller: AnimatedContentSizeController,
    transform: SizeTransform,
    from: IntSize,
    targetSize: CompletableDeferred<IntSize>,
) {
    val target = targetSize.await()
    if (from == target) {
        controller.update(target)
        return
    }
    val spec = transform.createAnimationSpec(from, target)
    val animation = TargetBasedAnimation(spec, IntSize.VectorConverter, from, target)
    if (animation.durationNanos <= 0L) {
        controller.update(animation.getValueFromNanos(0L))
        return
    }
    val startTime = withFrameNanos { it }
    while (true) {
        val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
        if (elapsed >= animation.durationNanos) break
        controller.update(animation.getValueFromNanos(elapsed))
    }
    controller.update(target)
}

private data class ContentLayer<S>(
    val state: S,
    val fromAlpha: Float,
    val toAlpha: Float,
    val fromOffsetX: Dp,
    val toOffsetX: Dp,
    val fromOffsetY: Dp,
    val toOffsetY: Dp,
    val fromScale: Float,
    val toScale: Float,
    val spec: AnimationSpec,
) {
    private fun fraction(progress: Float, totalMillis: Int): Float {
        val duration = spec.durationMillis
        if (duration <= 0) return 1f
        val fraction = if (totalMillis <= 0) 1f else (progress * totalMillis / duration).coerceIn(0f, 1f)
        return spec.ease(fraction)
    }

    fun alpha(progress: Float, totalMillis: Int): Float {
        val fraction = fraction(progress, totalMillis)
        return (fromAlpha + (toAlpha - fromAlpha) * fraction).coerceIn(0f, 1f)
    }

    fun offsetX(progress: Float, totalMillis: Int): Dp {
        val fraction = fraction(progress, totalMillis)
        return fromOffsetX + (toOffsetX - fromOffsetX) * fraction
    }

    fun offsetY(progress: Float, totalMillis: Int): Dp {
        val fraction = fraction(progress, totalMillis)
        return fromOffsetY + (toOffsetY - fromOffsetY) * fraction
    }

    fun scale(progress: Float, totalMillis: Int): Float {
        val fraction = fraction(progress, totalMillis)
        return fromScale + (toScale - fromScale) * fraction
    }
}

private class DisplayedLayer<S>(
    val state: S,
    val alpha: Float,
    val offsetX: Dp,
    val offsetY: Dp,
    val scale: Float,
)

private class AnimatedContentAnimation<S>(initial: S) {
    var layers by mutableStateOf(listOf(settledLayer(initial, tween(0))))
        private set
    var progress by mutableStateOf(1f)
        private set
    var totalDurationMillis by mutableStateOf(0)
        private set
    var currentTarget: S = initial
        private set

    suspend fun animateTo(target: S, transform: ContentTransform) {
        val displayed = layers.map { layer ->
            DisplayedLayer(
                state = layer.state,
                alpha = layer.alpha(progress, totalDurationMillis),
                offsetX = layer.offsetX(progress, totalDurationMillis),
                offsetY = layer.offsetY(progress, totalDurationMillis),
                scale = layer.scale(progress, totalDurationMillis),
            )
        }
        if (displayed.size == 1 && displayed[0].state == target && progress == 1f &&
            displayed[0].alpha == 1f && displayed[0].offsetX == Dp.Zero &&
            displayed[0].offsetY == Dp.Zero && displayed[0].scale == 1f
        ) {
            currentTarget = target
            layers = listOf(settledLayer(target, transform.enter.animationSpec))
            totalDurationMillis = 0
            progress = 1f
            return
        }

        val enter = transform.enter
        val exit = transform.exit
        val next = ArrayList<ContentLayer<S>>(displayed.size + 1)
        var targetSeen = false
        for (item in displayed) {
            if (item.state == target) {
                targetSeen = true
                next.add(
                    ContentLayer(
                        state = target,
                        fromAlpha = item.alpha,
                        toAlpha = 1f,
                        fromOffsetX = item.offsetX,
                        toOffsetX = Dp.Zero,
                        fromOffsetY = item.offsetY,
                        toOffsetY = Dp.Zero,
                        fromScale = item.scale,
                        toScale = 1f,
                        spec = enter.animationSpec,
                    ),
                )
            } else {
                next.add(
                    ContentLayer(
                        state = item.state,
                        fromAlpha = item.alpha,
                        toAlpha = exit.targetAlpha,
                        fromOffsetX = item.offsetX,
                        toOffsetX = exit.targetOffsetX,
                        fromOffsetY = item.offsetY,
                        toOffsetY = exit.targetOffsetY,
                        fromScale = item.scale,
                        toScale = exit.targetScale,
                        spec = exit.animationSpec,
                    ),
                )
            }
        }
        if (!targetSeen) {
            next.add(
                ContentLayer(
                    state = target,
                    fromAlpha = enter.initialAlpha,
                    toAlpha = 1f,
                    fromOffsetX = enter.initialOffsetX,
                    toOffsetX = Dp.Zero,
                    fromOffsetY = enter.initialOffsetY,
                    toOffsetY = Dp.Zero,
                    fromScale = enter.initialScale,
                    toScale = 1f,
                    spec = enter.animationSpec,
                ),
            )
        }
        val total = next.maxOfOrNull { it.spec.durationMillis }?.coerceAtLeast(0) ?: 0
        layers = next
        totalDurationMillis = total
        progress = if (total == 0) 1f else 0f
        currentTarget = target
        if (total == 0) {
            layers = listOf(settledLayer(target, enter.animationSpec))
            return
        }
        val start = withFrameNanos { it }
        while (true) {
            val elapsed = withFrameNanos { it } - start
            if (elapsed >= total * 1_000_000L) break
            progress = (elapsed / (total * 1_000_000f)).coerceIn(0f, 1f)
        }
        layers = listOf(settledLayer(target, enter.animationSpec))
        totalDurationMillis = 0
        progress = 1f
    }

    private companion object {
        fun <S> settledLayer(state: S, spec: AnimationSpec): ContentLayer<S> = ContentLayer(
            state = state,
            fromAlpha = 1f,
            toAlpha = 1f,
            fromOffsetX = Dp.Zero,
            toOffsetX = Dp.Zero,
            fromOffsetY = Dp.Zero,
            toOffsetY = Dp.Zero,
            fromScale = 1f,
            toScale = 1f,
            spec = spec,
        )
    }
}
