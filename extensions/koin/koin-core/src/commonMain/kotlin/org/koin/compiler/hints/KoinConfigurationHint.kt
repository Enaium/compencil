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

package org.koin.compiler.hints

/**
 * Marker annotation for generated hint functions.
 * Applied to functions in org.koin.compiler.hints package that encode @Configuration module information.
 *
 * These hint functions allow cross-module discovery of @Configuration modules from JARs.
 * The FIR plugin generates these hints, and the predicate-based provider can discover them.
 *
 * @param moduleClass The fully qualified name of the module class this hint represents
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class KoinConfigurationHint(val moduleClass: String)
