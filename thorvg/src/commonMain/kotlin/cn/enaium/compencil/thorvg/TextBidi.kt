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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.thorvg

/**
 * Unicode bidi-class subset used by the shared text layout. It implements the
 * explicit embedding/isolate controls, weak-type rules, bracket resolution,
 * neutral resolution, and implicit levels for the common cases supported by
 * [HarfBuzzTextEngineCore]. The result is one resolved level per UTF-16 code
 * unit, which lets the shaper split runs without a per-platform bidi library.
 */
private enum class BidiClass {
    L, R, AL, EN, AN, ES, ET, CS, NSM, BN, B, S, WS, ON,
    LRE, RLE, LRO, RLO, PDF, LRI, RLI, FSI, PDI,
}

private class BidiUnit(
    val start: Int,
    val end: Int,
    val cp: Int,
    var cls: BidiClass,
    var level: Int,
) {
    val original: BidiClass = cls
}

private class BidiEmbedding(val level: Int, val override: BidiClass?, val isolate: Boolean)

internal fun resolveBidiLevels(text: String, baseRtl: Boolean): IntArray {
    val result = IntArray(text.length)
    if (text.isEmpty()) return result
    val baseLevel = if (baseRtl) 1 else 0
    val units = ArrayList<BidiUnit>(text.length)
    var index = 0
    while (index < text.length) {
        val first = text[index].code
        val cp = if (first in 0xD800..0xDBFF && index + 1 < text.length &&
            text[index + 1].code in 0xDC00..0xDFFF
        ) {
            0x10000 + ((first - 0xD800) shl 10) + (text[index + 1].code - 0xDC00)
        } else {
            first
        }
        val length = if (cp > 0xFFFF) 2 else 1
        val cls = bidiClass(cp)
        units.add(BidiUnit(index, index + length, cp, cls, baseLevel))
        index += length
    }

    val maxDepth = 125
    val stack = ArrayList<BidiEmbedding>()
    stack.add(BidiEmbedding(baseLevel, null, false))
    var overflowIsolates = 0
    var overflowEmbeddings = 0
    var validIsolates = 0

    fun nextOdd(level: Int): Int = if (level % 2 == 0) level + 1 else level + 2
    fun nextEven(level: Int): Int = if (level % 2 == 0) level + 2 else level + 1
    fun top(): BidiEmbedding = stack[stack.lastIndex]
    fun pushEmbedding(level: Int, override: BidiClass?, isolate: Boolean): Boolean {
        if (level > maxDepth) return false
        stack.add(BidiEmbedding(level, override, isolate))
        return true
    }

    // X1-X8: explicit levels and overrides.
    for (unit in units) {
        when (unit.cls) {
            BidiClass.RLE, BidiClass.LRE, BidiClass.RLO, BidiClass.LRO -> {
                val current = top()
                val next = if (unit.cls == BidiClass.RLE || unit.cls == BidiClass.RLO) {
                    nextOdd(current.level)
                } else {
                    nextEven(current.level)
                }
                val override = when (unit.cls) {
                    BidiClass.RLO -> BidiClass.R
                    BidiClass.LRO -> BidiClass.L
                    else -> current.override
                }
                unit.level = current.level
                unit.cls = BidiClass.BN
                if (overflowIsolates == 0) {
                    if (pushEmbedding(next, override, isolate = false)) {
                        // pushed
                    } else {
                        overflowEmbeddings++
                    }
                } else if (overflowEmbeddings == 0) {
                    overflowEmbeddings++
                }
            }
            BidiClass.RLI, BidiClass.LRI, BidiClass.FSI -> {
                val current = top()
                val rtl = when (unit.cls) {
                    BidiClass.RLI -> true
                    BidiClass.LRI -> false
                    else -> firstStrongIsRtl(units, units.indexOf(unit))
                }
                val next = if (rtl) nextOdd(current.level) else nextEven(current.level)
                unit.level = current.level
                unit.cls = BidiClass.BN
                if (overflowIsolates == 0 && overflowEmbeddings == 0) {
                    if (pushEmbedding(next, null, isolate = true)) {
                        validIsolates++
                    } else {
                        overflowIsolates++
                    }
                } else {
                    overflowIsolates++
                }
            }
            BidiClass.PDI -> {
                unit.level = top().level
                unit.cls = BidiClass.BN
                if (overflowIsolates > 0) {
                    overflowIsolates--
                } else if (validIsolates > 0) {
                    while (stack.size > 1) {
                        val entry = stack.removeAt(stack.lastIndex)
                        if (entry.isolate) break
                    }
                    validIsolates--
                }
                unit.level = top().level
            }
            BidiClass.PDF -> {
                unit.level = top().level
                unit.cls = BidiClass.BN
                if (overflowIsolates > 0) {
                    // PDF does not close an overflow isolate.
                } else if (overflowEmbeddings > 0) {
                    overflowEmbeddings--
                } else if (stack.size > 1 && !top().isolate) {
                    stack.removeAt(stack.lastIndex)
                }
                unit.level = top().level
            }
            BidiClass.B -> {
                unit.level = baseLevel
            }
            else -> {
                unit.level = top().level
                val override = top().override
                if (override != null) unit.cls = override
            }
        }
    }

    // Bidi controls are ignored by shaping and weak/neutral resolution.
    val active = units.filter { it.original !in controlClasses && it.cls != BidiClass.BN }

    // Weak types W1-W7 within each contiguous embedding-level run.
    var runStart = 0
    while (runStart < active.size) {
        var runEnd = runStart + 1
        while (runEnd < active.size && active[runEnd].level == active[runStart].level) runEnd++
        resolveWeakTypes(active, runStart, runEnd, if (active[runStart].level % 2 == 0) BidiClass.L else BidiClass.R)
        resolveBrackets(active, runStart, runEnd)
        resolveNeutrals(active, runStart, runEnd, if (active[runStart].level % 2 == 0) BidiClass.L else BidiClass.R)
        runStart = runEnd
    }

    // Implicit levels I1/I2.
    for (unit in active) {
        val level = unit.level
        unit.level = when (unit.cls) {
            BidiClass.R -> if (level % 2 == 0) level + 1 else level
            BidiClass.L -> if (level % 2 == 0) level else level + 1
            BidiClass.EN, BidiClass.AN -> if (level % 2 == 0) level + 2 else level + 1
            else -> level
        }
    }

    for (unit in units) {
        val level = if (unit.original in controlClasses || unit.cls == BidiClass.BN) {
            // Formatting controls inherit the level of the nearest visible
            // neighbor so they stay inside the surrounding cluster.
            val nearest = active.lastOrNull { it.start < unit.start || it.end <= unit.end }?.level
                ?: active.firstOrNull()?.level
                ?: baseLevel
            nearest
        } else {
            unit.level
        }
        for (i in unit.start until unit.end) result[i] = level
    }
    return result
}

