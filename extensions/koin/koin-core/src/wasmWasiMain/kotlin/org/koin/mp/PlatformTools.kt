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

package org.koin.mp

import org.koin.core.context.GlobalContext
import org.koin.core.context.KoinContext
import org.koin.core.logger.Level
import org.koin.core.logger.Logger
import org.koin.core.logger.PrintLogger
import kotlin.reflect.KClass
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

actual object KoinPlatformTools {
    actual fun getStackTrace(e: Exception): String = e.toString()
    actual fun getClassName(kClass: KClass<*>): String =
        kClass.simpleName ?: getKClassDefaultName(kClass)
    actual fun getClassFullNameOrNull(kClass: KClass<*>): String? =
        kClass.qualifiedName ?: kClass.simpleName
    actual fun defaultLazyMode(): LazyThreadSafetyMode = LazyThreadSafetyMode.NONE
    actual fun defaultLogger(level: Level): Logger = PrintLogger(level)
    actual fun defaultContext(): KoinContext = GlobalContext
    actual fun <R> synchronized(lock: Lockable, block: () -> R): R = block()
    actual fun <K, V> safeHashMap(): MutableMap<K, V> = mutableMapOf()
    actual fun <K> safeSet(): MutableSet<K> = mutableSetOf()
}

@OptIn(ExperimentalUuidApi::class)
actual fun KoinPlatformTools.generateId(): String = Uuid.random().toString()
