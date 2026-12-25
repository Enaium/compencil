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

    /** Returns the string registered for [id], formatted with [formatArgs]. */
    fun getString(id: String, vararg formatArgs: Any?): String =
        formatResourceString(id, formatArgs)

    /** Returns the string registered for [id], formatted with [formatArgs]. */
    fun getString(id: Int, vararg formatArgs: Any?): String =
        getString(id.toString(), *formatArgs)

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

/** Resolves a string resource by integer id from [LocalResources]. */
@Composable
fun stringResource(id: Int, vararg formatArgs: Any?): String =
    LocalResources.current.getString(id, *formatArgs)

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
