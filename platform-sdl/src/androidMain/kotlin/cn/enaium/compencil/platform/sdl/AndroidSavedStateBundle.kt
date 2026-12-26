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

package cn.enaium.compencil.platform.sdl

import android.os.Bundle
import android.os.Parcelable
import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateContainer
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle
import java.io.Serializable

/**
 * Android Bundle transport for host saved state.
 *
 * Unlike [SavedStateCodec], which is intentionally portable for Kotlin/Native
 * hosts, this transport delegates leaf values to Android's Bundle so
 * Parcelable and Serializable application values survive process recreation.
 */
internal object AndroidSavedStateBundle {

    private const val TYPE = "t"
    private const val VALUE = "v"
    private const val KEY = "k"

    fun encode(state: SavedState): Bundle = encodeValue(state)

    fun decode(bundle: Bundle): SavedState? {
        val value = runCatching { decodeValue(bundle) }.getOrNull() as? Map<*, *> ?: return null
        return value.entries.associateTo(LinkedHashMap()) { (key, entryValue) ->
            (key as? String ?: return null) to entryValue
        }
    }

    private fun encodeValue(value: Any?, depth: Int = 0): Bundle {
        require(depth <= MAX_DEPTH) { "Saved state nesting is too deep" }
        val encoded = Bundle()
        when (value) {
            null -> encoded.putString(TYPE, "null")
            is Boolean -> {
                encoded.putString(TYPE, "boolean")
                encoded.putBoolean(VALUE, value)
            }
            is Byte -> {
                encoded.putString(TYPE, "byte")
                encoded.putByte(VALUE, value)
            }
            is Short -> {
                encoded.putString(TYPE, "short")
                encoded.putShort(VALUE, value)
            }
            is Int -> {
                encoded.putString(TYPE, "int")
                encoded.putInt(VALUE, value)
            }
            is Long -> {
                encoded.putString(TYPE, "long")
                encoded.putLong(VALUE, value)
            }
            is Float -> {
                encoded.putString(TYPE, "float")
                encoded.putFloat(VALUE, value)
            }
            is Double -> {
                encoded.putString(TYPE, "double")
                encoded.putDouble(VALUE, value)
            }
            is Char -> {
                encoded.putString(TYPE, "char")
                encoded.putChar(VALUE, value)
            }
            is String -> {
                encoded.putString(TYPE, "string")
                encoded.putString(VALUE, value)
            }
            is CharSequence -> {
                encoded.putString(TYPE, "string")
                encoded.putString(VALUE, value.toString())
            }
            is ByteArray -> {
                encoded.putString(TYPE, "byteArray")
                encoded.putByteArray(VALUE, value)
            }
            is ShortArray -> {
                encoded.putString(TYPE, "shortArray")
                encoded.putShortArray(VALUE, value)
            }
            is IntArray -> {
                encoded.putString(TYPE, "intArray")
                encoded.putIntArray(VALUE, value)
            }
            is LongArray -> {
                encoded.putString(TYPE, "longArray")
                encoded.putLongArray(VALUE, value)
            }
            is FloatArray -> {
                encoded.putString(TYPE, "floatArray")
                encoded.putFloatArray(VALUE, value)
            }
            is DoubleArray -> {
                encoded.putString(TYPE, "doubleArray")
                encoded.putDoubleArray(VALUE, value)
            }
            is BooleanArray -> {
                encoded.putString(TYPE, "booleanArray")
                encoded.putBooleanArray(VALUE, value)
            }
            is CharArray -> {
                encoded.putString(TYPE, "charArray")
                encoded.putCharArray(VALUE, value)
            }
            is Array<*> -> {
                encoded.putString(TYPE, "array")
                encoded.putParcelableArrayList(VALUE, encodeList(value.asList(), depth))
            }
            is List<*> -> {
                encoded.putString(TYPE, "list")
                encoded.putParcelableArrayList(VALUE, encodeList(value, depth))
            }
            is Set<*> -> {
                encoded.putString(TYPE, "set")
                encoded.putParcelableArrayList(VALUE, encodeList(value.toList(), depth))
            }
            is Map<*, *> -> return encodeMap(value, depth)
            is SavedStateHandle -> return encodeMap(value.savedStateProvider().saveState(), depth)
            is SavedStateContainer -> return encodeMap(value.saveState(), depth)
            is Parcelable -> {
                encoded.putString(TYPE, "parcelable")
                encoded.putParcelable(VALUE, value)
            }
            is Serializable -> {
                encoded.putString(TYPE, "serializable")
                encoded.putSerializable(VALUE, value)
            }
            else -> throw IllegalArgumentException(
                "Saved state value ${value::class.qualifiedName} is not supported by Android Bundle",
            )
        }
        return encoded
    }

