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

package cn.enaium.compencil.coil.network

import cn.enaium.compencil.coil.Extras
import cn.enaium.compencil.coil.getExtra
import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.Options

/** Set the HTTP method for network operations performed by this request. */
fun ImageRequest.Builder.httpMethod(method: String) = apply {
    extra(Extras.Key.Companion.httpMethod, method.uppercase())
}

val ImageRequest.httpMethod: String get() = getExtra(Extras.Key.Companion.httpMethod)

val Options.httpMethod: String get() = getExtra(Extras.Key.Companion.httpMethod)

/** Set HTTP headers for network operations performed by this request. */
fun ImageRequest.Builder.httpHeaders(headers: NetworkHeaders) = apply {
    extra(Extras.Key.Companion.httpHeaders, headers)
}

val ImageRequest.httpHeaders: NetworkHeaders get() = getExtra(Extras.Key.Companion.httpHeaders)

val Options.httpHeaders: NetworkHeaders get() = getExtra(Extras.Key.Companion.httpHeaders)

/** Set an optional HTTP request body. */
fun ImageRequest.Builder.httpBody(body: NetworkRequestBody) = apply {
    extra(Extras.Key.Companion.httpBody, body)
}

val ImageRequest.httpBody: NetworkRequestBody? get() = getExtra(Extras.Key.Companion.httpBody)

val Options.httpBody: NetworkRequestBody? get() = getExtra(Extras.Key.Companion.httpBody)

val Extras.Key.Companion.httpMethod: Extras.Key<String>
    get() = HTTP_METHOD_KEY

val Extras.Key.Companion.httpHeaders: Extras.Key<NetworkHeaders>
    get() = HTTP_HEADERS_KEY

val Extras.Key.Companion.httpBody: Extras.Key<NetworkRequestBody?>
    get() = HTTP_BODY_KEY

private val HTTP_METHOD_KEY = Extras.Key("GET")
private val HTTP_HEADERS_KEY = Extras.Key(NetworkHeaders.EMPTY)
private val HTTP_BODY_KEY = Extras.Key<NetworkRequestBody?>(null)
