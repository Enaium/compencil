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

import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.AnnotatedString
import cn.enaium.compencil.runtime.mutableStateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InputParityTest {

    @Test
    fun clipboardMemoryManagerStoresTextAcrossReads() {
        MemoryClipboardManager.clear()
        assertNull(MemoryClipboardManager.getText())
        assertNull(LocalClipboardManager.current.getText())
        LocalClipboardManager.current.setText(AnnotatedString("hello"))
        assertEquals("hello", MemoryClipboardManager.getText()?.text)
        LocalClipboardManager.current.setText("world")
        assertEquals("world", LocalClipboardManager.current.getText()?.text)
        MemoryClipboardManager.clear()
        assertNull(MemoryClipboardManager.getText())
    }

    @Test
    fun coroutinePointerInputTracksMultiplePointersIndependently() {
        UiComposition().use { ui ->
            val eventsA = mutableListOf<Triple<Int, PointerEventType, Offset>>()
            val eventsB = mutableListOf<Triple<Int, PointerEventType, Offset>>()
            val sizes = mutableListOf<Int>()
            ui.setContent {
                Row {
                    Box(
                        Modifier.size(50.dp, 50.dp).pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.first()
                                    sizes.add(change.size.width)
                                    eventsA.add(Triple(change.id, change.type, change.localPosition))
                                }
                            }
                        },
                    ) {}
                    Box(
                        Modifier.size(50.dp, 50.dp).pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.first()
                                    eventsB.add(Triple(change.id, change.type, change.localPosition))
                                }
                            }
                        },
                    ) {}
                }
            }
            ui.render(100, 50)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f), pointerId = 1))
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(60f, 10f), pointerId = 2))
            // Pointer 1 is captured by box A even after moving over box B.
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(60f, 40f), pointerId = 1))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(60f, 40f), pointerId = 1))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(60f, 10f), pointerId = 2))
            assertEquals(
                listOf(
                    Triple(1, PointerEventType.Press, Offset(10f, 10f)),
                    Triple(1, PointerEventType.Move, Offset(60f, 40f)),
                    Triple(1, PointerEventType.Release, Offset(60f, 40f)),
                ),
                eventsA,
            )
            assertEquals(
                listOf(
                    Triple(2, PointerEventType.Press, Offset(10f, 10f)),
                    Triple(2, PointerEventType.Release, Offset(10f, 10f)),
                ),
                eventsB,
            )
            assertTrue(sizes.isNotEmpty() && sizes.all { it == 50 })
        }
    }

    @Test
    fun consumedPointerInputStopsDispatchToOtherHandlers() {
        UiComposition().use { ui ->
            val log = mutableListOf<String>()
            ui.setContent {
                Box(
                    Modifier.size(100.dp).pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val change = awaitPointerEvent().changes.first()
                                if (change.type == PointerEventType.Press) log.add("parent")
                            }
                        }
                    },
                ) {
                    Box(
                        Modifier.size(50.dp).pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val change = awaitPointerEvent().changes.first()
                                    if (change.type == PointerEventType.Press && !change.isConsumed) {
                                        log.add("child")
                                        change.consume()
                                    }
                                }
                            }
                        },
                    ) {}
                }
            }
            ui.render(100, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            assertEquals(listOf("child"), log)
        }
    }

    @Test
    fun detectTapGesturesRecognizesTapDoubleTapLongPressAndPress() {
        UiComposition().use { ui ->
            var taps = 0
            var presses = 0
            var doubleTaps = 0
            var doubleTapSingles = 0
            var longPresses = 0
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 30.dp).pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { presses++ },
                                onTap = { taps++ },
                            )
                        },
                    ) {}
                    Box(
                        Modifier.size(100.dp, 30.dp).pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { doubleTaps++ },
                                onTap = { doubleTapSingles++ },
                            )
                        },
                    ) {}
                    Box(
                        Modifier.size(100.dp, 30.dp).pointerInput(Unit) {
                            detectTapGestures(onLongPress = { longPresses++ })
                        },
                    ) {}
                }
            }
            ui.render(100, 90)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            // Single tap on the first box.
            pointer(PointerEventType.Press, 10f, 10f, 100)
            pointer(PointerEventType.Release, 10f, 10f, 150)
            assertEquals(1, taps)
            assertEquals(1, presses)
            // Double tap on the second box.
            pointer(PointerEventType.Press, 10f, 50f, 1_000)
            pointer(PointerEventType.Release, 10f, 50f, 1_050)
            pointer(PointerEventType.Press, 12f, 52f, 1_100)
            pointer(PointerEventType.Release, 12f, 52f, 1_150)
            assertEquals(1, doubleTaps)
            assertEquals(0, doubleTapSingles)
            // Long press on the third box via event timestamps.
            pointer(PointerEventType.Press, 10f, 80f, 2_000)
            pointer(PointerEventType.Release, 10f, 80f, 2_600)
            assertEquals(1, longPresses)
            assertEquals(1, taps)
        }
    }

    @Test
    fun detectDragGesturesReportsStartDeltasEndAndDragModifierConsumesDeltas() {
        UiComposition().use { ui ->
            val deltas = mutableListOf<Offset>()
            var startX = -1f
            var ends = 0
            var draggableTotal = 0f
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 40.dp).pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { startX = it.x },
                                onDragEnd = { ends++ },
                            ) { change, dragAmount ->
                                deltas.add(dragAmount)
                                change.consume()
                            }
                        },
                    ) {}
                    val dragState = rememberDraggableState { draggableTotal += it }
                    Box(
                        Modifier.size(100.dp, 40.dp).draggable(dragState, Orientation.Horizontal),
                    ) {}
                }
            }
            ui.render(100, 80)
            fun pointer(type: PointerEventType, x: Float, y: Float) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y)))
            }
            pointer(PointerEventType.Press, 10f, 10f)
            pointer(PointerEventType.Move, 14f, 10f)
            pointer(PointerEventType.Move, 40f, 10f)
            pointer(PointerEventType.Move, 60f, 10f)
            pointer(PointerEventType.Release, 60f, 10f)
            assertEquals(10f, startX)
            assertEquals(listOf(Offset(30f, 0f), Offset(20f, 0f)), deltas)
            assertEquals(1, ends)

            pointer(PointerEventType.Press, 10f, 50f)
            pointer(PointerEventType.Move, 30f, 50f)
            pointer(PointerEventType.Move, 50f, 50f)
            pointer(PointerEventType.Release, 50f, 50f)
            assertEquals(40f, draggableTotal)
        }
    }

    @Test
    fun detectDragGesturesAfterLongPressWaitsForLongPressTimeout() {
        UiComposition().use { ui ->
            val deltas = mutableListOf<Offset>()
            var started = 0
            var ended = 0
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 40.dp).pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { started++ },
                            onDragEnd = { ended++ },
                        ) { change, dragAmount ->
                            deltas.add(dragAmount)
                            change.consume()
                        }
                    },
                ) {}
            }
            ui.render(100, 40)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            pointer(PointerEventType.Press, 10f, 10f, 0)
            pointer(PointerEventType.Move, 10f, 10f, 600)
            pointer(PointerEventType.Move, 40f, 10f, 620)
            pointer(PointerEventType.Release, 40f, 10f, 640)
            assertEquals(1, started)
            assertEquals(listOf(Offset(30f, 0f)), deltas)
            assertEquals(1, ended)
        }
    }

    @Test
    fun rawPointerInputDragCoordinatesStayInThePressFrameWhileTheNodeMoves() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val origin = mutableStateOf(Offset.Zero)
            var dragX = Float.NaN
            ui.setContent {
                val current = origin.value
                Box(
                    Modifier
                        .offset(x = current.x.dp, y = current.y.dp)
                        .size(100.dp, 40.dp)
                        .pointerInput { change ->
                            when (change.type) {
                                PointerEventType.Press -> {
                                    dragX = change.localPosition.x
                                    change.consume()
                                }
                                PointerEventType.Move -> if (!dragX.isNaN()) {
                                    val dx = change.localPosition.x - dragX
                                    dragX = change.localPosition.x
                                    origin.value = origin.value + Offset(dx, 0f)
                                    change.consume()
                                }
                                PointerEventType.Release -> dragX = Float.NaN
                                else -> Unit
                            }
                        },
                ) {}
            }
            ui.render(300, 200)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f), uptimeMillis = 0))
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(30f, 10f), uptimeMillis = 16))
            ui.render(300, 200)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(50f, 10f), uptimeMillis = 32))
            ui.render(300, 200)
            ui.pointerEvent(PointerEvent(PointerEventType.Move, Offset(70f, 10f), uptimeMillis = 48))
            ui.render(300, 200)
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(70f, 10f), uptimeMillis = 64))
            assertEquals(Offset(60f, 0f), origin.value)
        }
    }

    @Test
    fun longPressDragDeltasStayStableWhenTheNodeMovesUnderThePointer() {
        UiComposition().use { ui ->
            ui.density = Density(1f, 1f)
            val origin = mutableStateOf(Offset.Zero)
            val deltas = mutableListOf<Offset>()
            var started = 0
            ui.setContent {
                val current = origin.value
                Box(
                    Modifier
                        .offset(x = current.x.dp, y = current.y.dp)
                        .size(100.dp, 40.dp)
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { started++ },
                            ) { change, dragAmount ->
                                deltas.add(dragAmount)
                                origin.value += dragAmount
                                change.consume()
                            }
                        },
                ) {}
            }
            ui.render(300, 200)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            pointer(PointerEventType.Press, 10f, 10f, 0)
            pointer(PointerEventType.Move, 10f, 10f, 600)
            ui.render(300, 200)
            pointer(PointerEventType.Move, 30f, 10f, 620)
            ui.render(300, 200)
            pointer(PointerEventType.Move, 50f, 10f, 640)
            ui.render(300, 200)
            pointer(PointerEventType.Move, 70f, 10f, 660)
            ui.render(300, 200)
            pointer(PointerEventType.Release, 70f, 10f, 680)
            assertEquals(1, started)
            assertEquals(listOf(Offset(20f, 0f), Offset(20f, 0f), Offset(20f, 0f)), deltas)
            assertEquals(Offset(60f, 0f), origin.value)
        }
    }

    @Test
    fun pointerInputRestartsWhenKeysChange() {
        UiComposition().use { ui ->
            val key = mutableStateOf(0)
            val log = mutableListOf<String>()
            ui.setContent {
                val generation = key.value
                Box(
                    Modifier.size(100.dp, 40.dp).pointerInput(generation) {
                        awaitPointerEventScope {
                            while (true) {
                                val change = awaitPointerEvent().changes.first()
                                log.add("$generation:${change.type}")
                            }
                        }
                    },
                ) {}
            }
            ui.render(100, 40)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
            assertEquals(listOf("0:Press", "0:Release"), log)
            log.clear()
            key.value = 1
            ui.render(100, 40)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
            assertEquals(listOf("1:Press", "1:Release"), log)
        }
    }

    @Test
    fun combinedClickableHandlesDoubleAndLongClickWithoutSingleClick() {
        UiComposition().use { ui ->
            var clicks = 0
            var doubleClicks = 0
            var longClicks = 0
            var simpleClicks = 0
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 30.dp).combinedClickable(
                            onLongClick = { longClicks++ },
                            onDoubleClick = { doubleClicks++ },
                            onClick = { clicks++ },
                        ),
                    ) {}
                    Box(
                        Modifier.size(100.dp, 30.dp).combinedClickable(onClick = { simpleClicks++ }),
                    ) {}
                }
            }
            ui.render(100, 60)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            // Double click on the first box.
            pointer(PointerEventType.Press, 10f, 10f, 100)
            pointer(PointerEventType.Release, 10f, 10f, 120)
            pointer(PointerEventType.Press, 10f, 10f, 160)
            pointer(PointerEventType.Release, 10f, 10f, 180)
            assertEquals(1, doubleClicks)
            assertEquals(0, clicks)
            // Long click on the first box using synthetic timestamps.
            pointer(PointerEventType.Press, 10f, 10f, 1_000)
            pointer(PointerEventType.Release, 10f, 10f, 1_600)
            assertEquals(1, longClicks)
            assertEquals(0, clicks)
            // A combinedClickable without long/double click behaves like clickable.
            pointer(PointerEventType.Press, 10f, 40f, 2_000)
            pointer(PointerEventType.Release, 10f, 40f, 2_020)
            assertEquals(1, simpleClicks)
        }
    }

    @Test
    fun selectableAndToggleableExposeSemanticsAndHandleInput() {
        UiComposition().use { ui ->
            val selected = mutableStateOf(false)
            val toggled = mutableStateOf(false)
            ui.setContent {
                Column {
                    Box(
                        Modifier.size(100.dp, 30.dp).selectable(
                            selected = selected.value,
                            role = SemanticsRole.Tab,
                        ) { selected.value = true }.semantics { testTag = "selectable" },
                    ) {}
                    Box(
                        Modifier.size(100.dp, 30.dp).toggleable(
                            value = toggled.value,
                            role = SemanticsRole.Switch,
                        ) { toggled.value = it }.semantics { testTag = "toggleable" },
                    ) {}
                }
            }
            ui.render(100, 60)
            fun node(tag: String): SemanticsNode =
                assertNotNull(ui.semanticsTree()).descendants().first { it.properties.testTag == tag }
            val selectable = node("selectable")
            assertEquals(SemanticsRole.Tab, selectable.properties.role)
            assertEquals(false, selectable.properties.selected)
            assertNotNull(selectable.properties.onClick).invoke()
            assertTrue(selected.value)
            ui.render(100, 60)
            assertEquals(true, node("selectable").properties.selected)

            val toggle = node("toggleable")
            assertEquals(SemanticsRole.Switch, toggle.properties.role)
            assertEquals(false, toggle.properties.toggleableState)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 40f)))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 40f)))
            assertTrue(toggled.value)
            ui.render(100, 60)
            assertEquals(true, node("toggleable").properties.toggleableState)
        }
    }

    @Test
    fun ancestorConsumedMoveCancelsDroppedGestureAndNextPressStartsFresh() {
        UiComposition().use { ui ->
            var starts = 0
            var ends = 0
            var cancels = 0
            val startsAt = mutableListOf<Offset>()
            val deltas = mutableListOf<Offset>()
            var consumeMoves = true
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 60.dp).pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val change = awaitPointerEvent().changes.first()
                                if (consumeMoves && change.type == PointerEventType.Move) change.consume()
                            }
                        }
                    },
                ) {
                    Box(
                        Modifier.size(100.dp, 60.dp).pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    starts++
                                    startsAt.add(it)
                                },
                                onDragEnd = { ends++ },
                                onDragCancel = { cancels++ },
                            ) { change, dragAmount ->
                                deltas.add(dragAmount)
                                change.consume()
                            }
                        },
                    ) {}
                }
            }
            ui.render(100, 60)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            // The child moves within touch slop; the ancestor consumes the move and
            // drops the child from the captured path.
            pointer(PointerEventType.Press, 10f, 10f, 0)
            pointer(PointerEventType.Move, 13f, 10f, 10)
            pointer(PointerEventType.Release, 13f, 10f, 20)
            assertEquals(0, starts)
            assertEquals(0, cancels)

            // A new press must begin a fresh gesture at the new down position.
            consumeMoves = false
            pointer(PointerEventType.Press, 70f, 10f, 100)
            pointer(PointerEventType.Move, 80f, 10f, 110)
            pointer(PointerEventType.Move, 90f, 10f, 120)
            pointer(PointerEventType.Release, 90f, 10f, 130)
            assertEquals(1, starts)
            assertEquals(listOf(Offset(70f, 10f)), startsAt)
            assertEquals(listOf(Offset(10f, 0f), Offset(10f, 0f)), deltas)
            assertEquals(1, ends)
            assertEquals(0, cancels)
        }
    }

    @Test
    fun combinedClickableDragPastLongPressTimeoutDoesNotFireLongOrClick() {
        UiComposition().use { ui ->
            var clicks = 0
            var doubleClicks = 0
            var longClicks = 0
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 30.dp).combinedClickable(
                        onLongClick = { longClicks++ },
                        onDoubleClick = { doubleClicks++ },
                        onClick = { clicks++ },
                    ),
                ) {}
            }
            ui.render(100, 30)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            pointer(PointerEventType.Press, 10f, 10f, 0)
            pointer(PointerEventType.Move, 60f, 10f, 100)
            pointer(PointerEventType.Release, 60f, 10f, 700)
            assertEquals(0, longClicks)
            assertEquals(0, clicks)
            assertEquals(0, doubleClicks)
        }
    }

    @Test
    fun combinedClickableSecondPressLongOrDragRestoresFirstClick() {
        UiComposition().use { ui ->
            var clicks = 0
            var doubleClicks = 0
            var longClicks = 0
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 30.dp).combinedClickable(
                        onLongClick = { longClicks++ },
                        onDoubleClick = { doubleClicks++ },
                        onClick = { clicks++ },
                    ),
                ) {}
            }
            ui.render(100, 30)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            // First tap remains pending for double-click detection.
            pointer(PointerEventType.Press, 10f, 10f, 100)
            pointer(PointerEventType.Release, 10f, 10f, 120)
            assertEquals(0, clicks)
            // Second press within double-tap timeout becomes a long click.
            pointer(PointerEventType.Press, 10f, 10f, 200)
            pointer(PointerEventType.Release, 10f, 10f, 750)
            assertEquals(1, clicks)
            assertEquals(1, longClicks)
            assertEquals(0, doubleClicks)

            // Second press within double-tap timeout becomes a drag.
            clicks = 0
            longClicks = 0
            pointer(PointerEventType.Press, 10f, 10f, 1_100)
            pointer(PointerEventType.Release, 10f, 10f, 1_120)
            pointer(PointerEventType.Press, 10f, 10f, 1_200)
            pointer(PointerEventType.Move, 60f, 10f, 1_220)
            assertEquals(1, clicks)
            pointer(PointerEventType.Release, 60f, 10f, 1_260)
            assertEquals(1, clicks)
            assertEquals(0, longClicks)
            assertEquals(0, doubleClicks)
        }
    }

    @Test
    fun detectTapGesturesRestoresFirstTapWhenSecondPressBecomesLongPress() {
        UiComposition().use { ui ->
            var taps = 0
            var doubleTaps = 0
            var longPresses = 0
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 30.dp).pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { doubleTaps++ },
                            onLongPress = { longPresses++ },
                            onTap = { taps++ },
                        )
                    },
                ) {}
            }
            ui.render(100, 30)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            pointer(PointerEventType.Press, 10f, 10f, 100)
            pointer(PointerEventType.Release, 10f, 10f, 120)
            assertEquals(0, taps)
            pointer(PointerEventType.Press, 10f, 10f, 200)
            pointer(PointerEventType.Release, 10f, 10f, 800)
            assertEquals(1, taps)
            assertEquals(1, longPresses)
            assertEquals(0, doubleTaps)
        }
    }

    @Test
    fun detectDragGesturesAfterLongPressDoesNotCancelBeforeStartAndStopsAfterSlopFailure() {
        UiComposition().use { ui ->
            var starts = 0
            var ends = 0
            var cancels = 0
            ui.setContent {
                Box(
                    Modifier.size(100.dp, 40.dp).pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { starts++ },
                            onDragEnd = { ends++ },
                            onDragCancel = { cancels++ },
                        ) { change, _ ->
                            change.consume()
                        }
                    },
                ) {}
            }
            ui.render(100, 40)
            fun pointer(type: PointerEventType, x: Float, y: Float, time: Long) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y), uptimeMillis = time))
            }
            pointer(PointerEventType.Press, 10f, 10f, 0)
            pointer(PointerEventType.Move, 50f, 10f, 100)
            pointer(PointerEventType.Release, 50f, 10f, 120)
            assertEquals(0, starts)
            assertEquals(0, cancels)
            assertEquals(0, ends)

            pointer(PointerEventType.Press, 10f, 10f, 1_000)
            pointer(PointerEventType.Move, 10f, 10f, 1_600)
            pointer(PointerEventType.Move, 30f, 10f, 1_620)
            pointer(PointerEventType.Release, 30f, 10f, 1_640)
            assertEquals(1, starts)
            assertEquals(0, cancels)
            assertEquals(1, ends)
        }
    }

    @Test
    fun draggableCallbacksUseLatestRecompositionValues() {
        UiComposition().use { ui ->
            val generation = mutableStateOf(0)
            var startedAt = -1
            var stoppedAt = -1
            var dragTotal = 0f
            ui.setContent {
                val current = generation.value
                val dragState = rememberDraggableState { dragTotal += it }
                Box(
                    Modifier.size(100.dp, 40.dp).draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStarted = { startedAt = current },
                        onDragStopped = { stoppedAt = current },
                    ),
                ) {}
            }
            ui.render(100, 40)
            generation.value = 2
            ui.render(100, 40)
            fun pointer(type: PointerEventType, x: Float, y: Float) {
                ui.pointerEvent(PointerEvent(type, Offset(x, y)))
            }
            pointer(PointerEventType.Press, 10f, 10f)
            pointer(PointerEventType.Move, 30f, 10f)
            pointer(PointerEventType.Move, 50f, 10f)
            pointer(PointerEventType.Release, 50f, 10f)
            assertEquals(2, startedAt)
            assertEquals(2, stoppedAt)
            assertEquals(40f, dragTotal)
        }
    }
}

private fun SemanticsNode.descendants(): List<SemanticsNode> =
    children + children.flatMap { it.descendants() }
