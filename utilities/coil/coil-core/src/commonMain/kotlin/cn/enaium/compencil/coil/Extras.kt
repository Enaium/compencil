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

/** A typed bag of extra values attached to an [ImageLoader] or request. */
class Extras private constructor(
    private val values: Map<Key<*>, Any?>,
) {

    operator fun <T> get(key: Key<T>): T? {
        @Suppress("UNCHECKED_CAST")
        return if (values.containsKey(key)) values[key] as T? else key.default
    }

    fun newBuilder(): Builder = Builder(this)

    internal fun ifEmpty(fallback: Extras): Extras = if (values.isEmpty()) fallback else this

    class Builder {

        private val values = LinkedHashMap<Key<*>, Any?>()

        constructor()

        internal constructor(extras: Extras) {
            values.putAll(extras.values)
        }

        operator fun <T> set(key: Key<T>, value: T?) {
            if (value == null) {
                values.remove(key)
            } else {
                values[key] = value
            }
        }

        fun build(): Extras = Extras(values.toMap())
    }

    /** A typed key with an optional default value. */
    class Key<T>(
        val default: T,
    ) {
        companion object
    }

    companion object {
        /** An empty extras bag. */
        val EMPTY: Extras = Extras(emptyMap())
    }
}

/** Read an extra using a typed key. */
@Suppress("UNCHECKED_CAST")
fun <T> Extras.getExtra(key: Extras.Key<T>): T = get(key) as T

/** Read an extra from an image request. */
fun <T> cn.enaium.compencil.coil.request.ImageRequest.getExtra(key: Extras.Key<T>): T = extras.getExtra(key)

/** Read an extra from resolved request options. */
fun <T> cn.enaium.compencil.coil.request.Options.getExtra(key: Extras.Key<T>): T = extras.getExtra(key)
