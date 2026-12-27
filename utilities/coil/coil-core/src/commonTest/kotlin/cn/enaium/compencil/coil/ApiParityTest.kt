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

import cn.enaium.compencil.coil.decode.DecodeUtils
import cn.enaium.compencil.coil.decode.ImageSource
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Scale
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import cn.enaium.compencil.coil.transform.Transformation
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ApiParityTest {

    @Test
    fun extrasPreserveRawValuesAndDefaults() {
        val key = Extras.Key(default = 42)
        val other = Extras.Key("missing")
        val extras = Extras.Builder()
            .set(key, 7)
            .set(other, null)
            .build()

        assertEquals(7, extras[key])
        assertEquals(7, extras.getOrDefault(key))
        assertEquals(7, extras.getExtra(key))
        assertNull(extras[other])
        assertEquals("missing", extras.getExtra(other))
        assertEquals(42, Extras.EMPTY.getExtra(key))
        assertTrue(extras != Extras.EMPTY)
        assertEquals(extras, extras.newBuilder().build())
    }

    @Test
    fun imageRequestHelpersPropagateBuilderConfiguration() = runTest {
        val context = PlatformContext()
        val request = ImageRequest.Builder(context)
            .data("item")
            .size(10, 20)
            .placeholderMemoryCacheKey("placeholder")
            .memoryCacheKeyExtras(mapOf("a" to "b"))
            .build()

        assertEquals("placeholder", request.placeholderMemoryCacheKey?.key)
        assertEquals(mapOf("a" to "b"), request.memoryCacheKeyExtras)
        val size = request.sizeResolver.size()
        assertEquals(Dimension(10), size.width)
        assertEquals(Dimension(20), size.height)
    }

    @Test
    fun imageSourceCarriesMetadata() {
        val metadata = object : ImageSource.Metadata() {}
        val source = ImageSource(byteArrayOf(1, 2, 3), "image/png", metadata)
        assertEquals(3, source.size)
        assertSame(metadata, source.metadata)
    }

    @Test
    fun colorImageValueEqualityAndFields() {
        val first = ColorImage(Color.Red, width = 2, height = 3, shareable = false)
        val second = ColorImage(Color.Red, width = 2, height = 3, shareable = false)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(24L, first.size)
        assertEquals(false, first.shareable)
        assertTrue(first.toString().contains("ColorImage"))
    }

    @Test
    fun decodeUtilsComputeSizes() {
        assertEquals(4, DecodeUtils.calculateInSampleSize(400, 400, 100, 100, Scale.FIT))
        assertEquals(4, DecodeUtils.calculateInSampleSize(400, 100, 100, 100, Scale.FIT))
        val destination = DecodeUtils.computeDstSize(
            srcWidth = 400,
            srcHeight = 200,
            targetSize = Size(100, 100),
            scale = Scale.FIT,
            maxSize = Size(200, 200),
        )
        assertEquals(100, destination.first)
        assertEquals(100, destination.second)
        assertEquals(
            0.25,
            DecodeUtils.computeSizeMultiplier(400, 200, 100, 100, Scale.FIT, Size(200, 200)),
        )
    }

    @Test
    fun transformationUsesCacheKeyForEquality() {
        val first = object : Transformation() {
            override val cacheKey: String = "blur:1"
            override suspend fun transform(input: ImageBitmap, size: Size): ImageBitmap = input
        }
        val second = object : Transformation() {
            override val cacheKey: String = "blur:1"
            override suspend fun transform(input: ImageBitmap, size: Size): ImageBitmap = input
        }
        assertTrue(first == second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun uriParsesComponentsAndPathSegments() {
        val uri = "https://example.com/a/b?q=1#f".toUri()
        assertEquals("https", uri.scheme)
        assertEquals("example.com", uri.authority)
        assertEquals("/a/b", uri.path)
        assertEquals("q=1", uri.query)
        assertEquals("f", uri.fragment)
        assertEquals(listOf("a", "b"), uri.pathSegments)
        assertEquals(Uri.parse("https://example.com/a/b?q=1#f"), uri)
    }

    @Test
    fun sizeResolverFactoryReturnsConfiguredSize() = runTest {
        assertEquals(Size(3, 4), SizeResolver(Size(3, 4)).size())
        assertEquals(Size.ORIGINAL, SizeResolver.ORIGINAL.size())
    }

    @Test
    fun optionsDefaultToOriginalSizeAndEnabledPolicies() {
        val options = cn.enaium.compencil.coil.request.Options(PlatformContext())
        assertEquals(Size.ORIGINAL, options.size)
        assertEquals(Scale.FIT, options.scale)
        assertEquals(cn.enaium.compencil.coil.size.Precision.EXACT, options.precision)
        assertEquals(cn.enaium.compencil.coil.request.CachePolicy.ENABLED, options.memoryCachePolicy)
        assertEquals(Extras.EMPTY, options.extras)
    }

    @Test
    fun legacyUriParseNormalizesScheme() {
        val uri = Uri.parse("HTTPS://example.com/image.png")
        assertEquals("https", uri.scheme)
        assertEquals("HTTPS://example.com/image.png", uri.toString())
    }

    @Test
    fun imageToBitmapReusesMatchingBitmapAndFillsColorImages() {
        val bitmap = ImageBitmap.filled(2, 2, 0xFF00FF00.toInt())
        assertSame(bitmap, BitmapImage(bitmap).toBitmap())
        val colorBitmap = ColorImage(Color.Red, 2, 3).toBitmap()
        assertEquals(2, colorBitmap.width)
        assertEquals(3, colorBitmap.height)
        assertEquals(Color.Red.toArgb(), colorBitmap.pixel(0, 0))
    }
}
