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

import cn.enaium.compencil.lifecycle.viewmodel.SavedState
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateContainer
import cn.enaium.compencil.lifecycle.viewmodel.SavedStateHandle

/**
 * Portable binary encoding for host saved state.
 *
 * Android stores the encoded bytes in its instance-state Bundle, so the
 * Kotlin/Native composition can restore values after process death without
 * crossing a Java object through JNI. Only detached primitives, strings,
 * arrays, lists, sets, maps, and nested SavedStateHandle/Container values are
 * accepted; custom values need a Saver or a provider that removes them from
 * the saved map.
 */
internal object SavedStateCodec {

    private const val MAGIC_0 = 0x43
    private const val MAGIC_1 = 0x53
    private const val MAGIC_2 = 0x53
    private const val MAGIC_3 = 0x31
    private const val MAX_DEPTH = 64

    private const val NULL = 0
    private const val BOOLEAN = 1
    private const val BYTE = 2
    private const val SHORT = 3
    private const val INT = 4
    private const val LONG = 5
    private const val FLOAT = 6
    private const val DOUBLE = 7
    private const val CHAR = 8
    private const val STRING = 9
    private const val LIST = 10
    private const val MAP = 11
    private const val SET = 12
    private const val BYTE_ARRAY = 13
    private const val SHORT_ARRAY = 14
    private const val INT_ARRAY = 15
    private const val LONG_ARRAY = 16
    private const val FLOAT_ARRAY = 17
    private const val DOUBLE_ARRAY = 18
    private const val BOOLEAN_ARRAY = 19
    private const val CHAR_ARRAY = 20
    private const val ARRAY = 21

    fun encode(state: SavedState): ByteArray = Writer().apply {
        byte(MAGIC_0)
        byte(MAGIC_1)
        byte(MAGIC_2)
        byte(MAGIC_3)
        value(state)
    }.toByteArray()

    fun decode(bytes: ByteArray): SavedState? = try {
        val reader = Reader(bytes)
        if (reader.byte() != MAGIC_0 || reader.byte() != MAGIC_1 ||
            reader.byte() != MAGIC_2 || reader.byte() != MAGIC_3
        ) {
            null
        } else {
            val value = reader.value()
            val map = value as? Map<*, *> ?: return null
            map.entries.associateTo(LinkedHashMap()) { (key, entryValue) ->
                (key as? String ?: return null) to entryValue
            }
        }
    } catch (_: Exception) {
        null
    }

    private class Writer {
        private var bytes = ByteArray(64)
        private var size = 0

        fun byte(value: Int) {
            ensure(1)
            bytes[size++] = value.toByte()
        }

        fun short(value: Int) {
            ensure(2)
            bytes[size++] = (value ushr 8).toByte()
            bytes[size++] = value.toByte()
        }

        fun int(value: Int) {
            ensure(4)
            bytes[size++] = (value ushr 24).toByte()
            bytes[size++] = (value ushr 16).toByte()
            bytes[size++] = (value ushr 8).toByte()
            bytes[size++] = value.toByte()
        }

        fun long(value: Long) {
            ensure(8)
            bytes[size++] = (value ushr 56).toByte()
            bytes[size++] = (value ushr 48).toByte()
            bytes[size++] = (value ushr 40).toByte()
            bytes[size++] = (value ushr 32).toByte()
            bytes[size++] = (value ushr 24).toByte()
            bytes[size++] = (value ushr 16).toByte()
            bytes[size++] = (value ushr 8).toByte()
            bytes[size++] = value.toByte()
        }

        fun raw(value: ByteArray) {
            ensure(value.size)
            value.copyInto(bytes, size)
            size += value.size
        }

        fun string(value: String) {
            val encoded = value.encodeToByteArray()
            int(encoded.size)
            raw(encoded)
        }

