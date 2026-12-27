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

package org.koin.core.coroutine

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import org.koin.core.Koin
import org.koin.core.extension.KoinExtension
import org.koin.core.logger.Logger
import org.koin.mp.KoinPlatformCoroutinesTools
import org.koin.mp.KoinPlatformTools
import org.koin.mp.Lockable
import kotlin.coroutines.CoroutineContext

/** Coroutine engine that owns Koin's asynchronous lazy-module startup jobs. */
class KoinCoroutinesEngine(coroutineDispatcher: CoroutineDispatcher? = null) :
    CoroutineScope, KoinExtension, Lockable() {

    private val dispatcher: CoroutineDispatcher =
        coroutineDispatcher ?: KoinPlatformCoroutinesTools.defaultCoroutineDispatcher()
    private val supervisorJob = SupervisorJob()
    override val coroutineContext: CoroutineContext = supervisorJob + dispatcher

    internal val startJobs = arrayListOf<Deferred<*>>()

    private var _koin: Koin? = null
    private fun getKoin(): Koin = _koin ?: error("No Koin instance is registered for plugin $this")
    private fun getLogger(): Logger = getKoin().logger

    override fun onRegister(koin: Koin) {
        _koin = koin
        koin.logger.debug("$TAG - init ($dispatcher)")
    }

    /** Schedules a startup job on this engine. */
    fun <T> launchStartJob(block: suspend CoroutineScope.() -> T) {
        val job = async { block() }
        KoinPlatformTools.synchronized(this) {
            startJobs.add(job)
        }
    }

    /** Awaits and clears all scheduled startup jobs. */
    suspend fun awaitAllStartJobs() {
        getLogger().debug("$TAG - await All Start Jobs ...")
        val jobs = KoinPlatformTools.synchronized(this) {
            startJobs.toList().also { startJobs.clear() }
        }
        jobs.awaitAll()
    }

    override fun onClose() {
        getLogger().debug("$TAG - onClose $this")
        cancel("KoinCoroutinesEngine shutdown")
    }

    companion object {
        const val TAG = "[CoroutinesEngine]"
        const val EXTENSION_NAME = "coroutine-engine"
    }
}
