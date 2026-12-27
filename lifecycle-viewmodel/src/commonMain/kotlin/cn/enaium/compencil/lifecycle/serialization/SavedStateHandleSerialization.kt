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

package cn.enaium.compencil.lifecycle.serialization

import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

/** Configuration used by [saved] to encode ViewModel state into a [SavedStateHandle]. */
class SavedStateConfiguration private constructor(
    val serializersModule: SerializersModule,
    val json: Json,
) {

    constructor(serializersModule: SerializersModule = EmptySerializersModule()) : this(
        serializersModule = serializersModule,
        json = Json {
            this.serializersModule = serializersModule
            ignoreUnknownKeys = true
            encodeDefaults = true
        },
    )

    companion object {
        val DEFAULT = SavedStateConfiguration()
    }
}

/**
 * Creates a property delegate backed by a JSON payload stored in this
 * [SavedStateHandle].
 */
fun <T : Any> SavedStateHandle.saved(
    serializer: KSerializer<T>,
    key: String? = null,
    configuration: SavedStateConfiguration = SavedStateConfiguration.DEFAULT,
    init: () -> T,
): ReadWriteProperty<Any?, T> =
    SavedStateHandleDelegate(this, serializer, key, configuration, init)

/** Reified overload using the serializers module's generated serializer. */
inline fun <reified T : Any> SavedStateHandle.saved(
    key: String? = null,
    configuration: SavedStateConfiguration = SavedStateConfiguration.DEFAULT,
    noinline init: () -> T,
): ReadWriteProperty<Any?, T> = saved(
    serializer = configuration.serializersModule.serializer(),
    key = key,
    configuration = configuration,
    init = init,
)

private class SavedStateHandleDelegate<T : Any>(
    private val handle: SavedStateHandle,
    private val serializer: KSerializer<T>,
    private val key: String?,
    private val configuration: SavedStateConfiguration,
    private val init: () -> T,
) : ReadWriteProperty<Any?, T> {

    private lateinit var storedValue: T

    private fun resolveKey(thisRef: Any?, property: KProperty<*>): String {
        key?.let { return it }
        val prefix = if (thisRef != null) thisRef::class.toString() + "." else ""
        return prefix + property.name
    }

    private fun decode(qualifiedKey: String): T? {
        val encoded = handle.get<Map<*, *>>(qualifiedKey)
            ?.get("json") as? String
            ?: return null
        return configuration.json.decodeFromString(serializer, encoded)
    }

    private fun register(qualifiedKey: String) {
        handle.setSavedStateProvider(qualifiedKey) {
            mapOf(
                "json" to configuration.json.encodeToString(serializer, this.storedValue),
            )
        }
    }

    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        if (!::storedValue.isInitialized) {
            val qualifiedKey = resolveKey(thisRef, property)
            register(qualifiedKey)
            storedValue = decode(qualifiedKey) ?: init()
        }
        return storedValue
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        if (!::storedValue.isInitialized) {
            val qualifiedKey = resolveKey(thisRef, property)
            storedValue = value
            register(qualifiedKey)
        } else {
            storedValue = value
        }
    }
}
