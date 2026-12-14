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

/** A minimal immutable URI value used by the image pipeline. */
class Uri private constructor(
    val scheme: String?,
    private val value: String,
) {

    override fun equals(other: Any?): Boolean = other is Uri && value == other.value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = value

    companion object {
        fun parse(value: String): Uri {
            val separator = value.indexOf(':')
            val scheme = if (separator > 0) value.substring(0, separator).lowercase() else null
            return Uri(scheme, value)
        }
    }
}
