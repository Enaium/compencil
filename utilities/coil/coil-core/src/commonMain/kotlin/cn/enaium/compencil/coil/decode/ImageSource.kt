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

package cn.enaium.compencil.coil.decode

import kotlin.jvm.JvmOverloads

/**
 * Encoded image bytes handed from a fetcher to a decoder.
 *
 * Unlike upstream Coil, the Compencil port keeps the source in memory so the
 * same pipeline works on every target without an Okio file-system dependency.
 */
class ImageSource @JvmOverloads constructor(
    val bytes: ByteArray,
    val mimeType: String? = null,
    val metadata: Metadata? = null,
) : AutoCloseable {

    val size: Int get() = bytes.size

    override fun close() = Unit

    /** Additional decoder-specific metadata attached to this source. */
    open class Metadata
}
