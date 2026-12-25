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
import cn.enaium.compencil.geometry.Dp
import cn.enaium.compencil.geometry.IntSize
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.runtime.withFrameNanos
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.LocalDensity
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.alpha
import cn.enaium.compencil.ui.clipToBounds
import cn.enaium.compencil.ui.graphicsLayer
import cn.enaium.compencil.ui.key
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.offset
import cn.enaium.compencil.ui.scale
import kotlin.math.roundToInt

/**
 * Receiver supplied to [AnimatedVisibility] content. [transition] tracks the
 * visibility state, and [animateEnterExit] lets descendants opt into additional
 * enter/exit motion that shares the same timing.
 */
open class AnimatedVisibilityScope internal constructor(
    open val transition: Transition<Boolean>,
) {
    @Composable
    fun Modifier.animateEnterExit(
        enter: EnterTransition = EnterTransition.None,
        exit: ExitTransition = ExitTransition.None,
        label: String = "animateEnterExit",
    ): Modifier {
        val visible = transition.targetState
        val animation = remember { VisibilityAnimation(visible) }
        val density = LocalDensity.current
        val latestEnter = rememberUpdatedState(enter)
        val latestExit = rememberUpdatedState(exit)
        LaunchedEffect(visible) {
            animation.animateTo(visible, latestEnter.value, latestExit.value, density)
        }
        return graphicsLayer {
            alpha = animation.alpha
            val currentScale = animation.scale
            scaleX = currentScale
            scaleY = currentScale
            translationX = animation.offsetX
            translationY = animation.offsetY
        }
    }
}

internal sealed interface VisibilityPart {
    val spec: AnimationSpec
}

internal data class FadePart(
    override val spec: AnimationSpec,
    val from: Float,
    val to: Float,
) : VisibilityPart

internal data class ScalePart(
    override val spec: AnimationSpec,
    val from: Float,
    val to: Float,
) : VisibilityPart

internal sealed interface OffsetSpec {
    data object None : OffsetSpec
    data class Fixed(val value: Dp) : OffsetSpec
    data class Dynamic(val offset: (Int) -> Int) : OffsetSpec
}

internal data class SlidePart(
    override val spec: AnimationSpec,
    val startX: OffsetSpec = OffsetSpec.None,
    val startY: OffsetSpec = OffsetSpec.None,
    val targetX: OffsetSpec = OffsetSpec.None,
    val targetY: OffsetSpec = OffsetSpec.None,
) : VisibilityPart

internal data class ExpandPart(
    override val spec: AnimationSpec,
    val from: Alignment,
    val clip: Boolean,
    val horizontal: Boolean,
    val vertical: Boolean,
) : VisibilityPart

private fun List<VisibilityPart>.fade(): FadePart? = filterIsInstance<FadePart>().lastOrNull()
private fun List<VisibilityPart>.scale(): ScalePart? = filterIsInstance<ScalePart>().lastOrNull()
private fun List<VisibilityPart>.slide(): SlidePart? = filterIsInstance<SlidePart>().lastOrNull()
private fun List<VisibilityPart>.expand(): ExpandPart? = filterIsInstance<ExpandPart>().lastOrNull()

/** The animation used when a component becomes visible. */
class EnterTransition internal constructor(internal val parts: List<VisibilityPart>) {

    constructor(
        animationSpec: AnimationSpec = tween(300),
        initialOffsetY: Dp = Dp.Zero,
        initialScale: Float = 1f,
    ) : this(
        listOf(
            FadePart(animationSpec, 0f, 1f),
            SlidePart(animationSpec, startY = OffsetSpec.Fixed(initialOffsetY)),
            ScalePart(animationSpec, initialScale, 1f),
        ),
    )

    val animationSpec: AnimationSpec get() = parts.firstOrNull()?.spec ?: tween(300)

    val initialOffsetY: Dp
        get() = (parts.slide()?.startY as? OffsetSpec.Fixed)?.value ?: Dp.Zero

    val initialOffsetX: Dp
        get() = (parts.slide()?.startX as? OffsetSpec.Fixed)?.value ?: Dp.Zero

