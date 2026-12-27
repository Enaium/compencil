/*
 * Copyright © 2026 Coil Contributors
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.coil.compose

import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.SingletonImageLoader
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.request.crossfadeMillis
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.RememberObserver
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Painter
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A painter that executes an image request and renders its result. */
class AsyncImagePainter internal constructor(
    input: Input,
) : Painter(), RememberObserver {

    private val mutableState = mutableStateOf<State>(State.Empty)
    private val stateFlow = MutableStateFlow<State>(State.Empty)
    private val inputFlow = MutableStateFlow(input)
    private var _input: Input = input
        set(value) {
            if (field != value) {
                field = value
                inputFlow.value = value
            }
        }
    private val restartKeyHolder = mutableStateOf(0)

    internal var transform: (State) -> State = DefaultTransform
    internal var onState: ((State) -> Unit)? = null
    internal var contentScale: ContentScale = ContentScale.Fit
    internal var filterQuality: FilterQuality = FilterQuality.Low
    internal var previewHandler: AsyncImagePreviewHandler? = null
    internal var remembered: Boolean = false
    private var displayedPainter: Painter? = null

    internal val restartKey: Int get() = restartKeyHolder.value

    /** The current input for this painter. */
    val input: StateFlow<Input> = inputFlow.asStateFlow()

    /** The latest state, observable by non-composable callers. */
    val state: StateFlow<State> = stateFlow.asStateFlow()

    /** The latest state as a snapshot state used by Compose recomposition. */
    internal val currentState: State get() = mutableState.value

    private var drawSizeFlow: MutableSharedFlow<Size>? = null

    internal fun updateInput(input: Input) {
        _input = input
    }

    override fun intrinsicSize(density: Density): Size =
        (displayedPainter ?: currentState.painter)?.intrinsicSize(density) ?: Size.Zero

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        drawSizeFlow?.tryEmit(scope.size)
        (displayedPainter ?: currentState.painter)?.draw(scope, bounds, alpha, colorFilter, filterQuality)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true

    override fun onRemembered() {
        remembered = true
    }

    override fun onForgotten() {
        remembered = false
    }

    override fun onAbandoned() {
        remembered = false
    }

    /** Restart the current image request while this painter is remembered. */
    fun restart() {
        if (remembered) {
            restartKeyHolder.value = restartKeyHolder.value + 1
        }
    }

    internal suspend fun load(imageLoader: ImageLoader, request: ImageRequest) {
        val effectiveRequest = request
            .newBuilder()
            .defaults(imageLoader.defaults)
            .build()
            .updateForContentScale(contentScale)
        val sizeResolver = effectiveRequest.sizeResolver
        if (sizeResolver is DrawScopeSizeResolver) {
            val flow = drawSizeFlow ?: MutableSharedFlow<Size>(
                replay = 1,
                onBufferOverflow = DROP_OLDEST,
            ).also { drawSizeFlow = it }
            sizeResolver.connect(flow)
        }

        val placeholderPainter = effectiveRequest.placeholder()
            ?.asPainter(effectiveRequest.context, filterQuality)
            ?: if (effectiveRequest.useExistingImageAsPlaceholder) {
                displayedPainter ?: currentState.painter
            } else {
                null
            }
        update(State.Loading(placeholderPainter))

        val customPreview = previewHandler
        val next = try {
            if (customPreview != null && customPreview !== AsyncImagePreviewHandler.Default) {
                customPreview.handle(imageLoader, effectiveRequest)
            } else {
                imageLoader.execute(effectiveRequest).toState(effectiveRequest.context)
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            val errorImage = if (error is NullRequestDataException) {
                effectiveRequest.fallback() ?: effectiveRequest.error()
            } else {
                effectiveRequest.error()
            }
            State.Error(
                painter = errorImage?.asPainter(effectiveRequest.context, filterQuality),
                result = ErrorResult(errorImage, effectiveRequest, error),
            )
        }
        update(next)
    }

    private fun update(state: State) {
        val previous = mutableState.value
        val transformed = transform(state)
        displayedPainter = maybeNewCrossfadePainter(previous, transformed) ?: transformed.painter
        if (previous.painter !== transformed.painter) {
            (previous.painter as? RememberObserver)?.onForgotten()
            (transformed.painter as? RememberObserver)?.onRemembered()
        }
        mutableState.value = transformed
        stateFlow.value = transformed
        onState?.invoke(transformed)
    }

    private fun maybeNewCrossfadePainter(previous: State, current: State): CrossfadePainter? {
        val success = current as? State.Success ?: return null
        if (success.result.dataSource == DataSource.MEMORY_CACHE) return null
        val crossfadeMillis = success.result.request.crossfadeMillis
        if (crossfadeMillis <= 0) return null
        return CrossfadePainter(
            start = (previous as? State.Loading)?.painter,
            end = success.painter,
            contentScale = contentScale,
            duration = crossfadeMillis.milliseconds,
            fadeStart = !success.result.isPlaceholderCached,
            preferExactIntrinsicSize = false,
            preferEndFirstIntrinsicSize = success.result.request.preferEndFirstIntrinsicSize,
        )
    }

    private fun ImageResult.toState(context: PlatformContext): State = when (this) {
        is SuccessResult -> State.Success(
            painter = image.asPainter(context, filterQuality),
            result = this,
        )
        is ErrorResult -> State.Error(
            painter = image?.asPainter(context, filterQuality),
            result = this,
        )
    }

    /** The input passed to an [AsyncImagePainter]. */
    class Input(
        val imageLoader: ImageLoader,
        val request: ImageRequest,
        val modelEqualityDelegate: AsyncImageModelEqualityDelegate =
            AsyncImageModelEqualityDelegate.Default,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Input) return false
            return imageLoader == other.imageLoader &&
                modelEqualityDelegate == other.modelEqualityDelegate &&
                modelEqualityDelegate.equals(request, other.request)
        }

        override fun hashCode(): Int {
            var result = imageLoader.hashCode()
            result = 31 * result + modelEqualityDelegate.hashCode()
            result = 31 * result + modelEqualityDelegate.hashCode(request)
            return result
        }

        override fun toString(): String =
            "Input(imageLoader=$imageLoader, request=$request, " +
                "modelEqualityDelegate=$modelEqualityDelegate)"
    }

    /** The state of an async image request. */
    sealed interface State {
        val painter: Painter?

        data object Empty : State {
            override val painter: Painter? get() = null
        }

        data class Loading(override val painter: Painter?) : State

        data class Success(
            override val painter: Painter,
            val result: SuccessResult,
        ) : State

        data class Error(
            override val painter: Painter?,
            val result: ErrorResult,
        ) : State
    }

    companion object {
        /** A transform that leaves state unchanged. */
        val DefaultTransform: (State) -> State = { it }
    }
}

