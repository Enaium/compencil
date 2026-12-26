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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.graphics.ColorFilter
import cn.enaium.compencil.graphics.FilterQuality
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.staticCompositionLocalOf

/**
 * Host-provided string and image resources.
 *
 * Compencil has no Android resource table, so hosts install a registry of
 * their own (for example a map from integer ids to strings). The default
 * implementation makes missing lookups predictable instead of throwing: a
 * string resource falls back to its own key/id and an image resource falls
 * back to `null`.
 */
interface Resources {

    /** Returns the unformatted string for [id], or null when this provider has no entry. */
    fun getStringOrNull(id: String): String? = null

    /** Returns the unformatted string for integer [id], or null when absent. */
    fun getStringOrNull(id: Int): String? = getStringOrNull(id.toString())

    /** Returns the string registered for [id], formatted with [formatArgs]. */
    fun getString(id: String, vararg formatArgs: Any?): String =
        formatResourceString(getStringOrNull(id) ?: id, formatArgs)

    /** Returns the string registered for [id], formatted with [formatArgs]. */
    fun getString(id: Int, vararg formatArgs: Any?): String {
        val template = getStringOrNull(id) ?: getStringOrNull(id.toString())
        return if (template != null) {
            formatResourceString(template, formatArgs)
        } else {
            getString(id.toString(), *formatArgs)
        }
    }

    /** Returns the image registered for [id], or `null` when absent. */
    fun getImageBitmap(id: Int): ImageBitmap? = null

    /** Returns a painter for [id], using [getImageBitmap] when not overridden. */
    fun getPainter(id: Int): Painter? = getImageBitmap(id)?.let(::BitmapPainter)
}

/**
 * Global resource registry used by [LocalResources] unless a subtree provides
 * its own [Resources] value. Hosts install their implementation once through
 * [install]; passing `null` restores the built-in fallback behavior.
 */
object ResourceRegistry : Resources {

    private var installed: Resources? = null

    /** Whether a host implementation is currently installed. */
    val isInstalled: Boolean get() = installed != null

    /** Installs [resources] as the default resource provider. */
    fun install(resources: Resources?) {
        installed = resources
    }

    override fun getStringOrNull(id: String): String? =
        installed?.getStringOrNull(id)

    override fun getStringOrNull(id: Int): String? =
        installed?.getStringOrNull(id)

    override fun getString(id: String, vararg formatArgs: Any?): String =
        installed?.getString(id, *formatArgs) ?: super<Resources>.getString(id, *formatArgs)

    override fun getString(id: Int, vararg formatArgs: Any?): String =
        installed?.getString(id, *formatArgs) ?: super<Resources>.getString(id, *formatArgs)

    override fun getImageBitmap(id: Int): ImageBitmap? =
        installed?.getImageBitmap(id)

    override fun getPainter(id: Int): Painter? =
        installed?.getPainter(id)
}

/** The [Resources] available to composables in this subtree. */
val LocalResources = staticCompositionLocalOf<Resources> { ResourceRegistry }

/**
 * A language tag used by [LocalizedResources].
 *
 * Comparisons are case-insensitive. An empty region denotes a language-wide
 * bundle; the language itself is normalized to lowercase and the region to
 * uppercase (for example `zh-CN`).
 */
data class ResourceLocale(
    val language: String,
    val region: String = "",
) {
    internal val normalizedLanguage: String = language.trim().lowercase()
    internal val normalizedRegion: String = region.trim().uppercase()

    init {
        require(normalizedLanguage.isNotEmpty()) { "Resource language must not be empty" }
        require(normalizedLanguage.all { it in 'a'..'z' }) {
            "Invalid resource language: $language"
        }
        require(normalizedRegion.all { it in 'A'..'Z' || it in '0'..'9' || it == '-' }) {
            "Invalid resource region: $region"
        }
    }

    /** Canonical BCP-47-style tag such as `zh-CN`. */
    val languageTag: String
        get() = if (normalizedRegion.isEmpty()) normalizedLanguage else "$normalizedLanguage-$normalizedRegion"

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ResourceLocale) return false
        return normalizedLanguage == other.normalizedLanguage && normalizedRegion == other.normalizedRegion
    }

    override fun hashCode(): Int = 31 * normalizedLanguage.hashCode() + normalizedRegion.hashCode()

    /** Candidate chain from this locale to its language-wide bundle. */
    internal fun fallbackChain(): List<ResourceLocale> =
        if (normalizedRegion.isEmpty()) listOf(this)
        else listOf(this, ResourceLocale(normalizedLanguage))

    override fun toString(): String = languageTag

    companion object {
        /** Parses `ll`, `ll-CC`, or `ll_CC`. */
        fun parse(tag: String): ResourceLocale {
            val parts = tag.trim().replace('_', '-').split('-').filter { it.isNotEmpty() }
            require(parts.isNotEmpty()) { "Empty resource locale" }
            return ResourceLocale(parts[0], parts.drop(1).joinToString("-"))
        }
    }
}