    internal val startOffsetX: OffsetSpec? get() = parts.slide()?.startX

    internal val startOffsetY: OffsetSpec? get() = parts.slide()?.startY

    val initialScale: Float get() = parts.scale()?.from ?: 1f

    val initialAlpha: Float get() = parts.fade()?.from ?: 1f

    operator fun plus(other: EnterTransition): EnterTransition = EnterTransition(parts + other.parts)

    override fun equals(other: Any?): Boolean = other is EnterTransition && other.parts == parts

    override fun hashCode(): Int = parts.hashCode()

    override fun toString(): String = "EnterTransition(parts=$parts)"

    companion object {
        val None: EnterTransition = EnterTransition(emptyList())
    }
}

/** The animation used when a component leaves the composition. */
class ExitTransition internal constructor(internal val parts: List<VisibilityPart>) {

    constructor(
        animationSpec: AnimationSpec = tween(200),
        targetOffsetY: Dp = Dp.Zero,
        targetScale: Float = 1f,
    ) : this(
        listOf(
            FadePart(animationSpec, 1f, 0f),
            SlidePart(animationSpec, targetY = OffsetSpec.Fixed(targetOffsetY)),
            ScalePart(animationSpec, 1f, targetScale),
        ),
    )

    val animationSpec: AnimationSpec get() = parts.firstOrNull()?.spec ?: tween(200)

    val targetOffsetY: Dp
        get() = (parts.slide()?.targetY as? OffsetSpec.Fixed)?.value ?: Dp.Zero

    val targetOffsetX: Dp
        get() = (parts.slide()?.targetX as? OffsetSpec.Fixed)?.value ?: Dp.Zero

    internal val endOffsetX: OffsetSpec? get() = parts.slide()?.targetX

    internal val endOffsetY: OffsetSpec? get() = parts.slide()?.targetY

    val targetScale: Float get() = parts.scale()?.to ?: 1f

    val targetAlpha: Float get() = parts.fade()?.to ?: 1f

    operator fun plus(other: ExitTransition): ExitTransition = ExitTransition(parts + other.parts)

    override fun equals(other: Any?): Boolean = other is ExitTransition && other.parts == parts

    override fun hashCode(): Int = parts.hashCode()

    override fun toString(): String = "ExitTransition(parts=$parts)"

    companion object {
        val None: ExitTransition = ExitTransition(emptyList())
    }
}

fun fadeIn(
    animationSpec: AnimationSpec = tween(300),
    initialAlpha: Float = 0f,
): EnterTransition = EnterTransition(listOf(FadePart(animationSpec, initialAlpha, 1f)))

fun fadeOut(
    animationSpec: AnimationSpec = tween(200),
    targetAlpha: Float = 0f,
): ExitTransition = ExitTransition(listOf(FadePart(animationSpec, 1f, targetAlpha)))

fun slideInVertically(
    initialOffsetY: Dp = 24.dp,
    animationSpec: AnimationSpec = tween(300),
): EnterTransition = EnterTransition(listOf(SlidePart(animationSpec, startY = OffsetSpec.Fixed(initialOffsetY))))

fun slideOutVertically(
    targetOffsetY: Dp = 24.dp,
    animationSpec: AnimationSpec = tween(200),
): ExitTransition = ExitTransition(listOf(SlidePart(animationSpec, targetY = OffsetSpec.Fixed(targetOffsetY))))

fun slideInVertically(
    animationSpec: AnimationSpec = tween(300),
    initialOffsetY: (fullHeight: Int) -> Int,
): EnterTransition = EnterTransition(listOf(SlidePart(animationSpec, startY = OffsetSpec.Dynamic(initialOffsetY))))

fun slideOutVertically(
    animationSpec: AnimationSpec = tween(200),
    targetOffsetY: (fullHeight: Int) -> Int,
): ExitTransition = ExitTransition(listOf(SlidePart(animationSpec, targetY = OffsetSpec.Dynamic(targetOffsetY))))

fun slideInHorizontally(
    animationSpec: AnimationSpec = tween(300),
    initialOffsetX: (fullWidth: Int) -> Int = { -it },
): EnterTransition = EnterTransition(listOf(SlidePart(animationSpec, startX = OffsetSpec.Dynamic(initialOffsetX))))

