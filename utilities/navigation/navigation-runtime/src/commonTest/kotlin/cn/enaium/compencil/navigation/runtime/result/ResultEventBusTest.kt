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

package cn.enaium.compencil.navigation.runtime.result

import cn.enaium.compencil.navigation.runtime.NavEntry
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.State
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ResultEventBusTest {

    @Test
    fun resultEffectReceivesSentResults() {
        val results = mutableListOf<String>()
        var bus: ResultEventBus? = null
        UiComposition().use { ui ->
            ui.setContent {
                val current = rememberResultEventBus()
                bus = current
                CompositionLocalProvider(LocalResultEventBus provides current) {
                    ResultEffect<String> { results += it }
                }
            }
            ui.render(100, 100)
            requireNotNull(bus).sendResult("hello")
            requireNotNull(bus).sendResult("world")
            ui.sendFrame(1_000_000)
            ui.render(100, 100)
        }
        assertEquals(listOf("hello", "world"), results)
    }

    @Test
    fun conflateAsStateTracksLatestResult() {
        var state: State<Int>? = null
        var bus: ResultEventBus? = null
        UiComposition().use { ui ->
            ui.setContent {
                val current = rememberResultEventBus()
                bus = current
                state = current.conflateAsState("count", 0)
            }
            ui.render(100, 100)
            assertEquals(0, state!!.value)
            bus!!.sendResult("count", 7)
            ui.sendFrame(1_000_000)
            ui.render(100, 100)
            assertEquals(7, state!!.value)
            bus!!.removeResult("count")
        }
    }

    @Test
    fun removeAllResultsClearsEveryPendingKey() {
        val bus = ResultEventBus()
        bus.sendResult("first", 1)
        bus.sendResult("second", 2)
        assertTrue(bus.channelMap.isNotEmpty())
        bus.removeAllResults()
        assertTrue(bus.channelMap.isEmpty())
    }

    @Test
    fun decoratorProvidesItsBusToEntryContent() {
        val bus = ResultEventBus()
        var captured: ResultEventBus? = null
        val entry = NavEntry("home") {
            captured = LocalResultEventBus.current
            Text("home")
        }
        val decorator = ResultEventBusNavEntryDecorator<String>(bus)
        UiComposition().use { ui ->
            ui.setContent {
                with(decorator) {
                    decorate(entry)
                }
            }
            ui.render(100, 100)
        }
        assertSame(bus, captured)
    }
}