    private fun encodeMap(value: Map<*, *>, depth: Int): Bundle {
        val encoded = Bundle()
        encoded.putString(TYPE, "map")
        val entries = ArrayList<Bundle>(value.size)
        for ((key, entryValue) in value) {
            val entry = Bundle()
            entry.putParcelable(KEY, encodeValue(key, depth + 1))
            entry.putParcelable(VALUE, encodeValue(entryValue, depth + 1))
            entries.add(entry)
        }
        encoded.putParcelableArrayList(VALUE, entries)
        return encoded
    }

    private fun encodeList(values: List<*>, depth: Int): ArrayList<Bundle> =
        ArrayList<Bundle>(values.size).apply {
            for (value in values) add(encodeValue(value, depth + 1))
        }

    @Suppress("DEPRECATION")
    private fun decodeValue(bundle: Bundle): Any? = when (bundle.getString(TYPE)) {
        "null" -> null
        "boolean" -> bundle.getBoolean(VALUE)
        "byte" -> bundle.getByte(VALUE)
        "short" -> bundle.getShort(VALUE)
        "int" -> bundle.getInt(VALUE)
        "long" -> bundle.getLong(VALUE)
        "float" -> bundle.getFloat(VALUE)
        "double" -> bundle.getDouble(VALUE)
        "char" -> bundle.getChar(VALUE)
        "string" -> bundle.getString(VALUE)
        "byteArray" -> bundle.getByteArray(VALUE)
        "shortArray" -> bundle.getShortArray(VALUE)
        "intArray" -> bundle.getIntArray(VALUE)
        "longArray" -> bundle.getLongArray(VALUE)
        "floatArray" -> bundle.getFloatArray(VALUE)
        "doubleArray" -> bundle.getDoubleArray(VALUE)
        "booleanArray" -> bundle.getBooleanArray(VALUE)
        "charArray" -> bundle.getCharArray(VALUE)
        "array" -> decodeBundles(bundle).map(::decodeValue).toTypedArray()
        "list" -> decodeBundles(bundle).mapTo(ArrayList()) { decodeValue(it) }
        "set" -> decodeBundles(bundle).mapTo(LinkedHashSet()) { decodeValue(it) }
        "map" -> LinkedHashMap<Any?, Any?>().apply {
            for (entry in decodeBundles(bundle)) {
                val keyBundle = entry.getParcelable<Bundle>(KEY) ?: continue
                val valueBundle = entry.getParcelable<Bundle>(VALUE) ?: continue
                put(decodeValue(keyBundle), decodeValue(valueBundle))
            }
        }
        "parcelable" -> bundle.getParcelable(VALUE)
        "serializable" -> bundle.getSerializable(VALUE)
        else -> throw IllegalArgumentException("Unknown saved state value type")
    }

    @Suppress("DEPRECATION")
    private fun decodeBundles(bundle: Bundle): List<Bundle> =
        bundle.getParcelableArrayList(VALUE) ?: emptyList()

    private const val MAX_DEPTH = 64
}