fun slideOutHorizontally(
    animationSpec: AnimationSpec = tween(200),
    targetOffsetX: (fullWidth: Int) -> Int = { -it },
): ExitTransition = ExitTransition(listOf(SlidePart(animationSpec, targetX = OffsetSpec.Dynamic(targetOffsetX))))

fun slideInHorizontally(
    initialOffsetX: Dp,
    animationSpec: AnimationSpec = tween(300),
): EnterTransition = EnterTransition(listOf(SlidePart(animationSpec, startX = OffsetSpec.Fixed(initialOffsetX))))

fun slideOutHorizontally(
    targetOffsetX: Dp,
    animationSpec: AnimationSpec = tween(200),
): ExitTransition = ExitTransition(listOf(SlidePart(animationSpec, targetX = OffsetSpec.Fixed(targetOffsetX))))

fun expandIn(
    expandFrom: Alignment = Alignment.TopStart,
    animationSpec: AnimationSpec = tween(300),
    clip: Boolean = true,
): EnterTransition = EnterTransition(listOf(ExpandPart(animationSpec, expandFrom, clip, true, true)))

fun shrinkOut(
    shrinkTowards: Alignment = Alignment.TopStart,
    animationSpec: AnimationSpec = tween(200),
    clip: Boolean = true,
): ExitTransition = ExitTransition(listOf(ExpandPart(animationSpec, shrinkTowards, clip, true, true)))

fun expandHorizontally(
    expandFrom: Alignment = Alignment.CenterStart,
    animationSpec: AnimationSpec = tween(300),
    clip: Boolean = true,
): EnterTransition = EnterTransition(listOf(ExpandPart(animationSpec, expandFrom, clip, horizontal = true, vertical = false)))

fun shrinkHorizontally(
    shrinkTowards: Alignment = Alignment.CenterStart,
    animationSpec: AnimationSpec = tween(200),
    clip: Boolean = true,
): ExitTransition = ExitTransition(listOf(ExpandPart(animationSpec, shrinkTowards, clip, horizontal = true, vertical = false)))

fun expandVertically(
    expandFrom: Alignment = Alignment.TopCenter,
    animationSpec: AnimationSpec = tween(300),
    clip: Boolean = true,
): EnterTransition = EnterTransition(listOf(ExpandPart(animationSpec, expandFrom, clip, horizontal = false, vertical = true)))

fun shrinkVertically(
    shrinkTowards: Alignment = Alignment.TopCenter,
    animationSpec: AnimationSpec = tween(200),
    clip: Boolean = true,
): ExitTransition = ExitTransition(listOf(ExpandPart(animationSpec, shrinkTowards, clip, horizontal = false, vertical = true)))

fun scaleIn(
    initialScale: Float = 0.8f,
    animationSpec: AnimationSpec = tween(300),
): EnterTransition = EnterTransition(listOf(ScalePart(animationSpec, initialScale, 1f)))

fun scaleOut(
    targetScale: Float = 0.8f,
    animationSpec: AnimationSpec = tween(200),
): ExitTransition = ExitTransition(listOf(ScalePart(animationSpec, 1f, targetScale)))

/**
 * Shows or hides [content] with the supplied enter and exit transitions.
 *
 * The content remains composed during the exit animation and is removed once
 * the animation settles, so layout space is released only at the end.
 */
@Composable
fun AnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val transition = updateTransition(visible, label)
    val scope = remember(transition) { AnimatedVisibilityScope(transition) }
    val animation = remember { VisibilityAnimation(visible) }
    val density = LocalDensity.current
    val latestEnter = rememberUpdatedState(enter)
    val latestExit = rememberUpdatedState(exit)
    LaunchedEffect(visible) {
        animation.animateTo(visible, latestEnter.value, latestExit.value, density)
    }
    if (animation.present) {
        val hasExpand = enter.parts.expand() != null || exit.parts.expand() != null
        val clipsExpand = enter.parts.expand()?.clip == true || exit.parts.expand()?.clip == true
        val boxModifier = modifier
            .onPlaced { animation.contentSize = it.size }
            .then(if (hasExpand) Modifier.visibilityExpand(animation, clipsExpand) else Modifier)
            .graphicsLayer {
                alpha = animation.alpha
                val currentScale = animation.scale
                scaleX = currentScale
                scaleY = currentScale
                translationX = animation.offsetX
                translationY = animation.offsetY
            }
        Box(boxModifier) {
            scope.content()
        }
    }
}

