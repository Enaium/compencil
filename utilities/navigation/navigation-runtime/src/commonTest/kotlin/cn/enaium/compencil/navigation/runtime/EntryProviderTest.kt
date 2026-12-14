/*
 * Copyright © 2025 The Android Open Source Project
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
