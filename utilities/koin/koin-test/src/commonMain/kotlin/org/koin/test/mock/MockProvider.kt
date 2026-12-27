/*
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

package org.koin.test.mock

import kotlin.reflect.KClass

object MockProvider {
    private var _provider: Provider<*>? = null
    val provider: Provider<*>
        get() {
            return _provider
                ?: error("Missing MockProvider. Please use MockProvider.register() to register a new mock provider")
        }

    fun register(provider: Provider<*>) {
        _provider = provider
    }

    inline fun <reified T : Any> makeMock(): T {
        return provider.invoke(T::class) as T
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> makeMock(kClass: KClass<T>): T {
        return provider.invoke(kClass) as T
    }
}

typealias Provider<T> = (KClass<T>) -> T