/** Remember an [AsyncImagePainter] that loads [model] with [imageLoader]. */
@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    imageLoader: ImageLoader,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    contentScale: ContentScale = ContentScale.Fit,
    filterQuality: FilterQuality = FilterQuality.Low,
): AsyncImagePainter {
    val context = LocalPlatformContext.current
    val request = rememberRequestOf(context, model)
    return rememberAsyncImagePainter(
        imageLoader = imageLoader,
        request = request,
        transform = transform,
        onState = onState,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
}

/** Remember an [AsyncImagePainter] that loads [model] with painter callbacks. */
@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    imageLoader: ImageLoader,
    placeholder: cn.enaium.compencil.ui.Painter? = null,
    error: cn.enaium.compencil.ui.Painter? = null,
    fallback: cn.enaium.compencil.ui.Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    contentScale: ContentScale = ContentScale.Fit,
    filterQuality: FilterQuality = FilterQuality.Low,
): AsyncImagePainter {
    val combinedTransform: (AsyncImagePainter.State) -> AsyncImagePainter.State = { state ->
        when (state) {
            is AsyncImagePainter.State.Loading -> state.copy(painter = placeholder ?: state.painter)
            is AsyncImagePainter.State.Error -> if (state.result.throwable is NullRequestDataException) {
                state.copy(painter = fallback ?: state.painter)
            } else {
                state.copy(painter = error ?: state.painter)
            }
            else -> state
        }
    }
    val combinedOnState: (AsyncImagePainter.State) -> Unit = { state ->
        when (state) {
            is AsyncImagePainter.State.Loading -> onLoading?.invoke(state)
            is AsyncImagePainter.State.Success -> onSuccess?.invoke(state)
            is AsyncImagePainter.State.Error -> onError?.invoke(state)
            AsyncImagePainter.State.Empty -> Unit
        }
    }
    return rememberAsyncImagePainter(
        model = model,
        imageLoader = imageLoader,
        transform = combinedTransform,
        onState = combinedOnState,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
}

@Composable
private fun rememberAsyncImagePainter(
    imageLoader: ImageLoader,
    request: ImageRequest,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State,
    onState: ((AsyncImagePainter.State) -> Unit)?,
    contentScale: ContentScale,
    filterQuality: FilterQuality,
): AsyncImagePainter {
    val modelEqualityDelegate = LocalAsyncImageModelEqualityDelegate.current
    val input = AsyncImagePainter.Input(
        imageLoader = imageLoader,
        request = request,
        modelEqualityDelegate = modelEqualityDelegate,
    )
    val painter = remember { AsyncImagePainter(input) }
    val currentTransform = rememberUpdatedState(transform)
    val currentOnState = rememberUpdatedState(onState)
    painter.updateInput(input)
    painter.transform = { state -> currentTransform.value(state) }
    painter.onState = { state -> currentOnState.value?.invoke(state) }
    painter.contentScale = contentScale
    painter.filterQuality = filterQuality
    painter.previewHandler = LocalAsyncImagePreviewHandler.current
    LaunchedEffect(input, contentScale, painter.restartKey) {
        painter.load(imageLoader, request)
    }
    return painter
}

/** Remember an [AsyncImagePainter] using the singleton image loader. */
@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    placeholder: cn.enaium.compencil.ui.Painter? = null,
    error: cn.enaium.compencil.ui.Painter? = null,
    fallback: cn.enaium.compencil.ui.Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    contentScale: ContentScale = ContentScale.Fit,
    filterQuality: FilterQuality = FilterQuality.Low,
): AsyncImagePainter {
    val loader = SingletonImageLoader.get(LocalPlatformContext.current)
    val combinedTransform: (AsyncImagePainter.State) -> AsyncImagePainter.State = { state ->
        val painted = when (state) {
            is AsyncImagePainter.State.Loading -> state.copy(painter = placeholder ?: state.painter)
            is AsyncImagePainter.State.Error -> if (state.result.throwable is NullRequestDataException) {
                state.copy(painter = fallback ?: state.painter)
            } else {
                state.copy(painter = error ?: state.painter)
            }
            else -> state
        }
        transform(painted)
    }
    val combinedOnState: (AsyncImagePainter.State) -> Unit = { state ->
        when (state) {
            is AsyncImagePainter.State.Loading -> onLoading?.invoke(state)
            is AsyncImagePainter.State.Success -> onSuccess?.invoke(state)
            is AsyncImagePainter.State.Error -> onError?.invoke(state)
            AsyncImagePainter.State.Empty -> Unit
        }
        onState?.invoke(state)
    }
    return rememberAsyncImagePainter(
        model = model,
        imageLoader = loader,
        transform = combinedTransform,
        onState = combinedOnState,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
}

private fun ImageRequest.updateForContentScale(contentScale: ContentScale): ImageRequest {
    if (defined.sizeResolver != null &&
        defined.scale != null &&
        defined.precision != null
    ) {
        return this
    }
    val builder = newBuilder()
    if (defined.sizeResolver == null) {
        builder.size(SizeResolver.ORIGINAL)
    }
    if (defined.scale == null) {
        builder.scale(
            when (contentScale) {
                ContentScale.Fit, ContentScale.Inside -> Scale.FIT
                else -> Scale.FILL
            },
        )
    }
    if (defined.precision == null) {
        builder.precision(Precision.INEXACT)
    }
    return builder.build()
}
