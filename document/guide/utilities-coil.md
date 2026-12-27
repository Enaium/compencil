---
title: Coil
description: Load images with the Coil 3.7 request pipeline and AsyncImage.
---

# Coil

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/coil?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/coil)

The badge above shows the latest published version for the `<version>`
placeholders below.

The Coil utility ports the Coil 3.7 image request pipeline, caches, fetchers,
decoders, and Compose integration. Public APIs use the
`cn.enaium.compencil.coil` package family.

## Add the dependencies

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:coil:<version>")
    implementation("cn.enaium.compencil:coil-compose:<version>")

    // Optional networking and HTTP Cache-Control support.
    implementation("cn.enaium.compencil:coil-network-core:<version>")
    implementation("cn.enaium.compencil:coil-network-cache-control:<version>")
}
```

Artifacts:

- `coil-core` contains the request pipeline, caches, fetchers, and decoders.
- `coil` provides the singleton `ImageLoader` and platform context helpers.
- `coil-compose` provides `AsyncImage`, `SubcomposeAsyncImage`, `AsyncImagePainter`, and Compose helpers.
- `coil-network-core` provides `NetworkClient`, `NetworkFetcher`, and HTTP
  request types. No HTTP transport is bundled; applications provide one.
- `coil-network-cache-control` adds HTTP `Cache-Control` cache strategy support.

## Configure an image loader

```kotlin
import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.network.networkFetcher

val loader = ImageLoader.Builder(context)
    .diskCache(
        directory = "/path/to/coil-cache",
        maxSizeBytes = 100L * 1024 * 1024,
    )
    .networkFetcher { applicationHttpClient }
    .build()
```

`NetworkClient` is a small coroutine interface:

```kotlin
class AppNetworkClient : NetworkClient {
    override suspend fun <T> executeRequest(
        request: NetworkRequest,
        block: suspend (NetworkResponse) -> T,
    ): T {
        // Convert NetworkRequest to your Ktor/OkHttp/URLSession request.
        // Return block(response) with status, headers, and a response body.
    }
}
```

The singleton overload of `AsyncImage` uses `SingletonImageLoader` and
`LocalPlatformContext`. Pass `imageLoader = loader` when an application needs an
explicit loader.

Custom fetchers can set `diskCacheKey` on a `SourceFetchResult` or
`ImageFetchResult`. `NetworkFetcher` and the image loader carry that key into
`SuccessResult`, keeping disk-cache metadata consistent for network and custom
fetchers.

## Requests, events, and transforms

`ImageRequest.Builder` supports size/size resolvers, scale and precision,
cache policies, placeholder/error/fallback factories, `placeholderMemoryCacheKey`,
typed extras, custom fetcher/decoder factories, and separate interceptor,
fetcher, and decoder coroutine contexts. Extra values use `Extras.Key<T>`:

```kotlin
val request = ImageRequest.Builder(context)
    .data(imageUrl)
    .size(512, 512)
    .placeholderMemoryCacheKey(previousCacheKey)
    .fetcherCoroutineContext(Dispatchers.IO)
    .extra(MyKey, true)
    .build()
```

`Extras` preserves raw values separately from `Key.default`; `getExtra` reads
the fallback. `Uri` provides parsing (`toUri`, `Uri.parse`), builders, and
`pathSegments`/`filePath` helpers. `DecodeUtils` provides sample-size and
size-multiplier calculations.

Custom transformations extend `Transformation` with a stable `cacheKey` and a
`suspend transform(ImageBitmap, Size)` method, then attach with
`ImageRequest.Builder.transformations(...)`. `EventListener` (installed through
`ImageLoader.Builder.eventListener` or `eventListenerFactory`) observes
resolve-size, map, key, fetch, decode, transform, and completion callbacks;
`EventListener.Factory.NONE` is the default. `BlackholeDecoder` is available for
benchmarking or placeholder decoding.

## Compose image APIs

`coil-compose` contains:

- `AsyncImage` with either an explicit `ImageLoader` or the singleton loader.
- `SubcomposeAsyncImage` with optional `loading`, `success`, and `error` slots,
  or custom content in `SubcomposeAsyncImageScope`;
  `SubcomposeAsyncImageContent()` renders the scope's painter. Subcomposition is
  slower than `AsyncImage`, so avoid it in high-frequency lazy rows.
- `rememberAsyncImagePainter` with placeholder/error/fallback callbacks or
  `transform`/`onState`; `AsyncImagePainter` exposes `input` and `state`
  `StateFlow`s plus `restart()`.
- `ImagePainter` and `Image.asPainter(context)` for static images.
- `rememberConstraintsSizeResolver` for layout-constraint sizing, and
  `DrawScopeSizeResolver()`/`rememberDrawScopeSizeResolver()` for draw-time
  sizing.
- `LocalAsyncImageModelEqualityDelegate` (`Default` compares the request fields
  that affect loading; `AllProperties` uses full equality) and
  `LocalAsyncImagePreviewHandler`/`AsyncImagePreviewHandler` for custom preview
  states.
- Compose request extras: `useExistingImageAsPlaceholder(true)` and
  `preferEndFirstIntrinsicSize(true)` on `ImageRequest.Builder` and
  `ImageLoader.Builder`.

## Render an image

```kotlin
import cn.enaium.compencil.coil.compose.AsyncImage
import cn.enaium.compencil.ui.ContentScale

AsyncImage(
    model = imageUrlOrBitmap,
    contentDescription = "Cover image",
    imageLoader = loader,
    modifier = Modifier.fillMaxWidth().height(240.dp),
    contentScale = ContentScale.Crop,
    onLoading = { status = "Loading" },
    onSuccess = { status = "Loaded ${it.result.image.width} x ${it.result.image.height}" },
    onError = { status = it.result.throwable.message ?: "Error" },
)
```

Models can be an `ImageRequest`, an `ImageBitmap`, a `ByteArray`, a data URI, or
any type supported by the configured fetchers. Use `ImageRequest.Builder` for
per-request size, cache policy, and HTTP options.

## Platform notes

Disk cache uses `kotlinx-io` on JVM, Android, Kotlin/Native, and Node.js. Browser
JavaScript and Wasm targets intentionally report disk cache as unsupported
because they do not expose a synchronous file-system contract. `wasmWasi`,
`tvosX64`, and `watchosArm32` compile without a default raster decoder; pass a
custom decoder if those targets need image decoding.

Compencil adaptations: `ImageSource` keeps encoded bytes in memory instead of
using an Okio `Source`; transformations and `EventListener` use `ImageBitmap`;
disk paths are `String`; and network request/response bodies expose
`suspend bytes(): ByteArray` instead of Okio sinks/sources. Skia
`SkiaImageDecoder`, Okio `FileSystem`/`PathMapper`/`FileUriFetcher`, and
platform-specific fetchers/decoders are not ported. Implement a custom
`Fetcher`/`Decoder` when a target needs platform I/O or decoding. No HTTP
transport (OkHttp, Ktor, etc.) is bundled; provide a `NetworkClient`.

## Sample

The sample exercises an in-memory bitmap and a base64 PNG data URI:

```bash
./gradlew :utilities:coil:coil-sample:runDebugExecutableMacosArm64
```

Replace `MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another
desktop host.