private val controlClasses = setOf(
    BidiClass.LRE, BidiClass.RLE, BidiClass.LRO, BidiClass.RLO,
    BidiClass.PDF, BidiClass.LRI, BidiClass.RLI, BidiClass.FSI, BidiClass.PDI,
)

private fun firstStrongIsRtl(units: List<BidiUnit>, startIndex: Int): Boolean {
    var depth = 0
    for (index in startIndex + 1 until units.size) {
        val unit = units[index]
        when (unit.original) {
            BidiClass.RLI, BidiClass.LRI, BidiClass.FSI -> depth++
            BidiClass.PDI -> if (depth == 0) return false else depth--
            BidiClass.L -> if (depth == 0) return false
            BidiClass.R, BidiClass.AL -> if (depth == 0) return true
            else -> Unit
        }
    }
    return false
}

private fun resolveWeakTypes(units: List<BidiUnit>, start: Int, end: Int, sos: BidiClass) {
    // W1: NSM takes the type of the previous character.
    var previous = sos
    for (index in start until end) {
        val unit = units[index]
        if (unit.cls == BidiClass.NSM) {
            unit.cls = previous
        } else {
            previous = unit.cls
        }
    }

    // W2: EN after AL becomes AN.
    var strong: BidiClass? = null
    for (index in start until end) {
        val unit = units[index]
        when (unit.cls) {
            BidiClass.L, BidiClass.R, BidiClass.AL -> strong = unit.cls
            BidiClass.EN -> if (strong == BidiClass.AL) unit.cls = BidiClass.AN
            else -> Unit
        }
    }

    // W3: AL becomes R.
    for (index in start until end) {
        if (units[index].cls == BidiClass.AL) units[index].cls = BidiClass.R
    }

    // W4: single separators between numbers.
    for (index in start + 1 until end - 1) {
        val unit = units[index]
        val before = units[index - 1].cls
        val after = units[index + 1].cls
        when {
            unit.cls == BidiClass.ES && before == BidiClass.EN && after == BidiClass.EN -> unit.cls = BidiClass.EN
            unit.cls == BidiClass.CS && before == BidiClass.EN && after == BidiClass.EN -> unit.cls = BidiClass.EN
            unit.cls == BidiClass.CS && before == BidiClass.AN && after == BidiClass.AN -> unit.cls = BidiClass.AN
        }
    }

    // W5: ET adjacent to EN becomes EN.
    var index = start
    while (index < end) {
        if (units[index].cls == BidiClass.ET) {
            var runEnd = index + 1
            while (runEnd < end && units[runEnd].cls == BidiClass.ET) runEnd++
            val before = if (index > start) units[index - 1].cls else null
            val after = if (runEnd < end) units[runEnd].cls else null
            if (before == BidiClass.EN || after == BidiClass.EN) {
                for (i in index until runEnd) units[i].cls = BidiClass.EN
            }
            index = runEnd
        } else {
            index++
        }
    }

    // W6: remaining separators become ON.
    for (index in start until end) {
        val unit = units[index]
        if (unit.cls == BidiClass.ES || unit.cls == BidiClass.ET || unit.cls == BidiClass.CS) {
            unit.cls = BidiClass.ON
        }
    }

    // W7: EN after L becomes L.
    strong = null
    for (index in start until end) {
        val unit = units[index]
        when (unit.cls) {
            BidiClass.L, BidiClass.R -> strong = unit.cls
            BidiClass.EN -> if (strong == BidiClass.L) unit.cls = BidiClass.L
            else -> Unit
        }
    }
}

