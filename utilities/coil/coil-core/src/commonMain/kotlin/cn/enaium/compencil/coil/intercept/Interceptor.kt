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

package cn.enaium.compencil.coil.intercept

import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.size.Size

/** Intercepts an image request before the engine handles it. */
fun interface Interceptor {

    suspend fun intercept(chain: Chain): ImageResult

    interface Chain {
        val request: ImageRequest

        val size: Size

        /** Copy this chain with a replacement request. */
        fun withRequest(request: ImageRequest): Chain

        /** Copy this chain with a replacement size. */
        fun withSize(size: Size): Chain

        /** Continue executing the chain. */
        suspend fun proceed(): ImageResult

        /** Continue executing the chain with a replacement request. */
        suspend fun proceed(request: ImageRequest): ImageResult = withRequest(request).proceed()
    }
}
