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
@file:JvmName("KoinWaitExtKt")
@file:JvmMultifileClass

package org.koin.core

import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.mp.KoinPlatformCoroutinesTools

/** Blocks until all Koin lazy-module startup jobs finish. */
fun Koin.waitAllStartJobs(dispatcher: CoroutineDispatcher = Dispatchers.Default) {
    KoinPlatformCoroutinesTools.runBlocking(dispatcher) {
        awaitAllStartJobs()
    }
}
