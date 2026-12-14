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

import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals

class DecoratedNavEntriesTest {

    private data object Home : NavKey
    private data object Detail : NavKey

    @Test
    fun poppedEntryThatWasNeverComposedStillGetsDecoratorCleanup() {
        val backStack = NavBackStack<NavKey>(Home, Detail)
        val popped = ArrayList<Any>()
        val decorator = NavEntryDecorator<NavKey>(onPop = { popped += it }) { entry ->
            entry.Content()
        }

        UiComposition().use { ui ->
            ui.setContent {
                rememberDecoratedNavEntries(
                    backStack = backStack,
                    entryDecorators = listOf(decorator),
                ) { key ->
                    NavEntry(key, contentKey = key.toString()) {}
                }
            }
            ui.render(320, 240)
            backStack.removeLastOrNull()
            ui.render(320, 240)
        }

        assertEquals(listOf<Any>("Detail"), popped)
    }
}
