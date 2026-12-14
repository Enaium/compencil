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

package org.koin.ext

import org.koin.core.Koin
import org.koin.core.scope.Scope
import org.koin.mp.KoinPlatformTools
import kotlin.reflect.KMutableProperty0

inline fun <reified T> KMutableProperty0<T>.inject() {
    set(KoinPlatformTools.defaultContext().get().get())
}

inline fun <reified T> KMutableProperty0<T>.inject(koin: Koin) {
    set(koin.get())
}

inline fun <reified T> KMutableProperty0<T>.inject(scope: Scope) {
    set(scope.get())
}
