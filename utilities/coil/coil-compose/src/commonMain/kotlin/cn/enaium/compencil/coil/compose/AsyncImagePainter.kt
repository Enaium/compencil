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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.LaunchedEffect
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberUpdatedState
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.DrawScope
import cn.enaium.compencil.ui.Painter
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.SingletonImageLoader
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.size.Precision
import cn.enaium.compencil.coil.size.Scale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A painter that executes an image request and renders its result. */
class AsyncImagePainter internal constructor() : Painter() {

    private val mutableState = mutableStateOf<State>(State.Empty)
    private val stateFlow = MutableStateFlow<State>(State.Empty)

    internal var transform: (State) -> State = DefaultTransform
    internal var onState: ((State) -> Unit)? = null
    internal var contentScale: ContentScale = ContentScale.Fit

    /** The latest state, observable by non-composable callers. */
    val state: StateFlow<State> = stateFlow.asStateFlow()

    /** The latest state as a snapshot state used by Compose recomposition. */
    internal val currentState: State get() = mutableState.value

    override fun intrinsicSize(density: Density): Size =
        currentState.painter?.intrinsicSize(density) ?: Size.Zero

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) {
        currentState.painter?.draw(scope, bounds, alpha, colorFilter, filterQuality)
    }

    override fun applyAlpha(alpha: Float): Boolean = true

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean = true

    internal suspend fun load(imageLoader: ImageLoader, request: ImageRequest) {
        update(State.Loading(null))
        val effectiveRequest = request.updateForContentScale(contentScale)
        val result = try {
            imageLoader.execute(effectiveRequest)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            ErrorResult(request.error(), request, error)
        }
        val next = when (result) {
            is SuccessResult -> State.Success(
                painter = result.image.asPainter(effectiveRequest.context),
                result = result,
            )
            is ErrorResult -> State.Error(
                painter = result.image?.asPainter(effectiveRequest.context),
                result = result,
            )
        }
        update(next)
    }

    private fun update(state: State) {
        val transformed = transform(state)
        mutableState.value = transformed
        stateFlow.value = transformed
        onState?.invoke(transformed)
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

/** Remember an [AsyncImagePainter] that loads [model]. */
@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    imageLoader: ImageLoader,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    contentScale: cn.enaium.compencil.ui.ContentScale = cn.enaium.compencil.ui.ContentScale.Fit,
    filterQuality: FilterQuality = FilterQuality.Low,
): AsyncImagePainter {
    val context = LocalPlatformContext.current
    val request = remember(model, context) { requestOf(context, model) }
    val painter = remember { AsyncImagePainter() }
    val currentTransform = rememberUpdatedState(transform)
    val currentOnState = rememberUpdatedState(onState)
    painter.transform = { state -> currentTransform.value(state) }
    painter.onState = { state -> currentOnState.value?.invoke(state) }
    painter.contentScale = contentScale
    LaunchedEffect(request, imageLoader, contentScale) {
        painter.load(imageLoader, request)
    }
    return painter
}

/** Remember an [AsyncImagePainter] using the singleton image loader. */
@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    placeholder: Painter? = null,
    error: Painter? = null,
    fallback: Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    contentScale: cn.enaium.compencil.ui.ContentScale = cn.enaium.compencil.ui.ContentScale.Fit,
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

private fun requestOf(context: PlatformContext, model: Any?): ImageRequest {
    return if (model is ImageRequest) {
        model
    } else {
        ImageRequest.Builder(context).data(model).build()
    }
}

private fun ImageRequest.updateForContentScale(contentScale: ContentScale): ImageRequest {
    if (defined.scale != null && defined.precision != null) return this
    val builder = newBuilder()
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