private fun resolveBrackets(units: List<BidiUnit>, start: Int, end: Int) {
    if (end - start < 2) return
    val embeddingDir = if (units[start].level % 2 == 0) BidiClass.L else BidiClass.R
    val stack = ArrayList<Int>()
    for (index in start until end) {
        val unit = units[index]
        if (unit.cls != BidiClass.ON) continue
        val opening = bracketOpenFor(unit.cp) ?: continue
        if (opening) {
            stack.add(index)
        } else {
            var match = -1
            for (candidate in stack.lastIndex downTo 0) {
                val open = units[stack[candidate]]
                if (matchingBracket(open.cp) == unit.cp) {
                    match = candidate
                    break
                }
            }
            if (match < 0) continue
            val openIndex = stack.removeAt(match)
            val openUnit = units[openIndex]
            val content = units.subList(openIndex + 1, index)
            val hasL = content.any { it.cls == BidiClass.L }
            val hasR = content.any { it.cls == BidiClass.R || it.cls == BidiClass.AN || it.cls == BidiClass.EN }
            val opposite = if (embeddingDir == BidiClass.L) BidiClass.R else BidiClass.L
            val hasEmbedding = if (embeddingDir == BidiClass.L) hasL else hasR
            val hasOpposite = if (embeddingDir == BidiClass.L) hasR else hasL
            val direction = when {
                hasEmbedding -> embeddingDir
                hasOpposite -> opposite
                else -> embeddingDir
            }
            openUnit.cls = direction
            unit.cls = direction
        }
    }
}

private fun resolveNeutrals(
    units: List<BidiUnit>,
    start: Int,
    end: Int,
    embeddingDir: BidiClass,
) {
    fun directionOf(cls: BidiClass): BidiClass? = when (cls) {
        BidiClass.L -> BidiClass.L
        BidiClass.R -> BidiClass.R
        BidiClass.EN, BidiClass.AN -> BidiClass.R
        else -> null
    }
    var index = start
    while (index < end) {
        val dir = directionOf(units[index].cls)
        if (dir != null) {
            index++
            continue
        }
        val neutralStart = index
        var neutralEnd = index + 1
        while (neutralEnd < end && directionOf(units[neutralEnd].cls) == null) neutralEnd++
        val before = if (neutralStart > start) directionOf(units[neutralStart - 1].cls) else embeddingDir
        val after = if (neutralEnd < end) directionOf(units[neutralEnd].cls) else embeddingDir
        val resolved = if (before == after) before ?: embeddingDir else embeddingDir
        for (i in neutralStart until neutralEnd) {
            val cls = units[i].cls
            if (cls == BidiClass.NSM) {
                units[i].cls = resolved
            } else {
                units[i].cls = resolved
            }
        }
        index = neutralEnd
    }
}

