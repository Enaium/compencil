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

package coil3.intercept

import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.size.Size

/** Intercepts an image request before the engine handles it. */
fun interface Interceptor {

    suspend fun intercept(chain: Chain): ImageResult

    interface Chain {
        val request: ImageRequest

        val size: Size

        suspend fun proceed(request: ImageRequest): ImageResult
    }
}