@Composable
fun AnimatedVisibility(
    visibleState: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val visible = visibleState.targetState
    val transition = updateTransition(visible, label)
    val scope = remember(transition) { AnimatedVisibilityScope(transition) }
    val animation = remember { VisibilityAnimation(visible) }
    val density = LocalDensity.current
    val latestEnter = rememberUpdatedState(enter)
    val latestExit = rememberUpdatedState(exit)
    LaunchedEffect(visible) {
        animation.animateTo(visible, latestEnter.value, latestExit.value, density) {
            if (visibleState.currentState != visible) visibleState.currentState = visible
        }
    }
    if (animation.present) {
        val hasExpand = enter.parts.expand() != null || exit.parts.expand() != null
        val clipsExpand = enter.parts.expand()?.clip == true || exit.parts.expand()?.clip == true
        val boxModifier = modifier
            .onPlaced { animation.contentSize = it.size }
            .then(if (hasExpand) Modifier.visibilityExpand(animation, clipsExpand) else Modifier)
            .graphicsLayer {
                alpha = animation.alpha
                val currentScale = animation.scale
                scaleX = currentScale
                scaleY = currentScale
                translationX = animation.offsetX
                translationY = animation.offsetY
            }
        Box(boxModifier) {
            scope.content()
        }
    }
}

@Composable
fun <S> Transition<S>.AnimatedVisibility(
    visible: (S) -> Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(visible(targetState), modifier, enter, exit, label, content)
}

private fun Modifier.visibilityExpand(animation: VisibilityAnimation, clip: Boolean): Modifier =
    (if (clip) clipToBounds() else this).then(VisibilityExpandElement(animation))

private class VisibilityExpandElement(
    private val animation: VisibilityAnimation,
) : LayoutModifier {
    override fun measure(scope: MeasureScope, measurable: Measurable, constraints: Constraints): MeasureResult {
        val child = measurable.measure(constraints)
        val fractionX = animation.expandX.coerceIn(0f, 1f)
        val fractionY = animation.expandY.coerceIn(0f, 1f)
        if (fractionX == 1f && fractionY == 1f) {
            return scope.layout(child.width, child.height) { x, y -> child.place(x, y) }
        }
        val width = constraints.constrainWidth((child.width * fractionX).roundToInt())
        val height = constraints.constrainHeight((child.height * fractionY).roundToInt())
        val offsetX = ((width - child.width) * (animation.expandFromX + 1f) * 0.5f).roundToInt()
        val offsetY = ((height - child.height) * (animation.expandFromY + 1f) * 0.5f).roundToInt()
        return scope.layout(width, height) { x, y -> child.place(x + offsetX, y + offsetY) }
    }
}

private class AnimatedPropertyTrack(
    val animation: VectorAnimation,
    private val startValue: Float,
    private val endValue: Float,
    private val clampUnit: Boolean,
    private val apply: (Float) -> Unit,
) {
    private val out = AnimationVector1D()

    fun update(elapsedNanos: Long): Boolean {
        if (animation.isFinished(elapsedNanos)) {
            val finalValue = if (animation.finalValueIsEnd) {
                endValue
            } else {
                animation.finalValue(out)
                out.value
            }
            apply(if (clampUnit) finalValue.coerceIn(0f, 1f) else finalValue)
            return true
        }
        animation.valueAt(elapsedNanos, out)
        apply(if (clampUnit) out.value.coerceIn(0f, 1f) else out.value)
        return false
    }
}

