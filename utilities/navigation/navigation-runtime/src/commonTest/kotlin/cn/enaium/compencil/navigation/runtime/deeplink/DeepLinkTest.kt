/*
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

import cn.enaium.compencil.navigation.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeepLinkTest {

    @Serializable
    private data class Profile(val id: Int, val name: String) : NavKey

    @Serializable
    private data class Section(val id: Int) : NavKey

    @Serializable
    private data class QueryOnly(val id: Int = 1) : NavKey

    private val profileMatcher = UriDeepLinkMatcher(
        uriPattern = DeepLinkUri("https://example.com/users/{id}?name={name}"),
        serializer = Profile.serializer(),
    )

    @Test
    fun deepLinkUriParsesComponentsAndQueryParameters() {
        val uri = DeepLinkUri("https://example.com/users/42?name=alice&tag=a&tag=b#bio")
        assertEquals("https", uri.getScheme())
        assertEquals("example.com", uri.getAuthority())
        assertEquals(listOf("", "users", "42"), uri.getPathSegments())
        assertEquals("name=alice&tag=a&tag=b", uri.getQuery())
        assertEquals("bio", uri.getFragment())
        assertEquals(listOf("alice"), uri.getQueryParameters("name"))
        assertEquals(listOf("a", "b"), uri.getQueryParameters("tag"))
        assertEquals(setOf("name", "tag"), uri.getQueryParameterNames())
        assertTrue(uri.isHierarchical())
    }

    @Test
    fun requestExtrasSupportDslAndSetOperations() {
        val keyA = object : RequestExtrasKey<Int> {}
        val keyB = object : RequestExtrasKey<String> {}
        val first = requestExtras {
            put(keyA, 1)
            put(keyB, "a")
        }
        val second = requestExtras { put(keyA, 2) }
        assertEquals(2, first.size)
        assertEquals(1, first[keyA])
        assertEquals("a", first[keyB])
        assertEquals(2, (first + second)[keyA])
        assertNull((first - second)[keyA])
        assertTrue(first.contains(keyB))
        assertTrue(emptyRequestExtras().isEmpty())
    }

    @Test
    fun staticKeyMatcherAppliesMimeTypeFilter() {
        val matcher = StaticKeyDeepLinkMatcher(
            key = Section(1),
            filters = listOf(DeepLinkMatcher.mimeTypeFilter("text/plain")),
        )
        val matching = DeepLinkRequest(
            extras = requestExtras {
                put(DeepLinkRequest.Companion.MimeTypeExtrasKey, "TEXT/PLAIN")
            },
        )
        val missing = DeepLinkRequest(uri = "https://example.com/other")
        assertEquals(Section(1), matcher.match(matching)?.key)
        assertNull(matcher.match(missing))
    }

    @Test
    fun uriMatcherExtractsPathAndQueryArguments() {
        val request = DeepLinkRequest("https://example.com/users/42?name=alice")
        val result = assertNotNull(profileMatcher.match(request))
        assertEquals(Profile(42, "alice"), result.key)
        assertEquals(mapOf("id" to listOf("42"), "name" to listOf("alice")), result.arguments)
    }

    @Test
    fun uriMatcherRejectsMissingRequiredArguments() {
        val request = DeepLinkRequest("https://example.com/users/42")
        assertNull(profileMatcher.match(request))
    }

    @Test
    fun backStackMatcherBuildsStackAndComparesMatches() {
        val stackMatcher = profileMatcher.withBackStack { result ->
            listOf(Section(1), result.key)
        }
        val match = assertNotNull(
            stackMatcher.match(DeepLinkRequest("https://example.com/users/7?name=bob")),
        )
        assertEquals(listOf<NavKey>(Section(1), Profile(7, "bob")), match.backStack)

        val exact = UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("https://example.com/users/42"),
            serializer = QueryOnly.serializer(),
        ).match(DeepLinkRequest("https://example.com/users/42"))
        val parameterized = UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("https://example.com/users/{id}"),
            serializer = QueryOnly.serializer(),
        ).match(DeepLinkRequest("https://example.com/users/42"))
        assertNotNull(exact)
        assertNotNull(parameterized)
        assertTrue(exact.compareTo(parameterized) > 0)
    }

    @Test
    fun actionFilterMatchesActionExtras() {
        val matcher = StaticKeyDeepLinkMatcher(
            key = Section(3),
            filters = listOf(DeepLinkMatcher.actionFilter("com.example.OPEN")),
        )
        val matching = DeepLinkRequest(
            uri = "https://example.com/other",
            extras = DeepLinkRequest.actionExtra("com.example.open"),
        )
        val missing = DeepLinkRequest(uri = "https://example.com/other")
        assertEquals(Section(3), matcher.match(matching)?.key)
        assertNull(matcher.match(missing))
    }

    @Test
    fun deepLinkUriSupportsRelativePatterns() {
        val relative = UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("example.com/users/{id}"),
            serializer = Section.serializer(),
        )
        val result = assertNotNull(relative.match(DeepLinkRequest("https://example.com/users/12")))
        assertEquals(Section(12), result.key)
    }

    @Test
    fun deepLinkSerializerRoundTripsStrings() {
        val serializer = object : DeepLinkSerializer<Section>() {
            override val serialName: String = "section"
            override fun serialize(value: Section): String = value.id.toString()
            override fun deserialize(value: String): Section = Section(value.toInt())
        }
        val encoded = Json.encodeToString(serializer, Section(5))
        assertEquals("\"5\"", encoded)
        assertEquals(Section(5), Json.decodeFromString(serializer, encoded))
    }
}
