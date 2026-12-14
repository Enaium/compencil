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

package org.koin.core.scope

import org.koin.core.parameter.ParametersDefinition
import org.koin.core.qualifier.Qualifier

/**
 * Get a Koin instance
 * @param java class
 * @param qualifier
 * @param parameters
 *
 * @return instance of type T
 */
@JvmOverloads
fun <T : Any> Scope.get(
    clazz: Class<*>,
    qualifier: Qualifier? = null,
    parameters: ParametersDefinition? = null,
): T {
    val kClass = clazz.kotlin
    return get(kClass, qualifier, parameters)
}
