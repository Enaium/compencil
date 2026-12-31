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

import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.LayoutDirection
import cn.enaium.compencil.geometry.Offset
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.runtime.CompositionLocalProvider
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UiLayoutTest {

    private fun colorAt(renderer: SoftwareRenderer, x: Int, y: Int): Color =
        Color.fromArgb(renderer.pixels[y * renderer.width + x])

    @Test
    fun translatedAndPaddedCanvasPaintsAndReceivesInputAtItsPlacedPosition() {
        UiComposition().use { ui ->
            val offset = mutableStateOf(12)
            var hits = 0
            var local = Offset.Zero
            ui.setContent {
                Box(Modifier.size(16.dp)) {
                    Canvas(Modifier.semantics { label = "Moving canvas" }.offset(x = offset.value.dp)
                        .size(16.dp).background(Color.Blue).padding(3.dp)
                        .clipToBounds().background(Color.Red).clickable { hits++ }.pointerInput {
                            local = it.localPosition
                        }) {
                        drawRect(Rect(0f, 0f, size.width, size.height / 2f), Color.Green)
                    }
                }
            }
            val renderer = SoftwareRenderer(48, 24, Color.White)
            fun draw() = renderer.render(ui.render(48, 24))
            fun tap(x: Int) {
                val at = Offset(x.toFloat(), 5f)
                ui.pointerEvent(PointerEvent(PointerEventType.Press, at))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, at))
            }
            try {
                draw()
                assertEquals(Color.White, colorAt(renderer, 3, 3))
                assertEquals(Color.Blue, colorAt(renderer, 12, 1))
                assertEquals(Color.Green, colorAt(renderer, 22, 7))
                assertEquals(Color.Red, colorAt(renderer, 22, 8))
                val control = ui.semanticsTree()!!.children.single().children.single()
                assertEquals("Moving canvas", control.properties.label)
                assertEquals(Rect(15f, 3f, 25f, 13f), control.bounds)
                tap(22)
                assertEquals(1, hits)
                assertEquals(Offset(7f, 2f), local)
                offset.value = 27
                draw()
                assertEquals(Color.White, colorAt(renderer, 22, 5))
                tap(22)
                assertEquals(1, hits)
                tap(37)
                assertEquals(2, hits)
                assertEquals(Offset(7f, 2f), local)
            } finally { renderer.close() }
        }
    }

    @Test
    fun sizeRangesClampAndPlacementCallbacksUseRootPixels() {
        UiComposition().use { ui ->
            var placed = Rect.Empty
            ui.setContent {
                Box(Modifier.padding(start = 10.dp, top = 5.dp)) {
                    Box(
                        Modifier.widthIn(min = 30.dp, max = 40.dp)
                            .heightIn(max = 20.dp)
                            .size(80.dp)
                            .onPlaced { placed = it.boundsInRoot() },
                    ) {}
                }
            }
            ui.render(100, 50)
            val node = ui.root.children.single().children.single()
            assertEquals(40, node.width)
            assertEquals(20, node.height)
            assertEquals(Rect(10f, 5f, 50f, 25f), placed)
        }
    }

    @Test
    fun focusRequesterAndKeyHandlerReceiveKeyboardInput() {
        UiComposition().use { ui ->
            val requester = FocusRequester()
            var keys = 0
            ui.setContent {
                Box(
                    Modifier.size(10.dp)
                        .focusRequester(requester)
                        .focusable()
                        .onKeyEvent { event ->
                            if (event.key == Key.ArrowDown) {
                                keys++
                                true
                            } else false
                        },
                ) {}
            }
            ui.render(20, 20)
            requester.requestFocus()
            assertTrue(ui.keyEvent(KeyEvent(Key.ArrowDown, true)))
            assertEquals(1, keys)
        }
    }

    @Test
    fun popupContentIsNotRecomposedForCallerOrPropertyUpdates() {
        UiComposition().use { ui ->
            val open = mutableStateOf(false)
            val tick = mutableStateOf(0)
            val scrim = mutableStateOf(0f)
            val compositions = intArrayOf(0)
            ui.setContent {
                tick.value
                if (open.value) {
                    Popup(
                        popupPositionProvider = rememberPopupPositionProvider(Rect.Empty),
                        onDismissRequest = {},
                        properties = PopupProperties(scrimAlpha = scrim.value),
                    ) {
                        compositions[0]++
                        Box(Modifier.size(20.dp)) {}
                    }
                }
            }
            ui.render(40, 40)
            open.value = true
            ui.render(40, 40)
            assertEquals(1, compositions[0])
            tick.value = 1
            ui.render(40, 40)
            assertEquals(1, compositions[0], "unchanged popup arguments should not recompose content")
            scrim.value = 0.5f
            ui.render(40, 40)
            assertEquals(1, compositions[0], "scrim-only updates should not recompose content")
        }
    }

    @Test
    fun popupOverlayLayoutDoesNotRemeasurePage() {
        UiComposition().use { ui ->
            val popupSize = mutableStateOf(10.dp)
            val pageMeasures = intArrayOf(0)
            ui.setContent {
                Layout(
                    Modifier.fillMaxSize(),
                    MeasurePolicy { scope, children, constraints ->
                        pageMeasures[0]++
                        val child = children.first().measure(
                            Constraints(0, constraints.maxWidth, 0, constraints.maxHeight),
                        )
                        scope.layout(constraints.maxWidth, constraints.maxHeight) { originX, originY ->
                            child.place(originX, originY)
                        }
                    },
                ) {
                    Box(Modifier.size(20.dp)) {}
                    Popup(
                        popupPositionProvider = rememberPopupPositionProvider(Rect.Empty),
                        onDismissRequest = {},
                    ) {
                        Box(Modifier.size(popupSize.value)) {}
                    }
                }
            }
            ui.render(100, 100)
            assertEquals(1, pageMeasures[0])
            popupSize.value = 30.dp
            ui.render(100, 100)
            assertEquals(1, pageMeasures[0], "overlay layout invalidation should not remeasure page content")
        }
    }

    @Test
    fun popupRestoresCallSiteLocalsAndTreatsContentPressesAsInside() {
        UiComposition().use { ui ->
            var dismissed = 0
            ui.setContent {
                CompositionLocalProvider(LocalContentColor provides Color.Red) {
                    Popup(
                        popupPositionProvider = rememberPopupPositionProvider(Rect.Empty, margin = 4.dp),
                        onDismissRequest = { dismissed++ },
                    ) {
                        Box(
                            Modifier.size(20.dp)
                                .clickable {}.background(LocalContentColor.current),
                        ) {}
                    }
                }
            }
            val renderer = SoftwareRenderer(40, 40, Color.White)
            fun draw() = renderer.render(ui.render(40, 40))
            fun colorAt(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * renderer.width + x])
            try {
                draw()
                assertEquals(Color.Red, colorAt(10, 10))
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
                assertEquals(0, dismissed)
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(35f, 35f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(35f, 35f)))
                assertEquals(1, dismissed)
            } finally { renderer.close() }
        }
    }

    @Test
    fun popupTreatsNonInteractiveContentPressesAsInsideAndDismissesScrim() {
        UiComposition().use { ui ->
            var dismissed = 0
            ui.setContent {
                CompositionLocalProvider(LocalContentColor provides Color.Red) {
                    Popup(
                        popupPositionProvider = rememberPopupPositionProvider(Rect.Empty, margin = 4.dp),
                        onDismissRequest = { dismissed++ },
                    ) {
                        Box(Modifier.size(20.dp).background(LocalContentColor.current)) {}
                    }
                }
            }
            val renderer = SoftwareRenderer(40, 40, Color.White)
            fun draw() = renderer.render(ui.render(40, 40))
            fun colorAt(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * renderer.width + x])
            try {
                draw()
                assertEquals(Color.Red, colorAt(10, 10))
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
                assertEquals(0, dismissed)
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(35f, 35f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(35f, 35f)))
                assertEquals(1, dismissed)
            } finally { renderer.close() }
        }
    }

    @Test
    fun popupAnchoredProviderFlipsAboveInsideTheWindow() {
        UiComposition().use { ui ->
            var placed = Rect.Empty
            ui.setContent {
                Popup(
                    popupPositionProvider = rememberPopupPositionProvider(
                        Rect(80f, 40f, 90f, 50f),
                        gap = 4.dp,
                        margin = 4.dp,
                    ),
                    onDismissRequest = {},
                ) {
                    Box(Modifier.size(30.dp).onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 60)
            assertEquals(Rect(66f, 6f, 96f, 36f), placed)
        }
    }

    @Test
    fun stateBackedPopupAnchorMovesOnMeasureWithoutRecomposingContent() {
        UiComposition().use { ui ->
            val anchor = mutableStateOf(Rect(10f, 10f, 20f, 20f))
            var contentCompositions = 0
            var placed = Rect.Empty
            ui.setContent {
                Popup(
                    popupPositionProvider = rememberPopupPositionProvider(anchor, gap = 0.dp, margin = 0.dp),
                    onDismissRequest = {},
                ) {
                    contentCompositions++
                    Box(Modifier.size(10.dp).onPlaced { placed = it.boundsInRoot() }) {}
                }
            }
            ui.render(100, 100)
            assertEquals(Rect(10f, 20f, 20f, 30f), placed)
            val initialCompositions = contentCompositions
            anchor.value = Rect(40f, 50f, 50f, 60f)
            ui.render(100, 100)
            assertEquals(Rect(40f, 60f, 50f, 70f), placed)
            assertEquals(initialCompositions, contentCompositions, "moving the anchor should not recompose popup content")
        }
    }

    @Test
    fun popupScrimProgressDrawsWithoutRecomposingContent() {
        UiComposition().use { ui ->
            val progress = mutableStateOf(0f)
            var contentCompositions = 0
            ui.setContent {
                Popup(
                    popupPositionProvider = rememberPopupPositionProvider(Rect.Empty, margin = 0.dp),
                    properties = PopupProperties(
                        scrimAlpha = 1f,
                        scrimColor = Color.Black,
                        scrimAlphaState = progress,
                    ),
                ) {
                    contentCompositions++
                    Box(Modifier.size(5.dp).background(Color.Red)) {}
                }
            }
            val renderer = SoftwareRenderer(20, 20, Color.White)
            try {
                fun draw() = renderer.render(ui.render(20, 20))
                fun pixel(x: Int, y: Int): Color = colorAt(renderer, x, y)
                draw()
                assertEquals(Color.White, pixel(15, 15))
                val initialCompositions = contentCompositions
                progress.value = 0.5f
                ui.render(20, 20)
                draw()
                val shaded = pixel(15, 15)
                assertTrue(shaded.red in 100..160 && shaded.red == shaded.green && shaded.green == shaded.blue,
                    "scrim progress did not shade the background: $shaded")
                assertEquals(initialCompositions, contentCompositions, "scrim progress should not recompose popup content")
            } finally { renderer.close() }
        }
    }

    @Test
    fun popupRendersInWindowOverlayAndDismissesOutside() {
        UiComposition().use { ui ->
            val open = mutableStateOf(true)
            var dismissed = 0
            ui.setContent {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.size(10.dp, 10.dp).background(Color.Blue)) {}
                    if (open.value) {
                        Popup(
                            popupPositionProvider = rememberPopupPositionProvider(
                                Rect(10f, 10f, 20f, 20f),
                                gap = 4.dp,
                                margin = 2.dp,
                            ),
                            onDismissRequest = {
                                dismissed++
                                open.value = false
                            },
                        ) {
                            Box(Modifier.size(8.dp, 8.dp).background(Color.Red)) {}
                        }
                    }
                }
            }
            val renderer = SoftwareRenderer(20, 30, Color.White)
            fun draw() = renderer.render(ui.render(20, 30))
            fun colorAt(x: Int, y: Int): Color = Color.fromArgb(renderer.pixels[y * renderer.width + x])
            try {
                draw()
                assertEquals(Color.Blue, colorAt(5, 5))
                assertEquals(Color.Red, colorAt(11, 25))
                assertEquals(Color.White, colorAt(18, 2))
                ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(18f, 2f)))
                ui.pointerEvent(PointerEvent(PointerEventType.Release, Offset(18f, 2f)))
                assertEquals(1, dismissed)
                draw()
                assertEquals(Color.White, colorAt(11, 25))
            } finally { renderer.close() }
        }
    }

    @Test
    fun arrangedGapsContributeToTheSizeReportedToSiblings() {
        UiComposition().use { ui ->
            ui.setContent {
                Column(verticalArrangement = VerticalArrangement.spacedBy(3.dp)) {
                    Row(Modifier.width(40.dp), horizontalArrangement = HorizontalArrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(10.dp)) {}
                        Box(Modifier.weight(1f).height(10.dp)) {}
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            ui.render(80, 40)
            val column = ui.root.children.single()
            val row = column.children.first()
            assertEquals(Rect(14f, 0f, 40f, 10f), row.children.last().bounds)
            assertEquals(13, column.children.last().absoluteY)
            assertEquals(19, column.height)
        }
    }

    @Test
    fun iconAndLabelUseTheRemainingWidthFromTheLeadingEdge() {
        UiComposition().use { ui ->
            ui.setContent {
                Row(Modifier.width(60.dp), HorizontalArrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(16.dp)) {}
                    Box(Modifier.width(80.dp).height(24.dp)) {}
                }
            }
            fun positions(): List<Rect> {
                ui.render(100, 40)
                return ui.root.children.single().children.map { it.bounds }
            }
            assertEquals(listOf(Rect(0f, 0f, 16f, 16f), Rect(22f, 0f, 60f, 24f)), positions().map { it.translate(0f, -it.top) })
            ui.layoutDirection = LayoutDirection.Rtl
            val rtl = positions()
            val rowLeft = ui.root.children.single().bounds.left
            assertEquals(listOf(44f, 0f), rtl.map { it.left - rowLeft })
            assertEquals(listOf(16f, 38f), rtl.map { it.width })
        }
    }

    @Test
    fun spaceAroundDistributesBothOuterHalfGapsAndMirrorsUnequalSlots() {
        val sizes = intArrayOf(10, 20)
        assertEquals(listOf(15, 55), HorizontalArrangement.SpaceAround.arrange(90, sizes, LayoutDirection.Ltr).toList())
        assertEquals(listOf(65, 15), HorizontalArrangement.SpaceAround.arrange(90, sizes, LayoutDirection.Rtl).toList())
    }

    @Test
    fun imeBoundsIncludeTheFieldOutlineAndExcludeExteriorSpacing() {
        UiComposition().use { ui ->
            ui.setContent {
                Box(Modifier.padding(start = 9.dp, top = 12.dp).size(90.dp, 56.dp).textFieldContainer().padding(12.dp)) {
                    BasicTextField("", {}, Modifier.fillMaxSize())
                }
            }
            ui.render(120, 100)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, Offset(30f, 40f)))
            ui.render(120, 100)
            assertEquals(Rect(9f, 12f, 99f, 68f), ui.textInputBounds)
            assertEquals(21f, ui.textInputCaretBounds?.left)
        }
    }

    @Test
    fun boxFillsRootAndDrawsBackground() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Box(Modifier.fillMaxSize().background(Color.Red)) {}
            }
            val list = composition.render(100, 100)
            val renderer = SoftwareRenderer(100, 100)
            renderer.render(list)
            assertEquals(Color.Red, colorAt(renderer, 50, 50))
            assertEquals(Color.Red, colorAt(renderer, 0, 0))
        } finally {
            composition.close()
        }
    }

    @Test
    fun columnGivesUnweightedChildrenOnlyTheRemainingHeight() {
        UiComposition().use { ui ->
            ui.setContent {
                Column(Modifier.size(100.dp)) {
                    Box(Modifier.fillMaxHeight().background(Color.Red)) {}
                    Box(Modifier.fillMaxHeight().background(Color.Blue)) {}
                }
            }
            ui.render(100, 100)
            val column = ui.root.children.single()
            assertEquals(100, column.height)
            assertEquals(100, column.children[0].height)
            assertEquals(0, column.children[1].height)
            assertEquals(100, column.children[1].absoluteY)
        }
    }

    @Test
    fun sizeModifierClampsTheMeasuredContentToParentConstraints() {
        UiComposition().use { ui ->
            ui.setContent {
                Row(Modifier.width(60.dp).height(20.dp)) {
                    Box(Modifier.size(80.dp).background(Color.Red)) {}
                }
            }
            val renderer = SoftwareRenderer(100, 20, Color.White)
            try {
                renderer.render(ui.render(100, 20))
                val row = ui.root.children.single()
                assertEquals(60, row.width)
                assertEquals(60, row.children.single().width)
                assertEquals(Color.Red, colorAt(renderer, 59, 10))
                assertEquals(Color.White, colorAt(renderer, 70, 10))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun logicalStartPaddingMovesToTheRightInRtl() {
        UiComposition().use { ui ->
            ui.layoutDirection = LayoutDirection.Rtl
            ui.setContent {
                Box(Modifier.size(100.dp, 20.dp)) {
                    Column(Modifier.padding(start = 10.dp).fillMaxSize()) {
                        Box(Modifier.fillMaxSize().background(Color.Red)) {}
                    }
                }
            }
            val renderer = SoftwareRenderer(100, 20, Color.White)
            try {
                renderer.render(ui.render(100, 20))
                val inner = ui.root.children.single().children.single().children.single()
                assertEquals(90, inner.width)
                assertEquals(Color.Red, colorAt(renderer, 1, 10))
                assertEquals(Color.Red, colorAt(renderer, 89, 10))
                assertEquals(Color.White, colorAt(renderer, 95, 10))
            } finally {
                renderer.close()
            }
        }
    }

    @Test
    fun insertingAnUnkeyedSiblingPreservesFollowingNodeState() {
        UiComposition().use { ui ->
            val prefix = mutableStateOf(false)
            var remembered: Any? = null
            ui.setContent {
                Column {
                    if (prefix.value) Text("prefix")
                    Column {
                        val state = remember { mutableStateOf(0) }
                        remembered = state
                        Text(state.value.toString())
                    }
                }
            }
            ui.render(100, 100)
            val original = remembered
            assertTrue(original != null)
            prefix.value = true
            ui.render(100, 100)
            assertTrue(original === remembered, "the stateful sibling was recreated")
            prefix.value = false
            ui.render(100, 100)
            assertTrue(original === remembered, "the stateful sibling was recreated on removal")
        }
    }

    @Test
    fun columnPlacesChildrenVertically() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.size(10.dp).background(Color.Red)) {}
                    Box(Modifier.size(10.dp).background(Color.Blue)) {}
                }
            }
            composition.render(100, 100)
            val column = composition.root.children[0]
            assertEquals(100, column.width)
            assertEquals(100, column.height)
            val first = column.children[0]
            val second = column.children[1]
            assertEquals(0, first.absoluteY)
            assertEquals(10, second.absoluteY)
            assertEquals(0, first.absoluteX)
            assertEquals(10, first.width)
        } finally {
            composition.close()
        }
    }

    @Test
    fun rowDistributesWeightedChildren() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Row(Modifier.fillMaxWidth().height(20.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color.Red)) {}
                    Box(Modifier.weight(2f).fillMaxHeight().background(Color.Blue)) {}
                }
            }
            composition.render(300, 100)
            val row = composition.root.children[0]
            assertEquals(300, row.width)
            val first = row.children[0]
            val second = row.children[1]
            assertEquals(0, first.absoluteX)
            assertEquals(100, first.width)
            assertEquals(100, second.absoluteX)
            assertEquals(200, second.width)
        } finally {
            composition.close()
        }
    }

    @Test
    fun paddingOffsetsLeafContent() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Text("Hello", Modifier.padding(10.dp))
            }
            composition.render(200, 100)
            val text = composition.root.children[0]
            assertEquals(10, text.contentX)
            assertEquals(10, text.contentY)
            assertTrue(text.width > 20)
        } finally {
            composition.close()
        }
    }

    @Test
    fun boxAlignmentPlacesChildren() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Box(Modifier.size(100.dp)) {
                    Box(Modifier.size(20.dp).align(Alignment.Center).background(Color.Green)) {}
                }
            }
            composition.render(100, 100)
            val outer = composition.root.children[0]
            val inner = outer.children[0]
            assertEquals(100, outer.width, "outer width")
            assertEquals(20, inner.width, "inner width")
            assertEquals(Alignment.Center, inner.modifier.alignmentValue)
            assertEquals(40, inner.absoluteX)
            assertEquals(40, inner.absoluteY)
        } finally {
            composition.close()
        }
    }

    @Test
    fun clickableCancelsWhenPointerLeavesBoundsAndReturns() {
        UiComposition().use { composition ->
            var clicks = 0
            composition.setContent {
                Box(Modifier.size(50.dp).clickable { clicks++ }) {}
            }
            composition.render(100, 100)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 80f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(10f, 10f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
            assertEquals(0, clicks)
        }
    }

    @Test
    fun clickableReceivesTap() {
        val composition = UiComposition()
        try {
            var clicks = 0
            val source = MutableInteractionSource()
            composition.setContent {
                Box(
                    Modifier.size(50.dp).background(Color.Red)
                        .clickable(interactionSource = source) { clicks++ },
                ) {}
            }
            composition.render(100, 100)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            assertTrue(source.pressed)
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
            assertEquals(1, clicks)
            assertTrue(!source.pressed)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(80f, 80f)))
            assertEquals(1, clicks)
        } finally {
            composition.close()
        }
    }

    @Test
    fun hoverableTracksPointer() {
        val composition = UiComposition()
        try {
            val source = MutableInteractionSource()
            composition.setContent {
                Box(Modifier.size(50.dp).hoverable(interactionSource = source)) {}
            }
            composition.render(100, 100)
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(10f, 10f)))
            assertTrue(source.hovered)
            composition.pointerEvent(PointerEvent(PointerEventType.Move, Offset(80f, 80f)))
            assertTrue(!source.hovered)
        } finally {
            composition.close()
        }
    }

    @Test
    fun basicTextFieldAcceptsFocusAndInput() {
        val composition = UiComposition()
        try {
            val value = mutableStateOf("")
            composition.setContent {
                BasicTextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    modifier = Modifier.size(200.dp, 40.dp),
                )
            }
            composition.render(300, 100)
            composition.pointerEvent(PointerEvent(PointerEventType.Press, Offset(10f, 10f)))
            composition.pointerEvent(PointerEvent(PointerEventType.Release, Offset(10f, 10f)))
            assertTrue(composition.focusedNode is BasicTextFieldNode)
            composition.textInput("hi")
            assertEquals("hi", value.value)
            composition.keyEvent(KeyEvent(Key.Backspace, isPressed = true))
            assertEquals("h", value.value)
            composition.keyEvent(KeyEvent(Key.ArrowLeft, isPressed = true))
            composition.textInput("o")
            assertEquals("oh", value.value)
        } finally {
            composition.close()
        }
    }

    @Test
    fun focusTraversalMovesBetweenFields() {
        val composition = UiComposition()
        try {
            composition.setContent {
                Column {
                    BasicTextField("", {}, Modifier.size(100.dp, 20.dp))
                    BasicTextField("", {}, Modifier.size(100.dp, 20.dp))
                }
            }
            composition.render(200, 100)
            val column = composition.root.children[0]
            val first = column.children[0]
            val second = column.children[1]
            composition.requestFocus(first)
            assertEquals(first, composition.focusedNode)
            composition.keyEvent(KeyEvent(Key.Tab, isPressed = true))
            assertEquals(second, composition.focusedNode)
        } finally {
            composition.close()
        }
    }

    @Test
    fun hitTestingKeepsTheSourceOffsetAfterCrLfAndAnEmptyLine() {
        UiComposition().use { ui ->
            val value = mutableStateOf("x\r\n\r\nx")
            ui.setContent { BasicTextField(value.value, { value.value = it }, Modifier.size(100.dp, 90.dp)) }
            val command = ui.render(100, 90).commands.filterIsInstance<cn.enaium.compencil.graphics.DrawCommand.DrawText>().single()
            val last = command.layout.lines.last()
            assertEquals(5 to 6, last.sourceStart to last.sourceEnd)
            val hit = Offset(0f, last.top + 1f)
            ui.pointerEvent(PointerEvent(PointerEventType.Press, hit))
            ui.pointerEvent(PointerEvent(PointerEventType.Release, hit))
            ui.textInput("!")
            assertEquals("x\r\n\r\n!x", value.value)
        }
    }

    @Test
    fun semanticsTreeIncludesDescribedImages() {
        val composition = UiComposition()
        try {
            val image = cn.enaium.compencil.graphics.ImageBitmap(
                1,
                1,
                intArrayOf(Color.Red.toArgb()),
            )
            composition.setContent {
                Image(image, contentDescription = "red dot", modifier = Modifier.size(20.dp))
            }
            composition.render(100, 100)
            val tree = composition.semanticsTree()
            assertTrue(tree != null)
            assertTrue(tree!!.children.any { it.properties.contentDescription == "red dot" })
        } finally {
            composition.close()
        }
    }
}
