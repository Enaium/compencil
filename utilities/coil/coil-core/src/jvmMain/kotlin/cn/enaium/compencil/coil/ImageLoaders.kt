/*
 * Copyright © 2026 Coil Contributors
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

@file:JvmName("ImageLoaders")

package cn.enaium.compencil.coil

import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import kotlinx.coroutines.runBlocking

/** Execute [request] and block the current thread until it completes. */
fun ImageLoader.executeBlocking(request: ImageRequest): ImageResult = runBlocking { execute(request) }
