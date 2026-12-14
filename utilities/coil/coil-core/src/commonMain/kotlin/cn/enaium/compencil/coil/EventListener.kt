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

package cn.enaium.compencil.coil

import cn.enaium.compencil.coil.request.ErrorResult
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.ImageResult
import cn.enaium.compencil.coil.request.SuccessResult

/** Receives image loader lifecycle events. */
interface EventListener {

    fun onStart(request: ImageRequest) = Unit

    fun onSuccess(request: ImageRequest, result: SuccessResult) = Unit

    fun onError(request: ImageRequest, result: ErrorResult) = Unit

    fun onCancel(request: ImageRequest) = Unit

    fun interface Factory {
        fun create(request: ImageRequest): EventListener
    }
}
