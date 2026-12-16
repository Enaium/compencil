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

package cn.enaium.compencil.navigation.sample

import cn.enaium.compencil.material3.MaterialTheme
import cn.enaium.compencil.material3.lightColorScheme
import cn.enaium.compencil.navigation.runtime.NavBackStack
import cn.enaium.compencil.navigation.runtime.NavKey
import cn.enaium.compencil.ui.SemanticsNode
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationSampleTest {

    @Test
    fun detailAndDialogRoundTripThroughTheBackStack() {
        val backStack = NavBackStack<NavKey>(Home)
        UiComposition().use { ui ->
            ui.setContent {
                MaterialTheme(lightColorScheme()) {
                    NavigationSampleContent(backStack)
                }
            }

            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("Navigation sample"))

            backStack.add(Details(7))
            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("key = Details(id = 7)"))

            backStack.add(AboutDialog)
            ui.render(720, 640)
            assertTrue(labels(ui.semanticsTree()).contains("About this sample"))

            assertTrue(ui.dispatchBack())
            ui.render(720, 640)
            assertEquals(2, backStack.size)
            assertTrue(labels(ui.semanticsTree()).contains("key = Details(id = 7)"))

            assertTrue(ui.dispatchBack())
            ui.render(720, 640)
            assertEquals(1, backStack.size)
            assertTrue(labels(ui.semanticsTree()).contains("Navigation sample"))
        }
    }

    private fun labels(node: SemanticsNode?): List<String> = buildList {
        if (node == null) return@buildList
        node.properties.label?.let(::add)
        node.children.forEach { addAll(labels(it)) }
    }
}
