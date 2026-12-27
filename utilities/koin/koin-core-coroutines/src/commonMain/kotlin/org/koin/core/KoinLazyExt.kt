/*
 * Copyright © 2017-Present the original author or authors.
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

@file:OptIn(org.koin.core.annotation.KoinInternalApi::class)

package org.koin.core

import org.koin.core.extension.coroutinesEngine

/** Waits for all lazy module startup jobs to finish. */
suspend fun Koin.awaitAllStartJobs() {
    coroutinesEngine.awaitAllStartJobs()
}

/** Waits for lazy startup jobs and invokes [block] with this Koin instance. */
suspend fun Koin.onKoinStarted(block: suspend (Koin) -> Unit) {
    awaitAllStartJobs()
    block(this)
}

/** Returns true when every lazy startup job has completed. */
fun Koin.isAllStartedJobsDone(): Boolean =
    coroutinesEngine.startJobs.none { it.isActive }
