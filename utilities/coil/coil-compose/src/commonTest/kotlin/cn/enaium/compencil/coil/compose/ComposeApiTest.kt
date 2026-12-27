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

import cn.enaium.compencil.coil.BitmapImage
import cn.enaium.compencil.coil.ColorImage
import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.PlatformContext
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.fetch.FetchResult
import cn.enaium.compencil.coil.fetch.Fetcher
import cn.enaium.compencil.coil.fetch.ImageFetchResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.ui.BitmapPainter
import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.Image
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class ComposeApiTest {

    @Test
    fun modelEqualityDelegateDefaultComparesSubsetOfRequest() {
        val context = PlatformContext()
        val firstListener = object : ImageRequest.Listener {}
        val secondListener = object : ImageRequest.Listener {}
        val first = ImageRequest.Builder(context).data("a").listener(firstListener).build()
        val second = ImageRequest.Builder(context).data("a").listener(secondListener).build()
        assertTrue(AsyncImageModelEqualityDelegate.Default.equals(first, second))
        assertEquals(
            AsyncImageModelEqualityDelegate.Default.hashCode(first),
            AsyncImageModelEqualityDelegate.Default.hashCode(second),
        )
        assertFalse(AsyncImageModelEqualityDelegate.AllProperties.equals(first, second))
        assertFalse(
            AsyncImageModelEqualityDelegate.Default.equals(
                "not-a-request",
                AsyncImageModelEqualityDelegate.Default,
            ),
        )
    }

    @Test
    fun composeRequestExtrasPropagateToLoaderDefaults() {
        val context = PlatformContext()
        val request = ImageRequest.Builder(context)
            .data("a")
            .useExistingImageAsPlaceholder(true)
            .preferEndFirstIntrinsicSize(true)
            .build()
        assertTrue(request.useExistingImageAsPlaceholder)
        assertTrue(request.preferEndFirstIntrinsicSize)

        val loader = ImageLoader.Builder(context)
            .useExistingImageAsPlaceholder(true)
            .preferEndFirstIntrinsicSize(true)
            .build()
        try {
            assertEquals(true, loader.defaults.extras[Extras.Key.Companion.useExistingImageAsPlaceholder])
            assertEquals(true, loader.defaults.extras[Extras.Key.Companion.preferEndFirstIntrinsicSize])
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun constraintsSizeResolverReportsConstraints() = runTest {
        val resolver = ConstraintsSizeResolver()
        resolver.setConstraints(Constraints(maxWidth = 24, maxHeight = 32))
        val size = resolver.size()
        assertEquals(24, (size.width as cn.enaium.compencil.coil.size.Dimension.Pixels).px)
        assertEquals(32, (size.height as cn.enaium.compencil.coil.size.Dimension.Pixels).px)
    }

    @Test
    fun drawScopeSizeResolverReportsDrawSize() = runTest {
        val resolver = DrawScopeSizeResolver()
        resolver.connect(flowOf(Size(12f, 13f)))
        val size = resolver.size()
        assertEquals(12, (size.width as cn.enaium.compencil.coil.size.Dimension.Pixels).px)
        assertEquals(13, (size.height as cn.enaium.compencil.coil.size.Dimension.Pixels).px)
    }

    @Test
    fun previewHandlerCreatesSuccessState() = runTest {
        val context = PlatformContext()
        val loader = ImageLoader(context)
        try {
            val request = ImageRequest.Builder(context).data("unused").build()
            val handler = AsyncImagePreviewHandler {
                cn.enaium.compencil.coil.ColorImage(Color.Red, 2, 2)
            }
            assertIs<AsyncImagePainter.State.Success>(handler.handle(loader, request))
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun subcomposeAsyncImageRendersCustomContent() {
        val bitmap = ImageBitmap.filled(4, 4, 0xFFFF0000.toInt())
        var invoked = false
        UiComposition().use { ui ->
            ui.setContent {
                SubcomposeAsyncImage(
                    model = bitmap,
                    contentDescription = "subcompose",
                    modifier = Modifier.size(32.dp),
                ) {
                    invoked = true
                    assertEquals(1f, alpha)
                    SubcomposeAsyncImageContent()
                }
            }
            ui.render(64, 64)
            assertTrue(invoked)
            assertNotNull(ui.semanticsTree())
        }
    }

    @Test
    fun subcomposeAsyncImageSupportsStateCallbacks() {
        val bitmap = ImageBitmap.filled(4, 4, 0xFFFF0000.toInt())
        UiComposition().use { ui ->
            ui.setContent {
                SubcomposeAsyncImage(
                    model = bitmap,
                    contentDescription = "subcompose",
                    loading = { SubcomposeAsyncImageContent() },
                    success = { SubcomposeAsyncImageContent() },
                    error = { SubcomposeAsyncImageContent() },
                    onLoading = {},
                    onSuccess = {},
                    onError = {},
                    modifier = Modifier.size(32.dp),
                )
            }
            ui.render(64, 64)
            assertNotNull(ui.semanticsTree())
        }
    }

    @Test
    fun rememberAsyncImagePainterExposesInputAndRestarts() {
        val context = PlatformContext()
        val loader = ImageLoader(context)
        val bitmap = ImageBitmap.filled(4, 4, 0xFFFF0000.toInt())
        try {
            var painter: AsyncImagePainter? = null
            var constraints: ConstraintsSizeResolver? = null
            UiComposition().use { ui ->
                ui.setContent {
                    val rememberedConstraints = rememberConstraintsSizeResolver()
                    constraints = rememberedConstraints
                    val rememberedPainter = rememberAsyncImagePainter(
                        model = bitmap,
                        imageLoader = loader,
                        placeholder = coverColor(Color.Red),
                    )
                    painter = rememberedPainter
                    Image(
                        painter = rememberedPainter,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
                ui.render(64, 64)
                assertNotNull(constraints)
                val active = assertNotNull(painter)
                assertSame(loader, active.input.value.imageLoader)
                assertEquals(bitmap, active.input.value.request.data)
                active.restart()
            }
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun rememberAsyncImagePainterAcceptsLoaderWithoutOptionalArguments() {
        val context = PlatformContext()
        val loader = ImageLoader(context)
        val bitmap = ImageBitmap.filled(4, 4, 0xFFFF0000.toInt())
        try {
            UiComposition().use { ui ->
                ui.setContent {
                    val painter = rememberAsyncImagePainter(bitmap, loader)
                    Image(
                        painter = painter,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
                ui.render(64, 64)
            }
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun inputEqualityUsesModelEqualityDelegate() {
        val context = PlatformContext()
        val loader = ImageLoader(context)
        try {
            val first = ImageRequest.Builder(context)
                .data("a")
                .listener(object : ImageRequest.Listener {})
                .build()
            val second = ImageRequest.Builder(context)
                .data("a")
                .listener(object : ImageRequest.Listener {})
                .build()
            val defaultInput = AsyncImagePainter.Input(
                loader,
                first,
                AsyncImageModelEqualityDelegate.Default,
            )
            val equalInput = AsyncImagePainter.Input(
                loader,
                second,
                AsyncImageModelEqualityDelegate.Default,
            )
            val allPropertiesInput = AsyncImagePainter.Input(
                loader,
                first,
                AsyncImageModelEqualityDelegate.AllProperties,
            )
            assertTrue(defaultInput == equalInput)
            assertEquals(defaultInput.hashCode(), equalInput.hashCode())
            assertFalse(defaultInput == allPropertiesInput)
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun asyncImagePainterUsesRequestPlaceholderWhileLoading() = runTest {
        val context = PlatformContext()
        val started = CompletableDeferred<Unit>()
        val data = Any()
        val loader = ImageLoader.Builder(context).build()
        try {
            val request = ImageRequest.Builder(context)
                .data(data)
                .placeholder(ColorImage(Color.Red))
                .fetcherFactory(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult {
                            started.complete(Unit)
                            kotlinx.coroutines.delay(10_000)
                            return ImageFetchResult(
                                image = BitmapImage(ImageBitmap.filled(1, 1, 0xFFFFFFFF.toInt())),
                                isSampled = false,
                                dataSource = DataSource.NETWORK,
                            )
                        }
                    }
                })
                .build()
            val painter = AsyncImagePainter(AsyncImagePainter.Input(loader, request))
            val job = launch { painter.load(loader, request) }
            started.await()
            val loading = assertIs<AsyncImagePainter.State.Loading>(painter.state.value)
            assertIs<ImagePainter>(loading.painter)
            job.cancelAndJoin()
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun asyncImagePainterReusesExistingImageAsPlaceholder() = runTest {
        val context = PlatformContext()
        val data = Any()
        val firstImage = BitmapImage(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
        val loader = ImageLoader.Builder(context).build()
        try {
            val firstRequest = ImageRequest.Builder(context)
                .data(data)
                .fetcherFactory(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult = ImageFetchResult(
                            image = firstImage,
                            isSampled = false,
                            dataSource = DataSource.NETWORK,
                        )
                    }
                })
                .build()
            val painter = AsyncImagePainter(AsyncImagePainter.Input(loader, firstRequest))
            painter.load(loader, firstRequest)
            val firstPainter = assertIs<AsyncImagePainter.State.Success>(painter.state.value).painter

            val started = CompletableDeferred<Unit>()
            val secondRequest = ImageRequest.Builder(context)
                .data(data)
                .useExistingImageAsPlaceholder(true)
                .fetcherFactory(object : Fetcher.Factory<Any> {
                    override fun create(
                        data: Any,
                        options: cn.enaium.compencil.coil.request.Options,
                        imageLoader: ImageLoader,
                    ): Fetcher = object : Fetcher {
                        override suspend fun fetch(): FetchResult {
                            started.complete(Unit)
                            kotlinx.coroutines.delay(10_000)
                            return ImageFetchResult(
                                image = BitmapImage(ImageBitmap.filled(2, 2, 0xFF00FF00.toInt())),
                                isSampled = false,
                                dataSource = DataSource.NETWORK,
                            )
                        }
                    }
                })
                .build()
            val job = launch { painter.load(loader, secondRequest) }
            started.await()
            val loading = assertIs<AsyncImagePainter.State.Loading>(painter.state.value)
            assertSame(firstPainter, loading.painter)
            job.cancelAndJoin()
        } finally {
            loader.shutdown()
        }
    }

    @Test
    fun crossfadePainterDrawsWhileTransitioning() {
        val painter = CrossfadePainter(
            start = BitmapPainter(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt())),
            end = BitmapPainter(ImageBitmap.filled(3, 3, 0xFF0000FF.toInt())),
            duration = 1.hours,
        )
        UiComposition().use { ui ->
            ui.setContent {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            ui.render(32, 32)
        }
        assertNotNull(painter.start)
    }

    @Test
    fun crossfadePainterCachesIntrinsicSizeAndFinishes() {
        val start = BitmapPainter(ImageBitmap.filled(2, 2, 0xFFFF0000.toInt()))
        val end = BitmapPainter(ImageBitmap.filled(3, 3, 0xFF0000FF.toInt()))
        val painter = CrossfadePainter(
            start = start,
            end = end,
            duration = 0.milliseconds,
        )
        val density = Density(1f, 1f)
        val expected = Size(3f, 3f)
        assertEquals(expected, painter.intrinsicSize(density))

        UiComposition().use { ui ->
            ui.setContent {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            ui.render(32, 32)
        }

        assertNull(painter.start)
        assertEquals(expected, painter.intrinsicSize(density))
    }

    @Test
    fun imagePainterWrapsCoilImage() {
        val painter = ColorImage(Color.Red, 2, 3).asPainter(PlatformContext())
        assertIs<ImagePainter>(painter)
        assertEquals(Size(2f, 3f), painter.intrinsicSize(Density(1f, 1f)))
    }

    private fun coverColor(color: Color) = cn.enaium.compencil.ui.ColorPainter(color)
}
