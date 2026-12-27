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

import kotlin.jvm.JvmField

/** A case-insensitive collection of HTTP headers. */
class NetworkHeaders private constructor(
    private val data: Map<String, List<String>>,
) {

    operator fun get(key: String): String? = data[key.lowercase()]?.lastOrNull()

    fun getAll(key: String): List<String> = data[key.lowercase()].orEmpty()

    fun asMap(): Map<String, List<String>> = data

    fun newBuilder(): Builder = Builder(this)

    override fun equals(other: Any?): Boolean = other is NetworkHeaders && data == other.data

    override fun hashCode(): Int = data.hashCode()

    override fun toString(): String = "NetworkHeaders($data)"

    class Builder {

        private val data: MutableMap<String, MutableList<String>>

        constructor() {
            data = mutableMapOf()
        }

        constructor(headers: NetworkHeaders) {
            data = headers.data.mapValuesTo(mutableMapOf()) { it.value.toMutableList() }
        }

        operator fun set(key: String, value: String) = apply {
            data[key.lowercase()] = mutableListOf(value)
        }

        operator fun set(key: String, values: List<String>) = apply {
            data[key.lowercase()] = values.toMutableList()
        }

        fun add(key: String, value: String) = apply {
            data.getOrPut(key.lowercase()) { mutableListOf() } += value
        }

        fun build(): NetworkHeaders = NetworkHeaders(data.toMap())
    }

    companion object {
        @JvmField
        val EMPTY: NetworkHeaders = Builder().build()
    }
}
