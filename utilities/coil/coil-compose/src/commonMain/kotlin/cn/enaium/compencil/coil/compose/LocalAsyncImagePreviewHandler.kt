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

import cn.enaium.compencil.coil.Image
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.runtime.staticCompositionLocalOf
import kotlin.jvm.JvmField
import kotlin.jvm.JvmName

/** Composition-local preview handler. */
val LocalAsyncImagePreviewHandler = staticCompositionLocalOf {
    AsyncImagePreviewHandler.Default
}

/** Controls the state rendered during previews. */
fun interface AsyncImagePreviewHandler {
    suspend fun handle(
        imageLoader: ImageLoader,
        request: ImageRequest,
    ): AsyncImagePainter.State

    companion object {
        @JvmField
        val Default = AsyncImagePreviewHandler { imageLoader, request ->
            when (val result = imageLoader.execute(request)) {
                is SuccessResult -> AsyncImagePainter.State.Success(
                    result.image.asPainter(request.context),
                    result,
                )
                is ErrorResult -> AsyncImagePainter.State.Error(
                    result.image?.asPainter(request.context),
                    result,
                )
            }
        }
    }
}

/** Create a preview handler that returns a non-null [Image]. */
@JvmName("AsyncImagePreviewHandlerNotNull")
inline fun AsyncImagePreviewHandler(
    crossinline image: suspend (request: ImageRequest) -> Image,
): AsyncImagePreviewHandler = AsyncImagePreviewHandler { _, request ->
    val result = image(request)
    AsyncImagePainter.State.Success(
        result.asPainter(request.context),
        SuccessResult(result, request),
    )
}

@Deprecated(
    message = "Migrate to the AsyncImagePreviewHandler constructor that returns a non-null Image.",
    replaceWith = ReplaceWith(
        expression = "AsyncImagePreviewHandler { _, request -> " +
            "AsyncImagePainter.State.Loading(image(request)?.asPainter(request.context)) }",
        imports = ["cn.enaium.compencil.coil.compose.AsyncImagePainter"],
    ),
    level = DeprecationLevel.ERROR,
)
inline fun AsyncImagePreviewHandler(
    crossinline image: suspend (request: ImageRequest) -> Image?,
): AsyncImagePreviewHandler = AsyncImagePreviewHandler { _, request ->
    AsyncImagePainter.State.Loading(image(request)?.asPainter(request.context))
}
