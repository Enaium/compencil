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

package org.koin.core.module

import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.KoinApplication
import org.koin.core.lazyModules
import org.koin.core.module.Module

/** Groups regular and lazy modules plus an optional dispatcher for application startup. */
@KoinDslMarker
class ModuleConfiguration {

    val _modules: ArrayList<Module> = arrayListOf()
    val _lazyModules: ArrayList<LazyModule> = arrayListOf()
    var _dispatcher: CoroutineDispatcher? = null
        private set

    fun modules(vararg module: Module) = _modules.addAll(module)
    fun modules(module: List<Module>) = _modules.addAll(module)
    fun lazyModules(vararg lazyModule: LazyModule) = _lazyModules.addAll(lazyModule)
    fun lazyModules(lazyModule: List<LazyModule>) = _lazyModules.addAll(lazyModule)
    fun dispatcher(dispatcher: CoroutineDispatcher? = null) {
        _dispatcher = dispatcher
    }
}

/** Applies a [ModuleConfiguration] to this [KoinApplication]. */
@KoinApplicationDslMarker
fun KoinApplication.moduleConfiguration(config: ModuleConfiguration.() -> Unit) {
    val configuration = ModuleConfiguration().also(config)
    moduleConfiguration(configuration)
}

/** Applies a [ModuleConfiguration] to this [KoinApplication]. */
@KoinApplicationDslMarker
fun KoinApplication.moduleConfiguration(config: ModuleConfiguration) {
    modules(config._modules)
    lazyModules(config._lazyModules, config._dispatcher)
}

/** Builds a [ModuleConfiguration]. */
@KoinDslMarker
fun moduleConfiguration(config: ModuleConfiguration.() -> Unit): ModuleConfiguration =
    ModuleConfiguration().also(config)
