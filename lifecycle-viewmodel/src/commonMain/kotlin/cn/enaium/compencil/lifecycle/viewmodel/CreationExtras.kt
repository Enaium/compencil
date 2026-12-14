/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.lifecycle.viewmodel

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/** Typed, immutable extras available to ViewModel factories. */
abstract class CreationExtras internal constructor() {

    internal val extras: MutableMap<Key<*>, Any?> = mutableMapOf()

    /** A typed key for [CreationExtras]. */
    interface Key<T>

    /** Returns the value stored under [key], or null when absent. */
    abstract operator fun <T> get(key: Key<T>): T?

    override fun equals(other: Any?): Boolean =
        other is CreationExtras && extras == other.extras

    override fun hashCode(): Int = extras.hashCode()

    override fun toString(): String = "CreationExtras(extras=$extras)"

    /** No creation extras. */
    object Empty : CreationExtras() {
        override fun <T> get(key: Key<T>): T? = null
    }

    companion object {
        /** Returns a unique [Key] to be associated with an extra. */
        @JvmStatic
        inline fun <reified T> Key(): Key<T> = object : Key<T> {
            override fun toString(): String = "CreationExtras.Key<${T::class}>"
        }
    }
}

/** Mutable creation extras used by factories and hosts. */
class MutableCreationExtras internal constructor(initialExtras: Map<CreationExtras.Key<*>, Any?>) :
    CreationExtras() {

    @JvmOverloads
    constructor(initialExtras: CreationExtras = CreationExtras.Empty) : this(initialExtras.extras)

    init {
        extras += initialExtras
    }

    operator fun <T> set(key: CreationExtras.Key<T>, value: T) {
        extras[key] = value
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T> get(key: CreationExtras.Key<T>): T? = extras[key] as T?
}

/**
 * Builds a read-only [CreationExtras] from [initialExtras] and [builderAction].
 */
@JvmOverloads
fun CreationExtras(
    initialExtras: CreationExtras = CreationExtras.Empty,
    builderAction: MutableCreationExtras.() -> Unit = {},
): CreationExtras = MutableCreationExtras(initialExtras).apply(builderAction)

/** Checks whether [key] is present. */
operator fun CreationExtras.contains(key: CreationExtras.Key<*>): Boolean = key in extras

/** Returns a new mutable extras map with [creationExtras] applied over this map. */
operator fun CreationExtras.plus(creationExtras: CreationExtras): MutableCreationExtras =
    MutableCreationExtras(extras + creationExtras.extras)

/** Appends or replaces all entries from [creationExtras]. */
operator fun MutableCreationExtras.plusAssign(creationExtras: CreationExtras) {
    extras += creationExtras.extras
}