/** A simple in-memory resource bundle. */
class MapResources(
    private val strings: Map<String, String> = emptyMap(),
    private val images: Map<Int, ImageBitmap> = emptyMap(),
) : Resources {

    override fun getStringOrNull(id: String): String? = strings[id]

    override fun getString(id: String, vararg formatArgs: Any?): String =
        formatResourceString(strings[id] ?: id, formatArgs)

    override fun getImageBitmap(id: Int): ImageBitmap? = images[id]
}

/**
 * Selects resources by [locale] with language and fallback resolution.
 *
 * Lookup order is exact locale, language-wide locale, the configured
 * [fallbackLocale] chain, [fallbackResources], then the generic key fallback.
 * Missing entries never fail layout; the key is returned unchanged.
 */
class LocalizedResources(
    val locale: ResourceLocale,
    resources: Map<ResourceLocale, Resources>,
    val fallbackLocale: ResourceLocale = ResourceLocale("en"),
    val fallbackResources: Resources? = null,
) : Resources {

    private val bundles: Map<String, Resources> = resources.entries.associate { (key, value) ->
        ResourceLocale.parse(key.languageTag).languageTag to value
    }

    private fun candidates(): List<Resources> {
        val result = ArrayList<Resources>(4)
        val seen = HashSet<String>()
        fun add(locale: ResourceLocale) {
            for (candidate in locale.fallbackChain()) {
                val tag = candidate.languageTag
                if (seen.add(tag)) bundles[tag]?.let(result::add)
            }
        }
        add(locale)
        add(fallbackLocale)
        fallbackResources?.let(result::add)
        return result
    }

    override fun getStringOrNull(id: String): String? =
        candidates().firstNotNullOfOrNull { it.getStringOrNull(id) }

    override fun getString(id: String, vararg formatArgs: Any?): String =
        formatResourceString(getStringOrNull(id) ?: id, formatArgs)

    override fun getImageBitmap(id: Int): ImageBitmap? =
        candidates().firstNotNullOfOrNull { it.getImageBitmap(id) }
}

/** A convenience map-backed localized bundle. */
fun localizedResources(
    locale: ResourceLocale,
    bundles: Map<ResourceLocale, Map<String, String>>,
    fallbackLocale: ResourceLocale = ResourceLocale("en"),
    images: Map<Int, ImageBitmap> = emptyMap(),
): LocalizedResources = LocalizedResources(
    locale = locale,
    resources = bundles.mapValues { (_, strings) -> MapResources(strings, images) },
    fallbackLocale = fallbackLocale,
)

/** Resolves a string resource by integer id from [LocalResources]. */
@Composable
fun stringResource(id: Int, vararg formatArgs: Any?): String =
    LocalResources.current.getString(id, *formatArgs)

/** Resolves an unformatted string resource, or null when it is absent. */
@Composable
fun stringResourceOrNull(id: String): String? =
    LocalResources.current.getStringOrNull(id)

/** Resolves an unformatted string resource by integer id, or null when absent. */
@Composable
fun stringResourceOrNull(id: Int): String? =
    LocalResources.current.getStringOrNull(id)

/** Resolves a string resource by key from [LocalResources]. */
@Composable
fun stringResource(id: String, vararg formatArgs: Any?): String =
    LocalResources.current.getString(id, *formatArgs)

/**
 * Resolves an image resource by integer id from [LocalResources]. When no
 * entry is registered the result is a transparent, zero-intrinsic-size
 * painter so `Image(painterResource(...))` remains layout-stable.
 */
@Composable
fun painterResource(id: Int): Painter =
    LocalResources.current.getPainter(id) ?: EmptyResourcePainter

/** Resolves an image resource by integer id, returning `null` when absent. */
@Composable
fun imageResource(id: Int): ImageBitmap? = LocalResources.current.getImageBitmap(id)

private object EmptyResourcePainter : Painter() {

    override fun draw(
        scope: DrawScope,
        bounds: Rect,
        alpha: Float,
        colorFilter: ColorFilter?,
        filterQuality: FilterQuality,
    ) = Unit
}

internal fun formatResourceString(template: String, args: Array<out Any?>): String {
    if (args.isEmpty()) return template
    val builder = StringBuilder(template.length + 16)
    var nextArg = 0
    var index = 0
    while (index < template.length) {
        val char = template[index]
        if (char != '%' || index + 1 >= template.length) {
            builder.append(char)
            index++
            continue
        }
        val specifier = template[index + 1]
        when {
            specifier == '%' -> {
                builder.append('%')
                index += 2
            }
            specifier == 's' || specifier == 'd' -> {
                val arg = args.getOrNull(nextArg++)
                builder.append(if (specifier == 'd' && arg == null) 0 else arg)
                index += 2
            }
            specifier.isDigit() -> {
                var cursor = index + 1
                var position = 0
                while (cursor < template.length && template[cursor].isDigit()) {
                    position = position * 10 + (template[cursor] - '0')
                    cursor++
                }
                if (cursor + 1 < template.length && template[cursor] == '$' &&
                    (template[cursor + 1] == 's' || template[cursor + 1] == 'd')
                ) {
                    val arg = args.getOrNull(position - 1)
                    builder.append(if (template[cursor + 1] == 'd' && arg == null) 0 else arg)
                    index = cursor + 2
                } else {
                    builder.append(char)
                    index++
                }
            }
            else -> {
                builder.append(char)
                index++
            }
        }
    }
    return builder.toString()
}
