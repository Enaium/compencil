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

import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.ui.UiComposition
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class ReflectionNavBackStackTest {

    @Serializable
    internal data object Home : NavKey

    @Serializable
    internal data class Detail(val id: Int) : NavKey

    @Test
    fun varargOverloadRestoresOnJvm() {
        var stack: NavBackStack<NavKey>? = null
        val content: @Composable () -> Unit = {
            stack = rememberNavBackStack(Home)
        }
        val saved = UiComposition().use { ui ->
            ui.setContent(content)
            ui.render(100, 100)
            requireNotNull(stack).add(Detail(11))
            ui.render(100, 100)
            ui.saveSavedState()
        }
        UiComposition(initialSavedState = saved).use { ui ->
            ui.setContent(content)
            ui.render(100, 100)
            assertEquals(listOf<NavKey>(Home, Detail(11)), stack?.toList())
        }
    }
}
