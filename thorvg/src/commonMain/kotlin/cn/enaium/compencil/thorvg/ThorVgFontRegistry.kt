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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.text.Font
import cn.enaium.compencil.graphics.text.FontFamily
import cn.enaium.compencil.graphics.text.FontResources
import cn.enaium.compencil.graphics.text.FontStyle
import cn.enaium.compencil.graphics.text.FontWeight
import kotlin.math.abs

/** A font face registered with [ThorVgFontRegistry]. */
class ThorVgFontFace internal constructor(
    val name: String,
    val family: String,
    val weight: FontWeight,
    val style: FontStyle,
    internal val data: ByteArray,
)

/**
 * Process-wide font registry shared by the ThorVG and HarfBuzz text engines.
 *
 * Hosts register custom faces with [registerFontData]; text styles resolve
 * [FontFamily.Custom] identities and named [FontFamily] aliases against these
 * faces before falling back to the engine's primary face.
 */
object ThorVgFontRegistry {

    private val faces = LinkedHashMap<String, ThorVgFontFace>()

    /** Monotonically increasing version bumped whenever the registry changes. */
    internal var generation: Long = 0L
        private set

    /**
     * Registers [data] under [name]. [family] defaults to [name] so
     * `Font(name)` and `FontFamily.Custom` resolve the face directly.
     */
    fun registerFontData(
        name: String,
        data: ByteArray,
        family: String = name,
        weight: FontWeight = FontWeight.Normal,
        style: FontStyle = FontStyle.Normal,
    ): Boolean {
        if (name.isEmpty() || data.isEmpty()) return false
        faces[name] = ThorVgFontFace(name, family, weight, style, data)
        generation++
        return true
    }

    /** Removes a previously registered face. */
    fun unregister(name: String): Boolean {
        if (faces.remove(name) == null) return false
        generation++
        return true
    }

    /** Removes every registered face. */
    fun clear() {
        if (faces.isEmpty()) return
        faces.clear()
        generation++
    }

    /** Whether a face with [name] is registered. */
    fun isRegistered(name: String): Boolean = faces.containsKey(name)

    /** The registered faces in registration order. */
    fun registeredFaces(): List<ThorVgFontFace> = faces.values.toList()

    /** The registered face names. */
    fun registeredNames(): List<String> = faces.keys.toList()

    /** All faces exposing [family] (case-insensitive). */
    fun facesForFamily(family: String): List<ThorVgFontFace> {
        val key = family.lowercase()
        return faces.values.filter {
            it.family.lowercase() == key || it.name.lowercase() == key
        }
    }

    /**
     * Resolves [family] for the requested [weight] and [style]. The closest
     * matching face is returned, or null when no registered face matches.
     */
    fun resolve(
        family: FontFamily?,
        weight: FontWeight = FontWeight.Normal,
        style: FontStyle = FontStyle.Normal,
    ): ThorVgFontFace? = candidates(family, weight, style).firstOrNull { it.face != null }?.face

    internal data class FontCandidate(
        val name: String,
        val weight: FontWeight,
        val style: FontStyle,
        val data: ByteArray?,
        val face: ThorVgFontFace?,
    )

    internal fun candidates(
        family: FontFamily?,
        weight: FontWeight,
        style: FontStyle,
    ): List<FontCandidate> {
        if (family == null) return emptyList()
        return when (family) {
            is FontFamily.Custom -> customCandidates(family.fonts, weight, style)
            FontFamily.Default -> namedCandidates(listOf("default", "sans-serif", "sans", "system-ui"), weight, style)
            FontFamily.SansSerif -> namedCandidates(
                listOf("sans-serif", "sans", "arial", "helvetica", "roboto", "dejavusans", "noto sans"),
                weight,
                style,
            )
            FontFamily.Serif -> namedCandidates(
                listOf("serif", "times", "georgia", "dejavuserif", "noto serif"),
                weight,
                style,
            )
            FontFamily.Monospace -> namedCandidates(
                listOf("monospace", "mono", "courier", "dejavusansmono", "menlo", "consolas"),
                weight,
                style,
            )
            FontFamily.Cursive -> namedCandidates(
                listOf("cursive", "script", "comic", "brush"),
                weight,
                style,
            )
        }
    }

    private fun customCandidates(
        fonts: List<Font>,
        weight: FontWeight,
        style: FontStyle,
    ): List<FontCandidate> {
        val result = ArrayList<Pair<Int, FontCandidate>>(fonts.size)
        fonts.forEachIndexed { index, font ->
            val registered = findRegistered(font.identity)
            val inlineData = font.data ?: FontResources.resolve(font.identity)
            val candidate = if (inlineData != null) {
                FontCandidate(
                    font.identity,
                    font.weight,
                    font.style,
                    inlineData,
                    ThorVgFontFace(font.identity, font.identity, font.weight, font.style, inlineData),
                )
            } else if (registered != null) {
                FontCandidate(registered.name, registered.weight, registered.style, registered.data, registered)
            } else {
                FontCandidate(font.identity, font.weight, font.style, null, null)
            }
            val penalty = if (candidate.style == style) 0 else 1000
            val distance = abs(candidate.weight.value - weight.value)
            result.add((penalty + distance) * 100 + index to candidate)
        }
        return result.sortedBy { it.first }.map { it.second }
    }

    private fun namedCandidates(
        aliases: List<String>,
        weight: FontWeight,
        style: FontStyle,
    ): List<FontCandidate> {
        val result = ArrayList<Pair<Int, FontCandidate>>()
        var order = 0
        for (face in faces.values) {
            val family = face.family.lowercase()
            val name = face.name.lowercase()
            val match = aliases.any { alias ->
                if (family == alias || name == alias) return@any true
                if (alias == "serif" && (family.contains("sans") || name.contains("sans"))) return@any false
                if (alias.length >= 4 && (family.contains(alias) || name.contains(alias))) return@any true
                false
            }
            if (!match) continue
            val penalty = if (face.style == style) 0 else 1000
            val distance = abs(face.weight.value - weight.value)
            result.add((penalty + distance) * 1000 + order to FontCandidate(face.name, face.weight, face.style, face.data, face))
            order++
        }
        return result.sortedBy { it.first }.map { it.second }
    }

    private fun findRegistered(identity: String): ThorVgFontFace? {
        val key = identity.lowercase()
        return faces.values.firstOrNull { it.name.lowercase() == key }
            ?: faces.values.firstOrNull { it.family.lowercase() == key }
    }
}

/** Resolves a font family through [ThorVgFontRegistry], preferring exact weight/style matches. */
fun resolveFontFamily(
    family: FontFamily?,
    weight: FontWeight = FontWeight.Normal,
    style: FontStyle = FontStyle.Normal,
): ThorVgFontFace? = ThorVgFontRegistry.resolve(family, weight, style)
