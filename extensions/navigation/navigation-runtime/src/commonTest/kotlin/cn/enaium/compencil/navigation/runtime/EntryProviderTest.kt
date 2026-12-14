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

package cn.enaium.compencil.navigation.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class EntryProviderTest {

    private data object Home : NavKey
    private data object Settings : NavKey
    private data class Detail(val id: Int) : NavKey
    private data object Unknown : NavKey

    private object TitleKey : NavMetadataKey<String>

    @Test
    fun typedAndClassEntriesResolveWithMetadata() {
        val provider = entryProvider<NavKey> {
            entry(Home, metadata = metadata { put(TitleKey, "Home") }) {}
            entry<Detail>(
                metadata = { key -> metadata { put(TitleKey, "Detail ${key.id}") } },
            ) { }
            entry<Settings> { }
        }

        assertEquals("Home", provider(Home).metadata[TitleKey])
        assertEquals("Detail 7", provider(Detail(7)).metadata[TitleKey])
        assertNull(provider(Settings).metadata[TitleKey])
    }

    @Test
    fun duplicateKeysAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            entryProvider<NavKey> {
                entry(Home) {}
                entry(Home) {}
            }
        }
    }

    @Test
    fun fallbackHandlesUnknownKeys() {
        val provider = entryProvider<NavKey>(
            fallback = { key -> NavEntry(key) {} },
        ) {
            entry(Home) {}
        }
        assertEquals("Unknown:${Unknown::class}", provider(Unknown).contentKey)
    }
}
