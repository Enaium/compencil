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

/**
 * Binary codec for the metadata file of a cached [NetworkResponse].
 *
 * The body is stored separately in the disk cache's data file.
 */
internal object CacheNetworkResponse {

    private val MAGIC = byteArrayOf('C'.code.toByte(), 'N'.code.toByte(), 'R'.code.toByte(), '1'.code.toByte())
    private const val MIN_HEADER_COUNT = 0
    private const val MAX_HEADER_COUNT = 10_000

    fun write(response: NetworkResponse): ByteArray {
        val writer = ByteWriter()
        writer.write(MAGIC)
        writer.writeInt(response.code)
        writer.writeLong(response.requestMillis)
        writer.writeLong(response.responseMillis)
        val headers = response.headers.asMap()
        val headerCount = headers.values.sumOf { it.size }
        require(headerCount in MIN_HEADER_COUNT..MAX_HEADER_COUNT) {
            "Too many headers: $headerCount"
        }
        writer.writeInt(headerCount)
        headers.forEach { (name, values) ->
            val nameBytes = name.encodeToByteArray()
            values.forEach { value ->
                val valueBytes = value.encodeToByteArray()
                writer.writeInt(nameBytes.size)
                writer.write(nameBytes)
                writer.writeInt(valueBytes.size)
                writer.write(valueBytes)
            }
        }
        return writer.toByteArray()
    }

    fun read(bytes: ByteArray): NetworkResponse? {
        val reader = ByteReader(bytes)
        return try {
            if (!reader.readBytes(MAGIC.size).contentEquals(MAGIC)) return null
            val code = reader.readInt()
            val requestMillis = reader.readLong()
            val responseMillis = reader.readLong()
            val headerCount = reader.readInt()
            if (headerCount < MIN_HEADER_COUNT || headerCount > MAX_HEADER_COUNT) return null
            val headers = NetworkHeaders.Builder()
            repeat(headerCount) {
                val nameLength = reader.readInt()
                if (nameLength < 0 || nameLength > reader.remaining) return null
                val name = reader.readBytes(nameLength).decodeToString()
                val valueLength = reader.readInt()
                if (valueLength < 0 || valueLength > reader.remaining) return null
                val value = reader.readBytes(valueLength).decodeToString()
                headers.add(name, value)
            }
            if (reader.remaining != 0) return null
            NetworkResponse(
                code = code,
                requestMillis = requestMillis,
                responseMillis = responseMillis,
                headers = headers.build(),
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

private class ByteWriter {

    private var bytes = ByteArray(64)
    private var size = 0

    fun writeInt(value: Int) {
        ensure(size + 4)
        bytes[size++] = (value ushr 24).toByte()
        bytes[size++] = (value ushr 16).toByte()
        bytes[size++] = (value ushr 8).toByte()
        bytes[size++] = value.toByte()
    }

    fun writeLong(value: Long) {
        ensure(size + 8)
        for (i in 7 downTo 0) {
            bytes[size++] = (value ushr (i * 8)).toByte()
        }
    }

    fun write(value: ByteArray) {
        ensure(size + value.size)
        value.copyInto(bytes, size)
        size += value.size
    }

    fun toByteArray(): ByteArray = bytes.copyOf(size)

    private fun ensure(capacity: Int) {
        if (capacity <= bytes.size) return
        var newSize = bytes.size
        while (newSize < capacity) newSize *= 2
        bytes = bytes.copyOf(newSize)
    }
}

private class ByteReader(
    private val bytes: ByteArray,
) {
    private var position = 0

    val remaining: Int get() = bytes.size - position

    fun readInt(): Int {
        require(remaining >= 4)
        val value = ((bytes[position].toInt() and 0xff) shl 24) or
            ((bytes[position + 1].toInt() and 0xff) shl 16) or
            ((bytes[position + 2].toInt() and 0xff) shl 8) or
            (bytes[position + 3].toInt() and 0xff)
        position += 4
        return value
    }

    fun readLong(): Long {
        require(remaining >= 8)
        var value = 0L
        repeat(8) {
            value = (value shl 8) or (bytes[position++].toLong() and 0xff)
        }
        return value
    }

    fun readBytes(size: Int): ByteArray {
        require(size in 0..remaining)
        val result = bytes.copyOfRange(position, position + size)
        position += size
        return result
    }
}
