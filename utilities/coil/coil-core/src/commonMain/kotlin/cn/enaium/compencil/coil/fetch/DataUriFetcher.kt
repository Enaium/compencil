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

package cn.enaium.compencil.coil.fetch

import cn.enaium.compencil.coil.ImageLoader
import cn.enaium.compencil.coil.Uri
import cn.enaium.compencil.coil.decode.DataSource
import cn.enaium.compencil.coil.decode.ImageSource
import cn.enaium.compencil.coil.request.Options
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Fetches RFC 2397 data URIs. */
internal class DataUriFetcher(
    private val uri: Uri,
) : Fetcher {

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun fetch(): FetchResult {
        val value = uri.toString()
        val marker = value.indexOf(";base64,")
        check(marker >= 0) { "Only base64 data URIs are supported: $uri" }
        val headerStart = value.indexOf(':')
        check(headerStart >= 0) { "Invalid data URI: $uri" }
        val mimeType = value.substring(headerStart + 1, marker)
        val bytes = Base64.decode(value.substring(marker + ";base64,".length))
        return SourceFetchResult(
            source = ImageSource(bytes, mimeType.ifEmpty { null }),
            mimeType = mimeType.ifEmpty { null },
            dataSource = DataSource.MEMORY,
        )
    }

    class Factory : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? = if (data.scheme == "data") DataUriFetcher(data) else null
    }
}
