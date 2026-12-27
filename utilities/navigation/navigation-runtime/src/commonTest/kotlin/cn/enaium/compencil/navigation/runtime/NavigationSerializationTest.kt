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

package cn.enaium.compencil.navigation.runtime

import cn.enaium.compencil.lifecycle.serialization.SavedStateConfiguration
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.navigation.runtime.serialization.NavBackStackSerializer
import cn.enaium.compencil.runtime.mutableStateListOf
import cn.enaium.compencil.ui.UiComposition
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationSerializationTest {

    @Serializable
    private data object Home : NavKey

    @Serializable
    private data class Detail(val id: Int) : NavKey

    private val module = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Home::class, Home.serializer())
            subclass(Detail::class, Detail.serializer())
        }
    }

    @Test
    fun navBackStackSupportsSnapshotStateListBacking() {
        val backing = mutableStateListOf<NavKey>(Home)
        val stack = NavBackStack(backing)
        stack.add(Detail(4))
        assertEquals(listOf(Home, Detail(4)), stack.toList())
        assertEquals(Detail(4), backing.last())
    }

    @Test
    fun navBackStackSerializerRoundTripsWithSerializerModule() {
        val json = Json { serializersModule = module }
        val serializer = NavBackStackSerializer<NavKey>()
        val original = NavBackStack<NavKey>(Home, Detail(7), Home)
        val encoded = json.encodeToString(serializer, original)
        val decoded = json.decodeFromString(serializer, encoded)
        assertEquals(listOf<NavKey>(Home, Detail(7), Home), decoded.toList())
    }

    @Test
    fun rememberNavBackStackRestoresFromSavedStateConfiguration() {
        val configuration = SavedStateConfiguration(module)
        var currentStack: NavBackStack<NavKey>? = null
        val content: @Composable () -> Unit = {
            SaveableStack(configuration) { currentStack = it }
        }
        val saved = UiComposition().use { ui ->
            ui.setContent(content)
            ui.render(100, 100)
            val stack = requireNotNull(currentStack)
            stack.add(Detail(9))
            ui.render(100, 100)
            ui.saveSavedState()
        }

        currentStack = null
        val restored = UiComposition(initialSavedState = saved).use { ui ->
            ui.setContent(content)
            ui.render(100, 100)
            requireNotNull(currentStack).toList()
        }
        val secondStack = currentStack
        assertEquals(listOf<NavKey>(Home, Detail(9)), restored)
        assertTrue(secondStack!!.isNotEmpty())
    }

    @Composable
    private fun SaveableStack(
        configuration: SavedStateConfiguration,
        onStack: (NavBackStack<NavKey>) -> Unit,
    ) {
        onStack(rememberNavBackStack(configuration, Home))
    }
}
