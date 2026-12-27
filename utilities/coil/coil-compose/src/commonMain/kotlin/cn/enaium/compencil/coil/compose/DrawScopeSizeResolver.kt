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

import cn.enaium.compencil.geometry.Size
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Size as CoilSize
import cn.enaium.compencil.coil.size.SizeResolver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.transformLatest

/** Create and remember a [DrawScopeSizeResolver]. */
@Composable
fun rememberDrawScopeSizeResolver(): DrawScopeSizeResolver = remember { DrawScopeSizeResolver() }

/** Create a [DrawScopeSizeResolver]. */
fun DrawScopeSizeResolver(): DrawScopeSizeResolver = RealDrawScopeSizeResolver()

/** A size resolver that obtains its size from the draw scope. */
interface DrawScopeSizeResolver : SizeResolver {
    fun connect(sizes: Flow<Size>)
}

private class RealDrawScopeSizeResolver : DrawScopeSizeResolver {

    private val latestSize = MutableSharedFlow<Flow<Size>>(
        replay = 1,
        onBufferOverflow = DROP_OLDEST,
    )

    override fun connect(sizes: Flow<Size>) {
        latestSize.tryEmit(sizes)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun size(): CoilSize =
        latestSize
            .transformLatest { emitAll(it) }
            .mapNotNull { size ->
                if (size.width <= 0f || size.height <= 0f) {
                    null
                } else {
                    CoilSize(
                        Dimension(size.width.toInt()),
                        Dimension(size.height.toInt()),
                    )
                }
            }
            .first()
}
