/*
 * Copyright © 2026 The Android Open Source Project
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

package cn.enaium.compencil.navigation.runtime.deeplink

/**
 * Portable URI representation used by navigation deep links.
 *
 * Mirrors the subset of Android's `Uri` contract used by Navigation 3.
 */
abstract class DeepLinkUri {

    /** Gets the decoded fragment part of this URI, everything after the '#'. */
    abstract fun getFragment(): String?

    /** Gets the decoded query component of this URI, between '?' and '#'. */
    abstract fun getQuery(): String?

    /** Gets the decoded path segments. */
    abstract fun getPathSegments(): List<String>

    /** Searches the query string for parameter values with the given key. */
    open fun getQueryParameters(key: String): List<String> = error("Abstract implementation")

    /** Returns the unique decoded names of all query parameters. */
    open fun getQueryParameterNames(): Set<String> = error("Abstract implementation")

    /** Gets the scheme of this URI. */
    abstract fun getScheme(): String?

    /** Gets the decoded authority part of this URI. */
    abstract fun getAuthority(): String?

    /** Returns true if this URI is hierarchical. */
    abstract fun isHierarchical(): Boolean

    /** Returns the encoded string representation of this URI. */
    abstract override fun toString(): String
}

/** Creates a [DeepLinkUri] which parses the given encoded URI string. */
fun DeepLinkUri(uriString: String): DeepLinkUri = DeepLinkUriUtils.parse(uriString)

internal object DeepLinkUriUtils {
    fun encode(s: String, allow: String? = null): String = InternalUri.encode(s, allow)

    fun decode(s: String): String = InternalUri.decode(s)

    fun parse(uriString: String): DeepLinkUri = ParsedDeepLinkUri(uriString)
}

private class ParsedDeepLinkUri(private val uriString: String) : DeepLinkUri() {

    private companion object {
        private val QUERY_PATTERN = Regex("^[^?#]+\\?([^#]*).*")
        private val FRAGMENT_PATTERN = Regex("#(.+)")
    }

    private val _query: String? by
        lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            QUERY_PATTERN.find(uriString)?.groups?.get(1)?.value
        }

    private val _fragment: String? by
        lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            FRAGMENT_PATTERN.find(uriString)?.groups?.get(1)?.value
        }

    private val schemeSeparatorIndex by
        lazy(LazyThreadSafetyMode.SYNCHRONIZED) { uriString.indexOf(':') }

    private val _pathSegments: List<String> by
        lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            val ssi = schemeSeparatorIndex
            if (ssi > -1) {
                if (ssi + 1 == uriString.length) return@lazy emptyList()
                if (uriString.getOrNull(ssi + 1) != '/') return@lazy emptyList()
            }

            val path = InternalUri.parsePath(uriString, ssi)

            path.split('/').map { InternalUri.decode(it) }
        }

    override fun getFragment(): String? = _fragment

    override fun getQuery(): String? = _query

    override fun getPathSegments(): List<String> = _pathSegments

    override fun isHierarchical(): Boolean {
        if (schemeSeparatorIndex == -1) return true
        if (uriString.length == schemeSeparatorIndex + 1) return false
        return uriString[schemeSeparatorIndex + 1] == '/'
    }

    override fun getQueryParameters(key: String): List<String> {
        require(isHierarchical())
        val query = _query ?: return emptyList()
        val encodedKey = InternalUri.encode(key)

        return query.split('&').mapNotNull {
            val i = it.indexOf('=')
            when {
                i == -1 -> if (it == encodedKey) "" else null
                it.substring(0, i) == encodedKey -> InternalUri.decode(it.substring(i + 1))
                else -> null
            }
        }
    }

    override fun getQueryParameterNames(): Set<String> {
        require(isHierarchical())
        val query = _query ?: return emptySet()

        return query
            .split('&')
            .map {
                val index = it.indexOf('=')
                if (index == -1) return@map it else InternalUri.decode(it.substring(0, index))
            }
            .toSet()
    }

    override fun getScheme(): String? {
        return if (schemeSeparatorIndex == -1) {
            null
        } else {
            uriString.substring(0, schemeSeparatorIndex)
        }
    }

    override fun getAuthority(): String? {
        val ssi = schemeSeparatorIndex
        val start = ssi + 3

        if (uriString.length > ssi + 2 && uriString[ssi + 1] == '/' && uriString[ssi + 2] == '/') {
            val end = uriString.indexOfAny(charArrayOf('/', '\\', '?', '#'), start)
            return uriString.substring(start, if (end != -1) end else uriString.length)
        }
        return null
    }

    override fun toString(): String = uriString
}