        fun value(value: Any?, depth: Int = 0) {
            require(depth <= MAX_DEPTH) { "Saved state nesting is too deep" }
            when (value) {
                null -> byte(NULL)
                is Boolean -> {
                    byte(BOOLEAN)
                    byte(if (value) 1 else 0)
                }
                is Byte -> {
                    byte(BYTE)
                    byte(value.toInt())
                }
                is Short -> {
                    byte(SHORT)
                    short(value.toInt())
                }
                is Int -> {
                    byte(INT)
                    int(value)
                }
                is Long -> {
                    byte(LONG)
                    long(value)
                }
                is Float -> {
                    byte(FLOAT)
                    int(value.toRawBits())
                }
                is Double -> {
                    byte(DOUBLE)
                    long(value.toRawBits())
                }
                is Char -> {
                    byte(CHAR)
                    short(value.code)
                }
                is String -> {
                    byte(STRING)
                    string(value)
                }
                is CharSequence -> {
                    byte(STRING)
                    string(value.toString())
                }
                is SavedStateHandle -> {
                    val saved = value.savedStateProvider().saveState()
                    byte(MAP)
                    int(saved.size)
                    for ((key, entry) in saved) {
                        this.value(key, depth + 1)
                        this.value(entry, depth + 1)
                    }
                }
                is SavedStateContainer -> {
                    val saved = value.saveState()
                    byte(MAP)
                    int(saved.size)
                    for ((key, entry) in saved) {
                        this.value(key, depth + 1)
                        this.value(entry, depth + 1)
                    }
                }
                is List<*> -> {
                    byte(LIST)
                    int(value.size)
                    for (entry in value) this.value(entry, depth + 1)
                }
                is Set<*> -> {
                    byte(SET)
                    int(value.size)
                    for (entry in value) this.value(entry, depth + 1)
                }
                is Map<*, *> -> {
                    byte(MAP)
                    int(value.size)
                    for ((key, entry) in value) {
                        this.value(key, depth + 1)
                        this.value(entry, depth + 1)
                    }
                }
                is ByteArray -> {
                    byte(BYTE_ARRAY)
                    int(value.size)
                    raw(value)
                }
                is ShortArray -> {
                    byte(SHORT_ARRAY)
                    int(value.size)
                    for (entry in value) short(entry.toInt())
                }
                is IntArray -> {
                    byte(INT_ARRAY)
                    int(value.size)
                    for (entry in value) int(entry)
                }
                is LongArray -> {
                    byte(LONG_ARRAY)
                    int(value.size)
                    for (entry in value) long(entry)
                }
                is FloatArray -> {
                    byte(FLOAT_ARRAY)
                    int(value.size)
                    for (entry in value) int(entry.toRawBits())
                }
                is DoubleArray -> {
                    byte(DOUBLE_ARRAY)
                    int(value.size)
                    for (entry in value) long(entry.toRawBits())
                }
                is BooleanArray -> {
                    byte(BOOLEAN_ARRAY)
                    int(value.size)
                    for (entry in value) byte(if (entry) 1 else 0)
                }
                is CharArray -> {
                    byte(CHAR_ARRAY)
                    int(value.size)
                    for (entry in value) short(entry.code)
                }
                is Array<*> -> {
                    byte(ARRAY)
                    int(value.size)
                    for (entry in value) this.value(entry, depth + 1)
                }
                else -> throw IllegalArgumentException(
                    "Saved state value ${value::class.simpleName} is not portable",
                )
            }
        }

        fun toByteArray(): ByteArray = bytes.copyOf(size)

        private fun ensure(extra: Int) {
            val required = size + extra
            if (required <= bytes.size) return
            var next = bytes.size
            while (next < required) next *= 2
            bytes = bytes.copyOf(next)
        }
    }

    private class Reader(private val bytes: ByteArray) {
        private var position = 0

        fun byte(): Int {
            requireAvailable(1)
            return bytes[position++].toInt() and 0xff
        }

        fun short(): Int {
            requireAvailable(2)
            val value = (bytes[position].toInt() and 0xff shl 8) or
                (bytes[position + 1].toInt() and 0xff)
            position += 2
            return value
        }

        fun int(): Int {
            requireAvailable(4)
            val value = ((bytes[position].toInt() and 0xff) shl 24) or
                ((bytes[position + 1].toInt() and 0xff) shl 16) or
                ((bytes[position + 2].toInt() and 0xff) shl 8) or
                (bytes[position + 3].toInt() and 0xff)
            position += 4
            return value
        }

        fun long(): Long {
            requireAvailable(8)
            var value = 0L
            for (index in 0 until 8) {
                value = (value shl 8) or (bytes[position + index].toLong() and 0xff)
            }
            position += 8
            return value
        }

        fun raw(length: Int): ByteArray {
            require(length in 0..remaining)
            return bytes.copyOfRange(position, position + length).also { position += length }
        }

        fun string(): String {
            val length = int()
            require(length in 0..remaining)
            val value = bytes.decodeToString(position, position + length)
            position += length
            return value
        }

        fun value(depth: Int = 0): Any? {
            require(depth <= MAX_DEPTH) { "Saved state nesting is too deep" }
            return when (val tag = byte()) {
                NULL -> null
                BOOLEAN -> byte() != 0
                BYTE -> byte().toByte()
                SHORT -> short().toShort()
                INT -> int()
                LONG -> long()
                FLOAT -> Float.fromBits(int())
                DOUBLE -> Double.fromBits(long())
                CHAR -> short().toChar()
                STRING -> string()
                LIST -> {
                    val size = length()
                    ArrayList<Any?>(size).also { list ->
                        repeat(size) { list.add(value(depth + 1)) }
                    }
                }
                SET -> {
                    val size = length()
                    LinkedHashSet<Any?>(size).also { set ->
                        repeat(size) { set.add(value(depth + 1)) }
                    }
                }
                MAP -> {
                    val size = length()
                    LinkedHashMap<Any?, Any?>(size).also { map ->
                        repeat(size) {
                            map[value(depth + 1)] = value(depth + 1)
                        }
                    }
                }
                BYTE_ARRAY -> raw(length())
                SHORT_ARRAY -> ShortArray(length()) { short().toShort() }
                INT_ARRAY -> IntArray(length()) { int() }
                LONG_ARRAY -> LongArray(length()) { long() }
                FLOAT_ARRAY -> FloatArray(length()) { Float.fromBits(int()) }
                DOUBLE_ARRAY -> DoubleArray(length()) { Double.fromBits(long()) }
                BOOLEAN_ARRAY -> BooleanArray(length()) { byte() != 0 }
                CHAR_ARRAY -> CharArray(length()) { short().toChar() }
                ARRAY -> {
                    val size = length()
                    Array<Any?>(size) { value(depth + 1) }
                }
                else -> throw IllegalArgumentException("Unknown saved state tag $tag")
            }
        }

        private val remaining: Int get() = bytes.size - position

        private fun length(): Int {
            val length = int()
            require(length in 0..remaining) { "Invalid saved state length" }
            return length
        }

        private fun requireAvailable(count: Int) {
            require(count in 0..remaining) { "Truncated saved state" }
        }
    }
}
