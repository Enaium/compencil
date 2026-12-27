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

package org.koin.core.module

/** A [Module] that is initialized lazily, typically by Koin's coroutine startup. */
@KoinDslMarker
class LazyModule(moduleInitializer: () -> Module) :
    Lazy<Module> by lazy(LazyThreadSafetyMode.SYNCHRONIZED, moduleInitializer) {

    /** Combines this module with [other]. */
    operator fun plus(other: LazyModule): List<LazyModule> = listOf(this, other)

    /** Combines this module with [others]. */
    operator fun plus(others: List<LazyModule>): List<LazyModule> = listOf(this) + others
}
