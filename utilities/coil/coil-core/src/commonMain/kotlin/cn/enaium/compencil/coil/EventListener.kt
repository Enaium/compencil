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

package cn.enaium.compencil.coil

import kotlin.jvm.JvmField

import cn.enaium.compencil.coil.decode.DecodeResult
import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.graphics.ImageBitmap

/**
 * A listener for tracking the progress of an image request.
 *
 * The Compencil port uses [ImageBitmap] for transformation callbacks in place
 * of the platform bitmap type used upstream.
 */
abstract class EventListener : ImageRequest.Listener {

    override fun onStart(request: ImageRequest) = Unit

    open fun resolveSizeStart(request: ImageRequest, sizeResolver: SizeResolver) = Unit

    open fun resolveSizeEnd(request: ImageRequest, size: Size) = Unit

    open fun mapStart(request: ImageRequest, input: Any) = Unit

    open fun mapEnd(request: ImageRequest, output: Any) = Unit

    open fun keyStart(request: ImageRequest, input: Any) = Unit

    open fun keyEnd(request: ImageRequest, output: String?) = Unit

    open fun fetchStart(
        request: ImageRequest,
        fetcher: Fetcher,
        options: Options,
    ) = Unit

    open fun fetchEnd(
        request: ImageRequest,
        fetcher: Fetcher,
        options: Options,
        result: FetchResult?,
    ) = Unit

    open fun decodeStart(
        request: ImageRequest,
        decoder: Decoder,
        options: Options,
    ) = Unit

    open fun decodeEnd(
        request: ImageRequest,
        decoder: Decoder,
        options: Options,
        result: DecodeResult?,
    ) = Unit

    open fun transformStart(request: ImageRequest, input: ImageBitmap) = Unit

    open fun transformEnd(request: ImageRequest, output: ImageBitmap) = Unit

    override fun onCancel(request: ImageRequest) = Unit

    override fun onError(request: ImageRequest, result: ErrorResult) = Unit

    override fun onSuccess(request: ImageRequest, result: SuccessResult) = Unit

    fun interface Factory {
        fun create(request: ImageRequest): EventListener

        companion object {
            @JvmField
            val NONE: Factory = Factory { EventListener.NONE }
        }
    }

    companion object {
        @JvmField
        val NONE: EventListener = object : EventListener() {}
    }
}
