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

package cn.enaium.compencil.coil.key

import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.request.Options

/** Produces a stable cache key for a data type. */
fun interface Keyer<T : Any> {
    fun key(data: T, options: Options): String?
}

/** Stable key for byte arrays based on their contents. */
class ByteArrayKeyer : Keyer<ByteArray> {
    override fun key(data: ByteArray, options: Options): String {
        var hash = 1
        for (byte in data) hash = 31 * hash + byte
        return "bytearray:${data.size}:$hash"
    }
}

/** Use the URI string as the cache key. */
class UriKeyer : Keyer<Uri> {
    override fun key(data: Uri, options: Options): String? = data.toString()
}
