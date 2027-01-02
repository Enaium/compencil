package cn.enaium.compencil.thorvg

import java.lang.reflect.Method

private val rawGlyphReader: Triple<Any, Method, Method>? by lazy {
    runCatching {
        val jni = Class.forName("cn.enaium.harfbuzz.Jni")
        val instance = jni.getField("INSTANCE").get(null)!!
        val infos = jni.getMethod("bufferGlyphInfos", Long::class.javaPrimitiveType)
        val positions = jni.getMethod("bufferGlyphPositions", Long::class.javaPrimitiveType)
        Triple(instance, infos, positions)
    }.getOrNull()
}

private val handleGetter: Method? by lazy {
    runCatching {
        Class.forName("cn.enaium.harfbuzz.HbObject").getMethod("getHandle")
    }.getOrNull()
}

internal actual fun readRawGlyphData(buffer: Any): RawGlyphData? {
    val reader = rawGlyphReader ?: return null
    val getter = handleGetter ?: return null
    return runCatching {
        val handle = getter.invoke(buffer) as Long
        val infos = reader.second.invoke(reader.first, handle) as IntArray
        val positions = reader.third.invoke(reader.first, handle) as IntArray
        val count = minOf(infos.size / 6, positions.size / 5)
        RawGlyphData(infos, positions, count)
    }.getOrNull()
}
