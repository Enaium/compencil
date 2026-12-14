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

package org.koin.plugin.module.dsl

import org.koin.core.definition.KoinDefinition
import org.koin.core.module.KoinDslMarker
import org.koin.core.module.Module
import org.koin.dsl.ScopeDSL

@KoinDslMarker
public fun <T> org.koin.core.module.Module.single(): KoinDefinition<T> { USE_KOIN_COMPILER_PLUGIN("single<T>()") }

@KoinDslMarker
public fun <T> org.koin.core.module.Module.factory(): KoinDefinition<T> { USE_KOIN_COMPILER_PLUGIN("factory<T>()") }

@KoinDslMarker
public fun <T> ScopeDSL.scoped(): KoinDefinition<T> { USE_KOIN_COMPILER_PLUGIN("ScopeDSL.scoped<T>()") }

@KoinDslMarker
public fun <T> ScopeDSL.factory(): KoinDefinition<T> { USE_KOIN_COMPILER_PLUGIN("ScopeDSL.factory<T>()") }