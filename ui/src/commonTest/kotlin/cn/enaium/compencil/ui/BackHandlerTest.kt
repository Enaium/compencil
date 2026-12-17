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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackHandlerTest {

    @Test
    fun dispatcherUsesMostRecentEnabledHandlerAndDisposal() {
        val dispatcher = BackDispatcherImpl()
        val calls = ArrayList<String>()
        val outerRegistration = dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult {
                calls += "outer"
                return BackResult.Consumed
            }
        })
        val innerRegistration = dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult {
                calls += "inner"
                return BackResult.Consumed
            }
        })
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(listOf("inner"), calls)

        innerRegistration.dispose()
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(listOf("inner", "outer"), calls)

        outerRegistration.dispose()
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBack())
    }

    @Test
    fun disabledHandlersAreSkipped() {
        val dispatcher = BackDispatcherImpl()
        var called = 0
        dispatcher.register(object : BackHandlerEntry {
            override val enabled: Boolean = false
            override fun onBack(event: BackEvent): BackResult {
                called++
                return BackResult.Consumed
            }
        })
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBack())
        assertEquals(0, called)
        assertFalse(dispatcher.hasEnabledHandlers)
    }


    @Test
    fun predictiveBackDeliversStartedProgressAndCancel() {
        val dispatcher = BackDispatcherImpl()
        val log = ArrayList<String>()
        dispatcher.register(object : PredictiveBackHandler {
            override fun onBack(event: BackEvent): BackResult {
                log += "back"
                return BackResult.Consumed
            }

            override fun onBackStarted(event: BackEvent) {
                log += "start:${event.progress}:${event.edge}"
            }

            override fun onBackProgressed(event: BackEvent) {
                log += "progress:${event.progress}"
            }

            override fun onBackCancelled() {
                log += "cancel"
            }

            override fun onBackCommitted() {
                log += "commit"
            }
        })
        assertTrue(dispatcher.dispatchBackStarted(BackEvent(0.25f, BackEdge.Left)))
        dispatcher.dispatchBackProgressed(BackEvent(0.6f, BackEdge.Left))
        dispatcher.dispatchBackCancelled()
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBackCommitted())
        assertEquals(listOf("start:0.25:Left", "progress:0.6", "cancel"), log)
    }


    @Test
    fun disablingPredictiveHandlerDuringGestureCancelsAndDoesNotCommit() {
        val dispatcher = BackDispatcherImpl()
        var enabled = true
        var cancellations = 0
        var commits = 0
        dispatcher.register(object : PredictiveBackHandler {
            override val enabled: Boolean get() = enabled
            override fun onBack(event: BackEvent): BackResult = BackResult.Consumed
            override fun onBackCancelled() {
                cancellations++
            }
            override fun onBackCommitted() {
                commits++
            }
        })
        assertTrue(dispatcher.dispatchBackStarted(BackEvent(0.1f)))
        enabled = false
        dispatcher.dispatchBackProgressed(BackEvent(0.4f))
        assertEquals(1, cancellations)
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBackCommitted())
        assertEquals(0, commits)
    }

    @Test
    fun predictiveBackCommitsExactlyOnce() {
        val dispatcher = BackDispatcherImpl()
        var backs = 0
        var commits = 0
        dispatcher.register(object : PredictiveBackHandler {
            override fun onBack(event: BackEvent): BackResult {
                backs++
                return BackResult.Consumed
            }

            override fun onBackCommitted() {
                commits++
            }
        })
        assertTrue(dispatcher.dispatchBackStarted(BackEvent(0.1f)))
        assertEquals(BackResult.Consumed, dispatcher.dispatchBackCommitted())
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBackCommitted())
        assertEquals(1, commits)
        assertEquals(0, backs)
    }

    @Test
    fun predictiveBackOnlyStartsWhenTopmostHandlerSupportsIt() {
        val dispatcher = BackDispatcherImpl()
        var predictiveStarts = 0
        var ordinaryBacks = 0
        dispatcher.register(object : PredictiveBackHandler {
            override fun onBack(event: BackEvent): BackResult = BackResult.Consumed
            override fun onBackStarted(event: BackEvent) {
                predictiveStarts++
            }
        })
        dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult {
                ordinaryBacks++
                return BackResult.Consumed
            }
        })
        assertFalse(dispatcher.dispatchBackStarted(BackEvent()))
        assertEquals(0, predictiveStarts)
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBackCommitted())
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(1, ordinaryBacks)
    }

    @Test
    fun disposingActivePredictiveHandlerCancelsSession() {
        val dispatcher = BackDispatcherImpl()
        val log = ArrayList<String>()
        val registration = dispatcher.register(object : PredictiveBackHandler {
            override fun onBack(event: BackEvent): BackResult = BackResult.Consumed
            override fun onBackCancelled() {
                log += "cancel"
            }
        })
        assertTrue(dispatcher.dispatchBackStarted(BackEvent(0.2f)))
        registration.dispose()
        assertEquals(listOf("cancel"), log)
        assertEquals(BackResult.NotConsumed, dispatcher.dispatchBackCommitted())
    }

    @Test
    fun thousandHandlersDispatchOnceAndKeepRegistrationOrder() {
        val dispatcher = BackDispatcherImpl()
        val calls = IntArray(1000)
        for (index in calls.indices) {
            dispatcher.register(object : BackHandlerEntry {
                override fun onBack(event: BackEvent): BackResult {
                    calls[index]++
                    return BackResult.Consumed
                }
            })
        }
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(1, calls[999])
        assertEquals(0, calls.sum() - 1)
    }

    @Test
    fun handlersRegisteredDuringDispatchDoNotAffectThatDispatch() {
        val dispatcher = BackDispatcherImpl()
        var registeredCalls = 0
        lateinit var registration: DisposableHandle
        registration = dispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult {
                dispatcher.register(object : BackHandlerEntry {
                    override fun onBack(innerEvent: BackEvent): BackResult {
                        registeredCalls++
                        return BackResult.Consumed
                    }
                })
                return BackResult.Consumed
            }
        })
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(0, registeredCalls)
        assertEquals(BackResult.Consumed, dispatcher.dispatchBack())
        assertEquals(1, registeredCalls)
        registration.dispose()
    }

    @Test
    fun compositionRootsHaveIsolatedDispatchers() {
        UiComposition().use { first ->
            UiComposition().use { second ->
                var firstCalls = 0
                var secondCalls = 0
                first.setContent { BackHandler { firstCalls++ } }
                second.setContent { BackHandler { secondCalls++ } }
                first.render(100, 100)
                second.render(100, 100)
                assertTrue(first.dispatchBack())
                assertEquals(1, firstCalls)
                assertEquals(0, secondCalls)
                assertTrue(second.dispatchBack())
                assertEquals(1, secondCalls)
            }
        }
    }


    @Test
    fun modalConsumesBeforeBackHandler() {
        UiComposition().use { ui ->
            var handlerCalls = 0
            var modalDismissals = 0
            ui.setContent {
                BackHandler { handlerCalls++ }
                Popup(
                    popupPositionProvider = rememberPopupPositionProvider(Rect.Empty),
                    onDismissRequest = { modalDismissals++ },
                ) {
                    Box(Modifier.fillMaxSize()) {}
                }
            }
            ui.render(200, 200)
            assertTrue(ui.dispatchBack())
            assertEquals(1, modalDismissals)
            assertEquals(0, handlerCalls)
            assertTrue(ui.keyEvent(KeyEvent(Key.Escape, true)))
            assertEquals(2, modalDismissals)
            assertEquals(0, handlerCalls)
        }
    }

    @Test
    fun closingCompositionClearsBackDispatcher() {
        val ui = UiComposition()
        var calls = 0
        ui.backDispatcher.register(object : BackHandlerEntry {
            override fun onBack(event: BackEvent): BackResult {
                calls++
                return BackResult.Consumed
            }
        })
        assertTrue(ui.backDispatcher.hasEnabledHandlers)
        ui.close()
        assertFalse(ui.backDispatcher.hasEnabledHandlers)
        assertEquals(BackResult.NotConsumed, ui.backDispatcher.dispatchBack())
        assertEquals(0, calls)
    }

    @Test
    fun compositionBackHandlerConsumesBackAndEscape() {
        UiComposition().use { ui ->
            var calls = 0
            ui.setContent {
                BackHandler {
                    calls++
                }
            }
            ui.render(100, 100)

            assertTrue(ui.dispatchBack())
            assertEquals(1, calls)

            assertTrue(ui.keyEvent(KeyEvent(Key.Escape, isPressed = true)))
            assertEquals(2, calls)
        }
    }

    @Test
    fun disabledCompositionHandlerCanBeReenabled() {
        UiComposition().use { ui ->
            var enabled by mutableStateOf(false)
            var calls = 0
            ui.setContent {
                BackHandler(enabled) {
                    calls++
                }
            }
            ui.render(100, 100)
            assertFalse(ui.dispatchBack())
            assertEquals(0, calls)

            enabled = true
            ui.render(100, 100)
            assertTrue(ui.dispatchBack())
            assertEquals(1, calls)
        }
    }

    @Test
    fun handlerIsRemovedWhenItsCompositionLeaves() {
        UiComposition().use { ui ->
            var visible by mutableStateOf(true)
            var calls = 0
            ui.setContent {
                if (visible) {
                    BackHandler {
                        calls++
                    }
                }
            }
            ui.render(100, 100)
            assertTrue(ui.dispatchBack())
            assertEquals(1, calls)

            visible = false
            ui.render(100, 100)
            assertFalse(ui.dispatchBack())
            assertEquals(1, calls)
        }
    }
}
