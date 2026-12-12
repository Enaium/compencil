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

package cn.enaium.compencil.graphics

import kotlin.math.abs

/**
 * Parses SVG path data into absolute [PathNode] commands.
 *
 * Relative commands and reflected control points are resolved while parsing,
 * so callers receive the same stable IR used by [ImageVector].
 */
object PathParser {

    fun parse(pathData: String): List<PathNode> {
        val nodes = ArrayList<PathNode>()
        val reader = NumberReader(pathData)
        var currentX = 0f
        var currentY = 0f
        var startX = 0f
        var startY = 0f
        var lastCubicX = 0f
        var lastCubicY = 0f
        var lastQuadX = 0f
        var lastQuadY = 0f
        var afterCubic = false
        var afterQuad = false
        var command: Char? = null

        fun resetReflection() {
            afterCubic = false
            afterQuad = false
        }

        while (true) {
            reader.skipSeparators()
            if (reader.atEnd()) break
            val next = reader.peek()
            if (next.isLetter()) {
                command = reader.read()
            } else if (command == null) {
                throw IllegalArgumentException("Path data must start with a command near index ${reader.index}")
            }

            val activeCommand = requireNotNull(command)
            when (activeCommand.lowercaseChar()) {
                'm' -> {
                    val relative = command == 'm'
                    var first = true
                    while (reader.hasNumber()) {
                        var x = reader.readNumber()
                        var y = reader.readNumber()
                        if (relative) {
                            x += currentX
                            y += currentY
                        }
                        currentX = x
                        currentY = y
                        if (first) {
                            startX = x
                            startY = y
                            nodes.add(PathNode.MoveTo(x, y))
                            first = false
                        } else {
                            nodes.add(PathNode.LineTo(x, y))
                        }
                        resetReflection()
                        reader.skipSeparators()
                        if (reader.atEnd() || reader.peek().isLetter()) break
                    }
                    command = if (relative) 'l' else 'L'
                }
                'l' -> {
                    val relative = command == 'l'
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        x += currentX
                        y += currentY
                    }
                    currentX = x
                    currentY = y
                    nodes.add(PathNode.LineTo(x, y))
                    resetReflection()
                }
                'h' -> {
                    val relative = command == 'h'
                    val x = reader.readNumber().let { if (relative) currentX + it else it }
                    currentX = x
                    nodes.add(PathNode.LineTo(x, currentY))
                    resetReflection()
                }
                'v' -> {
                    val relative = command == 'v'
                    val y = reader.readNumber().let { if (relative) currentY + it else it }
                    currentY = y
                    nodes.add(PathNode.LineTo(currentX, y))
                    resetReflection()
                }
                'q' -> {
                    val relative = command == 'q'
                    var cx = reader.readNumber()
                    var cy = reader.readNumber()
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        cx += currentX
                        cy += currentY
                        x += currentX
                        y += currentY
                    }
                    currentX = x
                    currentY = y
                    lastQuadX = cx
                    lastQuadY = cy
                    nodes.add(PathNode.QuadTo(cx, cy, x, y))
                    afterQuad = true
                    afterCubic = false
                }
                't' -> {
                    val relative = command == 't'
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        x += currentX
                        y += currentY
                    }
                    val cx = if (afterQuad) 2f * currentX - lastQuadX else currentX
                    val cy = if (afterQuad) 2f * currentY - lastQuadY else currentY
                    currentX = x
                    currentY = y
                    lastQuadX = cx
                    lastQuadY = cy
                    nodes.add(PathNode.QuadTo(cx, cy, x, y))
                    afterQuad = true
                    afterCubic = false
                }
                'c' -> {
                    val relative = command == 'c'
                    var c1x = reader.readNumber()
                    var c1y = reader.readNumber()
                    var c2x = reader.readNumber()
                    var c2y = reader.readNumber()
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        c1x += currentX
                        c1y += currentY
                        c2x += currentX
                        c2y += currentY
                        x += currentX
                        y += currentY
                    }
                    currentX = x
                    currentY = y
                    lastCubicX = c2x
                    lastCubicY = c2y
                    nodes.add(PathNode.CubicTo(c1x, c1y, c2x, c2y, x, y))
                    afterCubic = true
                    afterQuad = false
                }
                's' -> {
                    val relative = command == 's'
                    var c2x = reader.readNumber()
                    var c2y = reader.readNumber()
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        c2x += currentX
                        c2y += currentY
                        x += currentX
                        y += currentY
                    }
                    val c1x = if (afterCubic) 2f * currentX - lastCubicX else currentX
                    val c1y = if (afterCubic) 2f * currentY - lastCubicY else currentY
                    currentX = x
                    currentY = y
                    lastCubicX = c2x
                    lastCubicY = c2y
                    nodes.add(PathNode.CubicTo(c1x, c1y, c2x, c2y, x, y))
                    afterCubic = true
                    afterQuad = false
                }
                'a' -> {
                    val relative = command == 'a'
                    val rx = abs(reader.readNumber())
                    val ry = abs(reader.readNumber())
                    val rotation = reader.readNumber()
                    val largeArc = reader.readFlag()
                    val sweep = reader.readFlag()
                    var x = reader.readNumber()
                    var y = reader.readNumber()
                    if (relative) {
                        x += currentX
                        y += currentY
                    }
                    currentX = x
                    currentY = y
                    nodes.add(PathNode.ArcTo(rx, ry, rotation, largeArc, sweep, x, y))
                    resetReflection()
                }
                'z' -> {
                    nodes.add(PathNode.Close)
                    currentX = startX
                    currentY = startY
                    resetReflection()
                    command = null
                }
                else -> throw IllegalArgumentException("Unsupported path command '$command' at index ${reader.index}")
            }
        }
        return nodes
    }

    private class NumberReader(val text: String) {

        var index = 0
            private set

        fun atEnd(): Boolean = index >= text.length

        fun peek(): Char = text[index]

        fun read(): Char = text[index++]

        fun skipSeparators() {
            while (index < text.length && (text[index].isWhitespace() || text[index] == ',')) index++
        }

        fun hasNumber(): Boolean {
            skipSeparators()
            if (atEnd()) return false
            val c = peek()
            return c.isDigit() || c == '-' || c == '+' || c == '.'
        }

        fun readFlag(): Boolean {
            skipSeparators()
            if (atEnd()) throw IllegalArgumentException("Expected an arc flag at index $index")
            return when (peek()) {
                '0' -> { index++; false }
                '1' -> { index++; true }
                else -> throw IllegalArgumentException("Arc flags must be 0 or 1 at index $index")
            }
        }

        fun readNumber(): Float {
            skipSeparators()
            val start = index
            if (index < text.length && (text[index] == '-' || text[index] == '+')) index++
            var digits = 0
            while (index < text.length && text[index].isDigit()) {
                index++
                digits++
            }
            if (index < text.length && text[index] == '.') {
                index++
                while (index < text.length && text[index].isDigit()) {
                    index++
                    digits++
                }
            }
            if (digits == 0) {
                throw IllegalArgumentException("Expected a number at index $start")
            }
            if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
                val exponentStart = index
                index++
                if (index < text.length && (text[index] == '-' || text[index] == '+')) index++
                var exponentDigits = 0
                while (index < text.length && text[index].isDigit()) {
                    index++
                    exponentDigits++
                }
                if (exponentDigits == 0) index = exponentStart
            }
            return text.substring(start, index).toFloatOrNull()
                ?: throw IllegalArgumentException("Invalid number '${text.substring(start, index)}'")
        }
    }
}

/** Parses SVG path data into natural-language-friendly absolute nodes. */
fun addPathNodes(pathData: String): List<PathNode> = PathParser.parse(pathData)
