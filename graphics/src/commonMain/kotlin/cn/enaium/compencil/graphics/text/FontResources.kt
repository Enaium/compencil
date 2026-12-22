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

package cn.enaium.compencil.graphics.text

import kotlin.concurrent.Volatile

/** Loads packaged font bytes by logical resource name. */
fun interface FontResourceLoader {
    fun load(resource: String): ByteArray?
}

/**
 * Process-wide resolver for fonts referenced through [Font.resource].
 *
 * Hosts install a loader for their resource layout (classpath, bundled assets,
 * or browser HTTP). Engines also call [resolve] lazily when a referenced face
 * was created before its loader was installed.
 */
object FontResources {

    private const val PREFIX = "font-resource:"

    @Volatile
    private var loader: FontResourceLoader? = null

    /** Installs the active loader, or clears it when null. */
    fun install(loader: FontResourceLoader?) {
        this.loader = loader
    }

    /** Loads [resource] from the installed loader, or returns null when unavailable. */
    fun load(resource: String): ByteArray? = loader?.load(resource)?.takeIf { it.isNotEmpty() }

    internal fun identity(resource: String): String = PREFIX + resource

    internal fun resourcePath(identity: String): String? =
        if (identity.startsWith(PREFIX)) identity.removePrefix(PREFIX) else null

    /** Resolves a [Font.identity] referencing a packaged resource through the installed loader. */
    fun resolve(identity: String): ByteArray? =
        resourcePath(identity)?.let(::load)
}
