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
import cn.enaium.compencil.coil.SingletonImageLoader
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.BoxScope
import cn.enaium.compencil.ui.ContentScale
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Painter

/** A composable that executes an image request with the singleton loader. */
@Composable
fun SubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State =
        AsyncImagePainter.DefaultTransform,
    loading: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Loading) -> Unit)? = null,
    success: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Success) -> Unit)? = null,
    error: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Error) -> Unit)? = null,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
) = SubcomposeAsyncImage(
    model = model,
    contentDescription = contentDescription,
    imageLoader = SingletonImageLoader.get(LocalPlatformContext.current),
    modifier = modifier,
    transform = transform,
    loading = loading,
    success = success,
    error = error,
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

/** A composable that executes an image request with the singleton loader and custom content. */
@Composable
fun SubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State =
        AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
    content: @Composable SubcomposeAsyncImageScope.() -> Unit,
) = SubcomposeAsyncImage(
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
    content = content,
)

/** A composable that executes an image request and renders the result via subcomposition. */
@Composable
fun SubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State =
        AsyncImagePainter.DefaultTransform,
    loading: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Loading) -> Unit)? = null,
    success: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Success) -> Unit)? = null,
    error: @Composable (SubcomposeAsyncImageScope.(AsyncImagePainter.State.Error) -> Unit)? = null,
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
    val context = LocalPlatformContext.current
    val constraintsSizeResolver = remember(contentScale) {
        if (contentScale == ContentScale.None) SizeResolver.ORIGINAL else ConstraintsSizeResolver()
    }
    val request = rememberRequestOfWithSizeResolver(context, model, constraintsSizeResolver)
    val painter = rememberAsyncImagePainter(
        model = request,
        imageLoader = imageLoader,
        transform = transform,
        onState = { state ->
            when (state) {
                is AsyncImagePainter.State.Loading -> onLoading?.invoke(state)
                is AsyncImagePainter.State.Success -> onSuccess?.invoke(state)
                is AsyncImagePainter.State.Error -> onError?.invoke(state)
                AsyncImagePainter.State.Empty -> Unit
            }
        },
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
    SubcomposeAsyncImageLayout(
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
    ) { scope ->
        when (val state = painter.currentState) {
            is AsyncImagePainter.State.Loading -> {
                if (loading != null) loading.invoke(scope, state) else scope.SubcomposeAsyncImageContent()
            }
            is AsyncImagePainter.State.Success -> {
                if (success != null) success.invoke(scope, state) else scope.SubcomposeAsyncImageContent()
            }
            is AsyncImagePainter.State.Error -> {
                if (error != null) error.invoke(scope, state) else scope.SubcomposeAsyncImageContent()
            }
            AsyncImagePainter.State.Empty -> scope.SubcomposeAsyncImageContent()
        }
    }
}

/** A composable that executes an image request and renders arbitrary content. */
@Composable
fun SubcomposeAsyncImage(
    model: Any?,
    contentDescription: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State =
        AsyncImagePainter.DefaultTransform,
    onState: ((AsyncImagePainter.State) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
    content: @Composable SubcomposeAsyncImageScope.() -> Unit,
) {
    val context = LocalPlatformContext.current
    val constraintsSizeResolver = remember(contentScale) {
        if (contentScale == ContentScale.None) SizeResolver.ORIGINAL else ConstraintsSizeResolver()
    }
    val request = rememberRequestOfWithSizeResolver(context, model, constraintsSizeResolver)
    val painter = rememberAsyncImagePainter(
        model = request,
        imageLoader = imageLoader,
        transform = transform,
        onState = onState,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
    SubcomposeAsyncImageLayout(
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
    ) { scope -> scope.content() }
}

@Composable
private fun SubcomposeAsyncImageLayout(
    painter: AsyncImagePainter,
    contentDescription: String?,
    modifier: Modifier,
    alignment: Alignment,
    contentScale: ContentScale,
    alpha: Float,
    colorFilter: ColorFilter?,
    filterQuality: FilterQuality,
    clipToBounds: Boolean,
    content: @Composable (SubcomposeAsyncImageScope) -> Unit,
) {
    Box(modifier = modifier, contentAlignment = alignment) {
        val scope = RealSubcomposeAsyncImageScope(
            parentScope = this,
            painter = painter,
            contentDescription = contentDescription,
            alignment = alignment,
            contentScale = contentScale,
            alpha = alpha,
            colorFilter = colorFilter,
            clipToBounds = clipToBounds,
        )
        // Reading currentState registers snapshot state observation.
        @Suppress("UNUSED_VARIABLE")
        val state = painter.currentState
        content(scope)
    }
}

/** Scope for children of [SubcomposeAsyncImage]. */
interface SubcomposeAsyncImageScope : BoxScope {

    val painter: AsyncImagePainter

    val contentDescription: String?

    val alignment: Alignment

    val contentScale: ContentScale

    val alpha: Float

    val colorFilter: ColorFilter?

    val clipToBounds: Boolean
}

/** Draw the image associated with this scope's painter. */
@Composable
fun SubcomposeAsyncImageScope.SubcomposeAsyncImageContent(
    modifier: Modifier = Modifier,
    painter: Painter = this.painter,
    contentDescription: String? = this.contentDescription,
    alignment: Alignment = this.alignment,
    contentScale: ContentScale = this.contentScale,
    alpha: Float = this.alpha,
    colorFilter: ColorFilter? = this.colorFilter,
    clipToBounds: Boolean = this.clipToBounds,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = FilterQuality.Low,
        clipToBounds = clipToBounds,
    )
}

private class RealSubcomposeAsyncImageScope(
    private val parentScope: BoxScope,
    override val painter: AsyncImagePainter,
    override val contentDescription: String?,
    override val alignment: Alignment,
    override val contentScale: ContentScale,
    override val alpha: Float,
    override val colorFilter: ColorFilter?,
    override val clipToBounds: Boolean,
) : SubcomposeAsyncImageScope, BoxScope by parentScope