private fun propertyTrack(
    spec: AnimationSpec,
    start: Float,
    end: Float,
    clampUnit: Boolean = false,
    apply: (Float) -> Unit,
): AnimatedPropertyTrack? {
    if (start == end) return null
    val animation = createVectorAnimation(
        spec,
        AnimationVector1D(start),
        AnimationVector1D(end),
        null,
        DefaultVisibilityThreshold,
    )
    return AnimatedPropertyTrack(animation, start, end, clampUnit, apply)
}

private class VisibilityAnimation(initialVisible: Boolean) {

    var present by mutableStateOf(initialVisible)
        private set

    var alpha by mutableStateOf(if (initialVisible) 1f else 0f)
        private set
    var offsetX by mutableStateOf(0f)
        private set
    var offsetY by mutableStateOf(0f)
        private set
    var scale by mutableStateOf(1f)
        private set
    var expandX by mutableStateOf(1f)
        private set
    var expandY by mutableStateOf(1f)
        private set
    var expandFromX: Float = -1f
    var expandFromY: Float = -1f
    var contentSize: IntSize = IntSize.Zero

    private fun resolveSlideX(spec: OffsetSpec, density: Density, horizontalSize: Int): Float = when (spec) {
        is OffsetSpec.Fixed -> with(density) { spec.value.toPx() }
        is OffsetSpec.Dynamic -> spec.offset(horizontalSize).toFloat()
        OffsetSpec.None -> 0f
    }

    private fun resolveSlideY(spec: OffsetSpec, density: Density, verticalSize: Int): Float = when (spec) {
        is OffsetSpec.Fixed -> with(density) { spec.value.toPx() }
        is OffsetSpec.Dynamic -> spec.offset(verticalSize).toFloat()
        OffsetSpec.None -> 0f
    }

    private fun hasDynamicSlide(parts: List<VisibilityPart>): Boolean {
        val slide = parts.slide() ?: return false
        return slide.startX is OffsetSpec.Dynamic || slide.startY is OffsetSpec.Dynamic ||
            slide.targetX is OffsetSpec.Dynamic || slide.targetY is OffsetSpec.Dynamic
    }

    suspend fun animateTo(
        visible: Boolean,
        enter: EnterTransition,
        exit: ExitTransition,
        density: Density,
        onSettled: (() -> Unit)? = null,
    ) {
        var animationStart: Long? = null
        if (!present) {
            if (!visible) {
                onSettled?.invoke()
                return
            }
            present = true
            val enterParts = enter.parts
            val fade = enterParts.fade()
            val enterScale = enterParts.scale()
            val slide = enterParts.slide()
            val expand = enterParts.expand()
            alpha = (fade?.from ?: 1f).coerceIn(0f, 1f)
            scale = enterScale?.from ?: 1f
            expandX = if (expand?.horizontal == true) 0f else 1f
            expandY = if (expand?.vertical == true) 0f else 1f
            if (expand != null) {
                expandFromX = expand.from.horizontalBias
                expandFromY = expand.from.verticalBias
            }
            offsetX = resolveSlideX(slide?.startX ?: OffsetSpec.None, density, contentSize.width)
            offsetY = resolveSlideY(slide?.startY ?: OffsetSpec.None, density, contentSize.height)
            if (hasDynamicSlide(enterParts) && contentSize == IntSize.Zero) {
                animationStart = withFrameNanos { it }
                offsetX = resolveSlideX(slide?.startX ?: OffsetSpec.None, density, contentSize.width)
                offsetY = resolveSlideY(slide?.startY ?: OffsetSpec.None, density, contentSize.height)
            }
        }

        val parts = if (visible) enter.parts else exit.parts
        val fade = parts.fade()
        val scalePart = parts.scale()
        val slide = parts.slide()
        val expand = parts.expand()
        if (expand != null) {
            expandFromX = expand.from.horizontalBias
            expandFromY = expand.from.verticalBias
        }

        val targetAlpha = if (visible) 1f else (fade?.to ?: alpha)
        val targetScale = if (visible) 1f else (scalePart?.to ?: scale)
        val targetX = if (visible) {
            0f
        } else {
            if (slide == null) offsetX else resolveSlideX(slide.targetX, density, contentSize.width)
        }
        val targetY = if (visible) {
            0f
        } else {
            if (slide == null) offsetY else resolveSlideY(slide.targetY, density, contentSize.height)
        }
        val targetExpandX = if (expand?.horizontal == true && !visible) 0f else 1f
        val targetExpandY = if (expand?.vertical == true && !visible) 0f else 1f
        val alphaSpec = fade?.spec ?: enter.animationSpec
        val scaleSpec = scalePart?.spec ?: enter.animationSpec
        val slideSpec = slide?.spec ?: enter.animationSpec
        val expandSpec = expand?.spec ?: enter.animationSpec

        val tracks = ArrayList<AnimatedPropertyTrack>(6)
        propertyTrack(alphaSpec, alpha, targetAlpha, clampUnit = true) { alpha = it }?.let(tracks::add)
        propertyTrack(scaleSpec, scale, targetScale) { scale = it }?.let(tracks::add)
        propertyTrack(slideSpec, offsetX, targetX) { offsetX = it }?.let(tracks::add)
        propertyTrack(slideSpec, offsetY, targetY) { offsetY = it }?.let(tracks::add)
        propertyTrack(expandSpec, expandX, targetExpandX, clampUnit = true) { expandX = it }?.let(tracks::add)
        propertyTrack(expandSpec, expandY, targetExpandY, clampUnit = true) { expandY = it }?.let(tracks::add)

        if (tracks.isNotEmpty()) {
            val startTime = animationStart ?: withFrameNanos { it }
            while (true) {
                val elapsed = (withFrameNanos { it } - startTime).coerceAtLeast(0L)
                var allFinished = true
                for (track in tracks) {
                    if (!track.update(elapsed)) allFinished = false
                }
                if (allFinished) break
            }
        }
        alpha = targetAlpha.coerceIn(0f, 1f)
        scale = targetScale
        offsetX = targetX
        offsetY = targetY
        expandX = targetExpandX
        expandY = targetExpandY
        present = visible
        onSettled?.invoke()
    }
}

