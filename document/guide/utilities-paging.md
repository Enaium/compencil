---
title: Paging
description: Stream Paging 3.5.3 data into Compencil Lazy layouts.
---

# Paging

[![Maven Central](https://img.shields.io/maven-central/v/cn.enaium.compencil/paging-common?label=Maven%20Central)](https://central.sonatype.com/artifact/cn.enaium.compencil/paging-common)

The badge above shows the latest published version for the `<version>`
placeholders below.

The Paging utility ports AndroidX Paging 3.5.3 core, its Compose-style front
end, and testing helpers to Compencil. `LazyPagingItems` drives a
`LazyColumn`, `LazyRow`, or grid and reports combined load states.

## Add the dependencies

```kotlin
commonMain.dependencies {
    implementation("cn.enaium.compencil:paging-common:<version>")
    implementation("cn.enaium.compencil:paging-compose:<version>")

    // Optional: TestPager, static sources, and snapshot helpers.
    implementation("cn.enaium.compencil:paging-testing:<version>")
}
```

`paging-common` provides `Pager`, `PagingSource`, `RemoteMediator`, transforms,
and load states. `paging-compose` provides `collectAsLazyPagingItems` and
`LazyPagingItems`. `paging-testing` provides `TestPager`, static sources, and
snapshot utilities.

## Create a Pager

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

`Pager.flow` is cold. Use `cachedIn(scope)` when multiple collectors or
repository transitions must share a cached snapshot.

## Implement a PagingSource

```kotlin
class DemoPagingSource : PagingSource<Int, String>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> {
        val page = params.key ?: 0
        val items = (page * 20 until (page + 1) * 20)
            .map { index -> "Item $index" }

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

Return `LoadResult.Error` for recoverable failures. Implement `getRefreshKey`
when refresh should restore the user's position.

## Collect into a Lazy layout

```kotlin
import cn.enaium.compencil.paging.compose.collectAsLazyPagingItems
import cn.enaium.compencil.paging.compose.itemKey

@Composable
fun Feed() {
    val items = pager.flow.collectAsLazyPagingItems()

    Column {
        Text("Presented ${items.itemCount} items")
        Button(onClick = { items.refresh() }) { Text("Refresh") }
        Button(onClick = { items.retry() }) { Text("Retry") }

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

Index access registers a load hint and triggers prefetch. Use `peek(index)` to
inspect presented data without requesting a load. `items.loadState` exposes
refresh, prepend, append, and source load states; show errors and progress from
those values.

## Experimental APIs

`RemoteMediator` and constructor overloads that depend on it are marked
`ExperimentalPagingApi`. Opt in explicitly when using those overloads:

```kotlin
@OptIn(ExperimentalPagingApi::class)
val pager = Pager(
    config = PagingConfig(pageSize = 20),
    remoteMediator = mediator,
    pagingSourceFactory = { DemoPagingSource() },
)
```

RecyclerView, RxJava, and legacy Paging 2 adapters are intentionally omitted.
The Compose front end is the supported UI integration.

## Sample

```bash
./gradlew :utilities:paging:paging-sample:runDebugExecutableMacosArm64
```

Replace `MacosArm64` with `MacosX64`, `LinuxX64`, or `MingwX64` for another
desktop host.

The sample includes 500 generated items, placeholders, refresh, retry, prepend,
append, and a failure toggle.
