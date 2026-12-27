---
title: Coil
description: 使用 Coil 3.7 请求管线和 AsyncImage 加载图片。
---

# Coil

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/coil?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/coil)

上方徽章显示最新发布版本，以下 `<version>` 占位符请使用该版本。

Coil 实用库移植了 Coil 3.7 的图片请求管线、缓存、fetcher、decoder 和 Compose 集成。
公开 API 使用 `cn.enaium.compencil.coil` 包族。

## 添加依赖

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:coil:<version>")
    implementation("cn.enaium.compencil:coil-compose:<version>")

    // 可选：网络与 HTTP Cache-Control 支持。
    implementation("cn.enaium.compencil:coil-network-core:<version>")
    implementation("cn.enaium.compencil:coil-network-cache-control:<version>")
}
```

构件说明：

- `coil-core`：请求管线、缓存、fetcher 和 decoder。
- `coil`：单例 `ImageLoader` 和平台上下文辅助类。
- `coil-compose`：`AsyncImage`、`SubcomposeAsyncImage`、`AsyncImagePainter` 及 Compose 辅助 API。
- `coil-network-core`：`NetworkClient`、`NetworkFetcher` 和 HTTP 请求类型。库不内置 HTTP 客户端，需要应用提供。
- `coil-network-cache-control`：HTTP `Cache-Control` 缓存策略支持。

## 配置 ImageLoader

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

`NetworkClient` 是一个小型协程接口：

```kotlin
class AppNetworkClient : NetworkClient {
    override suspend fun <T> executeRequest(
        request: NetworkRequest,
        block: suspend (NetworkResponse) -> T,
    ): T {
        // 将 NetworkRequest 转为 Ktor/OkHttp/URLSession 请求。
        // 返回 block(response)，其中包含状态码、响应头和响应体。
    }
}
```

`AsyncImage` 的单例重载使用 `SingletonImageLoader` 和 `LocalPlatformContext`。
应用需要自定义 loader 时传入 `imageLoader = loader`。

自定义 fetcher 可以在 `SourceFetchResult` 或 `ImageFetchResult` 上设置 `diskCacheKey`。
`NetworkFetcher` 和图片加载器会将该 key 传递到 `SuccessResult`，确保网络 fetcher 和自定义 fetcher 的磁盘缓存元数据一致。

## 请求、事件与变换

`ImageRequest.Builder` 支持尺寸/尺寸解析器、缩放和精度、缓存策略、
placeholder/error/fallback 工厂、`placeholderMemoryCacheKey`、类型安全 extras、
自定义 fetcher/decoder 工厂，以及独立的拦截器、fetcher 和 decoder 协程上下文。
附加数据使用 `Extras.Key<T>`：

```kotlin
val request = ImageRequest.Builder(context)
    .data(imageUrl)
    .size(512, 512)
    .placeholderMemoryCacheKey(previousCacheKey)
    .fetcherCoroutineContext(Dispatchers.IO)
    .extra(MyKey, true)
    .build()
```

`Extras` 将原始值与 `Key.default` 分开保存，`getExtra` 负责读取默认值。`Uri`
提供解析（`toUri`、`Uri.parse`）、构建器以及 `pathSegments`/`filePath` 辅助属性。
`DecodeUtils` 提供采样尺寸和尺寸倍率计算。

自定义变换继承 `Transformation`，提供稳定的 `cacheKey` 和
`suspend transform(ImageBitmap, Size)`，再通过 `ImageRequest.Builder.transformations(...)`
添加。`EventListener`（通过 `ImageLoader.Builder.eventListener` 或
`eventListenerFactory` 安装）观察尺寸解析、map、key、fetch、decode、transform
和完成回调；默认使用 `EventListener.Factory.NONE`。`BlackholeDecoder` 可用于
基准测试或占位解码。

## Compose 图片 API

`coil-compose` 提供：

- 可显式传入 `ImageLoader` 或使用单例 loader 的 `AsyncImage`。
- 支持可选 `loading`、`success`、`error` 插槽，或在
  `SubcomposeAsyncImageScope` 中自定义内容的 `SubcomposeAsyncImage`；
  `SubcomposeAsyncImageContent()` 绘制作用域中的 painter。子组合比
  `AsyncImage` 慢，请避免在高频 lazy 列表中使用。
- 支持 placeholder/error/fallback 回调或 `transform`/`onState` 的
  `rememberAsyncImagePainter`；`AsyncImagePainter` 暴露 `input` 和 `state`
  `StateFlow` 以及 `restart()`。
- 用于静态图片的 `ImagePainter` 和 `Image.asPainter(context)`。
- 按布局约束解析尺寸的 `rememberConstraintsSizeResolver`，以及按绘制阶段解析
  尺寸的 `DrawScopeSizeResolver()`/`rememberDrawScopeSizeResolver()`。
- `LocalAsyncImageModelEqualityDelegate`（`Default` 比较影响加载的请求字段，
  `AllProperties` 使用完整相等性）以及用于自定义预览状态的
  `LocalAsyncImagePreviewHandler`/`AsyncImagePreviewHandler`。
- Compose 请求 extras：`ImageRequest.Builder` 和 `ImageLoader.Builder` 上的
  `useExistingImageAsPlaceholder(true)` 与 `preferEndFirstIntrinsicSize(true)`。

## 渲染图片

```kotlin
import cn.enaium.compencil.coil.compose.AsyncImage
import cn.enaium.compencil.ui.ContentScale

AsyncImage(
    model = imageUrlOrBitmap,
    contentDescription = "封面图片",
    imageLoader = loader,
    modifier = Modifier.fillMaxWidth().height(240.dp),
    contentScale = ContentScale.Crop,
    onLoading = { status = "加载中" },
    onSuccess = { status = "已加载 ${it.result.image.width} x ${it.result.image.height}" },
    onError = { status = it.result.throwable.message ?: "错误" },
)
```

model 可以是 `ImageRequest`、`ImageBitmap`、`ByteArray`、data URI，或任何已配置 fetcher 支持的类型。
需要为单次请求设置尺寸、缓存策略或 HTTP 选项时使用 `ImageRequest.Builder`。

## 平台说明

磁盘缓存使用 `kotlinx-io`，支持 JVM、Android、Kotlin/Native 和 Node.js。
浏览器 JavaScript 和 Wasm 目标不提供同步文件系统，因此刻意标记为不支持磁盘缓存。
`wasmWasi`、`tvosX64` 和 `watchosArm32` 可以在没有默认光栅 decoder 的情况下编译；
这些目标需要图片解码时请提供自定义 decoder。

Compencil 适配说明：`ImageSource` 在内存中保存编码字节，而不是使用 Okio
`Source`；变换和 `EventListener` 使用 `ImageBitmap`；磁盘路径是 `String`；
网络请求/响应体暴露 `suspend bytes(): ByteArray`，而不是 Okio sink/source。
未移植 Skia `SkiaImageDecoder`、Okio `FileSystem`/`PathMapper`/`FileUriFetcher`
以及平台专用 fetcher/decoder；目标需要平台 I/O 或解码时请实现自定义
`Fetcher`/`Decoder`。库不内置 HTTP 传输（OkHttp、Ktor 等），请提供
`NetworkClient`。

## 示例

示例交替加载内存位图和 base64 PNG data URI：

```bash
./gradlew :utilities:coil:coil-sample:runDebugExecutableMacosArm64
```

在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`。