/**
 * Cross-fades between [content] for successive [targetState] values.
 *
 * Both the outgoing and incoming content are composed while the transition is
 * running, keyed separately so the current subtree keeps its slot identity.
 */
@Composable
fun <T> Crossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    animationSpec: AnimationSpec = tween(300),
    label: String = "Crossfade",
    content: @Composable (T) -> Unit,
) {
    val animation = remember { CrossfadeAnimation(targetState) }
    LaunchedEffect(targetState, animationSpec) {
        animation.animateTo(targetState, animationSpec)
    }
    Box(modifier) {
        for (layer in animation.layers) {
            key(layer.state) {
                Box(Modifier.alpha(layer.alpha(animation.progress))) {
                    content(layer.state)
                }
            }
        }
    }
}

private class CrossfadeLayer<T>(val state: T, val from: Float, val to: Float) {
    fun alpha(fraction: Float): Float = (from + (to - from) * fraction).coerceIn(0f, 1f)
}

private class CrossfadeAnimation<T>(initial: T) {
    var layers by mutableStateOf(listOf(CrossfadeLayer(initial, 1f, 1f)))
        private set
    var progress by mutableStateOf(1f)
        private set

    suspend fun animateTo(target: T, spec: AnimationSpec) {
        if (layers.size == 1 && layers[0].state == target && layers[0].from == 1f) return
        if (spec.totalDurationMillis() > 0) {
            // Keep paint order and each layer's displayed opacity on reversal or a third target.
            val interrupted = layers
            val displayed = progress
            layers = buildList {
                for (layer in interrupted) {
                    val alpha = layer.alpha(displayed)
                    if (layer.state == target || alpha > 0f) {
                        add(CrossfadeLayer(layer.state, alpha, if (layer.state == target) 1f else 0f))
                    }
                }
                if (none { it.state == target }) add(CrossfadeLayer(target, 0f, 1f))
            }
            if (layers.size > 1 || layers[0].from < 1f) {
                progress = 0f
                spec.animateFrames { progress = it }
            }
        }
        layers = listOf(CrossfadeLayer(target, 1f, 1f))
        progress = 1f
    }
}
