---
title: Paging
description: 将 Paging 3.5.3 数据流接入 Compencil Lazy 布局。
---

# Paging

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/paging-common?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/paging-common)

上方徽章显示最新发布版本，以下 `<version>` 占位符请使用该版本。

Paging 实用库将 AndroidX Paging 3.5.3 核心、Compose 风格前端、测试工具、JVM/Android Executor
变换以及旧版 Paging 2 兼容 API 移植到 Compencil。
`LazyPagingItems` 驱动 `LazyColumn`、`LazyRow` 或网格，并报告组合加载状态。

## 添加依赖

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:paging-common:<version>")
    implementation("cn.enaium.compencil:paging-compose:<version>")

    // 可选：TestPager、静态数据源和快照工具。
    implementation("cn.enaium.compencil:paging-testing:<version>")
}
```

`paging-common` 提供 `Pager`、`PagingSource`、`RemoteMediator`、transforms、加载状态，
以及 JVM/Android 旧版 Paging 2 兼容性（`DataSource`、`ItemKeyedDataSource`、
`PageKeyedDataSource`、`PositionalDataSource`、`PagedList` 和 `Logger`）。
`paging-compose` 提供 `collectAsLazyPagingItems` 和 `LazyPagingItems`。
`paging-testing` 提供 `TestPager`、静态数据源和快照工具。

JVM 和 Android 变体会为旧版 `DataSource` 映射重载解析
`androidx.arch.core:core-common`。如果构建仓库尚未配置 Google Maven，请添加
`google()`。

## 创建 Pager

```kotlin
import cn.enaium.compencil.paging.Pager
import cn.enaium.compencil.paging.PagingConfig

val pager = remember {
    Pager(
        config = PagingConfig(
            pageSize = 20,
            initialLoadSize = 40,
            prefetchDistance = 10,
            enablePlaceholders = true,
        ),
        pagingSourceFactory = { DemoPagingSource() },
    )
}
```

`Pager.flow` 是冷流。需要多个收集者或仓库切换共享已缓存快照时使用 `cachedIn(scope)`。

## 实现 PagingSource

```kotlin
class DemoPagingSource : PagingSource<Int, String>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> {
        val page = params.key ?: 0
        val items = (page * 20 until (page + 1) * 20)
            .map { index -> "第 $index 项" }

        return LoadResult.Page(
            data = items,
            prevKey = if (page == 0) null else page - 1,
            nextKey = if (items.isEmpty()) null else page + 1,
        )
    }

    override fun getRefreshKey(state: PagingState<Int, String>): Int? =
        state.anchorPosition?.let { it / 20 }
}
```

可恢复的失败应返回 `LoadResult.Error`。刷新需要恢复用户位置时实现 `getRefreshKey`。

## 收集到 Lazy 布局

```kotlin
import cn.enaium.compencil.paging.compose.collectAsLazyPagingItems
import cn.enaium.compencil.paging.compose.itemKey

@Composable
fun Feed() {
    val items = pager.flow.collectAsLazyPagingItems()

    Column {
        Text("当前呈现 ${items.itemCount} 项")
        Button(onClick = { items.refresh() }) { Text("刷新") }
        Button(onClick = { items.retry() }) { Text("重试") }

        LazyColumn {
            items(
                count = items.itemCount,
                key = items.itemKey { item -> item },
            ) { index ->
                val item = items[index]
                if (item == null) {
                    PlaceholderRow(index)
                } else {
                    Text(item)
                }
            }
        }
    }
}
```

索引访问会注册加载提示并触发预取。使用 `peek(index)` 可以查看已呈现数据而不触发加载。
`items.loadState` 暴露 refresh、prepend、append 和 source 加载状态；
根据这些值显示错误和进度。

## 实验性 API

`RemoteMediator` 和依赖它的构造重载标记为 `ExperimentalPagingApi`。使用时显式 opt-in：

```kotlin
@OptIn(ExperimentalPagingApi::class)
val pager = Pager(
    config = PagingConfig(pageSize = 20),
    remoteMediator = mediator,
    pagingSourceFactory = { DemoPagingSource() },
)
```

## 旧版 Paging 2 兼容性（JVM 与 Android）

在 JVM 和 Android 上，`paging-common` 还提供已废弃的 Paging 2 兼容接口，以及基于
Executor 的 `PagingDataTransforms` 重载（`map`、`flatMap`、`filter`、
`insertSeparators`）。旧版数据源可以通过 `PagedList` 构建，或通过
`DataSource.Factory.asPagingSourceFactory()` 适配给 `Pager`：

```kotlin
val pagedList = PagedList.Builder(dataSource, pageSize = 20)
    .setNotifyDispatcher(Dispatchers.Unconfined)
    .setFetchDispatcher(Dispatchers.IO)
    .build()

val pagingSourceFactory =
    dataSourceFactory.asPagingSourceFactory(Dispatchers.IO)
```

`DataSource.map` 和 `mapByPage` 为 Java 互操作保留
`androidx.arch.core.util.Function` 重载，同时提供 Kotlin 函数重载。核心 Paging
构件不依赖宿主 Main dispatcher：`PagedList.Builder` 的通知调度器默认使用
`Dispatchers.Unconfined`，因此需要回调在特定线程执行时，请显式传入宿主调度器或
executor。Compose 前端通过 `FrameUiDispatcher` 排空更新，SDL 宿主可安装平台
Main dispatcher。

依赖 RecyclerView 的 `paging-runtime` adapter 和 RxJava adapter 没有移植，因为
Compencil 不包含这些生态。支持的 UI 集成是 Compose 前端；旧版 Paging 2 兼容性仅在
JVM 和 Android 上提供。

## 示例

```bash
./gradlew :utilities:paging:paging-sample:runDebugExecutableMacosArm64
```

在其他桌面宿主上可将 `MacosArm64` 替换为 `MacosX64`、`LinuxX64` 或 `MingwX64`。

示例包含 500 个生成项、占位符、刷新、重试、prepend、append 和失败开关。
