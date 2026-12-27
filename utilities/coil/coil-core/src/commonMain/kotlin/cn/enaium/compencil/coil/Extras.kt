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

import kotlin.jvm.JvmField

import cn.enaium.compencil.coil.request.ImageRequest
import cn.enaium.compencil.coil.request.Options

/**
 * A map of key/value pairs used to attach extension data to an image loader or request.
 */
class Extras private constructor(
    private val values: Map<Extras.Key<*>, Any>,
) {

    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: Key<T>): T? = values[key] as T?

    /** Return an immutable copy of this bag's values. */
    fun asMap(): Map<Key<*>, Any> = values

    fun newBuilder(): Builder = Builder(this)

    override fun equals(other: Any?): Boolean =
        this === other || (other is Extras && values == other.values)

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String = "Extras($values)"

    /** A key for a specific extra value, compared by instance identity. */
    class Key<T>(
        val default: T,
    ) {
        companion object
    }

    class Builder {

        private val values: MutableMap<Key<*>, Any> = LinkedHashMap()

        constructor()

        constructor(map: Map<Key<*>, Any>) {
            values.putAll(map)
        }

        constructor(extras: Extras) {
            values.putAll(extras.values)
        }

        operator fun <T> set(key: Key<T>, value: T?): Builder = apply {
            if (value == null) {
                values.remove(key)
            } else {
                values[key] = value
            }
        }

        fun setAll(extras: Extras): Builder = apply {
            @Suppress("UNCHECKED_CAST")
            for ((key, value) in extras.values) {
                set(key as Key<Any>, value)
            }
        }

        fun build(): Extras = Extras(values.toMap())
    }

    companion object {
        /** An empty extras bag. */
        @JvmField
        val EMPTY: Extras = Builder().build()
    }
}

/** Combine two [Extras] bags, preferring values from [other]. */
operator fun Extras.plus(other: Extras): Extras =
    Extras.Builder(asMap() + other.asMap()).build()

/** Return the value for [key] or its default when absent. */
fun <T> Extras.getOrDefault(key: Extras.Key<T>): T = this[key] ?: key.default

/** Convert a nullable [Extras] into a non-null value. */
fun Extras?.orEmpty(): Extras = this ?: Extras.EMPTY

/** Read an extra using a typed key, falling back to the key's default. */
fun <T> Extras.getExtra(key: Extras.Key<T>): T = getOrDefault(key)

/** Read an extra from an image request, checking its defaults first. */
fun <T> ImageRequest.getExtra(key: Extras.Key<T>): T =
    extras[key] ?: defaults.extras[key] ?: key.default

/** Read an extra from resolved request options. */
fun <T> Options.getExtra(key: Extras.Key<T>): T = extras[key] ?: key.default
