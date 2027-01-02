package cn.enaium.compencil.thorvg

internal class RawGlyphData(
    val infos: IntArray,
    val positions: IntArray,
    val count: Int,
)

internal expect fun readRawGlyphData(buffer: Any): RawGlyphData?
