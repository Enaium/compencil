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

package cn.enaium.compencil.coil.network

import cn.enaium.compencil.coil.fetch.FetchResult
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlin.jvm.JvmField
import kotlinx.coroutines.CompletableDeferred

/** Coordinates concurrent requests for the same cache key. */
interface ConcurrentRequestStrategy {
    suspend fun apply(key: String, block: suspend () -> FetchResult): FetchResult

    companion object {
        @JvmField
        val UNCOORDINATED: ConcurrentRequestStrategy = UncoordinatedConcurrentRequestStrategy()
    }
}

private class UncoordinatedConcurrentRequestStrategy : ConcurrentRequestStrategy {
    override suspend fun apply(key: String, block: suspend () -> FetchResult): FetchResult = block()
}

/** De-duplicates concurrent requests for the same key. */
class DeDupeConcurrentRequestStrategy : ConcurrentRequestStrategy {

    private val concurrentRequests = mutableMapOf<String, CompletableDeferred<Boolean>>()
    private val lock = SynchronizedObject()

    override suspend fun apply(key: String, block: suspend () -> FetchResult): FetchResult {
        while (true) {
            var isLeader = false
            val request = synchronized(lock) {
                concurrentRequests.getOrPut(key) {
                    isLeader = true
                    CompletableDeferred()
                }
            }
            if (!isLeader) {
                if (request.await()) return block()
                continue
            }

            var succeeded = false
            try {
                return block().also { succeeded = true }
            } finally {
                synchronized(lock) { concurrentRequests -= key }
                request.complete(succeeded)
            }
        }
    }
}
