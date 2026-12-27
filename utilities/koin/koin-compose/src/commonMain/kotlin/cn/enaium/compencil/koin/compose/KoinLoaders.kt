/*
 * Copyright 2017-present the original author or authors.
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

package cn.enaium.compencil.koin.compose

import cn.enaium.compencil.runtime.RememberObserver
import org.koin.core.Koin
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.mp.KoinPlatform

/**
 * Owns a Koin application for the lifetime of a composition.
 *
 * If an application is already installed globally, the existing instance is
 * attached instead of replacing it. Applications started by this loader are
 * stopped when the composition leaves.
 */
class CompositionKoinApplicationLoader(
    val koinApplication: KoinApplication? = null,
) : RememberObserver {

    var koin: Koin? = null

    private var startedHere = false

    init {
        start()
    }

    override fun onAbandoned() {
        stop()
    }

    override fun onForgotten() {
        if (startedHere) {
            stop()
        } else {
            koin = null
        }
    }

    override fun onRemembered() {
        val current = koin
        if (current == null || KoinPlatform.getKoinOrNull() !== current) {
            start()
        }
    }

    private fun start() {
        val existing = KoinPlatform.getKoinOrNull()
        if (existing == null && koinApplication != null) {
            try {
                koin = startKoin(koinApplication).koin
                startedHere = true
            } catch (cause: Exception) {
                error("Can't start Koin from Compose context - $cause")
            }
        } else if (existing != null) {
            koin = existing
            startedHere = false
        } else {
            error("Can't start Koin context, no koinApplication argument found nor existing context")
        }
    }

    private fun stop() {
        val current = koin
        if (startedHere && current != null && KoinPlatform.getKoinOrNull() === current) {
            stopKoin()
        }
        startedHere = false
        koin = null
    }
}

/** Closes a composition-owned Koin application when forgotten or abandoned. */
internal class RememberedKoinApplication(
    val application: KoinApplication,
) : RememberObserver {

    private var closed = false

    override fun onRemembered() = Unit

    override fun onForgotten() = close()

    override fun onAbandoned() = close()

    private fun close() {
        if (!closed) {
            closed = true
            application.close()
        }
    }
}

/**
 * Loads [modules] into [koin] and optionally unloads them when forgotten or abandoned.
 */
class CompositionKoinModuleLoader(
    val modules: List<Module>,
    val koin: Koin,
    unloadOnForgotten: Boolean,
    unloadOnAbandoned: Boolean,
) : RememberObserver {

    private var forgottenUnload = unloadOnForgotten
    private var abandonedUnload = unloadOnAbandoned

    val unloadOnForgotten: Boolean get() = forgottenUnload
    val unloadOnAbandoned: Boolean get() = abandonedUnload

    init {
        koin.loadModules(modules)
    }

    override fun onRemembered() = Unit

    override fun onForgotten() {
        if (unloadOnForgotten) {
            unloadModules()
        }
    }

    override fun onAbandoned() {
        if (unloadOnAbandoned) {
            unloadModules()
        }
    }

    internal fun updateUnloadPolicy(
        unloadOnForgotten: Boolean,
        unloadOnAbandoned: Boolean,
    ) {
        forgottenUnload = unloadOnForgotten
        abandonedUnload = unloadOnAbandoned
    }

    private fun unloadModules() {
        koin.unloadModules(modules)
    }
}

/** Closes a non-root [scope] when it leaves the composition. */
class CompositionKoinScopeLoader(
    val scope: Scope,
) : RememberObserver {

    override fun onRemembered() = Unit

    override fun onForgotten() {
        close()
    }

    override fun onAbandoned() {
        close()
    }

    private fun close() {
        if (!scope.isRoot && !scope.closed) {
            scope.close()
        }
    }
}
