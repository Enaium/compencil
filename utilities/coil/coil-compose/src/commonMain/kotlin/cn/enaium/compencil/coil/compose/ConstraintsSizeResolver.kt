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

import cn.enaium.compencil.ui.Constraints
import cn.enaium.compencil.ui.LayoutModifier
import cn.enaium.compencil.ui.Measurable
import cn.enaium.compencil.ui.MeasureResult
import cn.enaium.compencil.ui.MeasureScope
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.coil.size.Dimension
import cn.enaium.compencil.coil.size.Size
import cn.enaium.compencil.coil.size.SizeResolver
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.suspendCancellableCoroutine

/** Create and remember a [ConstraintsSizeResolver]. */
@Composable
fun rememberConstraintsSizeResolver(): ConstraintsSizeResolver = remember { ConstraintsSizeResolver() }

/** Resolves an image size from the constraints of the surrounding layout. */
class ConstraintsSizeResolver : SizeResolver, LayoutModifier {

    private val lock = SynchronizedObject()
    private var latestConstraints = Constraints(maxWidth = 0, maxHeight = 0)
    private val continuations = mutableListOf<Continuation<Unit>>()

    override suspend fun size(): Size {
        suspendCancellableCoroutine { continuation ->
            val current = synchronized(lock) {
                if (latestConstraints.isZero) {
                    continuations += continuation
                    continuation.invokeOnCancellation {
                        synchronized(lock) { continuations.remove(continuation) }
                    }
                    null
                } else {
                    latestConstraints
                }
            }
            if (current != null) continuation.resume(Unit)
        }
        return synchronized(lock) { latestConstraints.toCoilSize() }
    }

    override fun measure(
        scope: MeasureScope,
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        setConstraints(constraints)
        val placeable = measurable.measure(constraints)
        return scope.layout(placeable.width, placeable.height) { x, y -> placeable.place(x, y) }
    }

    /** Update the latest constraints and wake pending size requests. */
    fun setConstraints(constraints: Constraints) {
        val pending = synchronized(lock) {
            latestConstraints = constraints
            if (constraints.isZero) {
                emptyList()
            } else {
                continuations.toList().also { continuations.clear() }
            }
        }
        pending.forEach { it.resume(Unit) }
    }
}

private fun Constraints.toCoilSize(): Size = Size(
    width = if (maxWidth == Int.MAX_VALUE) Dimension.Undefined else Dimension(maxWidth),
    height = if (maxHeight == Int.MAX_VALUE) Dimension.Undefined else Dimension(maxHeight),
)
