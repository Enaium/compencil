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

package cn.enaium.compencil.coil.map

import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.request.Options

/** Maps one data type to another before a fetcher is selected. */
fun interface Mapper<T : Any, V : Any> {
    fun map(data: T, options: Options): V?
}

/** Maps strings to [Uri] values, matching Coil's default data mapping. */
class StringMapper : Mapper<String, Uri> {
    override fun map(data: String, options: Options): Uri = Uri.parse(data)
}
