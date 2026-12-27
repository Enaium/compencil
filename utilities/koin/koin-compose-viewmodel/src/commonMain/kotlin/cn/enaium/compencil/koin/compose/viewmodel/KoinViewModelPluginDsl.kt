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

package cn.enaium.compencil.koin.compose.viewmodel

import cn.enaium.compencil.lifecycle.viewmodel.ViewModel
import org.koin.core.definition.Definition
import org.koin.core.definition.Kind
import org.koin.core.definition.KoinDefinition
import org.koin.core.module.Module
import org.koin.core.qualifier.Qualifier
import org.koin.dsl.ScopeDSL
import org.koin.plugin.module.dsl.bind
import org.koin.plugin.module.dsl.createDefinition
import kotlin.reflect.KClass

/** Builds a ViewModel definition with an explicit [kclass]. */
fun <T : ViewModel> Module.buildViewModel(
    kclass: KClass<T>,
    qualifier: Qualifier? = null,
    definition: Definition<T>,
): KoinDefinition<T> =
    createDefinition(
        kclass = kclass,
        definition = definition,
        qualifier = qualifier,
        factoryKind = Kind.Factory,
        module = this,
    ).bind(ViewModel::class) as KoinDefinition<T>

/** Builds a scoped ViewModel definition with an explicit [kclass]. */
fun <T : ViewModel> ScopeDSL.buildViewModel(
    kclass: KClass<T>,
    qualifier: Qualifier? = null,
    definition: Definition<T>,
): KoinDefinition<T> =
    createDefinition(
        kclass = kclass,
        definition = definition,
        qualifier = qualifier,
        scopeQualifier = scopeQualifier,
        factoryKind = Kind.Factory,
        module = module,
    ).bind(ViewModel::class) as KoinDefinition<T>
