/*
 * Copyright 2020 The Android Open Source Project
 * Copyright 2026 Enaium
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

package cn.enaium.compencil.paging.sample

import cn.enaium.compencil.paging.LoadState
import cn.enaium.compencil.paging.Pager
import cn.enaium.compencil.paging.PagingConfig
import cn.enaium.compencil.paging.PagingSource
import cn.enaium.compencil.paging.PagingState
import cn.enaium.compencil.paging.compose.collectAsLazyPagingItems
import cn.enaium.compencil.paging.compose.itemKey
import cn.enaium.compencil.foundation.LazyColumn
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.material3.Button
import cn.enaium.compencil.material3.Card
import cn.enaium.compencil.material3.CircularProgressIndicator
import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.material3.OutlinedButton
import cn.enaium.compencil.material3.Scaffold
import cn.enaium.compencil.material3.Surface
import cn.enaium.compencil.material3.TopAppBar
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.Column
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.fillMaxSize
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.height
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.weight

private const val PAGE_SIZE = 20
private const val INITIAL_LOAD_SIZE = 40
private const val TOTAL_ITEMS = 500

/** Runnable demonstration of Paging 3 with a Compencil LazyColumn. */
@Composable
fun PagingSample() {
    MaterialTheme(lightColorScheme()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            PagingContent()
        }
    }
}

@Composable
private fun PagingContent() {
    val placeholders = rememberSaveable { mutableStateOf(true) }
    val failAppends = rememberSaveable { mutableStateOf(false) }

    val pager = remember(placeholders.value, failAppends.value) {
        Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                initialLoadSize = INITIAL_LOAD_SIZE,
                prefetchDistance = PAGE_SIZE / 2,
                enablePlaceholders = placeholders.value,
            ),
            pagingSourceFactory = { DemoPagingSource(failAppends = failAppends.value) },
        )
    }
    val items = pager.flow.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Compencil Paging") })
        },
    ) { _ ->
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = VerticalArrangement.spacedBy(12.dp),
            ) {
                Text(
                    "AndroidX Paging 3 + LazyColumn",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    "Loads ${TOTAL_ITEMS} generated items. Placeholders, refresh, retry, " +
                        "prepend and append states are driven by PagingDataPresenter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { items.refresh() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Refresh")
                    }
                    OutlinedButton(
                        onClick = { items.retry() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Retry")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = HorizontalArrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { placeholders.value = !placeholders.value },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (placeholders.value) "Placeholders on" else "Placeholders off")
                    }
                    OutlinedButton(
                        onClick = { failAppends.value = !failAppends.value },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (failAppends.value) "Appends fail" else "Fail appends")
                    }
                }
                Text(
                    "Presented ${items.itemCount} items · refresh " +
                        "${items.loadState.refresh.describe()} · append " +
                        items.loadState.append.describe(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val refresh = items.loadState.refresh
            val append = items.loadState.append
            when {
                refresh is LoadState.Error -> PagingError("Refresh failed", refresh.error, items::retry)
                append is LoadState.Error -> PagingError("Append failed", append.error, items::retry)
                refresh is LoadState.Loading -> PagingStatus("Refreshing…", loading = true)
                append is LoadState.Loading -> PagingStatus("Loading more items…", loading = true)
                items.itemCount == 0 -> PagingStatus("No items loaded.")
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = VerticalArrangement.spacedBy(8.dp),
            ) {
                items(
                    count = items.itemCount,
                    key = items.itemKey { item -> item },
                ) { index ->
                    val item = items[index]
                    if (item == null) {
                        PlaceholderItem(index)
                    } else {
                        ItemRow(index, item)
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(index: Int, value: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        ) {
            Text(
                "#$index",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "Generated item $value",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun PlaceholderItem(index: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
        ) {
            Text("#$index", style = MaterialTheme.typography.labelMedium)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = VerticalArrangement.spacedBy(6.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {}
                Surface(
                    modifier = Modifier.fillMaxWidth(0.6f).height(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {}
            }
        }
    }
}

@Composable
private fun PagingStatus(message: String, loading: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = HorizontalArrangement.spacedBy(12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.height(20.dp))
        }
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PagingError(title: String, error: Throwable, retry: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = VerticalArrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                error.message ?: error::class.simpleName.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Button(onClick = retry) {
                Text("Retry")
            }
        }
    }
}

private fun LoadState.describe(): String = when (this) {
    is LoadState.Loading -> "loading"
    is LoadState.Error -> "error"
    is LoadState.NotLoading -> if (endOfPaginationReached) "complete" else "idle"
}

internal class DemoPagingSource(
    private val failAppends: Boolean,
) : PagingSource<Int, Int>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> {
        if (params is LoadParams.Append && failAppends) {
            return LoadResult.Error(IllegalStateException("Append failed by the sample toggle"))
        }
        val start = when (params) {
            is LoadParams.Refresh -> params.key ?: 0
            is LoadParams.Append -> params.key
            is LoadParams.Prepend -> (params.key - params.loadSize + 1).coerceAtLeast(0)
        }.coerceIn(0, TOTAL_ITEMS)
        val end = when (params) {
            is LoadParams.Prepend -> (params.key + 1).coerceAtMost(TOTAL_ITEMS)
            else -> (start + params.loadSize).coerceAtMost(TOTAL_ITEMS)
        }
        return LoadResult.Page(
            data = (start until end).map { it + 1 },
            prevKey = if (start <= 0) null else start - 1,
            nextKey = if (end >= TOTAL_ITEMS) null else end,
            itemsBefore = start,
            itemsAfter = TOTAL_ITEMS - end,
        )
    }

    override fun getRefreshKey(state: PagingState<Int, Int>): Int? {
        val loadedOffset = if (state.config.enablePlaceholders) {
            0
        } else {
            state.pages.firstOrNull()?.itemsBefore ?: 0
        }
        return state.anchorPosition?.let { position ->
            (position + loadedOffset - state.config.initialLoadSize / 2).coerceAtLeast(0)
        }
    }
}
