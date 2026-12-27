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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.SingletonImageLoader
import cn.enaium.compencil.coil.request.NullRequestDataException
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.size.SizeResolver

/**
 * Load [model] asynchronously and render it.
 *
 * @param model an [cn.enaium.compencil.coil.request.ImageRequest] or any data supported by the
 * loader's fetchers (for example a `ByteArray`, `ImageBitmap` or data URI).
 */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    placeholder: cn.enaium.compencil.ui.Painter? = null,
    error: cn.enaium.compencil.ui.Painter? = null,
    fallback: cn.enaium.compencil.ui.Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    val transform: (AsyncImagePainter.State) -> AsyncImagePainter.State = { state ->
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
    val onState: (AsyncImagePainter.State) -> Unit = { state ->
        when (state) {
            is AsyncImagePainter.State.Loading -> onLoading?.invoke(state)
            is AsyncImagePainter.State.Success -> onSuccess?.invoke(state)
            is AsyncImagePainter.State.Error -> onError?.invoke(state)
            AsyncImagePainter.State.Empty -> Unit
        }
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        imageLoader = imageLoader,
        modifier = modifier,
        transform = transform,
        onState = onState,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/** Load [model] with the singleton image loader and render it. */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: cn.enaium.compencil.ui.Painter? = null,
    error: cn.enaium.compencil.ui.Painter? = null,
    fallback: cn.enaium.compencil.ui.Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) = AsyncImage(
    model = model,
    contentDescription = contentDescription,
    imageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
    modifier = modifier,
    placeholder = placeholder,
    error = error,
    fallback = fallback,
    onLoading = onLoading,
    onSuccess = onSuccess,
    onError = onError,
    alignment = alignment,
    contentScale = contentScale,
    alpha = alpha,
    colorFilter = colorFilter,
    filterQuality = filterQuality,
    clipToBounds = clipToBounds,
)

/** Load [model] and apply [transform] to each painter state. */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) {
    val context = LocalPlatformContext.current
    val constraintsSizeResolver = remember(contentScale) {
        if (contentScale == ContentScale.None) SizeResolver.ORIGINAL else ConstraintsSizeResolver()
    }
    val effectiveRequest = rememberRequestOfWithSizeResolver(context, model, constraintsSizeResolver)
    val painter = rememberAsyncImagePainter(
        model = effectiveRequest,
        imageLoader = imageLoader,
        transform = transform,
        onState = onState,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
    // Read the snapshot state so the Image node is updated when loading
    // completes. The painter itself always draws its latest state.
    @Suppress("UNUSED_VARIABLE")
    val state = painter.currentState
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = if (constraintsSizeResolver is ConstraintsSizeResolver) {
            modifier.then(constraintsSizeResolver)
        } else {
            modifier
        },
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
    )
}

/** Load [model] with the singleton loader and apply [transform]. */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) = AsyncImage(
    model = model,
    contentDescription = contentDescription,
    imageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
    modifier = modifier,
    transform = transform,
    onState = onState,
    alignment = alignment,
    contentScale = contentScale,
    alpha = alpha,
    colorFilter = colorFilter,
    filterQuality = filterQuality,
    clipToBounds = clipToBounds,
)

internal class ModelEqualityKey(
    val model: Any?,
    val context: PlatformContext,
    val delegate: AsyncImageModelEqualityDelegate,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ModelEqualityKey) return false
        return context == other.context &&
            delegate == other.delegate &&
            delegate.equals(model, other.model)
    }

    override fun hashCode(): Int {
        var result = context.hashCode()
        result = 31 * result + delegate.hashCode()
        result = 31 * result + delegate.hashCode(model)
        return result
    }
}

@Composable
internal fun rememberRequestOfWithSizeResolver(
    context: PlatformContext,
    model: Any?,
    sizeResolver: SizeResolver,
): ImageRequest {
    val modelKey = ModelEqualityKey(
        model = model,
        context = context,
        delegate = LocalAsyncImageModelEqualityDelegate.current,
    )
    return remember(modelKey, sizeResolver) {
        requestOfWithSizeResolver(context, model, sizeResolver)
    }
}

@Composable
internal fun rememberRequestOf(
    context: PlatformContext,
    model: Any?,
): ImageRequest {
    val modelKey = ModelEqualityKey(
        model = model,
        context = context,
        delegate = LocalAsyncImageModelEqualityDelegate.current,
    )
    return remember(modelKey) {
        if (model is ImageRequest) {
            model
        } else {
            ImageRequest.Builder(context).data(model).build()
        }
    }
}

private fun requestOfWithSizeResolver(
    context: PlatformContext,
    model: Any?,
    sizeResolver: SizeResolver,
): ImageRequest {
    return if (model is ImageRequest) {
        if (model.defined.sizeResolver != null) {
            model
        } else {
            model.newBuilder().sizeResolver(sizeResolver).build()
        }
    } else {
        ImageRequest.Builder(context)
            .data(model)
            .sizeResolver(sizeResolver)
            .build()
    }
}
