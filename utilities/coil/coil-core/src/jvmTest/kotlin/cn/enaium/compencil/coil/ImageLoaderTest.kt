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

import cn.enaium.compencil.graphics.ImageBitmap

import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.Decoder
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.request.Options
import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.SuccessResult
import cn.enaium.compencil.coil.size.Precision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class ImageLoaderTest {

    @Test
    fun decodesDataUriAndHitsMemoryCache() = runBlocking<Unit> {
        val loader = ImageLoader(PlatformContext())
        try {
            val request = ImageRequest.Builder(PlatformContext())
                .data("data:image/png;base64,$DATA_URI")
                .size(8, 8)
                .precision(Precision.EXACT)
                .build()
            val first = loader.execute(request)
            assertIs<SuccessResult>(first)
            assertEquals(8, first.image.width)
            assertEquals(8, first.image.height)
            assertEquals(DataSource.MEMORY, first.dataSource)

            val second = loader.execute(request)
            assertIs<SuccessResult>(second)
            assertEquals(DataSource.MEMORY_CACHE, second.dataSource)
            assertEquals(first.memoryCacheKey, second.memoryCacheKey)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun appliesLoaderDefaults() = runBlocking<Unit> {
        val loader = ImageLoader.Builder(PlatformContext())
            .defaults(ImageRequest.Defaults(precision = Precision.EXACT))
            .build()
        try {
            val base = ImageRequest.Builder(PlatformContext())
                .data("data:image/png;base64,$DATA_URI")
                .build()
            val result = loader.execute(
                base.newBuilder().size(8, 8).build(),
            )
            assertIs<SuccessResult>(result)
            assertEquals(8, result.image.width)
            assertEquals(8, result.image.height)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun customComponentsStillIncludeDefaults() = runBlocking<Unit> {
        val loader = ImageLoader.Builder(PlatformContext())
            .components { }
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:image/png;base64,$DATA_URI")
                    .build(),
            )
            assertIs<SuccessResult>(result)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun cachesDifferentRequestedSizesSeparately() = runBlocking<Unit> {
        val loader = ImageLoader(PlatformContext())
        try {
            val small = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:image/png;base64,$DATA_URI")
                    .size(8, 8)
                    .precision(cn.enaium.compencil.coil.size.Precision.EXACT)
                    .build(),
            )
            val large = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:image/png;base64,$DATA_URI")
                    .size(64, 64)
                    .precision(cn.enaium.compencil.coil.size.Precision.EXACT)
                    .build(),
            )
            assertIs<SuccessResult>(small)
            assertIs<SuccessResult>(large)
            assertEquals(8, small.image.width)
            assertEquals(64, large.image.width)
            assertEquals(64, large.image.height)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun fallsThroughFetchersAndDecodersWhenTheyDecline() = runBlocking<Unit> {
        val loader = ImageLoader.Builder(PlatformContext())
            .components {
                add(DecliningFetcher.Factory())
                add(DecliningDecoder.Factory())
            }
            .build()
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:image/png;base64,$DATA_URI")
                    .build(),
            )
            assertIs<SuccessResult>(result)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun executeNotifiesRequestListener() = runBlocking<Unit> {
        val loader = ImageLoader(PlatformContext())
        var started = false
        var succeeded = false
        try {
            val listener = object : ImageRequest.Listener {
                override fun onStart(request: ImageRequest) {
                    started = true
                }

                override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                    succeeded = true
                }
            }
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
                    .listener(listener)
                    .build(),
            )
            assertIs<SuccessResult>(result)
            kotlin.test.assertTrue(started)
            kotlin.test.assertTrue(succeeded)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun rejectsUnsupportedData() = runBlocking<Unit> {
        val loader = ImageLoader(PlatformContext())
        try {
            val result = loader.execute(
                ImageRequest.Builder(PlatformContext())
                    .data("data:text/plain;base64,SGVsbG8=")
                    .build(),
            )
            assertIs<ErrorResult>(result)
        } finally {
            loader.shutdown()
        }
    }


    private class DecliningFetcher : Fetcher {
        override suspend fun fetch(): FetchResult? = null

        class Factory : Fetcher.Factory<Uri> {
            override fun create(
                data: Uri,
                options: Options,
                imageLoader: cn.enaium.compencil.coil.ImageLoader,
            ): Fetcher = DecliningFetcher()
        }
    }

    private class DecliningDecoder : Decoder {
        override suspend fun decode(): cn.enaium.compencil.coil.decode.DecodeResult? = null

        class Factory : Decoder.Factory {
            override fun create(
                result: cn.enaium.compencil.coil.fetch.SourceFetchResult,
                options: Options,
                imageLoader: cn.enaium.compencil.coil.ImageLoader,
            ): Decoder = DecliningDecoder()
        }
    }

    private companion object {
        const val DATA_URI =
            "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAYAAACp8Z5+AAAANklEQVR4nA3IQQEAMAwCMZRUCUqqBCVTgr9b84wkYQ2RqRbJg23ipc5FjLMkoXkXXdyQPtryAbjxINHKk4IyAAAAAElFTkSuQmCC"
    }
}
