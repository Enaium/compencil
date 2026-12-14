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

@file:OptIn(KoinInternalApi::class, KoinInternalApi::class)

package org.koin.core.module

import org.koin.core.annotation.KoinInternalApi
import org.koin.core.definition.BeanDefinition
import org.koin.core.definition.Definition
import org.koin.core.definition.Kind
import org.koin.core.definition.KoinDefinition
import org.koin.core.instance.FactoryInstanceFactory
import org.koin.core.instance.SingleInstanceFactory
import org.koin.core.qualifier.Qualifier
import org.koin.core.registry.ScopeRegistry
import kotlin.reflect.KClass

/**
 * Module extension for Native to allow use of Module API without inlined KClass Type
 *
 * @author Arnaud Giuliani
 */

internal fun <T : Any> Module.createDefinition(
    kind: Kind = Kind.Singleton,
    kClass: KClass<T>,
    qualifier: Qualifier? = null,
    definition: Definition<T>,
    secondaryTypes: List<KClass<*>> = emptyList(),
    scopeQualifier: Qualifier = ScopeRegistry.rootScopeQualifier,
): BeanDefinition<T> {
    return BeanDefinition(
        scopeQualifier,
        kClass,
        qualifier,
        definition,
        kind,
        secondaryTypes = secondaryTypes,
    )
}

/**
 * Create a factory
 */
fun <T : Any> Module.factory(
    kClass: KClass<T>,
    qualifier: Qualifier? = null,
    definition: Definition<T>,
    scopeQualifier: Qualifier = ScopeRegistry.rootScopeQualifier,
): KoinDefinition<T> {
    val def = createDefinition(Kind.Factory, kClass, qualifier, definition, scopeQualifier = scopeQualifier)
    val factory = FactoryInstanceFactory(def)
    indexPrimaryType(factory)
    return KoinDefinition(this, factory)
}

/**
 * Create a Single
 */
fun <T : Any> Module.single(
    kClass: KClass<T>,
    qualifier: Qualifier? = null,
    definition: Definition<T>,
    createdAtStart: Boolean = false,
    scopeQualifier: Qualifier = ScopeRegistry.rootScopeQualifier,
): KoinDefinition<T> {
    val def = createDefinition(Kind.Singleton, kClass, qualifier, definition, scopeQualifier = scopeQualifier)
    val factory = SingleInstanceFactory(def)
    indexPrimaryType(factory)
    if (createdAtStart) {
        prepareForCreationAtStart(factory)
    }
    return KoinDefinition(this, factory)
}