private fun bracketOpenFor(cp: Int): Boolean? = when (cp) {
    '('.code, '['.code, '{'.code, '<'.code,
    0x2329, 0x3008, 0x300A, 0x300C, 0x300E, 0x3010, 0x3014,
    0x3016, 0x3018, 0x301A, 0xFF08, 0xFF3B, 0xFF5B, 0xFF5F, 0xFF62 -> true
    ')'.code, ']'.code, '}'.code, '>'.code,
    0x232A, 0x3009, 0x300B, 0x300D, 0x300F, 0x3011, 0x3015,
    0x3017, 0x3019, 0x301B, 0xFF09, 0xFF3D, 0xFF5D, 0xFF60, 0xFF63 -> false
    else -> null
}

private fun matchingBracket(open: Int): Int? = when (open) {
    '('.code -> ')'.code
    '['.code -> ']'.code
    '{'.code -> '}'.code
    '<'.code -> '>'.code
    0x2329 -> 0x232A
    0x3008 -> 0x3009
    0x300A -> 0x300B
    0x300C -> 0x300D
    0x300E -> 0x300F
    0x3010 -> 0x3011
    0x3014 -> 0x3015
    0x3016 -> 0x3017
    0x3018 -> 0x3019
    0x301A -> 0x301B
    0xFF08 -> 0xFF09
    0xFF3B -> 0xFF3D
    0xFF5B -> 0xFF5D
    0xFF5F -> 0xFF60
    0xFF62 -> 0xFF63
    else -> null
}

private fun bidiClass(cp: Int): BidiClass = when {
    cp == 0x0A || cp == 0x0D || cp == 0x1C || cp == 0x1D || cp == 0x1E || cp == 0x85 || cp == 0x2029 -> BidiClass.B
    cp == 0x09 || cp == 0x0B || cp == 0x1F || cp == 0x20 || cp == 0x00A0 || cp == 0x1680 ||
        cp in 0x2000..0x200A || cp == 0x202F || cp == 0x205F || cp == 0x3000 -> BidiClass.WS
    cp in 0x0300..0x036F || cp in 0x1AB0..0x1AFF || cp in 0x1DC0..0x1DFF ||
        cp in 0x20D0..0x20FF || cp in 0xFE20..0xFE2F -> BidiClass.NSM
    cp in 0x0590..0x05FF || cp in 0x07C0..0x085F || cp in 0xFB1D..0xFB4F -> BidiClass.R
    cp in 0x0600..0x07BF || cp in 0x0860..0x08FF || cp in 0xFB50..0xFDFF ||
        cp in 0xFE70..0xFEFF || cp in 0x1EE00..0x1EEFF -> BidiClass.AL
    cp in 0x0660..0x0669 || cp in 0x06F0..0x06F9 || cp == 0x08E2 -> BidiClass.AN
    cp in 0x0030..0x0039 || cp in 0xFF10..0xFF19 -> BidiClass.EN
    cp == '+'.code || cp == '-'.code -> BidiClass.ES
    cp == '#'.code || cp == '$'.code || cp == '%'.code || cp == '°'.code -> BidiClass.ET
    cp == ','.code || cp == '.'.code || cp == '/'.code || cp == ':'.code || cp == 0x060C || cp == 0x066B -> BidiClass.CS
    cp == 0x200D || cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF -> BidiClass.BN
    cp == 0x202A -> BidiClass.LRE
    cp == 0x202B -> BidiClass.RLE
    cp == 0x202C -> BidiClass.PDF
    cp == 0x202D -> BidiClass.LRO
    cp == 0x202E -> BidiClass.RLO
    cp == 0x2066 -> BidiClass.LRI
    cp == 0x2067 -> BidiClass.RLI
    cp == 0x2068 -> BidiClass.FSI
    cp == 0x2069 -> BidiClass.PDI
    cp in 0x0041..0x005A || cp in 0x0061..0x007A || cp in 0x00C0..0x02B8 ||
        cp in 0x0370..0x058F || cp in 0x0900..0x1FFF || cp in 0x2C00..0xD7FF ||
        cp in 0xFB00..0xFB1C || cp in 0xFF21..0xFF3A || cp in 0xFF41..0xFF5A -> BidiClass.L
    else -> BidiClass.ON
}
